package com.github.corhen.poisonring;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;

// Test double for the optional plugin. Draw a box larger than the orb with a user offset.
public class PoisonRingOverlay extends Overlay
{
	private final Rectangle bounds;

	public PoisonRingOverlay(Rectangle bounds)
	{
		this.bounds = bounds;
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		graphics.fillRect(bounds.x + 40 + 3 - 19, bounds.y + bounds.height / 2 - 2 - 19, 38, 38);
		return null;
	}
}
