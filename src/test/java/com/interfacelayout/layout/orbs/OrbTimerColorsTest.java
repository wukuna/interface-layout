package com.interfacelayout.layout.orbs;

import com.interfacelayout.InterfaceLayoutConfig;
import com.interfacelayout.InterfaceLayoutConfig.NativeTimerStyle;
import com.interfacelayout.InterfaceLayoutConfig.OrbTimerStyle;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class OrbTimerColorsTest
{
	@Test
	public void selectedColorsReachEveryStyleInNativeAndCircularModes() throws Exception
	{
		var config = mock(InterfaceLayoutConfig.class, CALLS_REAL_METHODS);
		when(config.orbHitpointsTimer()).thenReturn(true);
		when(config.orbPrayerTimer()).thenReturn(true);
		when(config.orbRunTimer()).thenReturn(true);
		when(config.orbSpecialTimer()).thenReturn(true);
		when(config.hitpointsTimerColor()).thenReturn(Color.MAGENTA);
		when(config.hitpointsTimerFillColor()).thenReturn(Color.MAGENTA);
		when(config.prayerTimerColor()).thenReturn(Color.MAGENTA);
		when(config.prayerAmountColor()).thenReturn(Color.MAGENTA);
		when(config.prayerCountdownColor()).thenReturn(Color.MAGENTA);
		when(config.runTimerColor()).thenReturn(Color.MAGENTA);
		when(config.specialTimerColor()).thenReturn(Color.MAGENTA);
		var colorMethod = OrbTimers.class.getDeclaredMethod("color", int.class, InterfaceLayoutConfig.class);
		colorMethod.setAccessible(true);
		OrbTimers timers = new OrbTimers();
		net.runelite.api.Client client = mock(net.runelite.api.Client.class);
		when(client.getEnergy()).thenReturn(5020);
		timers.tick(client, null, 0);
		when(client.getEnergy()).thenReturn(5035);
		timers.tick(client, null, 600_000_000L);
		for (NativeTimerStyle style : NativeTimerStyle.values())
		{
			OrbTimerStyle selected = OrbTimerStyle.valueOf(style.name());
			when(config.hitpointsTimerStyle()).thenReturn(selected);
			when(config.prayerTimerStyle()).thenReturn(selected);
			when(config.runTimerStyle()).thenReturn(selected);
			when(config.specialTimerStyle()).thenReturn(selected);
			for (int component : new int[] { InterfaceID.Orbs.ORB_HEALTH, InterfaceID.Orbs.ORB_PRAYER,
					InterfaceID.Orbs.ORB_RUNENERGY, InterfaceID.Orbs.ORB_SPECENERGY })
				for (boolean circle : new boolean[] { false, true })
				{
					Color color = (Color) colorMethod.invoke(timers, component, config);
					assertEquals(Color.MAGENTA, color);
					BufferedImage image = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
					Graphics2D g = image.createGraphics();
					if (circle)
						NativeOrbTimers.paintCircular(g, new Rectangle(20, 20, 36, 36), component, config, color, .6, 50, 99);
					else
						NativeOrbTimers.paint(g, new Rectangle(30, 20, 24, 24), new Rectangle(2, 20, 24, 24), component, config, color, .6, 50, 99);
					g.dispose();
					assertTrue(style + " / " + component + " / " + circle, magentaPixels(image) > 3);
				}
		}
	}

	@Test
	public void translucentSlicesAndWedgesRespectChosenAlpha()
	{
		var config = mock(InterfaceLayoutConfig.class, CALLS_REAL_METHODS);
		Color invisible = new Color(255, 0, 255, 0);
		when(config.hitpointsTimerFillColor()).thenReturn(invisible);
		when(config.prayerAmountColor()).thenReturn(invisible);
		when(config.prayerCountdownColor()).thenReturn(invisible);
		for (OrbTimerStyle style : new OrbTimerStyle[] { OrbTimerStyle.INSET_SWEEP, OrbTimerStyle.EIGHT_SLICES, OrbTimerStyle.QUIET_RIMS })
		{
			when(config.hitpointsTimerStyle()).thenReturn(style);
			when(config.prayerTimerStyle()).thenReturn(style);
			BufferedImage image = new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = image.createGraphics();
			NativeOrbTimers.paintCircular(g, new Rectangle(20, 20, 36, 36), InterfaceID.Orbs.ORB_HEALTH, config, invisible, .7, 50, 99);
			NativeOrbTimers.paintCircular(g, new Rectangle(20, 20, 36, 36), InterfaceID.Orbs.ORB_PRAYER, config, invisible, .7, 50, 99);
			NativeOrbTimers.paintRegeneration(g, new Rectangle(20, 20, 36, 36), null, config, invisible, .7);
			g.dispose();
			assertEquals(style.name(), 0, magentaPixels(image));
		}
	}

	private static int magentaPixels(BufferedImage image)
	{
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++)
			for (int x = 0; x < image.getWidth(); x++)
			{
				Color c = new Color(image.getRGB(x, y), true);
				if (c.getAlpha() > 0 && c.getRed() > c.getGreen() + 50 && c.getBlue() > c.getGreen() + 50)
					count++;
			}
		return count;
	}
}
