package com.interfacelayout.anchors;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.interfacelayout.util.WidgetBoundsExpander;
import com.interfacelayout.util.WidgetGeometry;
import com.interfacelayout.util.WidgetStateStore;
import java.awt.Point;
import java.awt.Rectangle;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import static com.interfacelayout.WidgetGeometryTest.widget;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class SidePanelAnchorTest
{
	private final Client client = mock(Client.class);
	private final Widget root = widget(0, 0, 1100, 720);
	private OverlayManager manager;
	private SidePanelAnchor panel;

	@Before
	public void setup() throws Exception
	{
		when(client.getCanvasWidth()).thenReturn(1100);
		when(client.getCanvasHeight()).thenReturn(720);
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.isClientThread()).thenReturn(true);
		manager = AnchorOverlayLeaseTest.manager(client);
		manager.init();
		panel = new SidePanelAnchor(client, manager);
	}

	@After
	public void close()
	{
		if (panel != null)
			panel.release(false);
	}

	@Test
	public void skipsInterfaceLookupBeforeLogin()
	{
		when(client.getGameState()).thenReturn(GameState.STARTING);
		panel.beforeMenuLayout();
		verify(client, never()).getTopLevelInterfaceId();
		assertFalse(panel.available());
	}

	private Widget open(boolean classic)
	{
		int id = classic ? InterfaceID.ToplevelOsrsStretch.SIDE_MENU : InterfaceID.ToplevelPreEoc.SIDE_CONTAINER;
		Widget w = classic ? widget(859, 385, 241, 335) : widget(896, 409, 204, 275);
		when(w.getId()).thenReturn(id);
		when(w.getParent()).thenReturn(root);
		when(client.getTopLevelInterfaceId()).thenReturn(id >>> 16);
		when(client.getWidget(id)).thenReturn(w);
		panel.beforeMenuLayout();
		assertTrue(panel.discover());
		return w;
	}

	private Overlay nativePanel(String name)
	{
		Overlay[] found = new Overlay[1];
		assertTrue(manager.anyMatch(o ->
		{
			if (!name.equals(o.getName()))
				return false;
			found[0] = o;
			return true;
		}));
		return found[0];
	}

	private void move(Widget widget, Overlay overlay, Point destination)
	{
		assertTrue(panel.claim());
		panel.move(destination);
		panel.beforeMenuLayout();
		assertEquals(destination, overlay.getBounds().getLocation());
		assertEquals(OverlayPosition.DYNAMIC, overlay.getPreferredPosition());
		assertNull(overlay.getPreferredLocation());
		assertEquals(new Rectangle(0, 0, 1100, 720), panel.movementBounds());
		overlay.render(null);
		assertEquals(destination, WidgetGeometry.location(widget));
		verify(widget, never()).setNoClickThrough(anyBoolean());
		verify(widget, never()).setNoScrollThrough(anyBoolean());
		verify(widget, never()).setHidden(anyBoolean());
	}

	@Test
	public void switchesNativeParentsWithoutChangingMembershipOrOldPlacement()
	{
		Widget classic = open(true);
		Overlay first = nativePanel(SidePanelAnchor.CLASSIC);
		Point saved = new Point(-45, -100);
		first.setPreferredLocation(saved);
		assertEquals(new Rectangle(859, 385, 241, 335), panel.bounds());
		String id = panel.id();
		Point location = new Point(320, 125);
		move(classic, first, location);
		Widget modern = open(false);
		assertEquals(saved, first.getPreferredLocation());
		assertTrue(first.isMovable());
		assertTrue(first.isSnappable());
		assertEquals(id, panel.id());
		assertEquals(new Rectangle(896, 409, 204, 275), panel.bounds());
		Overlay second = nativePanel(SidePanelAnchor.MODERN);
		move(modern, second, location);
		panel.release(false);
		assertNull(second.getPreferredPosition());
		assertTrue(second.isMovable());
		assertTrue(second.isSnappable());
	}

	@Test
	public void collapseAndWorldHopDoNotShowHiddenPanelsOrKeepStaleWidgets()
	{
		Widget old = open(false);
		Overlay overlay = nativePanel(SidePanelAnchor.MODERN);
		Point point = new Point(290, 165);
		move(old, overlay, point);
		when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(-1);
		clearInvocations(old);
		panel.beforeMenuLayout();
		assertEquals("HIDDEN", panel.state());
		assertFalse(panel.available());
		verify(old, never()).setForcedPosition(anyInt(), anyInt());
		panel.release(false);
		when(client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL)).thenReturn(3);
		when(client.getGameState()).thenReturn(GameState.HOPPING);
		assertFalse(panel.available());
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		Widget replacement = open(false);
		move(replacement, overlay, point);
		verify(old, never()).setForcedPosition(anyInt(), anyInt());
		when(replacement.isHidden()).thenReturn(true);
		assertFalse(panel.available());
		when(client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL);
		panel.beforeMenuLayout();
		assertFalse(panel.discover());
	}

	@Test
	public void classicTabExpansionKeepsTheAnchorAndInputShieldOnThePanelOnly()
	{
		Widget classic = open(true);
		Widget contents = widget(25, 37, 190, 261);
		Widget row = widget(0, 0, 241, 37);
		Widget tab = widget(1, 2, 33, 36);
		when(contents.getParent()).thenReturn(classic);
		doAnswer(call ->
		{
			if (contents.getRelativeX() == -1 && contents.getRelativeY() == -1)
				contents.setForcedPosition(25, 37);
			return null;
		}).when(contents).revalidate();
		when(row.getParent()).thenReturn(classic);
		when(tab.getParent()).thenReturn(row);
		when(classic.getStaticChildren()).thenReturn(new Widget[]{row, contents});
		when(row.getStaticChildren()).thenReturn(new Widget[]{tab});
		WidgetStateStore states = new WidgetStateStore();
		WidgetBoundsExpander expander = Guice.createInjector(new AbstractModule()
		{
			@Override
			protected void configure()
			{
				bind(Client.class).toInstance(client);
				bind(WidgetStateStore.class).toInstance(states);
			}
		}).getInstance(WidgetBoundsExpander.class);
		Overlay overlay = nativePanel(SidePanelAnchor.CLASSIC);
		for (Point point : new Point[]{new Point(90, 160), new Point(395, 70)})
		{
			panel.move(point);
			panel.beforeMenuLayout();
			expander.protectSidePanel(contents);
			expander.allowCanvasPosition(tab);
			panel.afterMenuLayout();
			overlay.render(null);
			assertEquals(1100, classic.getWidth());
			assertEquals(new Rectangle(point.x, point.y, 241, 335), panel.bounds());
			assertEquals(new Point(point.x + 25, point.y + 37), WidgetGeometry.location(contents));
			assertTrue(overlay.isMovable());
			verify(contents, atLeastOnce()).setNoClickThrough(true);
			verify(contents, atLeastOnce()).setNoScrollThrough(true);
			verify(classic, never()).setNoClickThrough(true);
			verify(classic, never()).setNoScrollThrough(true);
			states.restore();
			expander.clear();
		}
	}

	@Test
	public void profileChangeCannotWriteThroughToNewPlacement()
	{
		Widget classic = open(true);
		Overlay first = nativePanel(SidePanelAnchor.CLASSIC);
		first.setPreferredPosition(OverlayPosition.BOTTOM_RIGHT);
		move(classic, first, new Point(45, 46));
		OverlayLease.beforeProfileChange();
		assertEquals(OverlayPosition.BOTTOM_RIGHT, first.getPreferredPosition());
		Point fresh = new Point(31, 32);
		first.setPreferredLocation(fresh);
		clearInvocations(classic);
		panel.beforeMenuLayout();
		panel.release(false);
		assertEquals(fresh, first.getPreferredLocation());
		verify(classic, never()).setForcedPosition(anyInt(), anyInt());
	}

	@Test
	public void detachKeepsNewPositionAndNativeDragging()
	{
		Widget modern = open(false);
		Overlay overlay = nativePanel(SidePanelAnchor.MODERN);
		Point point = new Point(274, 225);
		move(modern, overlay, point);
		panel.release(true);
		assertEquals(point, overlay.getPreferredLocation());
		assertNull(overlay.getPreferredPosition());
		assertTrue(overlay.isMovable());
		assertTrue(overlay.isSnappable());
	}
}
