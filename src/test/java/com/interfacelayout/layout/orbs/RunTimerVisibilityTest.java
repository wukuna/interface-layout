package com.interfacelayout.layout.orbs;

import com.interfacelayout.InterfaceLayoutConfig;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import net.runelite.api.Client;
import net.runelite.api.Skill;
import net.runelite.api.gameval.InterfaceID;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class RunTimerVisibilityTest
{
	@Test
	public void recoveryAndDepletionCanBeShownSeparatelyInEveryStyle()
	{
		for (InterfaceLayoutConfig.OrbTimerStyle style : InterfaceLayoutConfig.OrbTimerStyle.values())
			for (boolean circle : new boolean[] { false, true })
				for (boolean recovery : new boolean[] { false, true })
					for (boolean depletion : new boolean[] { false, true })
					{
						Client client = mock(Client.class);
						InterfaceLayoutConfig config = mock(InterfaceLayoutConfig.class, CALLS_REAL_METHODS);
						when(config.orbRunTimer()).thenReturn(true);
						when(config.runTimerStyle()).thenReturn(style);
						when(config.runRecoveryTimer()).thenReturn(recovery);
						when(config.runDepletionTimer()).thenReturn(depletion);
						when(client.getBoostedSkillLevel(Skill.AGILITY)).thenReturn(1);
						OrbTimers timers = new OrbTimers();
						when(client.getEnergy()).thenReturn(5020);
						timers.tick(client, null, 0);
						when(client.getEnergy()).thenReturn(5035);
						timers.tick(client, null, 600_000_000L);
						assertEquals(recovery, painted(timers, config, circle));
						when(client.getEnergy()).thenReturn(4980);
						timers.tick(client, null, 600_000_000L);
						assertEquals(depletion, painted(timers, config, circle));
					}
	}

	private boolean painted(OrbTimers timers, InterfaceLayoutConfig config, boolean circular)
	{
		BufferedImage image = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		try
		{
			if (circular)
				timers.paint(graphics, new Rectangle(20, 20, 34, 34), InterfaceID.Orbs.ORB_RUNENERGY,
						config, 600_000_000L, 99, 99);
			else
				timers.paintInset(graphics, new Rectangle(20, 20, 26, 26), new Rectangle(50, 20, 25, 34),
						InterfaceID.Orbs.ORB_RUNENERGY, config, 600_000_000L, 99, 99);
		}
		finally
		{
			graphics.dispose();
		}
		for (int y = 0; y < 100; y++)
			for (int x = 0; x < 100; x++)
				if (image.getRGB(x, y) != 0)
					return true;
		return false;
	}
}
