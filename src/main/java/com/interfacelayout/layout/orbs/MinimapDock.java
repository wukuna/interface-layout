package com.interfacelayout.layout.orbs;

import com.interfacelayout.layout.orbs.widget.TargetWidget;
import com.interfacelayout.layout.orbs.widget.elements.Minimap;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.LinkedHashMap;
import java.util.Map;

final class MinimapDock
{
	private static final int GAP = 4;

	static Map<TargetWidget, Point> moves(Map<TargetWidget, Rectangle> visible, Rectangle tabs, int width, int height)
	{
		if (tabs.isEmpty() || tabs.y > height)
			return Map.of();
		Map<TargetWidget, Rectangle> layout = new LinkedHashMap<>(visible);
		Rectangle area = bounds(layout);
		Rectangle map = visible.get(Minimap.MODERN_MINIMAP_MASK);
		if (area.width > map.width + 110 || area.height > map.height + 90 || area.height + GAP > tabs.y)
		{
			int y = 0;
			for (var entry : layout.entrySet())
			{
				if (entry.getKey() == Minimap.MODERN_MINIMAP_MASK)
					continue;
				Rectangle item = new Rectangle(entry.getValue());
				item.setLocation(-GAP - item.width, y);
				entry.setValue(item);
				y += item.height + GAP;
			}
			layout.put(Minimap.MODERN_MINIMAP_MASK, new Rectangle(0, 0, map.width, map.height));
			area = bounds(layout);
		}
		int bottom = tabs.y - GAP;
		int right = tabs.x + tabs.width;
		if (area.height > bottom && tabs.height > tabs.width)
		{
			bottom = Math.min(height, Math.max(area.height, tabs.y + tabs.height));
			right = tabs.x >= area.width + GAP ? tabs.x - GAP : right + GAP + area.width;
		}
		if (area.height > bottom || area.width > width || bottom > height)
			return Map.of();
		int x = Math.max(0, Math.min(width, right) - area.width);
		int y = bottom - area.height;
		if (new Rectangle(x, y, area.width, area.height).intersects(tabs))
			return Map.of();
		Map<TargetWidget, Point> result = new LinkedHashMap<>();
		for (var entry : layout.entrySet())
		{
			Rectangle original = visible.get(entry.getKey());
			Rectangle target = entry.getValue();
			result.put(entry.getKey(), new Point(x + target.x - area.x - original.x, y + target.y - area.y - original.y));
		}
		return result;
	}

	private static Rectangle bounds(Map<TargetWidget, Rectangle> layout)
	{
		Rectangle area = new Rectangle(0, 0, -1, -1);
		layout.values().forEach(area::add);
		return area;
	}
}
