package com.interfacelayout.ui;

import com.google.gson.Gson;
import com.google.inject.Guice;
import com.interfacelayout.InterfaceLayoutConfig;
import com.interfacelayout.anchors.AnchorCoordinator;
import com.interfacelayout.anchors.AnchorLayoutStore;
import com.interfacelayout.anchors.AnchorTemplates;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigProfile;
import org.junit.Before;
import org.junit.Test;
import static com.interfacelayout.anchors.AnchorLayoutStore.GROUP;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class SavedLayoutsTest
{
	private static final String SMALL_DATA = "{\"anchors\":[{\"id\":\"small\"}]}";
	private static final String LARGE_DATA = "{\"anchors\":[{\"id\":\"large\"}]}";
	private static final String MANUAL_DATA = "{\"anchors\":[{\"id\":\"manual\"}]}";
	private final SavedLayouts layouts = new SavedLayouts();
	private final Map<String, String> values = new HashMap<>();

	@Before
	public void setup()
	{
		layouts.configs = mock(ConfigManager.class);
		layouts.gson = new Gson();
		layouts.client = mock(Client.class);
		layouts.config = mock(InterfaceLayoutConfig.class);
		layouts.anchors = new AnchorCoordinator();
		layouts.store = Guice.createInjector(binder ->
		{
			binder.bind(Gson.class).toInstance(layouts.gson);
			binder.bind(ConfigManager.class).toInstance(layouts.configs);
		}).getInstance(AnchorLayoutStore.class);
		ConfigProfile profile = mock(ConfigProfile.class);
		when(profile.getId()).thenReturn(42L);
		when(layouts.configs.getProfile()).thenReturn(profile);
		when(layouts.client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(layouts.configs.getConfigurationKeys(GROUP + ".")).thenAnswer(call ->
				values.keySet().stream().map(k -> GROUP + "." + k).collect(Collectors.toList()));
		when(layouts.configs.getConfiguration(eq(GROUP), anyString())).thenAnswer(call -> values.get(call.getArgument(1)));
		doAnswer(call ->
		{
			values.put(call.getArgument(1), call.getArgument(2).toString());
			return null;
		}).when(layouts.configs).setConfiguration(eq(GROUP), anyString(), anyString());
		doAnswer(call ->
		{
			values.put(call.getArgument(1), call.getArgument(2).toString());
			return null;
		}).when(layouts.configs).setConfiguration(eq(GROUP), anyString(), anyBoolean());
		doAnswer(call ->
		{
			values.remove(call.getArgument(1));
			return null;
		}).when(layouts.configs).unsetConfiguration(eq(GROUP), anyString());
		values.put("free_classic_1_-1", "100:80");
		values.put("free_classic_1_-1_viewport", "900x620");
		values.put("menuGroup_classic_1", "3");
		values.put(AnchorLayoutStore.KEY, SMALL_DATA);
		assertNull(layouts.save(SavedLayouts.SMALL));
		values.put("free_classic_1_-1", "1500:80");
		values.put(AnchorLayoutStore.KEY, LARGE_DATA);
		values.put("menuDrawer_classic_1_2", "true");
		assertNull(layouts.save(SavedLayouts.LARGE));
	}

	@Test
	public void switchingAndUndoLeaveOtherSettingsAndBackupsAlone()
	{
		values.put("overlayTextColor", "white");
		values.put("anchorsLastGoodV1", "good");
		values.put("hotkeyKeybind", "A");
		values.put("showSidePanel", "true");
		values.put(SavedLayouts.AUTO, "true");
		assertNull(layouts.load(SavedLayouts.SMALL, false));
		assertEquals(SMALL_DATA, values.get(AnchorLayoutStore.KEY));
		assertEquals("100:80", values.get("free_classic_1_-1"));
		assertFalse(values.containsKey("menuDrawer_classic_1_2"));
		assertEquals("true", values.get(SavedLayouts.AUTO));
		assertNull(layouts.load(SavedLayouts.PREVIOUS, false));
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		assertEquals("true", values.get("menuDrawer_classic_1_2"));
		assertEquals("white", values.get("overlayTextColor"));
		assertEquals("good", values.get("anchorsLastGoodV1"));
		assertEquals("A", values.get("hotkeyKeybind"));
		assertEquals("true", values.get("showSidePanel"));
	}

	@Test
	public void sizeChangesNeedOptInAndStableDimensionsAndDoNotInterruptEditing()
	{
		when(layouts.client.getCanvasWidth()).thenReturn(1000);
		when(layouts.client.getCanvasHeight()).thenReturn(920);
		layouts.checkSize();
		layouts.checkSize();
		assertFalse(values.containsKey(SavedLayouts.PREVIOUS));
		values.put(SavedLayouts.AUTO, "true");
		layouts.checkSize();
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		layouts.anchors.editing(true);
		layouts.checkSize();
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		layouts.anchors.editing(false);
		layouts.checkSize();
		assertEquals(SMALL_DATA, values.get(AnchorLayoutStore.KEY));
		values.put(AnchorLayoutStore.KEY, MANUAL_DATA);
		layouts.checkSize();
		assertEquals(MANUAL_DATA, values.get(AnchorLayoutStore.KEY));
		when(layouts.client.getCanvasHeight()).thenReturn(650);
		when(layouts.client.getCanvasWidth()).thenReturn(1500);
		layouts.checkSize();
		layouts.checkSize();
		assertEquals(MANUAL_DATA, values.get(AnchorLayoutStore.KEY));
		when(layouts.client.getCanvasHeight()).thenReturn(900);
		layouts.checkSize();
		layouts.checkSize();
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		assertNull(layouts.load(SavedLayouts.PREVIOUS, false));
		assertEquals(MANUAL_DATA, values.get(AnchorLayoutStore.KEY));
	}

	@Test
	public void manualLoadBeforeFirstSizeCheckKeepsTheChoiceUntilARealResize()
	{
		values.put(SavedLayouts.AUTO, "true");
		when(layouts.client.getCanvasWidth()).thenReturn(767);
		when(layouts.client.getCanvasHeight()).thenReturn(535);
		when(layouts.configs.getConfiguration(GROUP, SavedLayouts.WIDTH, Integer.class)).thenReturn(800);
		when(layouts.configs.getConfiguration(GROUP, SavedLayouts.HEIGHT, Integer.class)).thenReturn(600);
		assertNull(layouts.load(SavedLayouts.SMALL, false));
		assertNull(layouts.load(SavedLayouts.LARGE, false));
		String previous = values.get(SavedLayouts.PREVIOUS);
		layouts.checkSize();
		layouts.checkSize();
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		assertTrue(layouts.status.contains("Large"));
		when(layouts.client.getCanvasWidth()).thenReturn(768);
		layouts.checkSize();
		when(layouts.client.getCanvasWidth()).thenReturn(767);
		layouts.checkSize();
		layouts.checkSize();
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		when(layouts.client.getCanvasWidth()).thenReturn(0);
		layouts.checkSize();
		when(layouts.client.getCanvasWidth()).thenReturn(767);
		layouts.checkSize();
		layouts.checkSize();
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		assertEquals(previous, values.get(SavedLayouts.PREVIOUS));
		when(layouts.client.getCanvasWidth()).thenReturn(800);
		when(layouts.client.getCanvasHeight()).thenReturn(650);
		layouts.checkSize();
		layouts.checkSize();
		assertEquals(SMALL_DATA, values.get(AnchorLayoutStore.KEY));
		when(layouts.client.getCanvasWidth()).thenReturn(801);
		layouts.checkSize();
		layouts.checkSize();
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		assertEquals("true", values.get(SavedLayouts.AUTO));
	}

	@Test
	public void manualChoiceLastsUntilResizeAndKeepsAutomaticSwitching()
	{
		when(layouts.client.getCanvasWidth()).thenReturn(950);
		when(layouts.client.getCanvasHeight()).thenReturn(900);
		values.put(SavedLayouts.AUTO, "true");
		layouts.checkSize();
		layouts.checkSize();
		assertEquals(SMALL_DATA, values.get(AnchorLayoutStore.KEY));
		assertNull(layouts.load(SavedLayouts.LARGE, false));
		assertEquals("true", values.get(SavedLayouts.AUTO));
		layouts.checkSize();
		assertTrue(layouts.status.contains("Manual"));
		when(layouts.client.getCanvasWidth()).thenReturn(960);
		layouts.checkSize();
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		layouts.checkSize();
		assertEquals(SMALL_DATA, values.get(AnchorLayoutStore.KEY));
	}

	@Test
	public void switchingProfilesRequiresTwoStableSamplesAndDoesNotReuseTheLastSizeChoice()
	{
		when(layouts.client.getCanvasWidth()).thenReturn(960);
		when(layouts.client.getCanvasHeight()).thenReturn(900);
		values.put(SavedLayouts.AUTO, "true");
		layouts.checkSize();
		layouts.checkSize();
		assertEquals(SMALL_DATA, values.get(AnchorLayoutStore.KEY));
		ConfigProfile second = mock(ConfigProfile.class);
		when(second.getId()).thenReturn(73L);
		when(layouts.configs.getProfile()).thenReturn(second);
		values.put(AnchorLayoutStore.KEY, LARGE_DATA);
		layouts.checkSize();
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		when(layouts.client.getMouseCurrentButton()).thenReturn(1);
		layouts.checkSize();
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		when(layouts.client.getMouseCurrentButton()).thenReturn(0);
		layouts.checkSize();
		assertEquals(SMALL_DATA, values.get(AnchorLayoutStore.KEY));
	}

	@Test
	public void repeatedStretchedResizesUseVisibleGamePixelsAndWaitForBothSamples()
	{
		when(layouts.configs.getConfiguration(GROUP, SavedLayouts.WIDTH, Integer.class)).thenReturn(800);
		when(layouts.configs.getConfiguration(GROUP, SavedLayouts.HEIGHT, Integer.class)).thenReturn(600);
		when(layouts.client.isStretchedEnabled()).thenReturn(true);
		when(layouts.client.getCanvasWidth()).thenReturn(765);
		when(layouts.client.getCanvasHeight()).thenReturn(503);
		values.put(SavedLayouts.AUTO, "true");
		for (int i = 0; i < 3; i++)
		{
			when(layouts.client.getStretchedDimensions()).thenReturn(new java.awt.Dimension(767, 535));
			layouts.checkSize();
			assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
			layouts.checkSize();
			assertEquals(SMALL_DATA, values.get(AnchorLayoutStore.KEY));
			when(layouts.client.getStretchedDimensions()).thenReturn(new java.awt.Dimension(1100, 700));
			layouts.checkSize();
			layouts.checkSize();
			assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		}
	}

	@Test
	public void disabledThresholdsAndBlockedSwitchesLeaveTheLayoutUntouched()
	{
		when(layouts.client.getCanvasWidth()).thenReturn(767);
		when(layouts.client.getCanvasHeight()).thenReturn(535);
		when(layouts.configs.getConfiguration(GROUP, SavedLayouts.WIDTH, Integer.class)).thenReturn(0);
		when(layouts.configs.getConfiguration(GROUP, SavedLayouts.HEIGHT, Integer.class)).thenReturn(0);
		values.put(SavedLayouts.AUTO, "true");
		layouts.checkSize();
		layouts.checkSize();
		assertEquals("Set at least one size limit.", layouts.status);
		when(layouts.configs.getConfiguration(GROUP, SavedLayouts.HEIGHT, Integer.class)).thenReturn(600);
		values.put(AnchorTemplates.KEY, "shared");
		layouts.checkSize();
		assertTrue(layouts.status.contains("Unlink"));
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		values.remove(AnchorTemplates.KEY);
		layouts.checkSize();
		assertEquals(SMALL_DATA, values.get(AnchorLayoutStore.KEY));
	}

	@Test
	public void corruptEmptySnapshotCannotClearExistingSettings()
	{
		values.put(SavedLayouts.SMALL, "{\"values\":{}}");
		Map<String, String> original = new HashMap<>(values);
		assertNotNull(layouts.load(SavedLayouts.SMALL, false));
		assertEquals(original, values);
	}

	@Test
	public void manualLoadWhileEditingIsRejectedWithoutChangingTheBackup()
	{
		when(layouts.config.editInterface()).thenReturn(true);
		Map<String, String> original = new HashMap<>(values);
		assertNotNull(layouts.load(SavedLayouts.SMALL, false));
		assertEquals(original, values);
	}

	@Test
	public void malformedSnapshotsAndLinkedTemplatesCannotChangeTheLayout()
	{
		values.put(AnchorTemplates.KEY, "linked");
		assertNotNull(layouts.load(SavedLayouts.SMALL, false));
		values.remove(AnchorTemplates.KEY);
		values.put(SavedLayouts.SMALL, "{\"values\":{\"resetLayoutPositions\":\"true\"}}");
		assertNotNull(layouts.load(SavedLayouts.SMALL, false));
		values.put(SavedLayouts.SMALL, "{");
		assertNotNull(layouts.load(SavedLayouts.SMALL, false));
		assertEquals(LARGE_DATA, values.get(AnchorLayoutStore.KEY));
		assertFalse(values.containsKey(SavedLayouts.PREVIOUS));
		assertFalse(values.containsKey("resetLayoutPositions"));
	}
}
