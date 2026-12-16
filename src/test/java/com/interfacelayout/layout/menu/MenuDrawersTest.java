package com.interfacelayout.layout.menu;

import com.interfacelayout.InterfaceLayoutConfig.DrawerDirection;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class MenuDrawersTest
{
	@Test
	public void respectsDirectionWhenSpaceIsAvailable()
	{
		Rectangle handle = new Rectangle(450, 450, 36, 36);
		for (DrawerDirection direction : DrawerDirection.values())
		{
			Rectangle cell = MenuDrawers.cell(handle, 0, 4, direction, 2, 1000, 1000);
			int distance = direction.dx < 0 || direction.dy < 0 ? 152 : 38;
			assertEquals(450 + distance * direction.dx, cell.x);
			assertEquals(450 + distance * direction.dy, cell.y);
			Rectangle last = MenuDrawers.cell(handle, 3, 4, direction, 2, 1000, 1000);
			assertEquals(114 * Math.abs(direction.dx), last.x - cell.x);
			assertEquals(114 * Math.abs(direction.dy), last.y - cell.y);
		}
	}

	@Test
	public void overridesAreIndependentAndFollowTheGroupGeneration()
	{
		var configs = org.mockito.Mockito.mock(net.runelite.client.config.ConfigManager.class);
		var drawers = new MenuDrawers();
		drawers.register(configs, "menuDrawer_modern_overlay_1_0", 2);
		drawers.register(configs, "menuDrawer_modern_overlay_2_0", 4);
		org.mockito.Mockito.when(configs.getConfiguration("interfacelayout",
			"menuDrawer_modern_overlay_1_0_direction", DrawerDirection.class)).thenReturn(DrawerDirection.LEFT);
		assertEquals(DrawerDirection.LEFT, drawers.direction(2, DrawerDirection.UP));
		assertEquals(DrawerDirection.UP, drawers.direction(4, DrawerDirection.UP));
		drawers.clear();
		drawers.register(configs, "menuDrawer_modern_overlay_1_1", 2);
		assertEquals(DrawerDirection.RIGHT, drawers.direction(2, DrawerDirection.RIGHT));
	}

	@Test
	public void leftWrapKeepsTheShortRowInReadingOrder()
	{
		Rectangle handle = new Rectangle(114, 100, 36, 36);
		for (int i = 0; i < 5; i++)
		{
			Rectangle cell = MenuDrawers.cell(handle, i, 5, DrawerDirection.LEFT, 2, 900, 600);
			assertEquals(i < 3 ? i * 38 : (i - 2) * 38, cell.x);
			assertEquals(i < 3 ? 100 : 138, cell.y);
		}
	}

	@Test
	public void wrapsAtEachCornerWithoutOverlappingTheHandleOrAnotherTab()
	{
		Rectangle canvas = new Rectangle(0, 0, 765, 504);
		for (DrawerDirection direction : DrawerDirection.values())
			for (int x : new int[] { 0, 699 })
				for (int y : new int[] { 0, 432 })
				{
					Rectangle handle = new Rectangle(x, y, 66, 72);
					List<Rectangle> cells = new ArrayList<>();
					cells.add(handle);
					for (int i = 0; i < 14; i++)
					{
						Rectangle cell = MenuDrawers.cell(handle, i, 14, direction, 4, canvas.width, canvas.height);
						assertNotNull(cell);
						assertTrue(canvas.contains(cell));
						for (Rectangle previous : cells)
							assertFalse(previous.intersects(cell));
						cells.add(cell);
					}
				}
	}
}
