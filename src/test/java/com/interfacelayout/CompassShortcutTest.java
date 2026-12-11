package com.interfacelayout;

import com.interfacelayout.layout.orbs.OrbController;
import com.interfacelayout.layout.orbs.OrbConstants.ConfigKeys;
import java.awt.event.KeyEvent;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.Keybind;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class CompassShortcutTest
{
	@Test
	public void separateFrameSettingPreservesExistingChoicesAcrossProfiles()
	{
		for (boolean showMap : new boolean[] { true, false })
		{
			net.runelite.client.config.ConfigManager manager = mock(net.runelite.client.config.ConfigManager.class);
			when(manager.getConfiguration("interfacelayout", "showMinimapFrame")).thenReturn(Boolean.toString(showMap));
			InterfaceLayoutConfig config = RealConfigProxy.create(InterfaceLayoutConfig.class, manager);
			assertEquals(showMap, config.showMinimapFrame());
			assertTrue(config.showCompassFrame());
			when(manager.getConfiguration("interfacelayout", "showCompassFrame")).thenReturn("false");
			config = RealConfigProxy.create(InterfaceLayoutConfig.class, manager);
			assertFalse(config.showCompassFrame());
			assertEquals(showMap, config.showMinimapFrame());
			verify(manager, never()).setConfiguration(anyString(), anyString(), any(Object.class));
			verify(manager, never()).unsetConfiguration(anyString(), anyString());
		}
	}

	@Test
	public void compassShortcutOnlyChangesCompassVisibilityOnTheClientThread() throws Exception
	{
		OrbEventHandler handler = new OrbEventHandler();
		InterfaceLayoutConfig config = mock(InterfaceLayoutConfig.class, CALLS_REAL_METHODS);
		OrbController manager = mock(OrbController.class);
		ClientThread thread = mock(ClientThread.class);
		List<Runnable> queued = new ArrayList<>();
		manager.active = true;
		when(config.hotkeyKeybind()).thenReturn(new Keybind(KeyEvent.VK_F8, 0));
		when(config.toggleOption()).thenReturn(InterfaceLayoutConfig.HotkeyOptions.COMPASS);
		doAnswer(call -> { queued.add(call.getArgument(0)); return null; }).when(thread).invokeLater(any(Runnable.class));
		for (String name : new String[] { "config", "manager", "clientThread" })
		{
			Field field = OrbEventHandler.class.getDeclaredField(name);
			field.setAccessible(true);
			field.set(handler, name.equals("config") ? config : name.equals("manager") ? manager : thread);
		}
		KeyEvent key = mock(KeyEvent.class);
		when(key.getExtendedKeyCode()).thenReturn(KeyEvent.VK_F8);
		when(key.getKeyCode()).thenReturn(KeyEvent.VK_F8);
		when(key.getID()).thenReturn(KeyEvent.KEY_PRESSED);
		handler.keyPressed(key);
		verify(manager, never()).saveConfig(anyString(), any());
		assertEquals(1, queued.size());
		queued.remove(0).run();
		verify(manager).saveConfig(ConfigKeys.COMPASS, true);
		clearInvocations(manager);
		when(manager.isFixedMode()).thenReturn(true);
		handler.keyPressed(key);
		assertTrue(queued.isEmpty());
		verify(manager, never()).saveConfig(anyString(), any());
	}
}
