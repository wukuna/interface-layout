package com.interfacelayout.anchors;

import java.awt.Rectangle;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

final class PlayerAnchor
{
	final Rectangle viewport;
	private final Point head, feet;

	PlayerAnchor(Rectangle viewport, Point head, Point feet)
	{
		this.viewport = viewport;
		this.head = head;
		this.feet = feet;
	}

	static PlayerAnchor capture(Client client, AnchorLayout layout)
	{
		for (AnchorLayout.Anchor anchor : layout.anchors)
			if (anchor.enabled && anchor.playerRelative)
				return project(client);
		return null;
	}

	private static PlayerAnchor project(Client client)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
			return null;
		Player player = client.getLocalPlayer();
		if (player == null)
			return null;
		WorldView world = player.getWorldView();
		LocalPoint location = player.getLocalLocation();
		if (world == null || location == null || client.getTopLevelWorldView() == null)
			return null;
		Rectangle viewport = new Rectangle(client.getViewportXOffset(), client.getViewportYOffset(),
				client.getViewportWidth(), client.getViewportHeight());
		if (viewport.isEmpty())
			return null;
		int plane = world.getPlane();
		Point feet = Perspective.localToCanvas(client, location, plane);
		Point head = Perspective.localToCanvas(client, location, plane, player.getLogicalHeight());
		return head == null || feet == null ? null : new PlayerAnchor(viewport, head, feet);
	}

	Rectangle origin(AnchorLayout.PlayerSide side)
	{
		switch (side)
		{
			case ABOVE:
				return new Rectangle(head.getX(), head.getY() - 16, 0, 0);
			case BELOW:
				return new Rectangle(feet.getX(), feet.getY() + 16, 0, 0);
			default:
				int x = (head.getX() + feet.getX()) / 2;
				int y = (head.getY() + feet.getY()) / 2;
				return new Rectangle(x + (side == AnchorLayout.PlayerSide.LEFT ? -36 : 36), y, 0, 0);
		}
	}
}
