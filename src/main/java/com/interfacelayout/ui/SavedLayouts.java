package com.interfacelayout.ui;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.interfacelayout.InterfaceLayoutConfig;
import com.interfacelayout.anchors.AnchorCoordinator;
import com.interfacelayout.anchors.AnchorLayoutStore;
import com.interfacelayout.anchors.AnchorTemplates;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.KeyCode;
import net.runelite.client.config.ConfigManager;
import static com.interfacelayout.anchors.AnchorLayoutStore.GROUP;

@Singleton
public final class SavedLayouts
{
	static final String SMALL = "savedSmallV1";
	static final String LARGE = "savedLargeV1";
	static final String PREVIOUS = "savedPreviousV1";
	static final String AUTO = "switchLayoutBySize";
	static final String WIDTH = "smallLayoutWidth";
	static final String HEIGHT = "smallLayoutHeight";
	private static final int LIMIT = 384 * 1024;
	private static final Set<String> OPTIONS = Set.of(AnchorLayoutStore.KEY, "orbLayout", "orbStackOrder",
			"hideOrbTabs", "orbContent", "orbRim", "scaleOrbText", "hideMinimap", "hideCompass",
			"hideCompassWithMinimap", "minimapSize", "minimapShape", "minimapFrame", "showCompassFrame",
			"showMinimapFrame", "minimapButtonPlacement", "hideMinimapButton", "dockMapAboveTabs",
			"dockAnchored", "dockOffsetX", "dockGap",
			"hideMinimapWithSidePanel", "verticalAnchor", "horizontalAnchor", "verticalYAdjustment",
			"hideHp", "hidePrayer", "hideRun", "hideSpec", "hideXp", "hideActivity", "hideWorld", "hideWiki",
			"hideLogoutX", "hideStore", "hideTopMenu", "hideBottomMenu", "hideLeftBar", "hideRightBar",
			"hiddenStones", "drawerDirection", "collapseDrawer", "allowClicksThroughGaps", "leaveEmptySpace",
			"specialBarOffsetX", "specialBarOffsetY", "hideWildernessSkull", "separateWildernessLevel",
			"hideGravestone", "enableOrbSwapping", "disableReordering");
	@Inject
	ConfigManager configs;
	@Inject
	Gson gson;
	@Inject
	Client client;
	@Inject
	InterfaceLayoutConfig config;
	@Inject
	AnchorLayoutStore store;
	@Inject
	AnchorCoordinator anchors;

	private int width;
	private int height;
	private long profile;
	private String applied;
	private String manual;
	private int manualWidth, manualHeight;
	volatile String status = "";

	private static final class Snapshot
	{
		Map<String, String> values;
	}

	public static boolean isSetting(String key)
	{
		return SMALL.equals(key) || LARGE.equals(key) || PREVIOUS.equals(key)
				|| AUTO.equals(key) || WIDTH.equals(key) || HEIGHT.equals(key);
	}

	private static boolean included(String key)
	{
		return OPTIONS.contains(key) || key.startsWith("free_") || key.startsWith("custom_layout_")
				|| key.startsWith("vanilla_layout_") || key.startsWith("fixed_layout_")
				|| key.startsWith("menu") || key.startsWith("anchorMenuIdentity_") || key.startsWith("hideStone")
				|| key.startsWith("sizeStone") || key.startsWith("sizeOrb") || key.startsWith("mirror")
				|| key.endsWith("OrbSlot") || key.endsWith("OrbSlotVanilla");
	}

	private Snapshot capture()
	{
		Snapshot snapshot = new Snapshot();
		snapshot.values = new HashMap<>();
		String prefix = GROUP + ".";
		for (String entry : configs.getConfigurationKeys(prefix))
		{
			String key = entry.substring(prefix.length());
			if (included(key))
			{
				String value = configs.getConfiguration(GROUP, key);
				if (value != null)
					snapshot.values.put(key, value);
			}
		}
		return snapshot;
	}

	private boolean save(String key, Snapshot snapshot)
	{
		if (snapshot.values.isEmpty())
			return false;
		String json = gson.toJson(snapshot);
		if (json.length() > LIMIT)
			return false;
		configs.setConfiguration(GROUP, key, json);
		return true;
	}

	String save(String key)
	{
		if (store.error() != null)
			return "Repair the saved anchors first.";
		return save(key, capture()) ? null : "The layout is empty or too large to save.";
	}

