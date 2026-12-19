package com.interfacelayout.layout.orbs;

import com.interfacelayout.InterfaceLayoutConfig;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.SpriteID;
import net.runelite.api.SpritePixels;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.events.ConfigChanged;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MinimapIconsTest
{
	private final MinimapIcons filter = new MinimapIcons();
	private final Client client = mock(Client.class);
	private final InterfaceLayoutConfig config = mock(InterfaceLayoutConfig.class, CALLS_REAL_METHODS);
	private final SpritePixels blank = sprite(0);
	private final Map<Integer, SpritePixels> sprites = new HashMap<>();
	private final BeforeRender frame = new BeforeRender();

	private static SpritePixels sprite(int color)
	{
		SpritePixels sprite = mock(SpritePixels.class);
		when(sprite.getWidth()).thenReturn(1);
		when(sprite.getHeight()).thenReturn(1);
		when(sprite.getPixels()).thenReturn(new int[] { color });
		return sprite;
	}

	@Before
	public void setup()
	{
		filter.client = client;
		filter.config = config;
		filter.thread = mock(ClientThread.class);
		doAnswer(call ->
		{
			((Runnable) call.getArgument(0)).run();
			return null;
		}).when(filter.thread).invoke(any(Runnable.class));
		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.createSpritePixels(any(), eq(1), eq(1))).thenReturn(blank);
		when(client.getSprites(any(), anyInt(), eq(0))).thenAnswer(call ->
				new SpritePixels[] { sprites.computeIfAbsent(call.getArgument(1), MinimapIconsTest::sprite) });
		filter.start();
	}

	@Test
	public void offByDefaultAndOnlyLandmarksAreMaskedInEveryMode()
	{
		SpritePixels icon = sprite(25);
		SpritePixels[] entries = { icon, null };
		when(client.getMapIcons()).thenReturn(entries);
		filter.onBeforeRender(frame);
		assertSame(icon, entries[0]);
		when(config.hideMinimapIcons()).thenReturn(true);
		for (int mode : new int[]{ InterfaceID.TOPLEVEL, InterfaceID.TOPLEVEL_OSRS_STRETCH, InterfaceID.TOPLEVEL_PRE_EOC })
		{
			when(client.getTopLevelInterfaceId()).thenReturn(mode);
			filter.onBeforeRender(frame);
			assertSame(blank, entries[0]);
			assertNull(entries[1]);
			assertArrayEquals(new int[]{ 25 }, icon.getPixels());
			filter.onGameStateChanged(new GameStateChanged());
			assertSame(icon, entries[0]);
		}
		verify(client, never()).getMapDots();
		verify(client, never()).getMapScene();
		verify(client, never()).getWorldMap();
	}

	@Test
	public void eachExceptionKeepsOnlyItsOwnSpritesAndSurvivesAProfileRefresh()
	{
		when(config.hideMinimapIcons()).thenReturn(true);
		int[][] groups = {
				{ SpriteID.MAP_ICON_BANK },
				{ SpriteID.MAP_ICON_WATER_SOURCE, SpriteID.MAP_ICON_STAGNANT_WATER_SOURCE },
				{ SpriteID.MAP_ICON_DUNGEON, SpriteID.MAP_ICON_MAP_LINK_DOWNSTAIRS },
				{ SpriteID.MAP_ICON_QUEST_START },
				{ SpriteID.MAP_ICON_TASK_MASTER },
				{ SpriteID.MAP_ICON_AGILITY_TRAINING, SpriteID.MAP_ICON_AGILITY_SHORT_CUT }
		};
		for (int selected = 0; selected < groups.length; selected++)
		{
			when(config.excludeBank()).thenReturn(selected == 0);
			when(config.excludeWater()).thenReturn(selected == 1);
			when(config.excludeDungeon()).thenReturn(selected == 2);
			when(config.excludeQuest()).thenReturn(selected == 3);
			when(config.excludeDiary()).thenReturn(selected == 4);
			when(config.excludeAgility()).thenReturn(selected == 5);
			filter.onProfileChanged(null);
			for (int i = 0; i < groups.length; i++)
				for (int id : groups[i])
				{
					SpritePixels icon = sprite(id);
					SpritePixels[] entries = { icon, icon };
					when(client.getMapIcons()).thenReturn(entries);
					filter.onBeforeRender(frame);
					assertSame(i == selected ? icon : blank, entries[0]);
					assertSame(entries[0], entries[1]);
				}
		}
	}

	@Test
	public void reloadsAndOtherPluginReplacementsAreNeverOverwrittenOnStop()
	{
		when(config.hideMinimapIcons()).thenReturn(true);
		SpritePixels old = sprite(21), replacement = sprite(42);
		SpritePixels[] entries = { old, old };
		when(client.getMapIcons()).thenReturn(entries);
		filter.onBeforeRender(frame);
		entries[0] = old;
		entries[1] = replacement;
		filter.onBeforeRender(frame);
		assertSame(blank, entries[0]);
		assertSame(blank, entries[1]);
		SpritePixels[] second = { old, old };
		when(client.getMapIcons()).thenReturn(second);
		filter.onBeforeRender(frame);
		assertSame(old, entries[0]);
		assertSame(replacement, entries[1]);
		second[1] = replacement;
		filter.stop();
		assertSame(old, second[0]);
		assertSame(replacement, second[1]);
	}

	@Test
	public void incompleteAssetsFailOpenAndConfigurationChangesRestoreImmediately()
	{
		SpritePixels icon = sprite(7);
		SpritePixels[] entries = { icon };
		when(client.getMapIcons()).thenReturn(entries);
		when(config.hideMinimapIcons()).thenReturn(true);
		when(config.excludeBank()).thenReturn(true);
		when(client.getSprites(any(), eq(SpriteID.MAP_ICON_BANK), eq(0))).thenReturn(null)
				.thenReturn(new SpritePixels[]{ sprite(5) });
		filter.onBeforeRender(frame);
		assertSame(icon, entries[0]);
		filter.onBeforeRender(frame);
		assertSame(blank, entries[0]);
		when(config.hideMinimapIcons()).thenReturn(false);
		ConfigChanged change = new ConfigChanged();
		change.setGroup("interfacelayout");
		filter.onConfigChanged(change);
		filter.onBeforeRender(frame);
		assertSame(icon, entries[0]);
	}
}
