package com.interfacelayout.layout.equipment;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;
import net.runelite.client.ui.FontManager;
import org.junit.Test;
import static org.junit.Assert.*;

public class EquipmentEffectsViewTest
{

	@Test
	public void wrapsLongWordsAndConditionsToPixelWidth()
	{
		Graphics2D g = new BufferedImage(400, 400, BufferedImage.TYPE_INT_ARGB).createGraphics();
		try
		{
			g.setFont(FontManager.getRunescapeSmallFont());
			String text = "Undead targets only. Does not stack with Slayer headgear.\n" + "W".repeat(150);
			for (int width : new int[] {100, 160, 306})
			{
				List<String> lines = EquipmentEffectsView.wrap(text, g.getFontMetrics(), width);
				assertEquals(text.replaceAll("\\s+", ""), String.join("", lines).replaceAll("\\s+", ""));
				for (String line : lines)
					assertTrue(g.getFontMetrics().stringWidth(line) <= width);
			}
		}
		finally
		{
			g.dispose();
		}
	}

	@Test
	public void longEffectListsStayInsideTheAllocatedArea()
	{
		BufferedImage image = new BufferedImage(400, 400, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		try
		{
			g.setFont(FontManager.getRunescapeSmallFont());
			EquipmentDetails details = new EquipmentDetails(4, 3, "Rapid",
					java.util.Collections.nCopies(12, "Example set: A conditional effect with a long description."),
					List.of("Salve amulet: Undead targets only. Does not stack with Slayer headgear."));
			EquipmentEffectsView view = new EquipmentEffectsView(details, g.getFontMetrics(), 280);
			Rectangle bounds = new Rectangle(20, 20, 280, 160);
			assertTrue(view.height() > bounds.height);
			view.draw(g, bounds, new OverlayColors(java.awt.Color.BLACK, java.awt.Color.WHITE, java.awt.Color.YELLOW));
			assertNull(g.getClip());
			int painted = 0;
			for (int y = 0; y < image.getHeight(); y++)
				for (int x = 0; x < image.getWidth(); x++)
					if (image.getRGB(x, y) != 0)
					{
						assertTrue(bounds.contains(x, y));
						painted++;
					}
			assertTrue(painted > 0);
		}
		finally
		{
			g.dispose();
		}
	}

	@Test
	public void tooltipStaysInsideTheCanvasNearEveryEdge()
	{
		Rectangle canvas = new Rectangle(0, 0, 765, 504);
		EquipmentDetails data = new EquipmentDetails(4, 3, "Rapid",
				java.util.Collections.nCopies(30, "Example: A long set effect description."), List.of());
		Graphics2D g = new BufferedImage(765, 504, BufferedImage.TYPE_INT_ARGB).createGraphics();
		try
		{
			for (java.awt.Point location : new java.awt.Point[] {new java.awt.Point(), new java.awt.Point(765, 504)})
			{
				EquipmentEffectsTooltip tooltip = new EquipmentEffectsTooltip(data, 765, 504, new OverlayColors(java.awt.Color.BLACK, java.awt.Color.WHITE, java.awt.Color.YELLOW));
				tooltip.setPreferredLocation(location);
				assertEquals(504, tooltip.render(g).height);
				assertTrue(canvas.contains(tooltip.getBounds()));
			}
		}
		finally
		{
			g.dispose();
		}
	}
}
