package com.interfacelayout.anchors;

import com.interfacelayout.util.WidgetGeometry;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;

@Singleton
public final class SidePanelAnchor implements AnchorParticipant.Target
{
	static final String ID = "layout.side-panel";
	static final String CLASSIC = "RESIZABLE_VIEWPORT_INVENTORY_PARENT";
	static final String MODERN = "RESIZABLE_VIEWPORT_BOTTOM_LINE_INVENTORY_PARENT";
	private final Client client;
	private final OverlayManager overlays;
	private final Rectangle bounds = new Rectangle();
	private Widget panel;
	private Overlay overlay;
	private OverlayLease lease;
	private Point position;

	@Inject
	public SidePanelAnchor(Client client, OverlayManager overlays)
	{
		this.client = client;
		this.overlays = overlays;
	}

	public void beforeMenuLayout()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			panel = null;
			return;
		}
		int root = client.getTopLevelInterfaceId();
		int id = root == InterfaceID.TOPLEVEL_OSRS_STRETCH ? InterfaceID.ToplevelOsrsStretch.SIDE_MENU
				: root == InterfaceID.TOPLEVEL_PRE_EOC ? InterfaceID.ToplevelPreEoc.SIDE_CONTAINER : -1;
		panel = id == -1 ? null : client.getWidget(id);
		if (panel == null || panel.isHidden())
			return;
		if (ownsClassicPanel())
		{
			Point origin = WidgetGeometry.location(panel.getParent());
			panel.setForcedPosition(position.x - origin.x, position.y - origin.y);
		}
		bounds.setBounds(WidgetGeometry.bounds(panel));
	}

	private boolean ownsClassicPanel()
	{
		return lease != null && lease.active() && panel != null && CLASSIC.equals(overlayName())
				&& CLASSIC.equals(overlay.getName()) && visible();
	}

	public void afterMenuLayout()
	{
		if (ownsClassicPanel())
			overlay.getBounds().setBounds(WidgetGeometry.bounds(panel));
	}

	private String overlayName()
	{
		return panel.getId() == InterfaceID.ToplevelOsrsStretch.SIDE_MENU ? CLASSIC : MODERN;
	}

	private boolean visible()
	{
		return panel != null && !panel.isHidden() && client.getGameState() == GameState.LOGGED_IN
				&& (CLASSIC.equals(overlayName()) || client.getVarcIntValue(VarClientID.TOPLEVEL_PANEL) != -1);
	}

	void reset()
	{
		release(false);
		panel = null;
		overlay = null;
		bounds.setBounds(0, 0, 0, 0);
	}

	boolean discover()
	{
		if (panel == null || client.getGameState() != GameState.LOGGED_IN)
			return false;
		String name = overlayName();
		return overlays.anyMatch(candidate ->
		{
			if (!name.equals(candidate.getName()) || candidate.getPosition() != OverlayPosition.DYNAMIC)
				return false;
			if (candidate != overlay)
			{
				release(false);
				overlay = candidate;
			}
			return true;
		});
	}

	public String id()
	{
		return ID;
	}

	public String name()
	{
		return "Side panel (inventory)";
	}

	public List<String> aliases()
	{
		return List.of(CLASSIC, MODERN);
	}

	public Rectangle bounds()
	{
		return new Rectangle(bounds);
	}

	public Rectangle movementBounds()
	{
		return overlay.getParentBounds();
	}

	public String state()
	{
		return available() ? "VISIBLE" : "HIDDEN";
	}

	public boolean available()
	{
		return visible() && !bounds.isEmpty() && bounds.width < client.getCanvasWidth();
	}

	public boolean claim()
	{
		return available();
	}

	public void move(Point point)
	{
		if (lease == null)
			lease = new OverlayLease(overlay);
		if (!lease.active())
			return;
		position = new Point(point);
		bounds.setLocation(point);
		lease.move(point);
	}

	public void release(boolean keep)
	{
		if (lease == null)
			return;
		if (keep && lease.active())
			overlay.getBounds().setLocation(position);
		lease.release(keep, overlays);
		lease = null;
		position = null;
	}
}
