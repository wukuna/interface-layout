package com.interfacelayout;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.interfacelayout.layout.orbs.FreeOrbOverlayBridge;
import com.interfacelayout.layout.orbs.FreePositionController;
import com.interfacelayout.layout.orbs.OrbController;
import com.interfacelayout.layout.orbs.widget.TargetWidget;
import com.interfacelayout.layout.orbs.widget.elements.Orbs;
import com.interfacelayout.layout.orbs.widget.elements.WildernessIndicator;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.overlay.OverlayPosition;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class FreeOrbOverlayBridgeTest
{
	@Test
	public void wildernessLocationsSurviveReleaseHideAndNewOverlayManager() throws Exception
	{
		Map<String, Object> stored = new HashMap<>();
		ConfigManager configs = mock(ConfigManager.class, call ->
		{
			Object[] args = call.getArguments();
			if (args.length >= 2 && "runelite".equals(args[0]))
			{
				String key = (String) args[1];
				switch (call.getMethod().getName())
				{
					case "getConfiguration":
						return stored.get(key);
					case "setConfiguration":
						stored.put(key, args[2]);
						return null;
					case "unsetConfiguration":
						stored.remove(key);
						return null;
				}
			}
			return RETURNS_DEFAULTS.answer(call);
		});
		Map<TargetWidget, Point> locations = Map.of(WildernessIndicator.INDICATOR, new Point(420, 310),
			WildernessIndicator.LEVEL, new Point(620, 502));
		for (TargetWidget target : locations.keySet())
			stored.put("INTERFACE_LAYOUT_ORB_modern_" + target.getComponentId() + "_-1_preferredPosition", OverlayPosition.TOP_RIGHT);
		for (int launch = 0; launch < 2; launch++)
		{
			var constructor = OverlayManager.class.getDeclaredConstructors()[0];
			constructor.setAccessible(true);
			Object[] args = java.util.Arrays.stream(constructor.getParameterTypes())
				.map(type -> type == ConfigManager.class ? configs : mock(type)).toArray();
			OverlayManager manager = (OverlayManager) constructor.newInstance(args);
			FreePositionController free = mock(FreePositionController.class);
			Map<TargetWidget, Rectangle> visible = new HashMap<>();
			locations.keySet().forEach(target -> visible.put(target, new Rectangle(710, 445, 46, 24)));
			when(free.overlayBounds()).thenReturn(visible);
			var bridge = Guice.createInjector(new AbstractModule()
			{
				@Override
				protected void configure()
				{
					bind(FreePositionController.class).toProvider(() -> free);
					bind(OverlayManager.class).toProvider(() -> manager);
					bind(net.runelite.api.Client.class).toInstance(client());
					bind(ConfigManager.class).toInstance(configs);
					bind(OrbController.class).toProvider(() -> mock(OrbController.class));
				}
			}).getInstance(FreeOrbOverlayBridge.class);
			bridge.start(() -> {});
			for (var entry : locations.entrySet())
			{
				TargetWidget target = entry.getKey();
				Point destination = entry.getValue();
				List<Overlay> matches = new ArrayList<>();
				assertTrue(manager.anyMatch(o -> o.getName().contains("_" + target.getComponentId() + "_") && matches.add(o)));
				Overlay overlay = matches.get(0);
				assertFalse(overlay.isSnappable());
				assertTrue(overlay.isMovable());
				assertNull(overlay.getPreferredPosition());
				if (launch == 0)
				{
					overlay.setPreferredLocation(new Point(destination));
					manager.saveOverlay(overlay);
				}
				assertEquals(destination, overlay.getPreferredLocation());
				Rectangle last = visible.remove(target);
				bridge.sync();
				assertTrue(overlay.getBounds().isEmpty());
				visible.put(target, last);
				bridge.sync();
				overlay.getBounds().setLocation(overlay.getPreferredLocation());
				overlay.render(null);
				verify(free).applyOverlayPosition(target, destination);
				assertEquals(destination, stored.get(overlay.getName() + "_preferredLocation"));
				assertFalse(stored.containsKey(overlay.getName() + "_preferredPosition"));
			}
			bridge.stop();
			assertFalse(manager.anyMatch(o -> true));
		}
	}

	@Test
	public void edgeMenuUsesOwnedPlacementAndLeavesCustomAnchorAssignmentsAlone()
	{
		TargetWidget target = Orbs.HP_ORB_CONTAINER;
		FreePositionController free = mock(FreePositionController.class);
		when(free.overlayBounds()).thenReturn(Map.of(target, new Rectangle(100, 100, 57, 34)));
		OverlayManager overlays = mock(OverlayManager.class);
		List<Overlay> registered = new ArrayList<>();
		when(overlays.add(any())).thenAnswer(i -> registered.add(i.getArgument(0)));
		net.runelite.client.config.ConfigManager configs = mock(net.runelite.client.config.ConfigManager.class);
		net.runelite.api.Client client = client();
		FreeOrbOverlayBridge bridge = Guice.createInjector(new AbstractModule()
		{
			@Override
			protected void configure()
			{
				bind(FreePositionController.class).toProvider(() -> free);
				bind(OverlayManager.class).toProvider(() -> overlays);
				bind(OrbController.class).toProvider(() -> mock(OrbController.class));
				bind(net.runelite.api.Client.class).toInstance(client);
				bind(net.runelite.client.config.ConfigManager.class).toInstance(configs);
			}
		}).getInstance(FreeOrbOverlayBridge.class);
		bridge.start(() ->
		{
		});
		Overlay overlay = registered.get(0);
		net.runelite.client.ui.overlay.OverlayMenuEntry edge = overlay.getMenuEntries().stream()
				.filter(e -> e.getOption().equals("Align bottom right")).findFirst().orElseThrow();
		bridge.onOverlayMenuClicked(new net.runelite.client.events.OverlayMenuClicked(edge, overlay));
		verify(free).align(target, com.interfacelayout.layout.orbs.EdgeAlignment.BOTTOM_RIGHT);
		assertEquals(net.runelite.client.ui.overlay.OverlayPosition.DYNAMIC, overlay.getPreferredPosition());
		when(configs.getConfiguration("anchorcustomizer", "overlayAssignments"))
				.thenReturn("{\"" + overlay.getName() + "\":\"Box 2\"}");
		bridge.onOverlayMenuClicked(new net.runelite.client.events.OverlayMenuClicked(edge, overlay));
		verify(free, times(1)).align(any(), any());
		verify(configs, never()).setConfiguration(anyString(), anyString(), any());
		overlay.setPreferredPosition(null);
		overlay.setPreferredLocation(new Point(200, 200));
		when(free.alignment(target)).thenReturn(com.interfacelayout.layout.orbs.EdgeAlignment.BOTTOM_RIGHT);
		overlay.render(null);
		verify(free).clearAlignment(target);
		bridge.stop();
	}

	@Test
	public void responsiveOrbRemainsResettableWithoutResetsFromOtherOverlays()
	{
		TargetWidget target = Orbs.HP_ORB_CONTAINER;
		FreePositionController free = mock(FreePositionController.class);
		when(free.overlayBounds()).thenReturn(Map.of(target, new Rectangle(1500, 700, 56, 36)));
		when(free.savedPosition(target)).thenReturn(new Point(1500, 700));
		OverlayManager overlays = mock(OverlayManager.class);
		List<Overlay> added = new ArrayList<>();
		when(overlays.add(any())).thenAnswer(i -> added.add(i.getArgument(0)));
		doAnswer(i ->
		{
			Overlay overlay = i.getArgument(0);
			overlay.setPreferredLocation(null);
			overlay.setPreferredPosition(null);
			overlay.revalidate();
			return null;
		}).when(overlays).resetOverlay(any());
		FreeOrbOverlayBridge bridge = Guice.createInjector(new AbstractModule()
		{
			@Override
			protected void configure()
			{
				bind(FreePositionController.class).toProvider(() -> free);
				bind(OverlayManager.class).toProvider(() -> overlays);
				bind(OrbController.class).toProvider(() -> mock(OrbController.class));
				bind(net.runelite.api.Client.class).toInstance(client());
				bind(net.runelite.client.config.ConfigManager.class)
						.toInstance(mock(net.runelite.client.config.ConfigManager.class));
			}
		}).getInstance(FreeOrbOverlayBridge.class);
		bridge.start(() ->
		{
		});
		Overlay orb = added.get(0);
		assertEquals(net.runelite.client.ui.overlay.OverlayPosition.DYNAMIC, orb.getPreferredPosition());
		orb.render(null);
		orb.revalidate();
		orb.render(null);
		verify(free, never()).reset(any());
		overlays.resetOverlay(orb);
		orb.render(null);
		verify(free).reset(target);
		bridge.profileChanged();
		orb.render(null);
		verify(free, times(1)).reset(target);
		verify(free).resetSession();
	}

	private static net.runelite.api.Client client()
	{
		net.runelite.api.Client client = mock(net.runelite.api.Client.class);
		when(client.getRealDimensions()).thenReturn(new java.awt.Dimension(2000, 2000));
		return client;
	}

	@Test
	public void minimapAnchorsFollowCanvasUpdatesAndResetWithTheLayout()
	{
		TargetWidget map = com.interfacelayout.layout.orbs.widget.elements.Minimap.MODERN_MINIMAP_MASK;
		Map<TargetWidget, Rectangle> visible = new HashMap<>();
		visible.put(map, new Rectangle(800, 20, 160, 160));
		FreePositionController free = mock(FreePositionController.class);
		when(free.overlayBounds()).thenAnswer(i -> new HashMap<>(visible));
		OverlayManager overlays = mock(OverlayManager.class);
		List<Overlay> registered = new ArrayList<>();
		when(overlays.add(any())).thenAnswer(i -> registered.add(i.getArgument(0)));
		FreeOrbOverlayBridge bridge = Guice.createInjector(new AbstractModule()
		{
			@Override
			protected void configure()
			{
				bind(FreePositionController.class).toProvider(() -> free);
				bind(OverlayManager.class).toProvider(() -> overlays);
				bind(net.runelite.api.Client.class).toInstance(client());
				bind(net.runelite.client.config.ConfigManager.class)
						.toInstance(mock(net.runelite.client.config.ConfigManager.class));
				bind(OrbController.class).toProvider(() -> mock(OrbController.class));
			}
		}).getInstance(FreeOrbOverlayBridge.class);
		bridge.start(() ->
		{
		});
		Overlay overlay = registered.get(0);
		assertTrue(overlay.isMovable());
		assertTrue(overlay.isSnappable());
		overlay.setPreferredPosition(net.runelite.client.ui.overlay.OverlayPosition.BOTTOM_LEFT);
		overlay.getBounds().setLocation(100, 400);
		assertEquals(new java.awt.Dimension(160, 160), overlay.render(null));
		verify(free).applyOverlayPosition(map, new Point(100, 400));
		overlay.getBounds().setLocation(100, 500);
		overlay.render(null);
		verify(free).applyOverlayPosition(map, new Point(100, 500));
		visible.clear();
		bridge.sync();
		assertTrue(overlay.getBounds().isEmpty());
		visible.put(map, new Rectangle(100, 500, 160, 160));
		bridge.sync();
		assertEquals(1, registered.size());
		assertEquals(net.runelite.client.ui.overlay.OverlayPosition.BOTTOM_LEFT, overlay.getPreferredPosition());
		bridge.resetAll();
		org.mockito.ArgumentCaptor<Overlay> resets = org.mockito.ArgumentCaptor.forClass(Overlay.class);
		verify(overlays, atLeastOnce()).resetOverlay(resets.capture());
		for (String mode : new String[] { "classic", "modern" })
			for (TargetWidget target : FreePositionController.EXTRA_TARGETS)
				assertTrue(resets.getAllValues().stream().anyMatch(o -> o.getName().equals(
						"INTERFACE_LAYOUT_ORB_" + mode + "_" + target.getComponentId() + "_" + target.getArrayId())));
	}

	@Test
	public void freeOrbsExposeIndependentOriginsAndPreserveAnchorsAcrossHideAndRestore()
	{
		TargetWidget hp = Orbs.HP_ORB_CONTAINER, prayer = Orbs.PRAYER_ORB_CONTAINER;
		Map<TargetWidget, Rectangle> visible = new HashMap<>();
		visible.put(hp, new Rectangle(700, 30, 50, 34));
		visible.put(prayer, new Rectangle(700, 70, 50, 34));
		FreePositionController free = mock(FreePositionController.class);
		when(free.overlayBounds()).thenAnswer(i -> new HashMap<>(visible));
		OverlayManager overlays = mock(OverlayManager.class);
		List<Overlay> registered = new ArrayList<>();
		when(overlays.add(any())).thenAnswer(i -> registered.add(i.getArgument(0)));
		when(overlays.remove(any())).thenAnswer(i -> registered.remove(i.getArgument(0)));
		FreeOrbOverlayBridge bridge = Guice.createInjector(new AbstractModule()
		{
			@Override
			protected void configure()
			{
				bind(FreePositionController.class).toProvider(() -> free);
				bind(OverlayManager.class).toProvider(() -> overlays);
				bind(net.runelite.api.Client.class).toInstance(client());
				bind(net.runelite.client.config.ConfigManager.class)
						.toInstance(mock(net.runelite.client.config.ConfigManager.class));
				bind(OrbController.class).toProvider(() -> mock(OrbController.class));
			}
		}).getInstance(FreeOrbOverlayBridge.class);
		Runnable refresh = mock(Runnable.class);
		bridge.start(refresh);
		assertEquals(2, registered.size());
		Overlay hpOverlay = registered.stream().filter(o -> o.getName().contains("_" + hp.getComponentId() + "_"))
				.findFirst().get();
		assertTrue(hpOverlay.isMovable());
		assertTrue(hpOverlay.isSnappable());
		TargetWidget wilderness = com.interfacelayout.layout.orbs.widget.elements.WildernessIndicator.LEVEL;
		visible.put(wilderness, new Rectangle(300, 400, 64, 28));
		bridge.sync();
		Overlay level = registered.stream().filter(o -> o.getName().contains("_" + wilderness.getComponentId() + "_"))
			.findFirst().get();
		assertTrue(level.isMovable());
		assertFalse(level.isSnappable());
		hpOverlay.setPreferredLocation(new Point(-100, -100));
		hpOverlay.getBounds().setLocation(800, 500);
		hpOverlay.render(null);
		verify(free).applyOverlayPosition(hp, new Point(800, 500));
		verify(free, never()).applyOverlayPosition(eq(prayer), any());
		hpOverlay.setPreferredLocation(null);
		hpOverlay.revalidate();
		hpOverlay.setPreferredLocation(new Point(600, 300));
		hpOverlay.getBounds().setLocation(600, 300);
		hpOverlay.render(null);
		verify(free, never()).reset(any());
		visible.remove(hp);
		bridge.sync();
		assertTrue(hpOverlay.getBounds().isEmpty());
		assertNull(hpOverlay.render(null));
		visible.put(hp, new Rectangle(600, 300, 50, 34));
		bridge.sync();
		assertEquals(3, registered.size());
		assertFalse(hpOverlay.getBounds().isEmpty());
		assertEquals(new Point(600, 300), hpOverlay.getPreferredLocation());
		hpOverlay.setPreferredLocation(null);
		hpOverlay.revalidate();
		hpOverlay.render(null);
		verify(free).reset(hp);
		bridge.stop();
		assertTrue(registered.isEmpty());
		assertTrue(hpOverlay.getBounds().isEmpty());
	}
}
