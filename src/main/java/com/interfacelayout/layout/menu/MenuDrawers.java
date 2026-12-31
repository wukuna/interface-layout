package com.interfacelayout.layout.menu;

import com.interfacelayout.InterfaceLayoutConfig.DrawerDirection;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.client.config.ConfigManager;

final class MenuDrawers
{
	private final Map<String, Rectangle> handles = new HashMap<>();
	private final Map<Integer, String> groups = new HashMap<>();
	private final Map<String, DrawerDirection> directions = new HashMap<>();
	private String open;
	private ConfigManager configs;

	void clear()
	{
		handles.clear();
		directions.clear();
		groups.clear();
	}

	void close()
	{
		open = null;
	}

	boolean register(ConfigManager configs, String key, int index)
	{
		this.configs = configs;
		groups.put(index, key);
		return Boolean.TRUE.equals(configs.getConfiguration("interfacelayout", key, Boolean.class));
	}

	DrawerDirection direction(int index, DrawerDirection fallback)
	{
		DrawerDirection saved = configs.getConfiguration("interfacelayout", groups.get(index) + "_direction", DrawerDirection.class);
		return saved != null ? saved : fallback;
	}

	// The first lane can flip at the canvas edge. Keep the saved preference for later.
	static DrawerDirection openingDirection(Rectangle handle, Rectangle firstCell)
	{
		if (firstCell.x != handle.x)
			return firstCell.x < handle.x ? DrawerDirection.LEFT : DrawerDirection.RIGHT;
		return firstCell.y < handle.y ? DrawerDirection.UP : DrawerDirection.DOWN;
	}

	boolean place(int index, Rectangle handle, DrawerDirection direction)
	{
		String key = groups.get(index);
		handles.put(key, handle);
		directions.put(key, direction);
		return key.equals(open);
	}

	boolean expanded(int index)
	{
		return open != null && open.equals(groups.get(index)) && handles.containsKey(open);
	}

	void paint(Graphics2D g)
	{
		for (var entry : handles.entrySet())
		{
			Rectangle r = entry.getValue();
			DrawerDirection direction = directions.get(entry.getKey());
			g.setColor(new Color(30, 32, 34, 235));
			g.fillRect(r.x, r.y, r.width, r.height);
			g.setColor(new Color(116, 119, 122));
			g.drawRect(r.x, r.y, r.width - 1, r.height - 1);
			int x = r.x + r.width / 2, y = r.y + r.height / 2;
			int n = Math.max(2, Math.min(r.width, r.height) / 5);
			int sign = entry.getKey().equals(open) ? -n : n;
			int dx = direction.dx * sign, dy = direction.dy * sign;
			g.setColor(new Color(255, 205, 113));
			g.fillPolygon(new int[] { x + dx, x - dx + dy, x - dx - dy },
					new int[] { y + dy, y - dy + dx, y - dy - dx }, 3);
		}
	}

	private boolean closeAfterSelection(String key, boolean fallback)
	{
		Boolean saved = configs.getConfiguration("interfacelayout", key + "_collapse", Boolean.class);
		return saved == null ? fallback : saved;
	}

	void selected(int index, boolean fallback)
	{
		if (expanded(index) && closeAfterSelection(open, fallback))
			close();
	}

	private void offerClear(Menu menu, String key)
	{
		menu.createMenuEntry(0).setOption("Clear tab drawer setting").setType(MenuAction.RUNELITE).onClick(e ->
		{
			if (!handles.containsKey(key))
				return;
			configs.unsetConfiguration("interfacelayout", key);
			configs.unsetConfiguration("interfacelayout", key + "_direction");
			configs.unsetConfiguration("interfacelayout", key + "_collapse");
			if (key.equals(open))
				close();
		});
	}

	boolean handleMenu(Menu menu, int x, int y, boolean defaultCollapse)
	{
		for (var handle : handles.entrySet())
		{
			if (!handle.getValue().contains(x, y))
				continue;
			String key = handle.getKey();
			for (var entry : menu.getMenuEntries())
				if (entry.getType() != MenuAction.CANCEL)
					menu.removeMenuEntry(entry);
			String directionKey = key + "_direction";
			for (DrawerDirection direction : DrawerDirection.values())
				menu.createMenuEntry(-1).setOption("Open toward " + direction).setType(MenuAction.RUNELITE).onClick(e ->
				{
					if (handles.containsKey(key))
						configs.setConfiguration("interfacelayout", directionKey, direction);
				});
			if (configs.getConfiguration("interfacelayout", directionKey) != null)
				menu.createMenuEntry(-1).setOption("Use default direction").setType(MenuAction.RUNELITE).onClick(e ->
				{
					if (handles.containsKey(key))
						configs.unsetConfiguration("interfacelayout", directionKey);
				});
			boolean collapse = closeAfterSelection(key, defaultCollapse);
			menu.createMenuEntry(-1).setOption(collapse ? "Keep open after selecting" : "Close after selecting")
				.setType(MenuAction.RUNELITE).onClick(e ->
				{
					if (handles.containsKey(key))
						configs.setConfiguration("interfacelayout", key + "_collapse", !collapse);
				});
			offerClear(menu, key);
			menu.createMenuEntry(-1).setOption(key.equals(open) ? "Close drawer" : "Open drawer")
					.setType(MenuAction.RUNELITE).onClick(e ->
					{
						if (handles.containsKey(key))
							open = key.equals(open) ? null : key;
					});
			return true;
		}
		return false;
	}

	void offer(Menu menu, int index)
	{
		String key = groups.get(index);
		if (key == null)
			return;
		if (handles.containsKey(key))
			offerClear(menu, key);
		else
			menu.createMenuEntry(0).setOption("Make tab drawer").setType(MenuAction.RUNELITE).onClick(e ->
			{
				if (key.equals(groups.get(index)))
					configs.setConfiguration("interfacelayout", key, true);
			});
	}

	static Rectangle cell(Rectangle handle, int index, int count, DrawerDirection direction, int spacing, int width, int height)
	{
		boolean horizontal = direction.dx != 0;
		int step = (horizontal ? handle.width : handle.height) + spacing;
		int cross = (horizontal ? handle.height : handle.width) + spacing;
		int along = horizontal ? handle.x : handle.y;
		int across = horizontal ? handle.y : handle.x;
		int limit = horizontal ? width - handle.width : height - handle.height;
		int side = horizontal ? height - handle.height : width - handle.width;
		int sign = direction.dx + direction.dy;
		int run = (sign > 0 ? limit - along : along) / step;
		int lanes = 1 + across / cross + (side - across) / cross;
		if (run * lanes < count && (sign > 0 ? along : limit - along) / step > run)
		{
			sign = -sign;
			run = (sign > 0 ? limit - along : along) / step;
		}
		if (run < 1)
			return null;
		int lane = index / run;
		int offset = index % run;
		if (sign < 0)
			offset = Math.min(run, count - lane * run) - 1 - offset;
		along += sign * (1 + offset) * step;
		int forward = (side - across) / cross;
		across += (lane <= forward ? lane : forward - lane) * cross;
		if (across < 0)
			return null;
		return horizontal ? new Rectangle(along, across, handle.width, handle.height)
				: new Rectangle(across, along, handle.width, handle.height);
	}
}
