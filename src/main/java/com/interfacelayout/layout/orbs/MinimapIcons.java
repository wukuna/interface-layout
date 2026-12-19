package com.interfacelayout.layout.orbs;

import com.interfacelayout.InterfaceLayoutConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.SpriteID;
import net.runelite.api.SpritePixels;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;

@Singleton
public final class MinimapIcons
{
	@Inject Client client;
	@Inject ClientThread thread;
	@Inject InterfaceLayoutConfig config;
	private final List<SpritePixels> exclusions = new ArrayList<>();
	private final Map<SpritePixels, Boolean> matches = new IdentityHashMap<>();
	private SpritePixels[] icons;
	private SpritePixels[] originals;
	private SpritePixels blank;
	private volatile boolean active;
	private volatile boolean dirty;

	public void start()
	{
		active = true;
		dirty = true;
	}

	public void stop()
	{
		active = false;
		thread.invoke(() ->
		{
			if (!active)
				restore();
		});
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if ("interfacelayout".equals(event.getGroup()))
			dirty = true;
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		dirty = true;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		restore();
		dirty = true;
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		if (!active || client.getGameState() != GameState.LOGGED_IN)
			return;
		if (dirty)
		{
			dirty = false;
			restore();
		}
		if (!config.hideMinimapIcons())
			return;
		SpritePixels[] current = client.getMapIcons();
		if (current == null || current.length == 0)
			return;
		if (icons != current)
		{
			restore();
			if (!loadExclusions())
				return;
			blank = client.createSpritePixels(new int[1], 1, 1);
			if (blank == null)
				return;
			icons = current;
			originals = new SpritePixels[icons.length];
		}
		for (int i = 0; i < icons.length; i++)
		{
			SpritePixels sprite = icons[i];
			if (sprite == blank || sprite == null || matches.computeIfAbsent(sprite, this::excluded))
				continue;
			originals[i] = sprite;
			icons[i] = blank;
		}
	}

	private boolean loadExclusions()
	{
		return (!config.excludeBank() || keep(SpriteID.MAP_ICON_BANK))
				&& (!config.excludeWater() || keep(SpriteID.MAP_ICON_WATER_SOURCE) && keep(SpriteID.MAP_ICON_STAGNANT_WATER_SOURCE))
				&& (!config.excludeDungeon() || keep(SpriteID.MAP_ICON_DUNGEON) && keep(SpriteID.MAP_ICON_MAP_LINK_DOWNSTAIRS))
				&& (!config.excludeQuest() || keep(SpriteID.MAP_ICON_QUEST_START))
				&& (!config.excludeDiary() || keep(SpriteID.MAP_ICON_TASK_MASTER))
				&& (!config.excludeAgility() || keep(SpriteID.MAP_ICON_AGILITY_TRAINING) && keep(SpriteID.MAP_ICON_AGILITY_SHORT_CUT));
	}

	private boolean keep(int id)
	{
		SpritePixels[] sprites = client.getSprites(client.getIndexSprites(), id, 0);
		if (sprites == null || sprites.length == 0 || sprites[0] == null)
			return false;
		exclusions.add(sprites[0]);
		return true;
	}

	private boolean excluded(SpritePixels sprite)
	{
		for (SpritePixels keep : exclusions)
			if (sprite == keep || sprite.getWidth() == keep.getWidth() && sprite.getHeight() == keep.getHeight()
					&& Arrays.equals(sprite.getPixels(), keep.getPixels()))
				return true;
		return false;
	}

	private void restore()
	{
		if (icons != null)
			for (int i = 0; i < icons.length; i++)
				if (icons[i] == blank)
					icons[i] = originals[i];
		icons = null;
		originals = null;
		blank = null;
		exclusions.clear();
		matches.clear();
	}
}
