package com.interfacelayout;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.interfacelayout.layout.orbs.FreePositionController;
import com.interfacelayout.layout.orbs.OrbController;
import com.interfacelayout.layout.orbs.OrbLayout;
import com.interfacelayout.layout.orbs.widget.TargetWidget;
import com.interfacelayout.layout.orbs.widget.WidgetManager;
import com.interfacelayout.layout.orbs.widget.elements.Compass;
import com.interfacelayout.layout.orbs.widget.elements.Minimap;
import com.interfacelayout.layout.orbs.widget.elements.Orbs;
import com.interfacelayout.layout.orbs.widget.layout.edit.EditManager;
import com.interfacelayout.util.WidgetGeometry;
import com.interfacelayout.util.WidgetStateStore;
import com.interfacelayout.util.WidgetBoundsExpander;
import java.awt.Point;
import java.awt.Rectangle;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class FreeMinimapTest
{
	@Test
	public void resolvedResizePositionsDoNotReplaceSavedMapAndCompassLocations()
	{
		Fixture f = new Fixture(false);
		f.free.save(f.mapTarget, new Point(800, 500));
		Map<String, Object> saved = new HashMap<>(f.saved);
		when(f.client.getCanvasWidth()).thenReturn(700);
		when(f.client.getCanvasHeight()).thenReturn(500);
		f.free.applyPosition(f.mapTarget, new Point(500, 300));
		f.free.applyPosition(f.compassTarget, new Point(450, 270));
		f.free.apply();
		assertEquals(new Rectangle(500, 300, 160, 160), f.free.bounds().get(f.mapTarget));
		assertEquals(new Point(450, 270), WidgetGeometry.location(f.compass));
		assertEquals(saved, f.saved);
		f.free.resetSession();
		f.restore();
		when(f.client.getCanvasWidth()).thenReturn(1000);
		when(f.client.getCanvasHeight()).thenReturn(700);
		f.free.apply();
		assertEquals(new Rectangle(800, 500, 160, 160), f.free.bounds().get(f.mapTarget));
		assertEquals(saved, f.saved);
		f.saved.clear();
		f.free.resetSession();
		f.restore();
		f.free.apply();
		assertEquals(new Rectangle(826, 26, 160, 160), f.free.bounds().get(f.mapTarget));
	}

	@Test
	public void movingNativeMapCarriesUnsavedCompassAndClickAreaWithoutMovingOrbs()
	{
		for (boolean classic : new boolean[] { true, false })
		{
			Fixture f = new Fixture(classic);
			assertEquals(new Rectangle(826, 26, 160, 160), f.free.bounds().get(f.mapTarget));
			f.free.save(f.mapTarget, new Point(200, 300));
			f.free.apply();
			assertEquals(new Rectangle(200, 300, 160, 160), f.free.bounds().get(f.mapTarget));
			assertEquals(new Point(204, 304), WidgetGeometry.location(f.map));
			assertEquals(new Point(169, 279), WidgetGeometry.location(f.compass));
			assertEquals(new Point(168, 278), WidgetGeometry.location(f.options));
			assertEquals(new Point(795, 80), WidgetGeometry.location(f.hp));
			assertEquals(2, f.saved.size());
			verify(f.map, never()).setContentType(anyInt());
			verify(f.map, never()).setSpriteId(anyInt());
			verify(f.compass, never()).setAction(anyInt(), anyString());
			f.restore();
			f.free.apply();
			assertEquals(new Point(204, 304), WidgetGeometry.location(f.map));
			assertEquals(new Point(169, 279), WidgetGeometry.location(f.compass));
		}
	}

	@Test
	public void independentCompassKeepsItsSavedAnchorWhileMapMovesAndClamps()
	{
		Fixture f = new Fixture(false);
		f.free.save(f.compassTarget, new Point(60, 90));
		f.free.save(f.mapTarget, new Point(5000, 5000));
		f.free.apply();
		assertEquals(new Rectangle(840, 540, 160, 160), f.free.bounds().get(f.mapTarget));
		assertEquals(new Point(60, 90), WidgetGeometry.location(f.compass));
		assertEquals(new Point(59, 89), WidgetGeometry.location(f.options));
		f.free.move(f.mapTarget, new Point(100, 100));
		assertEquals(new Point(60, 90), WidgetGeometry.location(f.compass));
	}

	@Test
	public void mapPositionSurvivesHideAndShowButResetRestoresNativeLayout()
	{
		Fixture f = new Fixture(true);
		f.free.save(f.mapTarget, new Point(100, 200));
		f.free.apply();
		f.restore();
		when(f.config.hideMinimap()).thenReturn(true);
		f.free.apply();
		assertTrue(f.map.isHidden());
		assertFalse(f.free.bounds().containsKey(f.mapTarget));
		assertTrue(f.free.bounds().containsKey(f.compassTarget));
		assertEquals(2, f.saved.size());
		f.restore();
		when(f.config.hideMinimap()).thenReturn(false);
		f.free.apply();
		assertEquals(new Point(104, 204), WidgetGeometry.location(f.map));
		f.free.resetAll();
		f.restore();
		f.free.apply();
		assertTrue(f.saved.isEmpty());
		assertEquals(new Point(830, 30), WidgetGeometry.location(f.map));
		assertEquals(new Point(795, 5), WidgetGeometry.location(f.compass));
	}

	@Test
	public void hiddenMinimizedFixedAndLoggedOutMapsAreNotExposedForDragging()
	{
		Fixture f = new Fixture(false);
		f.map.setHidden(true);
		assertFalse(f.free.bounds().containsKey(f.mapTarget));
		f.free.save(f.mapTarget, new Point(100, 200));
		f.free.apply();
		verify(f.map, never()).setForcedPosition(anyInt(), anyInt());
		f.map.setHidden(false);
		when(f.manager.isMinimapMinimized()).thenReturn(true);
		assertTrue(f.free.bounds().isEmpty());
		when(f.manager.isMinimapMinimized()).thenReturn(false);
		when(f.manager.isFixedMode()).thenReturn(true);
		assertFalse(f.free.bounds().containsKey(f.mapTarget));
		when(f.manager.isFixedMode()).thenReturn(false);
		when(f.manager.isLoggedIn()).thenReturn(false);
		assertTrue(f.free.bounds().isEmpty());
	}

	@Test
	public void freeMapAndOrbsAlwaysProtectClicksAndRestoreNativeFlags()
	{
		for (boolean classic : new boolean[] { true, false })
		{
			for (boolean original : new boolean[] { true, false })
			{
				Fixture f = new Fixture(classic);
				for (Widget widget : new Widget[] { f.map, f.compass, f.hp })
				{
					java.util.concurrent.atomic.AtomicBoolean flag = new java.util.concurrent.atomic.AtomicBoolean(
							original);
					when(widget.getNoClickThrough()).thenAnswer(call -> flag.get());
					doAnswer(call ->
					{
						flag.set(call.getArgument(0));
						return widget;
					}).when(widget).setNoClickThrough(anyBoolean());
				}
				f.free.move(f.mapTarget, new Point(200, 300));
				f.free.move(Orbs.HP_ORB_CONTAINER, new Point(100, 100));
				assertTrue(f.map.getNoClickThrough());
				assertTrue(f.compass.getNoClickThrough());
				assertTrue(f.hp.getNoClickThrough());
				f.restore();
				assertEquals(original, f.map.getNoClickThrough());
				assertEquals(original, f.compass.getNoClickThrough());
				assertEquals(original, f.hp.getNoClickThrough());
			}
		}
	}

	@Test
	public void nativeSurroundAndBlockersTravelWithMapWithoutChangingSpritesOrSavedCoordinates()
	{
		for (boolean classic : new boolean[] { true, false })
		{
			Fixture f = new Fixture(classic);
			Widget frame = widget(5, 5, 182, 166), blocker = widget(5, 5, 178, 40);
			for (Widget decoration : new Widget[] { frame, blocker })
				when(decoration.getParent()).thenReturn(f.parent);
			when(f.parent.getStaticChildren())
					.thenReturn(new Widget[] { f.map, f.compass, f.options, f.hp, frame, blocker });
			when(f.widgets.getTargetWidget(classic ? Minimap.CLASSIC_MINIMAP : Minimap.MODERN_MINIMAP))
					.thenReturn(frame);
			when(f.widgets.getTargetWidget(classic ? Minimap.CLASSIC_NO_CLICK_0 : Minimap.MODERN_NO_CLICK_0))
					.thenReturn(blocker);
			f.free.save(f.mapTarget, new Point(200, 300));
			f.free.apply();
			assertEquals(new Point(169, 279), WidgetGeometry.location(frame));
			assertEquals(new Point(169, 279), WidgetGeometry.location(blocker));
			assertEquals(new Point(200, 300), f.free.savedPosition(f.mapTarget));
			verify(frame, never()).setSpriteId(anyInt());
			verify(frame, never()).setNoClickThrough(true);
			f.restore();
			assertEquals(new Point(795, 5), WidgetGeometry.location(frame));
			when(f.config.minimapFrame()).thenReturn(InterfaceLayoutConfig.MinimapFrame.CIRCULAR);
			f.free.apply();
			assertEquals(new Point(795, 5), WidgetGeometry.location(frame));
			assertEquals(new Point(204, 304), WidgetGeometry.location(f.map));
			f.restore();
			when(f.config.minimapFrame()).thenReturn(InterfaceLayoutConfig.MinimapFrame.NATIVE);
			f.free.apply();
			assertEquals(new Point(169, 279), WidgetGeometry.location(frame));
		}
	}

	@Test
	public void hiddenAndThinFramesAlignTheirVisibleEdgesWithoutChangingSavedPositions()
	{
		for (boolean classic : new boolean[] { false, true })
			for (boolean frame : new boolean[] { false, true })
				for (InterfaceLayoutConfig.OrbRim rim : InterfaceLayoutConfig.OrbRim.values())
				{
					Fixture f = new Fixture(classic);
					when(f.config.minimapFrame()).thenReturn(InterfaceLayoutConfig.MinimapFrame.CIRCULAR);
					when(f.config.showMinimapFrame()).thenReturn(frame);
					when(f.config.orbRim()).thenReturn(rim);
					f.free.save(f.mapTarget, new Point(5000, 5000));
					Map<String, Object> saved = new HashMap<>(f.saved);
					f.free.apply();
					Rectangle visible = f.free.overlayBounds().get(f.mapTarget);
					assertEquals(1000, visible.x + visible.width);
					assertEquals(700, visible.y + visible.height);
					f.free.move(f.mapTarget, new Point(-5000, -5000));
					visible = f.free.anchorBounds(f.mapTarget);
					assertEquals(0, visible.x);
					assertEquals(0, visible.y);
					assertEquals(saved, f.saved);
					f.restore();
					assertEquals(new Point(830, 30), WidgetGeometry.location(f.map));
				}
	}

	@Test
	public void linkedCompassRestoresItsOwnVisibilityChoiceAndPosition()
	{
		Fixture f = new Fixture(false);
		f.free.save(f.compassTarget, new Point(60, 90));
		Map<String, Object> saved = new HashMap<>(f.saved);
		when(f.config.hideCompassWithMinimap()).thenReturn(true);
		when(f.config.hideMinimap()).thenReturn(true);
		f.free.apply();
		assertTrue(f.compass.isHidden());
		f.restore();
		when(f.config.hideMinimap()).thenReturn(false);
		f.free.apply();
		assertFalse(f.compass.isHidden());
		assertEquals(new Point(60, 90), WidgetGeometry.location(f.compass));
		f.restore();
		when(f.config.hideCompass()).thenReturn(true);
		f.free.apply();
		assertTrue(f.compass.isHidden());
		assertEquals(saved, f.saved);
	}

	@Test
	public void wildernessAnchorMovesNativeContentsWithoutShowingGameHiddenWidgets()
	{
		Fixture f = new Fixture(false);
		TargetWidget target = com.interfacelayout.layout.orbs.widget.elements.WildernessIndicator.INDICATOR;
		Widget indicator = widget(650, 250, 60, 65);
		when(indicator.getParent()).thenReturn(f.root);
		when(f.widgets.getTargetWidget(target)).thenReturn(indicator);
		assertTrue(f.free.anchorTargets().contains(target));
		assertEquals("layout.wilderness", FreePositionController.anchorId(target));
		f.free.anchorMove(target, new Point(100, 200));
		f.free.apply();
		assertEquals(new Rectangle(100, 200, 60, 65), f.free.anchorBounds(target));
		f.restore();
		indicator.setHidden(true);
		clearInvocations(indicator);
		f.free.apply();
		assertFalse(f.free.bounds().containsKey(target));
		verify(indicator, never()).setHidden(false);
		verify(indicator, never()).setForcedPosition(anyInt(), anyInt());
	}


	@Test
	public void togglingCleanFramesKeepsMapPixelsFixedAtEveryScreenEdgeAndInAnchors()
	{
		for (boolean classic : new boolean[] { false, true })
			for (InterfaceLayoutConfig.OrbRim rim : InterfaceLayoutConfig.OrbRim.values())
				for (Point position : new Point[] { new Point(0, 0), new Point(848, 0),
						new Point(0, 548), new Point(848, 548), new Point(200, 200) })
					for (boolean anchored : new boolean[] { false, true })
					{
						Fixture f = new Fixture(classic);
						when(f.config.minimapFrame()).thenReturn(InterfaceLayoutConfig.MinimapFrame.CIRCULAR);
						when(f.config.orbRim()).thenReturn(rim);
						if (anchored)
							f.free.anchorMove(f.mapTarget, position);
						else
							f.free.save(f.mapTarget, position);
						Map<String, Object> saved = new HashMap<>(f.saved);
						f.free.apply();
						Point original = WidgetGeometry.location(f.map);
						for (boolean shown : new boolean[] { false, true, false, true })
						{
							f.restore();
							when(f.config.showMinimapFrame()).thenReturn(shown);
							f.free.apply();
							assertEquals(original, WidgetGeometry.location(f.map));
							assertEquals(saved, f.saved);
						}
					}
	}

	@Test
	public void independentLevelAndSkullCanUseSeparateAnchorsAndRestore()
	{
		Fixture f = new Fixture(false);
		TargetWidget icon = com.interfacelayout.layout.orbs.widget.elements.WildernessIndicator.INDICATOR;
		TargetWidget text = com.interfacelayout.layout.orbs.widget.elements.WildernessIndicator.LEVEL;
		Widget container = widget(650, 250, 40, 40);
		Widget level = widget(640, 290, 60, 20);
		Widget skull = widget(650, 250, 40, 40);
		for (Widget part : new Widget[] { container, level, skull })
			when(part.getParent()).thenReturn(f.root);
		when(f.widgets.getTargetWidget(icon)).thenReturn(container);
		when(f.widgets.getTargetWidget(text)).thenReturn(level);
		when(f.client.getWidget(text.getComponentId())).thenReturn(level);
		when(f.client.getWidget(net.runelite.api.gameval.InterfaceID.PvpIcons.PVP)).thenReturn(skull);
		when(f.config.separateWildernessLevel()).thenReturn(true);
		when(f.config.hideWildernessSkull()).thenReturn(true);
		f.free.anchorMove(icon, new Point(100, 200));
		f.free.anchorMove(text, new Point(300, 350));
		f.free.apply();
		assertTrue(skull.isHidden());
		assertFalse(level.isHidden());
		assertEquals(new Rectangle(100, 200, 40, 40), f.free.anchorBounds(icon));
		assertEquals(new Rectangle(300, 350, 60, 20), f.free.anchorBounds(text));
		f.restore();
		assertFalse(skull.isHidden());
		assertEquals(new Point(640, 290), WidgetGeometry.location(level));
	}

	@Test
	public void wildernessLabelsMoveWithTheIconAndRestoreAfterNativeRebuilds()
	{
		Fixture f = new Fixture(false);
		TargetWidget target = com.interfacelayout.layout.orbs.widget.elements.WildernessIndicator.INDICATOR;
		Widget icon = widget(650, 250, 40, 40);
		Widget level = widget(640, 290, 60, 20);
		Widget hiddenRange = widget(640, 315, 60, 20);
		for (Widget part : new Widget[] { icon, level, hiddenRange })
			when(part.getParent()).thenReturn(f.root);
		when(f.widgets.getTargetWidget(target)).thenReturn(icon);
		when(f.client.getWidget(net.runelite.api.gameval.InterfaceID.PvpIcons.WILDERNESSLEVEL)).thenReturn(level);
		when(f.client.getWidget(net.runelite.api.gameval.InterfaceID.PvpIcons.COMLEVELRANGE)).thenReturn(hiddenRange);
		hiddenRange.setHidden(true);
		f.free.anchorMove(target, new Point(100, 200));
		for (int rebuild = 0; rebuild < 3; rebuild++)
		{
			f.free.apply();
			assertEquals(new Point(110, 200), WidgetGeometry.location(icon));
			assertEquals(new Point(100, 240), WidgetGeometry.location(level));
			assertEquals(new Rectangle(100, 200, 60, 60), f.free.anchorBounds(target));
			assertTrue(hiddenRange.isHidden());
			assertEquals(new Point(640, 315), WidgetGeometry.location(hiddenRange));
			f.restore();
			assertEquals(new Point(650, 250), WidgetGeometry.location(icon));
			assertEquals(new Point(640, 290), WidgetGeometry.location(level));
		}
		f.free.anchorRelease(target, true);
		f.free.apply();
		assertEquals(new Point(-10, 40), new Point(
				WidgetGeometry.location(level).x - WidgetGeometry.location(icon).x,
				WidgetGeometry.location(level).y - WidgetGeometry.location(icon).y));
		f.restore();
		icon.setHidden(true);
		level.setHidden(true);
		clearInvocations(icon, level);
		f.free.apply();
		verify(icon, never()).setHidden(false);
		verify(level, never()).setHidden(false);
		verify(level, never()).setForcedPosition(anyInt(), anyInt());
	}

	private static final class Fixture
	{
		final Client client = mock(Client.class);
		final InterfaceLayoutConfig config = mock(InterfaceLayoutConfig.class, CALLS_REAL_METHODS);
		final OrbController manager = mock(OrbController.class);
		final WidgetManager widgets = mock(WidgetManager.class);
		final WidgetStateStore states = new WidgetStateStore();
		final Map<String, Object> saved = new HashMap<>();
		final Widget root = widget(0, 0, 1000, 700), parent = widget(790, 0, 210, 207);
		final Widget map = widget(40, 30, 152, 152), compass = widget(5, 5, 33, 33);
		final Widget options = widget(4, 4, 35, 35), hp = widget(5, 80, 56, 36);
		final TargetWidget mapTarget, compassTarget;
		final FreePositionController free;
		final WidgetBoundsExpander expander;

		Fixture(boolean classic)
		{
			mapTarget = classic ? Minimap.CLASSIC_MINIMAP_MASK : Minimap.MODERN_MINIMAP_MASK;
			compassTarget = classic ? Compass.CLASSIC_COMPASS : Compass.MODERN_COMPASS;
			when(client.getCanvasWidth()).thenReturn(1000);
			when(client.getCanvasHeight()).thenReturn(700);
			when(manager.isLoggedIn()).thenReturn(true);
			when(manager.isClassicResizable()).thenReturn(classic);
			when(config.layout()).thenReturn(OrbLayout.FREE_POSITION);
			when(parent.getParent()).thenReturn(root);
			for (Widget child : new Widget[] { map, compass, options, hp })
				when(child.getParent()).thenReturn(parent);
			when(parent.getStaticChildren()).thenReturn(new Widget[] { map, compass, options, hp });
			when(widgets.getTargetWidget(mapTarget)).thenReturn(map);
			when(widgets.getTargetWidget(compassTarget)).thenReturn(compass);
			when(widgets.getTargetWidget(classic ? Compass.CLASSIC_COMPASS_OPTIONS : Compass.MODERN_COMPASS_OPTIONS))
					.thenReturn(options);
			when(widgets.getTargetWidget(Orbs.HP_ORB_CONTAINER)).thenReturn(hp);
			ConfigManager configs = mock(ConfigManager.class);
			when(configs.getConfiguration(anyString(), anyString(), any(Type.class)))
					.thenAnswer(i -> saved.get(i.getArgument(1)));
			doAnswer(i ->
			{
				saved.put(i.getArgument(1), i.getArgument(2));
				return null;
			}).when(configs).setConfiguration(anyString(), anyString(), any(Object.class));
			doAnswer(i ->
			{
				saved.remove(i.getArgument(1));
				return null;
			}).when(configs).unsetConfiguration(anyString(), anyString());
			com.google.inject.Injector injector = Guice.createInjector(new AbstractModule()
			{
				@Override
				protected void configure()
				{
					bind(Client.class).toInstance(client);
					bind(InterfaceLayoutConfig.class).toInstance(config);
					bind(OrbController.class).toProvider(() -> manager);
					bind(ConfigManager.class).toInstance(configs);
					bind(WidgetManager.class).toProvider(() -> widgets);
					bind(EditManager.class).toProvider(() -> mock(EditManager.class));
					bind(WidgetStateStore.class).toInstance(states);
				}
			});
			free = injector.getInstance(FreePositionController.class);
			expander = injector.getInstance(WidgetBoundsExpander.class);
		}

		void restore()
		{
			states.restore();
			expander.clear();
		}
	}

	private static Widget widget(int x, int y, int width, int height)
	{
		Widget widget = WidgetGeometryTest.widget(x, y, width, height);
		int[] position = { x, y };
		when(widget.getOriginalX()).thenReturn(x);
		when(widget.getOriginalY()).thenReturn(y);
		when(widget.getRelativeX()).thenAnswer(i -> position[0]);
		when(widget.getRelativeY()).thenAnswer(i -> position[1]);
		doAnswer(i ->
		{
			int px = i.getArgument(0), py = i.getArgument(1);
			position[0] = px == -1 ? x : px;
			position[1] = py == -1 ? y : py;
			return null;
		}).when(widget).setForcedPosition(anyInt(), anyInt());
		boolean[] hidden = { false };
		when(widget.isHidden()).thenAnswer(i -> hidden[0]);
		when(widget.isSelfHidden()).thenAnswer(i -> hidden[0]);
		doAnswer(i ->
		{
			hidden[0] = i.getArgument(0);
			return null;
		}).when(widget).setHidden(anyBoolean());
		return widget;
	}
}
