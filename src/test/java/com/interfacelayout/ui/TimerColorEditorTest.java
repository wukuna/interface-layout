package com.interfacelayout.ui;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.ConfigProfile;
import net.runelite.client.ui.components.colorpicker.ColorPickerManager;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;
import static com.interfacelayout.layout.orbs.OrbConstants.ConfigGroup.GROUP_NAME;

public class TimerColorEditorTest
{
	@Test
	public void colorChangesTouchOnlyOneKeyAndRejectOldProfilesAndStoppedEditors() throws Exception
	{
		LayoutSettings settings = new LayoutSettings();
		settings.configs = mock(ConfigManager.class);
		settings.thread = mock(ClientThread.class);
		settings.colorPickers = mock(ColorPickerManager.class);
		RuneliteColorPicker picker = mock(RuneliteColorPicker.class);
		when(settings.colorPickers.create(any(java.awt.Component.class), any(Color.class), anyString(), eq(true))).thenReturn(picker);
		ConfigProfile first = profile(1);
		ConfigProfile same = profile(1);
		ConfigProfile second = profile(2);
		when(settings.configs.getProfile()).thenReturn(first);
		List<Runnable> pending = new ArrayList<>();
		doAnswer(call -> { pending.add(call.getArgument(0)); return null; })
				.when(settings.thread).invokeLater(any(Runnable.class));
		settings.start();
		SwingUtilities.invokeAndWait(() -> settings.pickColor(new JPanel(), "runTimerColor", "Run timer", Color.YELLOW));
		ArgumentCaptor<Consumer<Color>> callback = ArgumentCaptor.forClass(Consumer.class);
		verify(picker).setOnColorChange(callback.capture());
		callback.getValue().accept(Color.MAGENTA);
		when(settings.configs.getProfile()).thenReturn(same);
		pending.remove(0).run();
		verify(settings.configs).setConfiguration(GROUP_NAME, "runTimerColor", Color.MAGENTA);
		clearInvocations(settings.configs);
		callback.getValue().accept(Color.CYAN);
		when(settings.configs.getProfile()).thenReturn(second);
		pending.remove(0).run();
		verify(settings.configs, never()).setConfiguration(anyString(), anyString(), any());
		when(settings.configs.getProfile()).thenReturn(first);
		settings.stop();
		callback.getValue().accept(Color.BLUE);
		pending.remove(0).run();
		verify(settings.configs, never()).setConfiguration(anyString(), anyString(), any());
		SwingUtilities.invokeAndWait(() -> {});
		verify(picker).dispose();
		assertTrue(pending.isEmpty());
	}

	private static ConfigProfile profile(long id)
	{
		ConfigProfile profile = mock(ConfigProfile.class);
		when(profile.getId()).thenReturn(id);
		return profile;
	}
}
