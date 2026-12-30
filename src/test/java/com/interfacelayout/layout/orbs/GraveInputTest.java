package com.interfacelayout.layout.orbs;

import com.google.inject.Guice;
import com.interfacelayout.InterfaceLayoutConfig;
import com.interfacelayout.layout.orbs.widget.WidgetManager;
import com.interfacelayout.layout.orbs.widget.elements.Gravestone;
import com.interfacelayout.layout.orbs.widget.layout.edit.EditManager;
import com.interfacelayout.util.WidgetStateStore;
import java.awt.Point;
import net.runelite.api.Client;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class GraveInputTest
{
	@Test
	public void emptyContainerDoesNotInterceptClicksBeforeOrAfterAnActiveGrave()
	{
		for (Gravestone grave : Gravestone.values())
		{
			Client client = mock(Client.class);
			when(client.getCanvasWidth()).thenReturn(1000);
			when(client.getCanvasHeight()).thenReturn(720);
			InterfaceLayoutConfig config = mock(InterfaceLayoutConfig.class);
			when(config.layout()).thenReturn(OrbLayout.FREE_POSITION);
			OrbController orbs = mock(OrbController.class);
			when(orbs.isLoggedIn()).thenReturn(true);
			when(orbs.isFixedMode()).thenReturn(grave == Gravestone.FIXED);
			when(orbs.isClassicResizable()).thenReturn(grave == Gravestone.CLASSIC);
			WidgetManager widgets = mock(WidgetManager.class);
			Widget host = CircularOrbInputTest.widget(client, grave.getComponentId(), null, 500, 55, 54, 41);
			when(widgets.getTargetWidget(grave)).thenReturn(host);
			WidgetStateStore states = new WidgetStateStore();
			FreePositionController free = Guice.createInjector(binder ->
			{
				binder.bind(Client.class).toInstance(client);
				binder.bind(InterfaceLayoutConfig.class).toInstance(config);
				binder.bind(ConfigManager.class).toInstance(mock(ConfigManager.class));
				binder.bind(WidgetManager.class).toProvider(() -> widgets);
				binder.bind(OrbController.class).toProvider(() -> orbs);
				binder.bind(EditManager.class).toProvider(() -> mock(EditManager.class));
				binder.bind(WidgetStateStore.class).toInstance(states);
			}).getInstance(FreePositionController.class);
			Point saved = new Point(301, 113);
			free.applyPosition(grave, saved);
			for (int active : new int[] {0, 1, 0, 1})
			{
				states.restore();
				when(client.getVarbitValue(VarbitID.GRAVESTONE_VISIBLE)).thenReturn(active);
				free.apply();
				assertEquals(grave.name(), active == 1, host.getNoClickThrough());
				assertEquals(active == 1, free.overlayBounds().containsKey(grave));
				assertEquals(active == 1, free.bounds().containsKey(grave));
				assertEquals(active == 1 ? "VISIBLE" : "HIDDEN", free.anchorState(grave, w -> false));
				if (active == 1)
					verify(host, atLeastOnce()).setForcedPosition(saved.x, saved.y);
				else
					free.anchorMove(grave, saved);
			}
			states.restore();
			assertFalse(host.getNoClickThrough());
			when(host.isHidden()).thenReturn(true);
			free.apply();
			assertFalse(host.getNoClickThrough());
			assertFalse(free.overlayBounds().containsKey(grave));
			verify(host, never()).setHidden(false);
		}
	}
}
