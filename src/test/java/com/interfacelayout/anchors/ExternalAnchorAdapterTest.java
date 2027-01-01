package com.interfacelayout.anchors;

import com.google.common.hash.Hashing;
import fixtures.OrdinaryOverlay;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.RuneLiteConfig;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.ui.overlay.*;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class ExternalAnchorAdapterTest
{
	private static OverlayManager manager() throws Exception
	{
		var constructor = OverlayManager.class.getDeclaredConstructors()[0];
		constructor.setAccessible(true);
		Class<?>[] types = constructor.getParameterTypes();
		Object[] values = new Object[types.length];
		for (int i = 0; i < types.length; i++)
			values[i] = mock(types[i]);
		return (OverlayManager) constructor.newInstance(values);
	}

	private static void inject(Object target, String key, Object value) throws Exception
	{
		Field field = target.getClass().getDeclaredField(key);
		field.setAccessible(true);
		field.set(target, value);
	}

	private static String id(Overlay overlay)
	{
		return "external:" + Hashing.sha256().hashString(overlay.getClass().getName() + "\n" + overlay.getName(),
				StandardCharsets.UTF_8);
	}

	private static ExternalAnchorAdapter adapter(OverlayManager manager, ConfigManager config) throws Exception
	{
		ExternalAnchorAdapter adapter = new ExternalAnchorAdapter();
		inject(adapter, "overlays", manager);
		inject(adapter, "configs", config);
		inject(adapter, "coordinator", new AnchorCoordinator());
		return adapter;
	}

	@Test
	public void wrappedMinimapKeepsItsRowBeforeOpponentOverlayFirstAppears() throws Exception
	{
		OverlayManager manager = manager();
		ConfigManager config = mock(ConfigManager.class);
		OrdinaryOverlay overlay = new OrdinaryOverlay();
		manager.add(overlay);
		overlay.getBounds().setSize(0, 0);
		when(config.getConfiguration("interfacelayout", "anchorExternalOverlaysV1"))
				.thenReturn("[\"" + id(overlay) + "\"]");
		var target = adapter(manager, config).targets().iterator().next();
		AnchorLayout layout = new AnchorLayout();
		AnchorLayout.Anchor anchor = new AnchorLayout.Anchor();
		anchor.arrangement = AnchorLayout.Arrangement.WRAP;
		anchor.reference = AnchorLayout.Reference.BOTTOM_RIGHT;
		anchor.width = 202;
		anchor.height = 439;
		anchor.x = -31;
		anchor.y = -60;
		anchor.locked = true;
		layout.anchors.add(anchor);
		AnchorLayout.Member opponent = new AnchorLayout.Member();
		opponent.target = target.id();
		opponent.width = 195;
		opponent.height = 38;
		anchor.members.add(opponent);
		AnchorLayout.Member map = new AnchorLayout.Member();
		map.target = "layout.minimap";
		map.width = 193;
		map.height = 136;
		anchor.members.add(map);
		var minimap = new AnchorGeometry.Target(map.target, "Minimap", new Rectangle(193, 136),
				AnchorGeometry.State.VISIBLE, true, false);
		AnchorGeometry geometry = new AnchorGeometry();
		for (int height : new int[] { 0, 38, 0, 38 })
		{
			overlay.getBounds().setSize(height == 0 ? 0 : 195, height);
			var external = new AnchorGeometry.Target(target.id(), target.name(), target.bounds(),
					AnchorGeometry.State.valueOf(target.state()), true, false);
			var result = geometry.solve(layout, java.util.Map.of(target.id(), external, map.target, minimap),
					new Dimension(1000, 700));
			assertEquals(new Rectangle(770, 247, 193, 136), result.targets.get(map.target));
		}
		overlay.getBounds().setSize(195, 54);
		assertEquals(54, target.bounds().height);
		overlay.getBounds().setSize(0, 0);
		assertEquals(54, target.bounds().height);
		assertEquals("EMPTY", target.state());
	}

	@Test
	public void optedInOrdinaryOverlayMovesAndRestoresWithoutChangingItsSettings() throws Exception
	{
		OverlayManager manager = manager();
		ConfigManager config = mock(ConfigManager.class);
		OrdinaryOverlay overlay = new OrdinaryOverlay();
		manager.add(overlay);
		overlay.setPreferredLocation(new Point(80, 90));
		overlay.setPreferredSize(new Dimension(130, 40));
		ExternalAnchorAdapter adapter = adapter(manager, config);
		assertTrue(adapter.targets().isEmpty());
		when(config.getConfiguration("interfacelayout", "anchorExternalOverlaysV1"))
				.thenReturn("[\"" + id(overlay) + "\"]");
		var target = adapter.targets().iterator().next();
		assertEquals("VISIBLE", target.state());
		assertTrue(target.claim());
		target.move(new Point(300, 350));
		assertEquals(new Point(300, 350), overlay.getBounds().getLocation());
		assertEquals(OverlayPosition.DYNAMIC, overlay.getPosition());
		assertEquals(OverlayLayer.UNDER_WIDGETS, overlay.getLayer());
		assertFalse(overlay.isMovable());
		target.release(false);
		assertEquals(OverlayPosition.TOP_LEFT, overlay.getPosition());
		assertEquals(new Point(80, 90), overlay.getPreferredLocation());
		assertEquals(new Dimension(130, 40), overlay.getPreferredSize());
		assertTrue(overlay.isMovable());
		assertTrue(overlay.isSnappable());
		verify(config, never()).setConfiguration(anyString(), anyString(), any());
	}

	@Test
	public void dynamicManualAndAmbiguousOverlaysAreExcluded() throws Exception
	{
		OrdinaryOverlay overlay = new OrdinaryOverlay();
		assertTrue(ExternalAnchorAdapter.supported(overlay));
		overlay.setPosition(OverlayPosition.DYNAMIC);
		assertFalse(ExternalAnchorAdapter.supported(overlay));
		overlay.setPosition(OverlayPosition.TOOLTIP);
		assertFalse(ExternalAnchorAdapter.supported(overlay));
		overlay.setPosition(OverlayPosition.TOP_LEFT);
		overlay.setLayer(OverlayLayer.MANUAL);
		assertFalse(ExternalAnchorAdapter.supported(overlay));
		overlay.setLayer(OverlayLayer.UNDER_WIDGETS);
		overlay.immovable();
		assertFalse(ExternalAnchorAdapter.supported(overlay));
		OverlayManager manager = manager();
		OrdinaryOverlay first = new OrdinaryOverlay(), second = new OrdinaryOverlay();
		manager.add(first);
		manager.add(second);
		ConfigManager config = mock(ConfigManager.class);
		when(config.getConfiguration("interfacelayout", "anchorExternalOverlaysV1"))
				.thenReturn("[\"" + id(first) + "\"]");
		assertTrue(adapter(manager, config).targets().isEmpty());
		verify(config, never()).setConfiguration(anyString(), anyString(), any());
	}

	@Test
	public void detachingKeepsAndSavesTheDroppedLocationWithoutLosingSize() throws Exception
	{
		OverlayManager manager = spy(manager());
		ConfigManager config = mock(ConfigManager.class);
		OrdinaryOverlay overlay = new OrdinaryOverlay();
		manager.add(overlay);
		overlay.setPreferredLocation(new Point(80, 90));
		overlay.setPreferredSize(new Dimension(130, 40));
		when(config.getConfiguration("interfacelayout", "anchorExternalOverlaysV1"))
				.thenReturn("[\"" + id(overlay) + "\"]");
		var target = adapter(manager, config).targets().iterator().next();
		target.claim();
		target.move(new Point(400, 450));
		target.release(true);
		assertEquals(new Point(400, 450), overlay.getPreferredLocation());
		assertEquals(new Dimension(130, 40), overlay.getPreferredSize());
		assertEquals(OverlayPosition.TOP_LEFT, overlay.getPosition());
		assertNull(overlay.getPreferredPosition());
		assertTrue(overlay.isMovable());
		verify(manager, atLeastOnce()).saveOverlay(overlay);
		verify(config, never()).setConfiguration(anyString(), anyString(), any());
	}

	static Overlay timerGroup(Client client, RuneLiteConfig config, EventBus events) throws Exception
	{
		var constructor = net.runelite.client.ui.overlay.infobox.InfoBoxOverlay.class.getDeclaredConstructors()[0];
		constructor.setAccessible(true);
		return (Overlay) constructor.newInstance(null, null, client, config, events, "Timers",
				net.runelite.client.ui.overlay.components.ComponentOrientation.HORIZONTAL);
	}

	@Test
	public void nativeInfoboxGroupsCanBeDiscoveredAndPlacedDuringEditingWithoutOptIn() throws Exception
	{
		Overlay group = timerGroup(null, null, null);
		OverlayManager manager = manager();
		manager.add(group);
		ConfigManager config = mock(ConfigManager.class);
		group.getBounds().setBounds(40, 60, 120, 35);
		group.setPreferredLocation(new Point(40, 60));
		ExternalAnchorAdapter adapter = adapter(manager, config);
		AnchorCoordinator coordinator = new AnchorCoordinator();
		inject(adapter, "coordinator", coordinator);
		assertTrue(adapter.targets().isEmpty());
		coordinator.editing(true);
		var target = adapter.targets().iterator().next();
		assertTrue(target.claim());
		target.move(new Point(250, 300));
		assertEquals(new Rectangle(250, 300, 120, 35), target.bounds());
		group.getBounds().setSize(0, 0);
		assertEquals("EMPTY", target.state());
		assertEquals(new Rectangle(250, 300, 120, 35), target.bounds());
		target.release(false);
		assertEquals(OverlayPosition.TOP_LEFT, group.getPosition());
		assertEquals(new Point(40, 60), group.getPreferredLocation());
		verify(config, never()).setConfiguration(anyString(), anyString(), any());
	}
}
