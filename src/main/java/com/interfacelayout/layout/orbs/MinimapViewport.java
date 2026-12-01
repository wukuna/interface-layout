package com.interfacelayout.layout.orbs;

import com.interfacelayout.InterfaceLayoutConfig;
import com.interfacelayout.util.WidgetBoundsExpander;
import com.interfacelayout.util.WidgetGeometry;
import com.interfacelayout.util.WidgetStateStore;
import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.SpritePixels;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetSizeMode;

@Singleton
public class MinimapViewport
{
	@Inject
	Client client;
	@Inject
	InterfaceLayoutConfig config;
	@Inject
	OrbController manager;
	@Inject
	WidgetStateStore states;
	@Inject
	WidgetBoundsExpander expander;
	private final Map<Integer, Integer> ids = new HashMap<>();
	private int activeId = -1;
	private SpritePixels activeSprite;
	private boolean applied;
	private Widget maskedWidget;
	private int originalBorder;

	public boolean isApplied()
	{
		return applied;
	}

	public void apply()
	{
		restore();
		applied = false;
		if (client.getGameState() != GameState.LOGGED_IN || manager.isFixedMode()
				|| manager.isMinimapMinimized() || config.hideMinimap()
				|| config.minimapShape() == InterfaceLayoutConfig.MinimapShape.ROUND && config.minimapSize() == 100)
		{
			clearSprite();
			return;
		}
		Widget map = client.getWidget(manager.isClassicResizable() ? OrbConstants.Widgets.Classic.MINIMAP_MASK
				: OrbConstants.Widgets.Modern.MINIMAP_MASK);
		if (map == null || map.isHidden() || map.getContentType() != OrbConstants.Layout.MinimapOverlay.MINIMAP_CONTENT)
			return;
		Map<Integer, SpritePixels> overrides = client.getSpriteOverrides();
		if (overrides == null || client.getWidgetSpriteOverrides() == null
				|| client.getWidgetSpriteOverrides().containsKey(map.getId()))
			return;
		Dimension size = size(config.minimapShape(), config.minimapSize());
		Rectangle original = WidgetGeometry.bounds(map);
		if (original.isEmpty() || size.width + 8 > client.getCanvasWidth() || size.height + 8 > client.getCanvasHeight())
			return;
		int key = config.minimapShape().ordinal() * 1000 + Math.max(75, Math.min(150, config.minimapSize()));
		Integer id = ids.get(key);
		if (id == null || overrides.containsKey(id) && (id != activeId || overrides.get(id) != activeSprite))
		{
			id = 1000000 + key;
			while (overrides.containsKey(id))
				id += 2000;
			ids.put(key, id);
		}
		if (activeId != id)
		{
			clearSprite();
			activeId = id;
			activeSprite = client.createSpritePixels(pixels(config.minimapShape(), size), size.width, size.height);
		}
		overrides.put(id, activeSprite);
		expander.allowCanvasPosition(map);
		states.captureRendering(map);
		map.setSpriteId(id);
		maskedWidget = map;
		originalBorder = map.getBorderType();
		map.setBorderType(id);
		client.getWidgetSpriteOverrides().put(map.getId(), activeSprite);
		map.setWidthMode(WidgetSizeMode.ABSOLUTE);
		map.setHeightMode(WidgetSizeMode.ABSOLUTE);
		map.setOriginalWidth(size.width);
		map.setOriginalHeight(size.height);
		Point parent = WidgetGeometry.location(map.getParent());
		states.position(map, original.x + original.width - size.width - parent.x, original.y - parent.y);
		map.revalidate();
		applied = true;
	}

	public void restore()
	{
		if (maskedWidget == null)
			return;
		Map<Integer, SpritePixels> overrides = client.getWidgetSpriteOverrides();
		if (overrides != null)
			overrides.remove(maskedWidget.getId(), activeSprite);
		if (maskedWidget.getBorderType() == activeId)
			maskedWidget.setBorderType(originalBorder);
		maskedWidget = null;
	}

	public void stop()
	{
		restore();
		clearSprite();
		ids.clear();
		applied = false;
	}

	private void clearSprite()
	{
		Map<Integer, SpritePixels> overrides = client.getSpriteOverrides();
		if (overrides != null)
			overrides.remove(activeId, activeSprite);
		activeSprite = null;
		activeId = -1;
	}

	static Dimension size(InterfaceLayoutConfig.MinimapShape shape, int percent)
	{
		int scale = Math.max(75, Math.min(150, percent));
		return new Dimension((shape == InterfaceLayoutConfig.MinimapShape.SQUARE ? 204 : 152) * scale / 100,
				(shape == InterfaceLayoutConfig.MinimapShape.SQUARE ? 144 : 152) * scale / 100);
	}

	static int[] pixels(InterfaceLayoutConfig.MinimapShape shape, Dimension size)
	{
		int[] pixels = new int[size.width * size.height];
		if (shape == InterfaceLayoutConfig.MinimapShape.ROUND)
			for (int y = 0; y < size.height; y++)
				for (int x = 0; x < size.width; x++)
				{
					double dx = (2.0 * x + 1 - size.width) / size.width;
					double dy = (2.0 * y + 1 - size.height) / size.height;
					if (dx * dx + dy * dy > 1)
						pixels[y * size.width + x] = 1;
				}
		return pixels;
	}

	static Rectangle frameBounds(Rectangle content)
	{
		Rectangle bounds = new Rectangle(content);
		bounds.grow(4, 4);
		return bounds;
	}
}