	private String blocked()
	{
		if (config.editInterface() || anchors.editing())
			return "Finish editing the interface and anchors first.";
		String template = configs.getConfiguration(GROUP, AnchorTemplates.KEY);
		if (template != null && !template.isEmpty())
			return "Unlink the shared anchor template before switching layouts.";
		if (store.error() != null)
			return "Repair the saved anchors first.";
		return null;
	}

	String load(String key, boolean automatic)
	{
		String reason = blocked();
		if (reason != null)
			return reason;
		String json = configs.getConfiguration(GROUP, key);
		if (json == null)
			return "Save this layout first.";
		Snapshot next;
		try
		{
			if (json.length() > LIMIT)
				return "The saved layout is too large.";
			next = gson.fromJson(json, Snapshot.class);
			if (next == null || next.values == null || next.values.isEmpty() || next.values.containsValue(null)
					|| !next.values.keySet().stream().allMatch(SavedLayouts::included))
				return "The saved layout is invalid.";
			String anchorData = next.values.get(AnchorLayoutStore.KEY);
			if (anchorData != null)
				store.decode(anchorData);
		}
		catch (JsonSyntaxException | IllegalArgumentException invalid)
		{
			return "The saved layout is invalid.";
		}
		Snapshot current = capture();
		if (!current.values.equals(next.values))
		{
			if (!save(PREVIOUS, current))
				return "The current layout is empty or too large to back up.";
			for (String name : current.values.keySet())
				if (!next.values.containsKey(name))
					configs.unsetConfiguration(GROUP, name);
			next.values.forEach((name, value) ->
			{
				if (!Objects.equals(current.values.get(name), value))
					configs.setConfiguration(GROUP, name, value);
			});
		}
		if (!automatic && enabled())
		{
			var currentProfile = configs.getProfile();
			if (currentProfile != null)
			{
				sampleSize(currentProfile.getId());
				manual = SMALL.equals(key) ? "Small" : LARGE.equals(key) ? "Large" : "Previous";
				manualWidth = width;
				manualHeight = height;
				applied = null;
			}
		}
		return null;
	}

	private boolean enabled()
	{
		return Boolean.parseBoolean(configs.getConfiguration(GROUP, AUTO));
	}

	static int threshold(ConfigManager configs, String key)
	{
		Integer value = configs.getConfiguration(GROUP, key, Integer.class);
		return value == null ? (WIDTH.equals(key) ? 1050 : 700) : Math.max(0, Math.min(16384, value));
	}

	void reset()
	{
		width = height = 0;
		applied = null;
		manual = null;
		status = "";
	}

	private boolean sampleSize(long id)
	{
		if (profile != id)
		{
			reset();
			profile = id;
		}
		var surface = client.isStretchedEnabled() ? client.getStretchedDimensions() : null;
		int w = surface == null ? client.getCanvasWidth() : surface.width;
		int h = surface == null ? client.getCanvasHeight() : surface.height;
		if (w <= 0 || h <= 0)
			return false;
		boolean stable = width == w && height == h;
		width = w;
		height = h;
		return stable;
	}

	void checkSize()
	{
		var current = configs.getProfile();
		if (!enabled() || current == null || client.getGameState() != GameState.LOGGED_IN)
		{
			reset();
			return;
		}
		if (!sampleSize(current.getId()) || client.isKeyPressed(KeyCode.KC_ALT) || client.isMenuOpen()
				|| client.getMouseCurrentButton() != 0)
			return;
		String size = width + " × " + height + " · ";
		if (manual != null && width == manualWidth && height == manualHeight)
		{
			status = size + manual + " · Manual until resize";
			return;
		}
		manual = null;
		int maxWidth = threshold(configs, WIDTH), maxHeight = threshold(configs, HEIGHT);
		if (maxWidth == 0 && maxHeight == 0)
		{
			status = "Set at least one size limit.";
			return;
		}
		String target = width <= maxWidth || height <= maxHeight ? SMALL : LARGE;
		if (!target.equals(applied))
		{
			String error = configs.getConfiguration(GROUP, SMALL) == null || configs.getConfiguration(GROUP, LARGE) == null
				? "Save both layouts first." : load(target, true);
			if (error != null)
			{
				status = error;
				return;
			}
			applied = target;
		}
		status = size + (SMALL.equals(target) ? "Small" : "Large");
	}
}
