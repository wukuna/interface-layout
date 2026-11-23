package com.interfacelayout.layout.equipment;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.components.PanelComponent;

final class EquipmentEffectsTooltip extends PanelComponent
{

	private final EquipmentDetails details;
	private final OverlayColors colors;
	private final int canvasWidth;
	private final int canvasHeight;
	private Point location = new Point();

	EquipmentEffectsTooltip(EquipmentDetails details, int canvasWidth, int canvasHeight, OverlayColors colors)
	{
		this.details = details;
		this.colors = colors;
		this.canvasWidth = canvasWidth;
		this.canvasHeight = canvasHeight;
		setPreferredSize(new Dimension(330, 0));
	}

	@Override
	public void setPreferredLocation(Point location)
	{
		this.location = location;
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (canvasWidth < 180 || canvasHeight < 80)
			return new Dimension();
		Graphics2D g = (Graphics2D) graphics.create();
		try
		{
			g.setFont(FontManager.getRunescapeSmallFont());
			int width = Math.min(getPreferredSize().width, canvasWidth);
			EquipmentEffectsView view = new EquipmentEffectsView(details, g.getFontMetrics(), width - 20);
			int height = Math.min(canvasHeight, view.height() + 48);
			Rectangle panel = getBounds();
			panel.setBounds(Math.max(0, Math.min(canvasWidth - width, location.x)),
					Math.max(0, Math.min(canvasHeight - height, location.y)), width, height);
			g.setColor(colors.background);
			g.fillRoundRect(panel.x, panel.y, panel.width, panel.height, 8, 8);
			g.setColor(colors.border);
			g.drawRoundRect(panel.x, panel.y, panel.width - 1, panel.height - 1, 8, 8);
			g.setColor(colors.heading);
			g.drawString("Equipment effects", panel.x + 10, panel.y + 17);
			view.draw(g, new Rectangle(panel.x + 10, panel.y + 26, panel.width - 20, panel.height - 48), colors);
			g.setColor(colors.muted);
			g.drawString("Separate from base gear totals", panel.x + 10, panel.y + panel.height - 9);
			return panel.getSize();
		}
		finally
		{
			g.dispose();
		}
	}
}
