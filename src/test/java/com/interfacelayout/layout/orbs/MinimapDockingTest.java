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
