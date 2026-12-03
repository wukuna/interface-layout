package com.interfacelayout.layout.orbs;

import com.interfacelayout.InterfaceLayoutConfig.OrbRim;
import com.interfacelayout.layout.orbs.widget.TargetWidget;
import com.interfacelayout.layout.orbs.widget.elements.Minimap;
import com.interfacelayout.util.WidgetGeometry;
import com.interfacelayout.util.InterfaceWindows;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.IdentityHashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;

final class CircularMinimapFrame
{
	private final Map<Widget, Boolean> hidden = new IdentityHashMap<>();
	private Widget minimap;
	private boolean customFrame, showFrame = true, rectangular;

	void restore(Client client)
	{
		hidden.forEach((widget, original) ->
		{
			if (CircularOrbInput.current(client, widget) && widget.isSelfHidden())
				widget.setHidden(original);
		});
		hidden.clear();
		minimap = null;
	}

	boolean refresh(Client client, OrbController manager)
	{
		return refresh(client, manager, true);
	}

	boolean refresh(Client client, OrbController manager, boolean customFrame)
	{
		return refresh(client, manager, customFrame, true, false);
	}

	boolean refresh(Client client, OrbController manager, boolean customFrame, boolean showFrame, boolean rectangular)
	{
		this.showFrame = showFrame;
		this.rectangular = rectangular;
		this.customFrame = customFrame;
		if (manager.isFixedMode() || manager.isMinimapMinimized())
			return false;
		int mask = manager.isClassicResizable() ? OrbConstants.Widgets.Classic.MINIMAP_MASK
				: OrbConstants.Widgets.Modern.MINIMAP_MASK;
		Widget widget = client.getWidget(mask);
		if (widget == null || widget.isHidden()
				|| widget.getContentType() != OrbConstants.Layout.MinimapOverlay.MINIMAP_CONTENT
				|| WidgetGeometry.bounds(widget).isEmpty())
			return false;
		minimap = widget;
		boolean covered = InterfaceWindows.covered(client, MinimapViewport.frameBounds(WidgetGeometry.bounds(widget)));
		if (!covered && !customFrame && showFrame)
			return true;
		if (covered)
			hide(widget);
		for (TargetWidget target : Minimap.COMPONENTS)
		{
			if (target == Minimap.CLASSIC_MINIMAP_MASK || target == Minimap.MODERN_MINIMAP_MASK)
				continue;
			if ((target.getComponentId() >>> 16) != (mask >>> 16))
				continue;
			Widget decoration = client.getWidget(target.getComponentId());
			hide(decoration);
		}
		return true;
	}

	private void hide(Widget widget)
	{
		if (widget != null && !widget.isHidden())
		{
			hidden.put(widget, false);
			widget.setHidden(true);
		}
	}

	boolean covers(Widget widget)
	{
		return hidden.containsKey(widget);
	}

	boolean coveredMenu(net.runelite.api.MenuEntry entry)
	{
		for (Widget widget : hidden.keySet())
			if (widget.getIndex() < 0 && entry.getParam1() == widget.getId() || entry.getWidget() == widget)
				return true;
		return false;
	}

	void paint(Graphics2D graphics, CircularOrbArtwork artwork, OrbRim rim)
	{
		if (!customFrame || !showFrame || minimap == null || minimap.isHidden())
			return;
		Rectangle bounds = WidgetGeometry.bounds(minimap);
		if (bounds.isEmpty())
			return;
		if (rectangular)
		{
			if (rim == OrbRim.NONE)
				return;
			Graphics2D draw = (Graphics2D) graphics.create();
			try
			{
				int width = rim == OrbRim.THIN_BLACK ? 1 : 4;
				Rectangle frame = new Rectangle(bounds);
				frame.grow(width, width);
				for (int inset = 0; inset < width; inset++)
				{
					draw.setColor(rim == OrbRim.THIN_BLACK ? java.awt.Color.BLACK : inset == 1 ? rim == OrbRim.DARK_GREY ? new java.awt.Color(82, 86, 90)
							: new java.awt.Color(139, 146, 152) : new java.awt.Color(18, 23, 27));
					draw.drawRect(frame.x + inset, frame.y + inset, frame.width - 1 - inset * 2,
							frame.height - 1 - inset * 2);
				}
			}
			finally
			{
				draw.dispose();
			}
		}
		else
		{
			Rectangle frame = CircularOrbArtwork.around(bounds);
			if (rim == OrbRim.THIN_BLACK)
				frame.grow(-3, -3);
			artwork.paint(graphics, frame, rim);
		}
	}
}
