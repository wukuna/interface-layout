package com.interfacelayout.layout.orbs;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.interfacelayout.InterfaceLayoutConfig;
import com.interfacelayout.layout.orbs.widget.TargetWidget;
import com.interfacelayout.layout.orbs.widget.WidgetManager;
import com.interfacelayout.layout.orbs.widget.elements.Compass;
import com.interfacelayout.layout.orbs.widget.elements.Minimap;
import com.interfacelayout.layout.orbs.widget.elements.Orbs;
import com.interfacelayout.layout.orbs.widget.layout.edit.EditManager;
import com.interfacelayout.util.WidgetBoundsExpander;
import com.interfacelayout.util.WidgetGeometry;
import com.interfacelayout.util.WidgetStateStore;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.LinkedHashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MinimapDockingTest
{
	@Test
	public void closingAndReopeningTabsMovesTheWholeGroupWithoutSavingOrDrifting()
	{
		Fixture f = new Fixture();
		f.free.apply();
		f.free.dockAboveTabs(f.tabs, t -> false);
		assertEquals(f.original, f.positions());
		when(f.manager.isSidePanelHidden()).thenReturn(true);
		Map<TargetWidget, Point> closed = null;
		for (int i = 0; i < 10; i++)
		{
			f.states.restore();
			f.free.apply();
			f.free.dockAboveTabs(f.tabs, t -> false);
			if (closed == null) closed = f.positions();
			else assertEquals(closed, f.positions());
			Point delta = null;
			for (TargetWidget target : f.widgets.keySet())
			{
				Point moved = f.positions().get(target), old = f.original.get(target);
				Point offset = new Point(moved.x - old.x, moved.y - old.y);
				if (delta == null) delta = offset;
				else assertEquals(delta, offset);
				assertTrue(f.free.docked(target));
				Rectangle bounds = f.free.anchorBounds(target);
				assertTrue(bounds.y + bounds.height <= f.tabs.y - 4);
			}
		}
		when(f.manager.isSidePanelHidden()).thenReturn(false);
		f.states.restore();
			f.free.apply();
			f.free.dockAboveTabs(f.tabs, t -> false);
		assertEquals(f.original, f.positions());
		assertFalse(f.free.docked(Minimap.MODERN_MINIMAP_MASK));
		verify(f.configs, never()).setConfiguration(anyString(), anyString(), any(Object.class));
		verify(f.configs, never()).unsetConfiguration(anyString(), anyString());
	}

	@Test
	public void editingAnchorsExternalOwnershipAndHideSettingTakePriority()
	{
		Fixture f = new Fixture();
		when(f.manager.isSidePanelHidden()).thenReturn(true);
		when(f.config.editInterface()).thenReturn(true);
		f.free.apply(); f.free.dockAboveTabs(f.tabs, t -> false);
		assertEquals(f.original, f.positions());
		when(f.config.editInterface()).thenReturn(false);
		f.free.dockAboveTabs(f.tabs, t -> t == Minimap.MODERN_MINIMAP_MASK);
		assertEquals(f.original, f.positions());
		when(f.config.hideMinimapWithSidePanel()).thenReturn(true);
		f.free.dockAboveTabs(f.tabs, t -> false);
		assertEquals(f.original, f.positions());
		when(f.config.hideMinimapWithSidePanel()).thenReturn(false);
		f.free.anchorMove(Orbs.HP_ORB_CONTAINER, new Point(200, 300));
		f.states.restore(); f.free.apply();
		Map<TargetWidget, Point> anchored = f.positions();
		f.free.dockAboveTabs(f.tabs, t -> false);
		assertEquals(anchored.get(Orbs.HP_ORB_CONTAINER), f.positions().get(Orbs.HP_ORB_CONTAINER));
		assertTrue(f.free.anchorOwned(Orbs.HP_ORB_CONTAINER));
		assertFalse(f.free.docked(Orbs.HP_ORB_CONTAINER));
		assertTrue(f.free.docked(Minimap.MODERN_MINIMAP_MASK));
	}

	@Test
	public void separatedOrbsUseCompactPositionsAndRecoverTheirOriginalLayout()
	{
		Fixture f = new Fixture();
		when(f.manager.isSidePanelHidden()).thenReturn(true);
		Widget hp = f.widgets.get(Orbs.HP_ORB_CONTAINER);
		hp.setOriginalX(5);
		hp.setOriginalY(657);
		Map<TargetWidget, Point> original = f.positions();
		f.free.apply();
		f.free.dockAboveTabs(f.tabs, t -> false);
		java.util.List<Rectangle> areas = new java.util.ArrayList<>();
		for (TargetWidget target : f.widgets.keySet())
		{
			Rectangle visible = f.free.anchorBounds(target);
			assertTrue(f.free.docked(target));
			assertTrue(new Rectangle(0, 0, 1000, f.tabs.y - 4).contains(visible));
			for (Rectangle area : areas)
				assertFalse(area.intersects(visible));
			areas.add(visible);
		}
		f.states.restore();
		when(f.manager.isSidePanelHidden()).thenReturn(false);
		f.free.apply();
		assertEquals(original, f.positions());
	}

	@Test
	public void normalModeAndUnavailableSpaceDoNotMoveAnything()
	{
		Fixture f = new Fixture();
		when(f.manager.isSidePanelHidden()).thenReturn(true);
		f.free.apply();
		f.free.dockAboveTabs(new Rectangle(20, 2, 240, 32), t -> false);
		assertEquals(f.original, f.positions());
		when(f.manager.isClassicResizable()).thenReturn(true);
		f.free.dockAboveTabs(f.tabs, t -> false);
		assertEquals(f.original, f.positions());
	}

	@Test
	public void hiddenMapLeavesVisibleOrbsAvailableForDocking()
	{
		Fixture f = new Fixture();
		when(f.manager.isSidePanelHidden()).thenReturn(true);
		when(f.config.hideMinimap()).thenReturn(true);
		when(f.config.hideCompassWithMinimap()).thenReturn(true);
		f.free.apply();
		f.free.dockAboveTabs(f.tabs, t -> false);
		assertTrue(f.free.docked(Orbs.HP_ORB_CONTAINER));
		assertFalse(f.free.docked(Minimap.MODERN_MINIMAP_MASK));
		assertFalse(f.free.docked(Compass.MODERN_COMPASS));
		f.states.restore();
		when(f.manager.isSidePanelHidden()).thenReturn(false);
		f.free.apply();
		assertEquals(f.original, f.positions());
	}

	@Test
	public void dockTracksTabEdgeAndGapWithoutDriftOrSaving()
	{
		Fixture f = new Fixture();
		when(f.manager.isSidePanelHidden()).thenReturn(true);
		when(f.config.dockGap()).thenReturn(0);
		when(f.config.dockOffsetX()).thenReturn(1);
		for (int width : new int[] { 1000, 765, 1920, 5120, 1000 })
		{
			f.states.restore();
			when(f.client.getCanvasWidth()).thenReturn(width);
			f.tabs.x = width - f.tabs.width - 1;
			f.free.apply();
			f.free.dockAboveTabs(f.tabs, t -> false);
			Rectangle area = new Rectangle(0, 0, -1, -1);
			f.widgets.keySet().forEach(target -> area.add(f.free.anchorBounds(target)));
			assertEquals(width, area.x + area.width);
			assertEquals(f.tabs.y, area.y + area.height);
		}
		verify(f.configs, never()).setConfiguration(anyString(), anyString(), any(Object.class));
	}

	@Test
	public void temporaryAnchorOptInRestoresTheOriginalAssignmentAndSkipsExternalOwners()
	{
		Fixture f = new Fixture();
		var map = Minimap.MODERN_MINIMAP_MASK;
		var hp = Orbs.HP_ORB_CONTAINER;
		var prayer = Orbs.PRAYER_ORB_CONTAINER;
		f.free.anchorMove(map, new Point(50, 80));
		f.free.anchorMove(hp, new Point(230, 70));
		when(f.manager.isSidePanelHidden()).thenReturn(true);
		f.free.apply();
		Map<TargetWidget, Point> start = f.positions();
		f.free.dockAboveTabs(f.tabs, t -> false);
		assertEquals(start, f.positions());
		when(f.config.dockAnchored()).thenReturn(true);
		when(f.config.dockGap()).thenReturn(16);
		when(f.config.dockOffsetX()).thenReturn(-12);
		f.free.dockAboveTabs(f.tabs, t -> t == prayer);
		assertEquals(start.get(prayer), f.positions().get(prayer));
		assertTrue(f.free.docked(map));
		assertTrue(f.free.docked(hp));
		assertTrue(f.free.anchorOwned(map));
		assertEquals(f.tabs.x + f.tabs.width - 12, f.free.anchorBounds(map).getMaxX(), 0);
		when(f.manager.isSidePanelHidden()).thenReturn(false);
		f.states.restore();
		f.free.apply();
		assertEquals(start, f.positions());
		assertTrue(f.free.anchorOwned(hp));
		assertFalse(f.free.docked(map));
	}

	@Test
	public void scatteredHiddenMapOrbsPackAndRestoreWithoutOverlaps()
	{
		Fixture f = new Fixture();
		when(f.manager.isSidePanelHidden()).thenReturn(true);
		when(f.config.hideMinimap()).thenReturn(true);
		when(f.config.hideCompassWithMinimap()).thenReturn(true);
		when(f.config.dockGap()).thenReturn(9);
		f.widgets.get(Orbs.HP_ORB_CONTAINER).setOriginalX(0);
		f.free.apply();
		f.free.dockAboveTabs(f.tabs, t -> false);
		Rectangle last = null;
		for (Orbs target : new Orbs[] { Orbs.HP_ORB_CONTAINER, Orbs.PRAYER_ORB_CONTAINER, Orbs.RUN_ORB_CONTAINER,
				Orbs.SPEC_ORB_CONTAINER })
		{
			Rectangle area = f.free.anchorBounds(target);
			assertEquals(f.tabs.y - 9, area.y + area.height);
			if (last != null)
				assertTrue(last.x + last.width <= area.x);
			last = area;
		}
		assertEquals(f.tabs.x + f.tabs.width, last.x + last.width);
		when(f.manager.isFixedMode()).thenReturn(true);
		assertFalse(f.free.dockingEnabled());
		when(f.manager.isFixedMode()).thenReturn(false);
		when(f.manager.isClassicResizable()).thenReturn(true);
		assertFalse(f.free.dockingEnabled());
		when(f.manager.isClassicResizable()).thenReturn(false);
		when(f.config.hideMinimapWithSidePanel()).thenReturn(true);
		assertFalse(f.free.dockingEnabled());
	}

	@Test
	public void hiddenMapPacksAcrossRowsAndKeepsTheVerticalTabStripClear()
	{
		Map<TargetWidget, Rectangle> visible = new LinkedHashMap<>();
		visible.put(Orbs.HP_ORB_CONTAINER, new Rectangle(0, 0, 52, 32));
		visible.put(Orbs.PRAYER_ORB_CONTAINER, new Rectangle(70, 420, 52, 32));
		visible.put(Orbs.RUN_ORB_CONTAINER, new Rectangle(10, 480, 52, 32));
		Rectangle strip = new Rectangle(122, 0, 28, 350);
		Map<TargetWidget, Point> moves = MinimapDock.moves(visible, strip, 150, 500, 0, 3);
		assertEquals(3, moves.size());
		for (var entry : moves.entrySet())
		{
			Rectangle area = new Rectangle(visible.get(entry.getKey()));
			area.translate(entry.getValue().x, entry.getValue().y);
			assertTrue(new Rectangle(0, 0, 119, 350).contains(area));
		}
		assertTrue(MinimapDock.moves(visible, strip, 0, 500, 0, 3).isEmpty());
		assertTrue(MinimapDock.moves(Map.of(), strip, 150, 500, 0, 3).isEmpty());
	}

	private static class Fixture
	{
		final Client client = mock(Client.class);
		final OrbController manager = mock(OrbController.class);
		final InterfaceLayoutConfig config = mock(InterfaceLayoutConfig.class, CALLS_REAL_METHODS);
		final ConfigManager configs = mock(ConfigManager.class);
		final WidgetStateStore states = new WidgetStateStore();
		final Map<TargetWidget, Widget> widgets = new LinkedHashMap<>();
		final Rectangle tabs = new Rectangle(700, 650, 196, 36);
		final FreePositionController free;
		final Map<TargetWidget, Point> original;

		Fixture()
		{
			when(client.getCanvasWidth()).thenReturn(1000); when(client.getCanvasHeight()).thenReturn(700);
			when(manager.isLoggedIn()).thenReturn(true);
			when(config.dockMapAboveTabs()).thenReturn(true);
			WidgetManager lookup = mock(WidgetManager.class);
			add(Minimap.MODERN_MINIMAP_MASK, 740, 40, 152, 152);
			add(Compass.MODERN_COMPASS, 700, 10, 35, 35);
			add(Orbs.HP_ORB_CONTAINER, 680, 60, 57, 34);
			add(Orbs.PRAYER_ORB_CONTAINER, 680, 100, 57, 34);
			add(Orbs.RUN_ORB_CONTAINER, 680, 140, 57, 34);
			add(Orbs.SPEC_ORB_CONTAINER, 680, 180, 57, 34);
			widgets.forEach((target, widget) -> when(lookup.getTargetWidget(target)).thenReturn(widget));
			original = positions();
			free = Guice.createInjector(new AbstractModule() {
				@Override protected void configure() {
					bind(Client.class).toInstance(client);
					bind(InterfaceLayoutConfig.class).toInstance(config);
					bind(ConfigManager.class).toInstance(configs);
					bind(OrbController.class).toProvider(() -> manager);
					bind(WidgetManager.class).toProvider(() -> lookup);
					bind(WidgetStateStore.class).toInstance(states);
					bind(WidgetBoundsExpander.class).toProvider(() -> mock(WidgetBoundsExpander.class));
					bind(EditManager.class).toProvider(() -> mock(EditManager.class));
				}
			}).getInstance(FreePositionController.class);
		}

		void add(TargetWidget target, int x, int y, int width, int height)
		{
			widgets.put(target, MinimapViewportTest.widget(client, target.getComponentId(), x, y, width, height));
		}

		Map<TargetWidget, Point> positions()
		{
			Map<TargetWidget, Point> result = new LinkedHashMap<>();
			widgets.forEach((target, widget) -> result.put(target, WidgetGeometry.location(widget)));
			return result;
		}
	}
}
