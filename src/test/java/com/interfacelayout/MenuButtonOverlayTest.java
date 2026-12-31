package com.interfacelayout;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.interfacelayout.layout.menu.MenuButtonOverlay;
import com.interfacelayout.layout.menu.MenuButtonSprites;
import com.interfacelayout.layout.menu.MenuStoneController;
import com.interfacelayout.layout.menu.MenuStoneRegistry;
import com.interfacelayout.layout.orbs.OrbController;
import com.interfacelayout.util.WidgetStateStore;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Point;
import net.runelite.api.SpritePixels;
import net.runelite.api.events.MenuEntryAdded;
import net.runelite.api.events.PostMenuSort;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class MenuButtonOverlayTest
{
	@Test
	public void sizesAndGroupsAllModesWithoutResizingNativeWidgets()
	{
		for (int mode = 0; mode < 3; mode++)
		{
			Fixture f = new Fixture(mode);
			f.apply();
			assertTrue(f.overlay.active());
			assertEquals(new Rectangle(300, 100, 14 * 66, 72), f.controller.groups().get(0));
			for (int i = 0; i < 14; i++)
			{
				assertEquals(new Rectangle(300 + 66 * i, 100, 66, 72), f.controller.stones().get(i));
				assertTrue(f.stones[i].isSelfHidden());
				assertTrue(f.icons[i].isSelfHidden());
				verify(f.stones[i], never()).setOriginalWidth(anyInt());
				verify(f.stones[i], never()).setOriginalHeight(anyInt());
				verify(f.stones[i], never()).setForcedPosition(anyInt(), anyInt());
			}

			f.controller.restoreBackgrounds();
			f.states.restore();
			when(f.config.menuOverlayButtons()).thenReturn(false);
			f.apply();
			assertFalse(f.overlay.active());
			assertEquals(33, f.controller.stones().get(3).width);
			assertFalse(f.icons[3].isSelfHidden());
		}
	}

	@Test
	public void hiddenIconsStayHiddenAndUnknownActionsFallBackToNative()
	{
		Fixture f = new Fixture(1);
		f.icons[3].setHidden(true);
		f.apply();
		assertFalse(f.controller.stones().containsKey(3));
		f.controller.restoreBackgrounds();
		f.states.restore();
		assertTrue(f.icons[3].isSelfHidden());
		f.icons[3].setHidden(false);
		when(f.stones[5].getOnOpListener()).thenReturn(null);
		f.apply();
		assertFalse(f.overlay.active());
		assertEquals(33, f.controller.stones().get(3).width);
		assertFalse(f.icons[3].isSelfHidden());
	}

	@Test
	public void drawerArrowFollowsTheAvailableSpaceAndRecoversAfterMovingAwayFromEdge()
	{
		for (int mode = 0; mode < 3; mode++)
			for (boolean overlay : new boolean[] { false, true })
			{
				Fixture f = new Fixture(mode);
				arrangeGapRows(f, mode, overlay, 100);
				when(f.config.menuDrawers()).thenReturn(true);
				when(f.config.drawerDirection()).thenReturn(InterfaceLayoutConfig.DrawerDirection.RIGHT);
				when(f.configs.getConfiguration(eq("interfacelayout"), startsWith("menuDrawer_"), eq(Boolean.class)))
					.thenReturn(true);
				for (int x : new int[] { 1599, 300 })
				{
					f.states.restore();
					f.controller.applyGroup(0, new java.awt.Point(x, 100));
					f.apply();
					Rectangle handle = f.controller.groups().get(0);
					BufferedImage image = f.render();
					int balance = 0;
					for (int i = 0; i < handle.width; i++)
						for (int j = 0; j < handle.height; j++)
							if (image.getRGB(handle.x + i, handle.y + j) == new Color(255, 205, 113).getRGB())
								balance += Integer.compare(i, handle.width / 2);
					// A left-pointing triangle has its wide base on the right.
					assertTrue(x == 1599 ? balance > 0 : balance < 0);
				}
			}
	}

	@Test
	public void collapsedDrawerUsesTheFarEndOfTheSavedGroupAndKeepsItsDirection()
	{
		for (boolean horizontal : new boolean[] { true, false })
		{
			Fixture f = new Fixture(2);
			when(f.config.menuGroupSize()).thenReturn(100);
			when(f.config.menuLayout()).thenReturn(MenuStoneController.Layout.FREE_POSITION);
			when(f.configs.getConfiguration(eq("interfacelayout"), startsWith("menuHorizontal_"), eq(Boolean.class)))
				.thenReturn(horizontal);
			f.apply();
			Rectangle original = f.controller.groups().get(0);
			assertNotNull(original);
			f.states.restore();
			when(f.config.menuDrawers()).thenReturn(true);
			when(f.configs.getConfiguration(eq("interfacelayout"), startsWith("menuDrawer_"), eq(Boolean.class))).thenReturn(true);
			when(f.config.drawerDirection()).thenReturn(horizontal ? InterfaceLayoutConfig.DrawerDirection.LEFT
				: InterfaceLayoutConfig.DrawerDirection.UP);
			f.apply();
			Rectangle handle = f.controller.groups().get(0);
			assertEquals(original.getMaxX(), handle.getMaxX(), 0);
			assertEquals(original.getMaxY(), handle.getMaxY(), 0);
			assertTrue(horizontal ? handle.width < original.width : handle.height < original.height);
			when(f.client.getMouseCanvasPosition()).thenReturn(new Point(handle.x + 3, handle.y + 3));
			f.overlay.onPostMenuSort(new PostMenuSort());
			MenuEntry change = f.entries.stream().filter(e -> "Open toward Right".equals(e.getOption())).findFirst().get();
			org.mockito.ArgumentCaptor<java.util.function.Consumer<MenuEntry>> click =
				org.mockito.ArgumentCaptor.forClass(java.util.function.Consumer.class);
			verify(change).onClick(click.capture());
			click.getValue().accept(change);
			verify(f.configs).setConfiguration(eq("interfacelayout"), endsWith("_0_0_direction"),
				eq(InterfaceLayoutConfig.DrawerDirection.RIGHT));
		}
	}

	@Test
	public void nativeTabOffersDrawerBelowTheNormalClickWithoutRemovingGameEntries()
	{
		Fixture f = new Fixture(1);
		when(f.config.menuOverlayButtons()).thenReturn(false);
		when(f.config.menuLayout()).thenReturn(MenuStoneController.Layout.FREE_POSITION);
		when(f.config.menuDrawers()).thenReturn(true);
		f.apply();
		f.hover(3);
		MenuEntry action = f.entry().setType(MenuAction.CC_OP).setParam1(f.stones[3].getId());
		f.entries.add(action);
		f.overlay.onPostMenuSort(new PostMenuSort());
		verify(f.client.getMenu()).createMenuEntry(0);
		verify(f.client.getMenu(), never()).removeMenuEntry(any());
		assertTrue(f.entries.contains(action));
		clickEntry(f, "Make tab drawer");
		verify(f.configs).setConfiguration(eq("interfacelayout"), startsWith("menuDrawer_classic_"), eq(true));
	}

	@Test
	public void nativeDrawersKeepGameActionsAndUseNativeArtInEveryLayout()
	{
		for (int mode = 0; mode < 3; mode++)
		{
			Fixture f = new Fixture(mode);
			when(f.config.menuOverlayButtons()).thenReturn(false);
			when(f.config.menuLayout()).thenReturn(MenuStoneController.Layout.FREE_POSITION);
			when(f.config.menuDrawers()).thenReturn(true);
			when(f.config.drawerDirection()).thenReturn(InterfaceLayoutConfig.DrawerDirection.DOWN);
			when(f.configs.getConfiguration(eq("interfacelayout"), startsWith("menuDrawer_"), eq(Boolean.class))).thenReturn(true);
			f.apply();
			Rectangle handle = f.controller.groups().get(0);
			assertTrue(f.controller.stones().isEmpty());
			when(f.client.getMouseCanvasPosition()).thenReturn(new Point(handle.x + 3, handle.y + 3));
			f.overlay.onPostMenuSort(new PostMenuSort());
			clickEntry(f, "Open drawer");
			f.states.restore();
			f.apply();
			assertFalse(f.overlay.active());
			assertTrue(f.controller.stones().containsKey(3));
			assertFalse(f.stones[3].isSelfHidden());
			f.hover(3);
			MenuEntry action = f.entry().setType(MenuAction.CC_OP).setParam1(f.stones[3].getId());
			f.entries.clear();
			f.entries.add(action);
			f.overlay.onPostMenuSort(new PostMenuSort());
			assertTrue(f.entries.contains(action));
			assertEquals(2, f.entries.size());
			f.overlay.onMenuOptionClicked(new net.runelite.api.events.MenuOptionClicked(action));
			f.states.restore();
			f.apply();
			assertTrue(f.controller.stones().isEmpty());
		}
	}

	@Test
	public void drawerHandleOpensNativeTabsAndClosesOnlyOnSelection()
	{
		Fixture f = new Fixture(2);
		when(f.config.menuLayout()).thenReturn(MenuStoneController.Layout.FREE_POSITION);
		when(f.config.menuDrawers()).thenReturn(true);
		when(f.configs.getConfiguration(eq("interfacelayout"), startsWith("menuSeparateRows_"), eq(Boolean.class))).thenReturn(true);
		when(f.configs.getConfiguration(eq("interfacelayout"), startsWith("menuDrawer_"), eq(Boolean.class))).thenReturn(true);
		f.apply();
		Rectangle handle = f.controller.groups().get(0);
		assertTrue(f.controller.stones().isEmpty());
		when(f.client.getMouseCanvasPosition()).thenReturn(new Point(handle.x + 3, handle.y + 3));
		f.overlay.onPostMenuSort(new PostMenuSort());
		MenuEntry open = f.entries.get(f.entries.size() - 1);
		assertEquals("Open drawer", open.getOption());
		org.mockito.ArgumentCaptor<java.util.function.Consumer<MenuEntry>> click =
				org.mockito.ArgumentCaptor.forClass(java.util.function.Consumer.class);
		verify(open).onClick(click.capture());
		click.getValue().accept(open);
		f.states.restore();
		f.apply();
		assertEquals(handle, f.controller.groups().get(0));
		assertEquals(14, f.controller.stones().size());
		for (Rectangle area : f.controller.stones().values())
		{
			assertTrue(new Rectangle(0, 0, 1600, 1000).contains(area));
			assertFalse(area.intersects(handle));
		}
		f.hover(3);
		f.overlay.onPostMenuSort(new PostMenuSort());
		MenuEntry action = f.entries.get(f.entries.size() - 1);
		assertEquals(MenuAction.CC_OP, action.getType());
		assertEquals(f.stones[3].getId(), action.getParam1());
		f.overlay.onMenuOptionClicked(new net.runelite.api.events.MenuOptionClicked(action));
		f.states.restore();
		f.apply();
		assertTrue(f.controller.stones().isEmpty());
		verify(f.configs, never()).setConfiguration(anyString(), anyString(), any(Object.class));
	}

	@Test
	public void drawerCanStayOpenAndBeClearedFromTheGroup()
	{
		Fixture f = new Fixture(2);
		when(f.config.menuLayout()).thenReturn(MenuStoneController.Layout.FREE_POSITION);
		when(f.config.menuDrawers()).thenReturn(true);
		when(f.configs.getConfiguration(eq("interfacelayout"), startsWith("menuDrawer_"), eq(Boolean.class))).thenReturn(true);
		f.apply();
		Rectangle arrow = f.controller.groups().get(0);
		when(f.client.getMouseCanvasPosition()).thenReturn(new Point(arrow.x + 2, arrow.y + 2));
		f.overlay.onPostMenuSort(new PostMenuSort());
		clickEntry(f, "Keep open after selecting");
		verify(f.configs).setConfiguration(eq("interfacelayout"), endsWith("_0_0_collapse"), eq(false));
		when(f.configs.getConfiguration(eq("interfacelayout"), endsWith("_0_0_collapse"), eq(Boolean.class))).thenReturn(false);
		clickEntry(f, "Open drawer");
		f.states.restore();
		f.apply();
		f.hover(3);
		f.overlay.onPostMenuSort(new PostMenuSort());
		MenuEntry primary = f.entries.get(f.entries.size() - 1);
		assertEquals(MenuAction.CC_OP, primary.getType());
		f.overlay.onMenuOptionClicked(new net.runelite.api.events.MenuOptionClicked(primary));
		f.states.restore();
		f.apply();
		assertFalse(f.controller.stones().isEmpty());
		clickEntry(f, "Clear tab drawer setting");
		for (String suffix : new String[] { "_0_0", "_0_0_direction", "_0_0_collapse" })
			verify(f.configs).unsetConfiguration(eq("interfacelayout"), endsWith(suffix));
		verify(f.configs, never()).unsetConfiguration(eq("interfacelayout"), eq("menuDrawers"));
	}

	private static void clickEntry(Fixture f, String label)
	{
		MenuEntry entry = f.entries.stream().filter(e -> label.equals(e.getOption())).findFirst().get();
		org.mockito.ArgumentCaptor<java.util.function.Consumer<MenuEntry>> action =
			org.mockito.ArgumentCaptor.forClass(java.util.function.Consumer.class);
		verify(entry).onClick(action.capture());
		action.getValue().accept(entry);
	}

	@Test
	public void nativeOperationsRemainNativeAndRegisteredWidgetOptionsAreNotified()
	{
		Fixture f = new Fixture(2);
		f.apply();
		when(f.stones[3].getActions()).thenReturn(new String[] { "Inventory", "Configure" });
		f.hover(3);
		f.overlay.onPostMenuSort(new PostMenuSort());
		assertEquals(3, f.entries.size());
		MenuEntry primary = f.entries.get(2), secondary = f.entries.get(1);
		assertEquals("Inventory", primary.getOption());
		assertEquals(MenuAction.CC_OP, primary.getType());
		assertEquals(1, primary.getIdentifier());
		assertEquals(2, secondary.getIdentifier());
		assertEquals(-1, primary.getParam0());
		assertEquals(f.stones[3].getId(), primary.getParam1());
		verify(f.events, times(2)).post(isA(MenuEntryAdded.class));

		f.overlay.onPostMenuSort(new PostMenuSort());
		assertEquals(3, f.entries.size());
		verify(f.client, never()).runScript(anyInt(), any());
	}

	@Test
	public void openMenusForeignWidgetsAndRetiredGameframesAreUntouched()
	{
		Fixture f = new Fixture(0);
		f.apply();
		f.hover(2);
		when(f.client.isMenuOpen()).thenReturn(true);
		f.overlay.onPostMenuSort(new PostMenuSort());
		assertEquals(2, f.entries.size());
		when(f.client.isMenuOpen()).thenReturn(false);
		MenuEntry foreign = f.entry().setOption("Deposit").setType(MenuAction.CC_OP);
		doReturn(mock(Widget.class)).when(foreign).getWidget();
		f.entries.add(foreign);
		f.overlay.onPostMenuSort(new PostMenuSort());
		assertSame(foreign, f.entries.get(2));
		f.entries.remove(foreign);
		when(f.client.getTopLevelInterfaceId()).thenReturn(999);
		f.overlay.onPostMenuSort(new PostMenuSort());
		assertEquals(2, f.entries.size());
		when(f.client.getTopLevelInterfaceId()).thenReturn(f.root);
		when(f.client.getWidget(f.stones[2].getId())).thenReturn(mock(Widget.class));
		f.overlay.onPostMenuSort(new PostMenuSort());
		assertEquals(2, f.entries.size());
	}

	@Test
	public void supportedWindowsOccludeReplacementButtonsAndGameHiddenParentsRemainHidden()
	{
		Fixture f = new Fixture(2);
		Widget bank = WidgetGeometryTest.widget(290, 90, 140, 100);
		when(f.client.getWidget(InterfaceID.Bankmain.UNIVERSE)).thenReturn(bank);
		f.apply();
		assertFalse(f.controller.stones().containsKey(0));
		assertTrue(f.controller.stones().containsKey(3));
		f.controller.restoreBackgrounds();
		f.states.restore();
		Widget hiddenParent = mock(Widget.class);
		when(hiddenParent.isSelfHidden()).thenReturn(true);
		when(f.icons[3].getParent()).thenReturn(hiddenParent);
		when(f.icons[3].isHidden()).thenReturn(true);
		f.apply();
		f.controller.restoreBackgrounds();
		f.states.restore();
		verify(hiddenParent, never()).setHidden(false);
	}

	@Test
	public void resourcePackReplacementReloadAndRemovalRefreshWithoutChangingSettings()
	{
		Fixture f = new Fixture(2);
		f.apply();
		int spriteId = f.icons[3].getSpriteId();
		f.spriteOverrides.put(spriteId, pixels(Color.RED));
		assertEquals(Color.RED.getRGB(), f.renderIcon(3));
		f.spriteOverrides.put(spriteId, pixels(Color.GREEN));
		assertEquals(Color.GREEN.getRGB(), f.renderIcon(3));
		f.widgetOverrides.put(f.icons[3].getId(), pixels(Color.BLUE));
		assertEquals(Color.BLUE.getRGB(), f.renderIcon(3));
		f.widgetOverrides.clear();
		f.spriteOverrides.clear();
		assertEquals(Color.WHITE.getRGB(), f.renderIcon(3));
		verifyNoInteractions(f.configs);
	}

	@Test
	public void faithfulFallbackIconsRetainCustomPackDesignsThroughReloads()
	{
		for (int mode = 0; mode < 3; mode++)
		{
			Fixture f = new Fixture(mode);
			f.apply();
			Rectangle bounds = new Rectangle(f.controller.stones().get(3));
			BufferedImage custom = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = custom.createGraphics();
			g.setColor(Color.RED);
			g.fillPolygon(new int[] { 2, 13, 2 }, new int[] { 2, 13, 13 }, 3);
			g.setColor(Color.BLUE);
			g.fillRect(4, 8, 3, 3);
			g.dispose();
			SpritePixels replacement = mock(SpritePixels.class);
			when(replacement.toBufferedImage()).thenReturn(custom);
			f.spriteOverrides.put(f.icons[3].getSpriteId(), replacement);
			BufferedImage faithful = f.render();
			assertTrue(colouredBounds(faithful, bounds, Color.RED).width > 0);
			assertTrue(colouredBounds(faithful, bounds, Color.BLUE).width > 0);
			f.widgetOverrides.put(f.icons[3].getId(), pixels(Color.GREEN));
			assertEquals(Color.GREEN.getRGB(), f.renderIcon(3));
			f.widgetOverrides.put(f.icons[3].getId(), pixels(Color.MAGENTA));
			assertEquals(Color.MAGENTA.getRGB(), f.renderIcon(3));
			f.widgetOverrides.clear();
			assertTrue(colouredBounds(f.render(), bounds, Color.BLUE).width > 0);
			f.spriteOverrides.clear();
			assertEquals(Color.WHITE.getRGB(), f.renderIcon(3));
			assertEquals(bounds, f.controller.stones().get(3));
			verifyNoInteractions(f.configs);
		}
	}

	@Test
	public void bundledDarkIconsSwitchBooksAndFallBackForUnknownStatesWithoutChangingInput()
	{
		for (int mode = 0; mode < 3; mode++)
		{
			Fixture f = new Fixture(mode);
			when(f.config.menuOverlayIconStyle()).thenReturn(InterfaceLayoutConfig.MenuIconStyle.FAITHFUL_CONTOURS);
			f.apply();
			Rectangle bounds = new Rectangle(f.controller.stones().get(6));
			when(f.icons[6].getSpriteId()).thenReturn(780);
			int[] standard = iconPixels(f.render(), bounds);
			f.spriteOverrides.put(780, pixels(Color.RED));
			f.widgetOverrides.put(f.icons[6].getId(), pixels(Color.GREEN));
			assertArrayEquals(standard, iconPixels(f.render(), bounds));
			java.util.Set<Integer> books = new java.util.HashSet<>();
			for (int sprite : new int[] { 780, 1583, 1584, 1711 })
			{
				when(f.icons[6].getSpriteId()).thenReturn(sprite);
				books.add(java.util.Arrays.hashCode(iconPixels(f.render(), bounds)));
			}
			assertEquals(4, books.size());
			when(f.icons[6].getSpriteId()).thenReturn(999999);
			assertEquals(Color.GREEN.getRGB(), f.renderIcon(6));
			f.hover(6);
			f.overlay.onPostMenuSort(new PostMenuSort());
			assertTrue(f.entries.stream()
					.anyMatch(e -> e.getType() == MenuAction.CC_OP && e.getParam1() == f.stones[6].getId()));
			assertEquals(bounds, f.controller.stones().get(6));
			verifyNoInteractions(f.configs);
			f.overlay.stop();
		}
	}

	@Test
	public void gameArtworkKeepsOriginalPixelsAndHonorsLivePackOverrides()
	{
		Fixture f = new Fixture(1);
		when(f.config.menuOverlayIconStyle()).thenReturn(InterfaceLayoutConfig.MenuIconStyle.GAME);
		when(f.icons[3].getSpriteId()).thenReturn(777);
		f.apply();
		assertEquals(Color.WHITE.getRGB(), f.renderIcon(3));
		f.widgetOverrides.put(f.icons[3].getId(), pixels(Color.GREEN));
		assertEquals(Color.GREEN.getRGB(), f.renderIcon(3));
		f.widgetOverrides.clear();
		assertEquals(Color.WHITE.getRGB(), f.renderIcon(3));
	}

	@Test
	public void recognizedPackIconsTakePriorityAndRefreshAcrossStylesAndReloads()
	{
		for (int mode = 0; mode < 3; mode++)
			for (boolean nativeSize : new boolean[] { false, true })
			{
				Fixture f = new Fixture(mode);
				when(f.config.menuKeepNativeIcons()).thenReturn(nativeSize);
				when(f.icons[3].getSpriteId()).thenReturn(777);
				f.apply();
				Rectangle bounds = new Rectangle(f.controller.stones().get(3));
				int[] fallback = iconPixels(f.render(), bounds);
				f.spriteOverrides.put(777, pixels(Color.RED));
				assertEquals(Color.RED.getRGB(), f.renderIcon(3));
				f.spriteOverrides.put(777, pixels(Color.BLUE));
				assertEquals(Color.BLUE.getRGB(), f.renderIcon(3));
				f.widgetOverrides.put(f.icons[3].getId(), pixels(Color.GREEN));
				assertEquals(Color.GREEN.getRGB(), f.renderIcon(3));
				when(f.config.menuOverlayIconStyle()).thenReturn(InterfaceLayoutConfig.MenuIconStyle.FAITHFUL_CONTOURS);
				assertArrayEquals(fallback, iconPixels(f.render(), bounds));
				f.widgetOverrides.put(f.icons[3].getId(), pixels(Color.MAGENTA));
				when(f.config.menuOverlayIconStyle()).thenReturn(InterfaceLayoutConfig.MenuIconStyle.RESOURCE_PACK);
				assertEquals(Color.MAGENTA.getRGB(), f.renderIcon(3));
				f.widgetOverrides.clear();
				assertEquals(Color.BLUE.getRGB(), f.renderIcon(3));
				f.spriteOverrides.clear();
				assertArrayEquals(fallback, iconPixels(f.render(), bounds));
				f.spriteOverrides.put(777, pixels(Color.RED));
				f.overlay.stop();
				f.states.restore();
				f.apply();
				assertEquals(Color.RED.getRGB(), f.renderIcon(3));
				assertEquals(bounds, f.controller.stones().get(3));
				f.hover(3);
				f.overlay.onPostMenuSort(new PostMenuSort());
				assertTrue(f.entries.stream()
						.anyMatch(e -> e.getType() == MenuAction.CC_OP && e.getParam1() == f.stones[3].getId()));
				verifyNoInteractions(f.configs);
			}
	}

	@Test
	public void partialPacksOverrideEachSpellbookAndAlternateTabIndependently()
	{
		for (int mode = 0; mode < 3; mode++)
		{
			Fixture f = new Fixture(mode);
			f.apply();
			Rectangle bounds = new Rectangle(f.controller.stones().get(6));
			for (int sprite : new int[] { 780, 903, 1580, 1583, 1581, 1584, 1708, 1711, 2307, 2308, 1298, 3561 })
			{
				when(f.icons[6].getSpriteId()).thenReturn(sprite);
				int[] fallback = iconPixels(f.render(), bounds);
				f.spriteOverrides.put(sprite, pixels(Color.CYAN));
				assertEquals(Color.CYAN.getRGB(), f.renderIcon(6));
				when(f.icons[6].getSpriteId()).thenReturn(785);
				int[] missing = iconPixels(f.render(), bounds);
				when(f.config.menuOverlayIconStyle()).thenReturn(InterfaceLayoutConfig.MenuIconStyle.FAITHFUL_CONTOURS);
				assertArrayEquals(missing, iconPixels(f.render(), bounds));
				when(f.config.menuOverlayIconStyle()).thenReturn(InterfaceLayoutConfig.MenuIconStyle.RESOURCE_PACK);
				when(f.icons[6].getSpriteId()).thenReturn(sprite);
				f.spriteOverrides.clear();
				assertArrayEquals(fallback, iconPixels(f.render(), bounds));
			}
			verifyNoInteractions(f.configs);
		}
	}

	@Test
	public void iconStyleDefaultsToResourcePackAndIgnoresRetiredStyleSetting()
	{
		ConfigManager configs = mock(ConfigManager.class);
		when(configs.getConfiguration("interfacelayout", "menuIconStyle")).thenReturn("FAITHFUL_CONTOURS");
		InterfaceLayoutConfig config = RealConfigProxy.create(InterfaceLayoutConfig.class, configs);
		assertEquals(InterfaceLayoutConfig.MenuIconStyle.RESOURCE_PACK, config.menuOverlayIconStyle());
		when(configs.getConfiguration("interfacelayout", "menuOverlayIconStyle")).thenReturn("FAITHFUL_CONTOURS");
		config = RealConfigProxy.create(InterfaceLayoutConfig.class, configs);
		assertEquals(InterfaceLayoutConfig.MenuIconStyle.FAITHFUL_CONTOURS, config.menuOverlayIconStyle());
	}

	private static int[] iconPixels(BufferedImage image, Rectangle bounds)
	{
		return image.getRGB(bounds.x, bounds.y, bounds.width, bounds.height, null, 0, bounds.width);
	}

	@Test
	public void scaleBoundsAndDefaultsAreSupportedByRealConfigurationProxy()
	{
		ConfigManager configs = mock(ConfigManager.class);
		InterfaceLayoutConfig config = RealConfigProxy.create(InterfaceLayoutConfig.class, configs);
		assertFalse(config.menuOverlayButtons());
		assertEquals(100, config.menuGroupSize());
		assertFalse(config.menuKeepNativeIcons());
		Fixture f = new Fixture(0);
		when(f.config.menuGroupSize()).thenReturn(Integer.MAX_VALUE);
		assertEquals(66, f.overlay.scaled(33));
		when(f.config.menuGroupSize()).thenReturn(Integer.MIN_VALUE);
		assertEquals(8, f.overlay.scaled(33));
		when(f.config.menuGroupSize()).thenReturn(80);
		assertEquals(26, f.overlay.scaled(33));
	}

	@Test
	public void nativeIconsShrinkBelowOneHundredAndStayCentredWhenButtonsGrow()
	{
		int[] percentages = { 25, 50, 90, 100, 125, 150, 200 };
		int[] widths = { 6, 12, 20, 23, 23, 23, 23 };
		int[] heights = { 6, 13, 23, 26, 26, 26, 26 };
		for (int mode = 0; mode < 3; mode++)
		{
			Fixture f = new Fixture(mode);
			when(f.config.menuKeepNativeIcons()).thenReturn(true);
			f.widgetOverrides.put(f.icons[3].getId(), pixels(Color.RED));
			for (int p = 0; p < percentages.length; p++)
			{
				f.controller.restoreBackgrounds();
				f.states.restore();
				clearInvocations(f.icons[3]);
				when(f.config.menuGroupSize()).thenReturn(percentages[p]);
				f.apply();
				Rectangle button = f.controller.stones().get(3);
				Rectangle icon = colouredBounds(f.render(), button, Color.RED);
				assertEquals(widths[p], icon.width);
				assertEquals(heights[p], icon.height);
				assertTrue(Math.abs(button.getCenterX() - icon.getCenterX()) <= 0.5);
				assertTrue(Math.abs(button.getCenterY() - icon.getCenterY()) <= 0.5);
				assertTrue(button.contains(icon));
				verify(f.icons[3], never()).setOriginalWidth(anyInt());
				verify(f.icons[3], never()).setOriginalHeight(anyInt());
			}
			verifyNoInteractions(f.configs);
		}
	}

	@Test
	public void nativeIconToggleAndPackReloadKeepButtonBoundsAndClickArea()
	{
		Fixture f = new Fixture(2);
		f.apply();
		Rectangle button = new Rectangle(f.controller.stones().get(3));
		f.widgetOverrides.put(f.icons[3].getId(), pixels(Color.RED));
		assertEquals(46, colouredBounds(f.render(), button, Color.RED).width);
		when(f.config.menuKeepNativeIcons()).thenReturn(true);
		assertEquals(23, colouredBounds(f.render(), button, Color.RED).width);
		f.widgetOverrides.put(f.icons[3].getId(), pixels(Color.BLUE));
		assertEquals(23, colouredBounds(f.render(), button, Color.BLUE).width);
		assertEquals(button, f.controller.stones().get(3));

		when(f.client.getMouseCanvasPosition()).thenReturn(new Point(button.x + 1, button.y + 1));
		f.overlay.onPostMenuSort(new PostMenuSort());
		assertEquals("Tab 3", f.entries.get(f.entries.size() - 1).getOption());
		when(f.client.getMouseCanvasPosition()).thenReturn(null);
		when(f.config.menuKeepNativeIcons()).thenReturn(false);
		assertEquals(46, colouredBounds(f.render(), button, Color.BLUE).width);
		verifyNoInteractions(f.configs);
	}

	@Test
	public void centredIconsPreserveIncomingGraphicsTransformAndClip()
	{
		Fixture f = new Fixture(1);
		when(f.config.menuKeepNativeIcons()).thenReturn(true);
		f.widgetOverrides.put(f.icons[3].getId(), pixels(Color.RED));
		f.apply();
		Rectangle button = f.controller.stones().get(3);
		BufferedImage image = new BufferedImage(3200, 2000, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		graphics.scale(2, 2);
		graphics.clip(button);
		java.awt.geom.AffineTransform transform = graphics.getTransform();
		Rectangle clip = graphics.getClipBounds();
		f.overlay.render(graphics);
		assertEquals(transform, graphics.getTransform());
		assertEquals(clip, graphics.getClipBounds());
		graphics.dispose();
		Rectangle scaledButton = new Rectangle(button.x * 2, button.y * 2, button.width * 2, button.height * 2);
		Rectangle icon = colouredBounds(image, scaledButton, Color.RED);
		assertEquals(46, icon.width);
		assertEquals(52, icon.height);
		assertTrue(Math.abs(scaledButton.getCenterX() - icon.getCenterX()) <= 1);
		assertEquals(0, image.getRGB(scaledButton.x - 1, scaledButton.y));
	}

	private static Rectangle colouredBounds(BufferedImage image, Rectangle area, Color color)
	{
		Rectangle result = null;
		for (int y = area.y; y < area.y + area.height; y++)
			for (int x = area.x; x < area.x + area.width; x++)
				if (image.getRGB(x, y) == color.getRGB())
				{
					Rectangle pixel = new Rectangle(x, y, 1, 1);
					result = result == null ? pixel : result.union(pixel);
				}
		assertNotNull("Expected icon pixels", result);
		return result;
	}

	@Test
	public void unavailableSpritesLeaveNativeButtonsVisible()
	{
		Fixture f = new Fixture(0);
		when(f.client.getSprites(any(), anyInt(), eq(0))).thenReturn(null);
		f.apply();
		assertFalse(f.overlay.active());
		assertFalse(f.icons[3].isSelfHidden());
		assertEquals(33, f.controller.stones().get(3).width);
	}

	@Test
	public void hiddenStonesProtectAdjacentRowsAndOuterEdgesAcrossModesAndSizes()
	{
		for (int mode = 0; mode < 3; mode++)
			for (boolean overlay : new boolean[] { false, true })
				for (int scale : overlay ? new int[] { 50, 100, 200 } : new int[] { 100 })
				{
					Fixture f = new Fixture(mode);
					arrangeGapRows(f, mode, overlay, scale);
					Rectangle top = f.controller.groups().get(0), bottom = f.controller.groups().get(1);
					assertEquals(12, f.controller.stones().size());
					assertTrue(f.controller.isBlockedGap(new java.awt.Point(top.x + 10, top.y + top.height + 3)));
					assertTrue(f.controller.isBlockedGap(new java.awt.Point(top.x + top.width + 4, top.y + 10)));
					assertTrue(f.controller.isBlockedGap(new java.awt.Point(top.x - 4, top.y + 10)));
					assertTrue(
							f.controller.isBlockedGap(new java.awt.Point(bottom.x + 10, bottom.y + bottom.height + 4)));
					assertFalse(f.controller.isBlockedGap(new java.awt.Point(top.x + top.width + 20, top.y + 10)));
					for (Rectangle stone : f.controller.stones().values())
					{
						assertFalse(f.controller.isBlockedGap(stone.getLocation()));
						assertFalse(f.controller.isBlockedGap(
								new java.awt.Point(stone.x + stone.width - 1, stone.y + stone.height - 1)));
					}
					when(f.config.allowClicksThroughGaps()).thenReturn(true);
					assertFalse(f.controller.isBlockedGap(new java.awt.Point(top.x + top.width + 4, top.y + 10)));
				}
	}

	@Test
	public void outerGapProtectionClearsWhenHiddenResetOrTemporarilyRestored()
	{
		for (int state = 0; state < 3; state++)
		{
			Fixture f = new Fixture(2);
			arrangeGapRows(f, 2, true, 100);
			Rectangle top = f.controller.groups().get(0);
			java.awt.Point edge = new java.awt.Point(top.x - 4, top.y + 10);
			assertTrue(f.controller.isBlockedGap(edge));
			if (state == 0)
			{
				when(f.config.menuLayout()).thenReturn(MenuStoneController.Layout.HIDDEN);
				f.states.restore();
				f.apply();
			}
			if (state == 1)
				f.controller.resetSession();
			if (state == 2)
			{
				f.controller.toggleShown();
				f.states.restore();
				f.apply();
			}
			assertFalse(f.controller.isBlockedGap(edge));
		}
	}

	@Test
	public void distantRowsDoNotBlockTheWorldBetweenThemAndOverlappingButtonsStayClickable()
	{
		Fixture f = new Fixture(2);
		arrangeGapRows(f, 2, true, 100);
		when(f.configs.getConfiguration(eq("interfacelayout"), eq("menuGroupPosition_modern_overlay_1"),
				eq(java.awt.Point.class))).thenReturn(new java.awt.Point(300, 400));
		f.states.restore();
		f.apply();
		assertFalse(f.controller.isBlockedGap(new java.awt.Point(310, 250)));
		when(f.configs.getConfiguration(eq("interfacelayout"), eq("menuGroupPosition_modern_overlay_1"),
				eq(java.awt.Point.class))).thenReturn(new java.awt.Point(300, 135));
		f.states.restore();
		f.apply();
		assertFalse(f.controller.isBlockedGap(new java.awt.Point(310, 138)));
	}

	@Test
	public void bankAndPinKeepInputEvenWhenOnlyOverlappingTheOuterPadding()
	{
		for (int mode = 0; mode < 3; mode++)
			for (boolean overlay : new boolean[] { false, true })
				for (int id : new int[] { InterfaceID.Bankmain.UNIVERSE, InterfaceID.BankpinKeypad.UNIVERSE })
				{
					Fixture f = new Fixture(mode);
					arrangeGapRows(f, mode, overlay, 100);
					Rectangle top = f.controller.groups().get(0);
					java.awt.Point edge = new java.awt.Point(top.x - 4, top.y + 10);
					assertTrue(f.controller.isBlockedGap(edge));
					Widget window = f.widget(id, top.x - 6, top.y, 5, top.height);
					f.states.restore();
					f.apply();
					assertFalse(f.controller.isBlockedGap(edge));
					assertEquals(12, f.controller.stones().size());
					window.setHidden(true);
					f.states.restore();
					f.apply();
					assertTrue(f.controller.isBlockedGap(edge));
				}
	}

	@Test
	public void movingRowsClearsOldEdgeProtection()
	{
		Fixture f = new Fixture(2);
		arrangeGapRows(f, 2, true, 100);
		java.awt.Point old = new java.awt.Point(296, 110);
		assertTrue(f.controller.isBlockedGap(old));
		when(f.configs.getConfiguration(eq("interfacelayout"), eq("menuPosition_modern_overlay"),
				eq(java.awt.Point.class))).thenReturn(new java.awt.Point(800, 100));
		f.states.restore();
		f.apply();
		assertFalse(f.controller.isBlockedGap(old));
		assertTrue(f.controller.isBlockedGap(new java.awt.Point(796, 110)));
	}

	@Test
	public void nativeRowsAndVerticalLayoutsProtectOnlyTheirCurrentVisibleStones()
	{
		for (int mode = 0; mode < 3; mode++)
			for (boolean overlay : new boolean[] { false, true })
				for (MenuStoneController.Layout layout : new MenuStoneController.Layout[] {
						MenuStoneController.Layout.VANILLA_HORIZONTAL, MenuStoneController.Layout.VERTICAL_LEFT,
						MenuStoneController.Layout.VERTICAL_RIGHT })
				{
					Fixture f = new Fixture(mode);
					arrangeGapRows(f, mode, overlay, 100);
					when(f.config.menuLayout()).thenReturn(layout);
					when(f.configs.getConfiguration(eq("interfacelayout"), startsWith("menuHorizontal_"),
							eq(Boolean.class))).thenReturn(false);
					f.states.restore();
					f.apply();
					Rectangle bar = f.controller.groups().get(0);
					assertTrue(f.controller.isBlockedGap(new java.awt.Point(bar.x + bar.width + 4, bar.y + 10)));
					assertFalse(f.controller.isBlockedGap(new java.awt.Point(bar.x + bar.width + 20, bar.y + 10)));
					for (Rectangle stone : f.controller.stones().values())
						assertFalse(f.controller.isBlockedGap(new java.awt.Point(stone.x + 1, stone.y + 1)));
				}
	}

	private static void arrangeGapRows(Fixture f, int mode, boolean overlay, int scale)
	{
		when(f.config.menuOverlayButtons()).thenReturn(overlay);
		when(f.config.menuGroupSize()).thenReturn(scale);
		when(f.config.menuLayout()).thenReturn(MenuStoneController.Layout.FREE_POSITION);
		when(f.config.hiddenStones()).thenReturn((1 << 2) | (1 << 8));
		when(f.config.allowClicksThroughGaps()).thenReturn(false);
		String key = new String[] { "fixed", "classic", "modern" }[mode] + (overlay ? "_overlay" : "");
		when(f.configs.getConfiguration(eq("interfacelayout"), eq("menuSeparateRows_" + key), eq(Boolean.class)))
				.thenReturn(true);
		for (int i = 0; i < 14; i++)
			when(f.configs.getConfiguration(eq("interfacelayout"), eq("menuGroup_" + key + "_" + i), eq(Integer.class)))
					.thenReturn(i / 7);
		when(f.configs.getConfiguration(eq("interfacelayout"), eq("menuGroupPosition_" + key + "_1"),
				eq(java.awt.Point.class)))
						.thenReturn(new java.awt.Point(300, 106 + (int) Math.round(36 * scale / 100.0)));
		f.states.restore();
		f.apply();
		assertEquals(overlay, f.overlay.active());
	}

	private static SpritePixels pixels(Color color)
	{
		BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = image.createGraphics();
		g.setColor(color);
		g.fillRect(0, 0, 16, 16);
		g.dispose();
		SpritePixels pixels = mock(SpritePixels.class);
		when(pixels.toBufferedImage()).thenReturn(image);
		return pixels;
	}

	@Test
	public void levelUpHighlightFollowsOverlayLayoutAndBankOcclusionInAllGameframes()
	{
		for (int mode = 0; mode < 3; mode++)
		{
			Fixture f = new Fixture(mode);
			int containerId = mode == 0 ? InterfaceID.Toplevel.UI_HIGHLIGHTS
					: mode == 1 ? InterfaceID.ToplevelOsrsStretch.UI_HIGHLIGHTS : InterfaceID.ToplevelPreEoc.UI_HIGHLIGHTS;
			Widget container = f.widget(containerId, 0, 0, 1000, 700);
			Widget halo = f.widget(containerId, 34, 1, 31, 34);
			when(f.client.getWidget(containerId)).thenReturn(container);
			when(container.getChild(2)).thenReturn(halo);
			when(halo.getIndex()).thenReturn(2);
			when(halo.getParent()).thenReturn(container);
			when(halo.setWidthMode(anyInt())).thenReturn(halo);
			when(halo.setHeightMode(anyInt())).thenReturn(halo);
			doAnswer(i -> { when(halo.getWidth()).thenReturn(i.getArgument(0)); return halo; }).when(halo).setOriginalWidth(anyInt());
			doAnswer(i -> { when(halo.getHeight()).thenReturn(i.getArgument(0)); return halo; }).when(halo).setOriginalHeight(anyInt());
			when(f.icons[1].getIndex()).thenReturn(-1);
			when(f.client.getScriptActiveWidget()).thenReturn(halo);
			when(f.client.getScriptDotWidget()).thenReturn(f.icons[1]);
			f.highlights.onScriptPostFired(new net.runelite.api.events.ScriptPostFired(8475));
			f.apply();
			Rectangle button = f.controller.stones().get(1);
			assertTrue(com.interfacelayout.util.WidgetGeometry.bounds(halo).contains(button));
			assertFalse(halo.isSelfHidden());
			verify(halo, never()).setOpacity(anyInt());
			f.hover(1);
			f.overlay.onPostMenuSort(new PostMenuSort());
			assertTrue(f.entries.stream().anyMatch(e -> e.getType() == MenuAction.CC_OP
					&& e.getParam1() == f.stones[1].getId()));
			f.controller.restoreBackgrounds();
			f.states.restore();
			Widget bank = WidgetGeometryTest.widget(button.x, button.y, button.width, button.height);
			when(f.client.getWidget(InterfaceID.Bankmain.UNIVERSE)).thenReturn(bank);
			f.apply();
			assertTrue(halo.isSelfHidden());
			f.controller.restoreBackgrounds();
			f.states.restore();
			when(f.client.getWidget(InterfaceID.Bankmain.UNIVERSE)).thenReturn(null);
			when(f.config.hideSkillsStone()).thenReturn(true);
			f.apply();
			assertTrue(halo.isSelfHidden());
			f.controller.restoreBackgrounds();
			f.states.restore();
			f.controller.resetSession();
			assertFalse(halo.isSelfHidden());
			verify(f.client, never()).runScript(anyInt(), any());
			verifyNoInteractions(f.configs);
		}
	}

	private static final class Fixture
	{
		final Client client = mock(Client.class);
		final InterfaceLayoutConfig config = mock(InterfaceLayoutConfig.class, CALLS_REAL_METHODS);
		final ConfigManager configs = mock(ConfigManager.class);
		final WidgetStateStore states = new WidgetStateStore();
		final EventBus events = mock(EventBus.class);
		final MenuButtonOverlay overlay;
		final MenuStoneController controller;
		final com.interfacelayout.layout.menu.MenuTabHighlights highlights;
		final Widget[] stones = new Widget[14], icons = new Widget[14];
		final Map<Integer, SpritePixels> spriteOverrides = new HashMap<>(), widgetOverrides = new HashMap<>();
		final List<MenuEntry> entries = new ArrayList<>();
		final int root;

		Fixture(int mode)
		{
			int[][] registry = mode == 0 ? MenuStoneRegistry.FIXED
					: mode == 1 ? MenuStoneRegistry.CLASSIC : MenuStoneRegistry.MODERN;
			root = registry[0][0] >>> 16;
			when(client.getTopLevelInterfaceId()).thenReturn(root);
			when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
			when(client.getCanvasWidth()).thenReturn(1600);
			when(client.getCanvasHeight()).thenReturn(1000);
			when(client.getSpriteOverrides()).thenReturn(spriteOverrides);
			when(client.getWidgetSpriteOverrides()).thenReturn(widgetOverrides);
			SpritePixels original = pixels(Color.WHITE);
			when(client.getSprites(any(), anyInt(), eq(0))).thenReturn(new SpritePixels[] { original });
			when(config.menuOverlayButtons()).thenReturn(true);
			when(config.menuGroupSize()).thenReturn(200);
			when(config.menuLayout()).thenReturn(MenuStoneController.Layout.VERTICAL_LEFT);
			when(config.restoreLogoutTab()).thenReturn(true);
			when(configs.getConfiguration(eq("interfacelayout"), startsWith("menuHorizontal_"), eq(Boolean.class)))
					.thenReturn(true);
			when(configs.getConfiguration(eq("interfacelayout"), startsWith("menuPosition_"), eq(java.awt.Point.class)))
					.thenReturn(new java.awt.Point(300, 100));
			OrbController orbs = mock(OrbController.class);
			when(orbs.isLoggedIn()).thenReturn(true);
			when(orbs.isFixedMode()).thenReturn(mode == 0);
			when(orbs.isClassicResizable()).thenReturn(mode == 1);
			for (int i = 0; i < 14; i++)
			{
				stones[i] = widget(registry[i][0], i % 7 * 33, i / 7 * 40, 33, 36);
				icons[i] = widget(registry[i][1], i % 7 * 33 + 5, i / 7 * 40 + 5, 23, 26);
				when(stones[i].getActions()).thenReturn(new String[] { "Tab " + i });
				when(stones[i].getOnOpListener()).thenReturn(new Object[] { 914 });
			}
			int[] rowIds = mode == 0
					? new int[] { InterfaceID.Toplevel.SIDE_TOP_CONTAINER_GRAPHIC0,
							InterfaceID.Toplevel.SIDE_BOTTOM_CONTAINER_GRAPHIC0 }
					: mode == 1
							? new int[] { InterfaceID.ToplevelOsrsStretch.SIDE_MENU_GRAPHIC5,
									InterfaceID.ToplevelOsrsStretch.SIDE_MENU_GRAPHIC3 }
							: new int[] { InterfaceID.ToplevelPreEoc.SIDE_MOVABLE_BACKGROUND,
									InterfaceID.ToplevelPreEoc.SIDE_STATIC_BACKGROUND };
			for (int i = 0; i < 2; i++)
				widget(rowIds[i], 0, i * 40, 231, 36);
			Menu menu = mock(Menu.class);
			when(client.getMenu()).thenReturn(menu);
			when(menu.getMenuEntries()).thenAnswer(inv -> entries.toArray(new MenuEntry[0]));
			doAnswer(inv ->
			{
				entries.remove(inv.getArgument(0));
				return null;
			}).when(menu).removeMenuEntry(any());
			when(menu.createMenuEntry(anyInt())).thenAnswer(inv ->
			{
				MenuEntry e = entry();
				entries.add(e);
				return e;
			});
			entries.add(entry().setType(MenuAction.CANCEL));
			entries.add(entry().setType(MenuAction.WALK));
			Injector injector = Guice.createInjector(new AbstractModule()
			{
				@Override
				protected void configure()
				{
					bind(Client.class).toInstance(client);
					bind(InterfaceLayoutConfig.class).toInstance(config);
					bind(com.interfacelayout.layout.menu.MenuIconCache.class)
							.toInstance(new com.interfacelayout.layout.menu.MenuIconCache(Runnable::run));
					bind(ConfigManager.class).toInstance(configs);
					bind(OrbController.class).toProvider(() -> orbs);
					bind(WidgetStateStore.class).toInstance(states);
					bind(EventBus.class).toInstance(events);
					com.interfacelayout.layout.menu.MenuStoneBackgrounds backgrounds = mock(
							com.interfacelayout.layout.menu.MenuStoneBackgrounds.class);
					when(backgrounds.isNativeRowVisible(anyBoolean())).thenReturn(true);
					when(backgrounds.isNativeRowVisible(anyInt())).thenReturn(true);
					bind(com.interfacelayout.layout.menu.MenuStoneBackgrounds.class).toInstance(backgrounds);
				}
			});
			overlay = injector.getInstance(MenuButtonOverlay.class);
			controller = injector.getInstance(MenuStoneController.class);
			highlights = injector.getInstance(com.interfacelayout.layout.menu.MenuTabHighlights.class);
		}

		Widget widget(int id, int x, int y, int w, int h)
		{
			Widget widget = WidgetGeometryTest.widget(x, y, w, h);
			when(widget.getId()).thenReturn(id);
			when(widget.getSpriteId()).thenReturn(id & 65535);
			boolean[] hidden = { false };
			when(widget.isSelfHidden()).thenAnswer(inv -> hidden[0]);
			when(widget.isHidden()).thenAnswer(inv -> hidden[0]);
			doAnswer(inv ->
			{
				hidden[0] = inv.getArgument(0);
				return null;
			}).when(widget).setHidden(anyBoolean());
			when(client.getWidget(id)).thenReturn(widget);
			return widget;
		}

		MenuEntry entry()
		{
			MenuEntry e = mock(MenuEntry.class, RETURNS_SELF);
			doAnswer(inv ->
			{
				when(e.getType()).thenReturn(inv.getArgument(0));
				return e;
			}).when(e).setType(any());
			doAnswer(inv ->
			{
				when(e.getOption()).thenReturn(inv.getArgument(0));
				return e;
			}).when(e).setOption(any());
			doAnswer(inv ->
			{
				when(e.getIdentifier()).thenReturn(inv.getArgument(0));
				return e;
			}).when(e).setIdentifier(anyInt());
			doAnswer(inv ->
			{
				when(e.getParam0()).thenReturn(inv.getArgument(0));
				return e;
			}).when(e).setParam0(anyInt());
			doAnswer(inv ->
			{
				when(e.getParam1()).thenReturn(inv.getArgument(0));
				return e;
			}).when(e).setParam1(anyInt());
			when(e.getWidget()).thenAnswer(inv -> client.getWidget(e.getParam1()));
			return e;
		}

		void apply()
		{
			controller.apply();
			clearInvocations(configs);
		}

		void hover(int i)
		{
			Rectangle b = controller.stones().get(i);
			when(client.getMouseCanvasPosition()).thenReturn(new Point(b.x + b.width / 2, b.y + b.height / 2));
		}

		int renderIcon(int i)
		{
			BufferedImage image = render();
			Rectangle bounds = controller.stones().get(i);
			return image.getRGB(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2);
		}

		BufferedImage render()
		{
			BufferedImage image = new BufferedImage(1600, 1000, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = image.createGraphics();
			overlay.render(g);
			g.dispose();
			return image;
		}
	}
}
