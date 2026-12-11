package com.interfacelayout.layout.orbs;

import com.interfacelayout.InterfaceLayoutConfig;
import com.interfacelayout.util.WidgetBoundsExpander;
import com.interfacelayout.util.WidgetGeometry;
import com.interfacelayout.util.WidgetStateStore;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.SpritePixels;
import net.runelite.api.widgets.Widget;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MinimapViewportTest
{
	@Test
	public void shapeAndSizeUseDistinctMasksWithoutReplacingResourcePackSprites()
	{
		for (boolean classic : new boolean[] { false, true })
		{
			MinimapViewport viewport = viewport(classic);
			Widget map = viewport.client.getWidget(classic ? OrbConstants.Widgets.Classic.MINIMAP_MASK
					: OrbConstants.Widgets.Modern.MINIMAP_MASK);
			Rectangle original = WidgetGeometry.bounds(map);
			Map<Integer, SpritePixels> overrides = viewport.client.getSpriteOverrides();
			SpritePixels pack = mock(SpritePixels.class);
			overrides.put(1178, pack);
			Map<Integer, Dimension> seen = new HashMap<>();
			for (InterfaceLayoutConfig.MinimapShape shape : InterfaceLayoutConfig.MinimapShape.values())
				for (int scale : new int[] { 75, 125, 150, 125 })
				{
					when(viewport.config.minimapShape()).thenReturn(shape);
					when(viewport.config.minimapSize()).thenReturn(scale);
					viewport.apply();
					assertTrue(viewport.isApplied());
					Dimension dimensions = MinimapViewport.size(shape, scale);
					assertEquals(dimensions, WidgetGeometry.bounds(map).getSize());
					assertEquals(original.x + original.width, map.getRelativeX() + map.getWidth());
					int id = map.getSpriteId();
					assertNotEquals(1178, id);
					Dimension prior = seen.put(id, dimensions);
					if (prior != null) assertEquals(prior, dimensions);
					SpritePixels mask = overrides.get(id);
					assertEquals(dimensions.width, mask.getWidth());
					assertEquals(dimensions.height, mask.getHeight());
					assertEquals(0, mask.getPixels()[dimensions.width * (dimensions.height / 2) + dimensions.width / 2]);
					assertEquals(shape == InterfaceLayoutConfig.MinimapShape.SQUARE ? 0 : 1, mask.getPixels()[0]);
					assertSame(pack, overrides.get(1178));
					assertEquals("Only one generated sprite should remain registered", 2, overrides.size());
					assertSame(mask, viewport.client.getWidgetSpriteOverrides().get(map.getId()));
					assertEquals(id, map.getBorderType());
					viewport.restore();
					assertEquals(0, map.getBorderType());
					assertTrue(viewport.client.getWidgetSpriteOverrides().isEmpty());
					viewport.states.restore();
					assertEquals(original, WidgetGeometry.bounds(map));
					assertEquals(1178, map.getSpriteId());
				}
			viewport.stop();
			assertEquals(Map.of(1178, pack), overrides);
		}
	}

	@Test
	public void defaultsAndReturningToNormalLeaveNativeMapUntouched()
	{
		MinimapViewport viewport = viewport(false);
		Widget map = viewport.client.getWidget(OrbConstants.Widgets.Modern.MINIMAP_MASK);
		viewport.apply();
		assertFalse(viewport.isApplied());
		verify(map, never()).setSpriteId(anyInt());
		when(viewport.config.minimapShape()).thenReturn(InterfaceLayoutConfig.MinimapShape.SQUARE);
		viewport.apply();
		assertEquals(new Dimension(204, 144), WidgetGeometry.bounds(map).getSize());
		viewport.states.restore();
		when(viewport.config.minimapShape()).thenReturn(InterfaceLayoutConfig.MinimapShape.ROUND);
		viewport.apply();
		assertFalse(viewport.isApplied());
		assertEquals(152, map.getWidth());
		assertEquals(1178, map.getSpriteId());
		assertTrue(viewport.client.getSpriteOverrides().isEmpty());
	}

	@Test
	public void respectsHiddenFixedSmallAndExternallyOverriddenMaps()
	{
		MinimapViewport viewport = viewport(false);
		when(viewport.config.minimapShape()).thenReturn(InterfaceLayoutConfig.MinimapShape.SQUARE);
		Widget map = viewport.client.getWidget(OrbConstants.Widgets.Modern.MINIMAP_MASK);
		map.setHidden(true);
		viewport.apply();
		assertFalse(viewport.isApplied());
		map.setHidden(false);
		when(viewport.manager.isFixedMode()).thenReturn(true);
		viewport.apply();
		assertFalse(viewport.isApplied());
		when(viewport.manager.isFixedMode()).thenReturn(false);
		when(viewport.client.getCanvasWidth()).thenReturn(100);
		viewport.apply();
		assertFalse(viewport.isApplied());
		when(viewport.client.getCanvasWidth()).thenReturn(1000);
		SpritePixels other = mock(SpritePixels.class);
		viewport.client.getWidgetSpriteOverrides().put(map.getId(), other);
		viewport.apply();
		assertFalse(viewport.isApplied());
		assertSame(other, viewport.client.getWidgetSpriteOverrides().get(map.getId()));
		verify(map, never()).setSpriteId(anyInt());
	}

	@Test
	public void frameToggleKeepsTheRimInsideTheViewportAndRespectsBankOcclusion()
	{
		MinimapViewport viewport = viewport(false);
		Widget map = viewport.client.getWidget(OrbConstants.Widgets.Modern.MINIMAP_MASK);
		map.setOriginalX(50); map.setOriginalY(50); map.setOriginalWidth(204); map.setOriginalHeight(144);
		Widget nativeFrame = widget(viewport.client, OrbConstants.Widgets.Modern.MINIMAP, 20, 20, 182, 166);
		CircularMinimapFrame frame = new CircularMinimapFrame();
		frame.refresh(viewport.client, viewport.manager, true, true, true);
		assertTrue(nativeFrame.isHidden());
		BufferedImage image = render(frame);
		assertEquals(0, image.getRGB(46, 46));
		assertEquals(0, image.getRGB(257, 197));
		assertNotEquals(0, image.getRGB(50, 50));
		assertNotEquals(0, image.getRGB(253, 193));
		assertEquals(0, image.getRGB(54, 54));
		assertEquals(0, image.getRGB(150, 120));
		frame.restore(viewport.client);
		frame.refresh(viewport.client, viewport.manager, false, false, false);
		assertTrue(nativeFrame.isHidden());
		assertFalse(map.isHidden());
		assertEquals(0, pixels(render(frame)));
		frame.restore(viewport.client);
		assertFalse(nativeFrame.isHidden());
		widget(viewport.client, net.runelite.api.gameval.InterfaceID.Bankmain.UNIVERSE, 200, 60, 400, 400);
		frame.refresh(viewport.client, viewport.manager, true, true, true);
		assertTrue(map.isHidden());
		assertEquals(0, pixels(render(frame)));
	}

	@Test
	public void releasesOnlyItsOwnMaskAndRestoresTheNativeBorder()
	{
		MinimapViewport viewport = viewport(false);
		Widget map = viewport.client.getWidget(OrbConstants.Widgets.Modern.MINIMAP_MASK);
		map.setBorderType(2);
		when(viewport.config.minimapShape()).thenReturn(InterfaceLayoutConfig.MinimapShape.SQUARE);
		viewport.apply();
		assertSame(viewport.client.getSpriteOverrides().get(map.getSpriteId()),
				viewport.client.getWidgetSpriteOverrides().get(map.getId()));
		SpritePixels replacement = mock(SpritePixels.class);
		viewport.client.getWidgetSpriteOverrides().put(map.getId(), replacement);
		viewport.stop();
		assertSame(replacement, viewport.client.getWidgetSpriteOverrides().get(map.getId()));
		assertEquals(2, map.getBorderType());
		viewport.states.restore();
		viewport.apply();
		assertFalse(viewport.isApplied());
		assertSame(replacement, viewport.client.getWidgetSpriteOverrides().get(map.getId()));
	}

	private static int pixels(BufferedImage image)
	{
		int count = 0;
		for (int y = 0; y < image.getHeight(); y++)
			for (int x = 0; x < image.getWidth(); x++)
				if ((image.getRGB(x, y) >>> 24) != 0) count++;
		return count;
	}

	private static BufferedImage render(CircularMinimapFrame frame)
	{
		BufferedImage image = new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB);
		java.awt.Graphics2D graphics = image.createGraphics();
		frame.paint(graphics, new CircularOrbArtwork(), InterfaceLayoutConfig.OrbRim.DARK_GREY);
		graphics.dispose();
		return image;
	}

	private static MinimapViewport viewport(boolean classic)
	{
		MinimapViewport viewport = new MinimapViewport();
		viewport.client = mock(Client.class);
		viewport.manager = mock(OrbController.class);
		viewport.config = mock(InterfaceLayoutConfig.class, CALLS_REAL_METHODS);
		viewport.states = new WidgetStateStore();
		viewport.expander = mock(WidgetBoundsExpander.class);
		when(viewport.client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(viewport.client.getCanvasWidth()).thenReturn(1000);
		when(viewport.client.getCanvasHeight()).thenReturn(700);
		when(viewport.manager.isClassicResizable()).thenReturn(classic);
		when(viewport.client.getSpriteOverrides()).thenReturn(new HashMap<>());
		when(viewport.client.getWidgetSpriteOverrides()).thenReturn(new HashMap<>());
		when(viewport.client.createSpritePixels(any(int[].class), anyInt(), anyInt())).thenAnswer(i ->
		{
			SpritePixels sprite = mock(SpritePixels.class);
			when(sprite.getPixels()).thenReturn(i.getArgument(0));
			when(sprite.getWidth()).thenReturn(i.getArgument(1));
			when(sprite.getHeight()).thenReturn(i.getArgument(2));
			return sprite;
		});
		Widget map = widget(viewport.client, classic ? OrbConstants.Widgets.Classic.MINIMAP_MASK
				: OrbConstants.Widgets.Modern.MINIMAP_MASK, 800, 20, 152, 152);
		when(map.getContentType()).thenReturn(1338);
		return viewport;
	}

	static Widget widget(Client client, int id, int x, int y, int width, int height)
	{
		Widget widget = CircularOrbInputTest.widget(client, id, null, x, y, width, height);
		AtomicInteger sprite = new AtomicInteger(1178), fx = new AtomicInteger(-1), fy = new AtomicInteger(-1), border = new AtomicInteger();
		AtomicBoolean hidden = new AtomicBoolean();
		when(widget.getBorderType()).thenAnswer(i -> border.get());
		doAnswer(i -> { border.set(i.getArgument(0)); return null; }).when(widget).setBorderType(anyInt());
		when(widget.getSpriteId()).thenAnswer(i -> sprite.get());
		doAnswer(i -> { sprite.set(i.getArgument(0)); return widget; }).when(widget).setSpriteId(anyInt());
		when(widget.isHidden()).thenAnswer(i -> hidden.get());
		when(widget.isSelfHidden()).thenAnswer(i -> hidden.get());
		doAnswer(i -> { hidden.set(i.getArgument(0)); return widget; }).when(widget).setHidden(anyBoolean());
		when(widget.getRelativeX()).thenAnswer(i -> fx.get() < 0 ? widget.getOriginalX() : fx.get());
		when(widget.getRelativeY()).thenAnswer(i -> fy.get() < 0 ? widget.getOriginalY() : fy.get());
		doAnswer(i -> { fx.set(i.getArgument(0)); fy.set(i.getArgument(1)); return null; })
				.when(widget).setForcedPosition(anyInt(), anyInt());
		when(widget.getBounds()).thenAnswer(i -> WidgetGeometry.bounds(widget));
		return widget;
	}
}
