package com.interfacelayout.layout.menu;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.interfacelayout.util.WidgetGeometry;
import java.awt.Rectangle;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.eventbus.EventBus;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class MenuTabHighlightsTest
{
	@Test
	public void nativeTabFlashFollowsMovementInEveryGameframeAndRestores()
	{
		for (int mode = 0; mode < 3; mode++)
		{
			Fixture f = new Fixture(mode);
			f.capture();
			f.target.setForcedPosition(100, 200);
			f.highlights.apply(Map.of(1, new Rectangle(95, 195, 33, 36)), false);
			assertEquals(new Rectangle(96, 196, 31, 34), WidgetGeometry.bounds(f.halo));
			f.highlights.restore();
			assertEquals(f.original, WidgetGeometry.bounds(f.halo));
		}
	}

	@Test
	public void overlayFlashSurroundsTheWholeButtonAtEveryScaleIncludingScreenEdges()
	{
		for (int mode = 0; mode < 3; mode++)
			for (int percent : new int[] { 25, 50, 80, 100, 150, 200 })
			{
				Fixture f = new Fixture(mode);
				f.capture();
				f.target.setHidden(true);
				Rectangle tab = new Rectangle(0, 0, Math.round(33 * percent / 100f), Math.round(36 * percent / 100f));
				f.highlights.apply(Map.of(1, tab), true);
				Rectangle halo = WidgetGeometry.bounds(f.halo);
				assertTrue(halo.contains(tab));
				assertTrue(halo.x < tab.x && halo.y < tab.y);
				assertFalse(f.halo.isSelfHidden());
				f.highlights.restore();
				assertEquals(f.original, WidgetGeometry.bounds(f.halo));
				verify(f.halo, atLeastOnce()).revalidateScroll();
			}
	}

	@Test
	public void hiddenAndCoveredTabsHideOnlyTheirOwnFlashAndRestoreNativeVisibility()
	{
		Fixture f = new Fixture(1);
		f.capture();
		f.highlights.apply(Map.of(), true);
		assertTrue(f.halo.isSelfHidden());
		f.highlights.restore();
		assertFalse(f.halo.isSelfHidden());
		f.halo.setHidden(true);
		f.capture();
		f.highlights.apply(Map.of(1, new Rectangle(100, 100, 33, 36)), true);
		assertTrue(f.halo.isSelfHidden());
		f.highlights.restore();
		assertTrue(f.halo.isSelfHidden());
		verify(f.container, never()).setHidden(anyBoolean());
	}

	@Test
	public void nativePulseColourOpacityAndActionsAreNotReplaced()
	{
		Fixture f = new Fixture(1);
		f.capture();
		for (int alpha : new int[] { 0, 50, 180, 255, 180, 50, 0 })
		{
			when(f.halo.getOpacity()).thenReturn(alpha);
			f.highlights.apply(Map.of(1, new Rectangle(100, 200, 66, 72)), true);
			assertEquals(alpha, f.halo.getOpacity());
			f.highlights.restore();
			assertEquals(alpha, f.halo.getOpacity());
		}
		verify(f.halo, never()).setOpacity(anyInt());
		verify(f.halo, never()).setTextColor(anyInt());
		verify(f.halo, never()).setAction(anyInt(), anyString());
		verify(f.client, never()).setVarbit(anyInt(), anyInt());
		verify(f.client, never()).runScript(anyInt(), any());
	}

	@Test
	public void acknowledgedOrRebuiltHighlightsCannotReappear()
	{
		Fixture f = new Fixture(1);
		f.capture();
		when(f.container.getChild(2)).thenReturn(null);
		clearInvocations(f.halo);
		f.highlights.apply(Map.of(1, new Rectangle(100, 100, 33, 36)), true);
		verify(f.halo, never()).setForcedPosition(anyInt(), anyInt());
		when(f.container.getChild(2)).thenReturn(f.halo);
		f.highlights.apply(Map.of(1, new Rectangle(100, 100, 33, 36)), true);
		verify(f.halo, never()).setForcedPosition(anyInt(), anyInt());
	}

	@Test
	public void logoutProfileAndGameframeChangesDiscardOldAssociations()
	{
		for (int change = 0; change < 3; change++)
		{
			Fixture f = new Fixture(1);
			f.capture();
			if (change == 0)
			{
				GameStateChanged event = new GameStateChanged();
				event.setGameState(GameState.LOGIN_SCREEN);
				f.highlights.onGameStateChanged(event);
			}
			else if (change == 1)
				f.highlights.clear();
			else
				when(f.client.getTopLevelInterfaceId()).thenReturn(InterfaceID.TOPLEVEL);
			clearInvocations(f.halo);
			f.highlights.apply(Map.of(1, new Rectangle(100, 100, 33, 36)), true);
			verify(f.halo, never()).setForcedPosition(anyInt(), anyInt());
		}
	}

	@Test
	public void unrelatedWidgetsAndRetiredTargetsAreNotModified()
	{
		Fixture f = new Fixture(1);
		when(f.client.getScriptDotWidget()).thenReturn(f.container);
		f.highlights.onScriptPostFired(new ScriptPostFired(8475));
		f.highlights.apply(Map.of(1, new Rectangle(100, 100, 33, 36)), true);
		assertEquals(f.original, WidgetGeometry.bounds(f.halo));
		f.capture();
		when(f.client.getWidget(f.target.getId())).thenReturn(mock(Widget.class));
		f.highlights.apply(Map.of(), true);
		assertFalse(f.halo.isSelfHidden());
	}

	@Test
	public void nativeSizeUpdatesReplaceTheBaselineWithoutAccumulatingOffsets()
	{
		Fixture f = new Fixture(2);
		for (int frame = 0; frame < 20; frame++)
		{
			f.highlights.restore();
			f.capture();
			f.highlights.apply(Map.of(1, new Rectangle(100, 200, 46, 52)), true);
			assertEquals(new Rectangle(92, 192, 62, 68), WidgetGeometry.bounds(f.halo));
		}
		f.highlights.restore();
		assertEquals(f.original, WidgetGeometry.bounds(f.halo));
	}

	private static final class Fixture
	{
		final Client client = mock(Client.class);
		final Widget target, halo, container;
		final Rectangle original = new Rectangle(796, 496, 31, 34);
		final MenuTabHighlights highlights;

		Fixture(int mode)
		{
			int[][] registry = mode == 0 ? MenuStoneRegistry.FIXED : mode == 1 ? MenuStoneRegistry.CLASSIC : MenuStoneRegistry.MODERN;
			int id = mode == 0 ? InterfaceID.Toplevel.UI_HIGHLIGHTS : mode == 1
					? InterfaceID.ToplevelOsrsStretch.UI_HIGHLIGHTS : InterfaceID.ToplevelPreEoc.UI_HIGHLIGHTS;
			when(client.getTopLevelInterfaceId()).thenReturn(id >>> 16);
			target = widget(registry[1][1], -1, 800, 500, 23, 26);
			container = widget(id, -1, 0, 0, 1000, 700);
			halo = widget(id, 2, original.x, original.y, original.width, original.height);
			when(halo.getParent()).thenReturn(container);
			when(client.getWidget(id)).thenReturn(container);
			when(container.getChild(2)).thenReturn(halo);
			highlights = Guice.createInjector(new AbstractModule()
			{
				@Override
				protected void configure()
				{
					bind(Client.class).toInstance(client);
				}
			}).getInstance(MenuTabHighlights.class);
		}

		void capture()
		{
			when(client.getScriptActiveWidget()).thenReturn(halo);
			when(client.getScriptDotWidget()).thenReturn(target);
			EventBus bus = new EventBus();
			bus.register(highlights);
			bus.post(new ScriptPostFired(8475));
			bus.unregister(highlights);
		}

		Widget widget(int id, int index, int x, int y, int width, int height)
		{
			Widget widget = mock(Widget.class, RETURNS_SELF);
			int[] original = { x, y, width, height }, actual = original.clone(), forced = { -1, -1 };
			boolean[] hidden = { false };
			when(widget.getId()).thenReturn(id);
			when(widget.getIndex()).thenReturn(index);
			when(widget.getParent()).thenReturn(null);
			when(widget.getOriginalX()).thenAnswer(i -> original[0]);
			when(widget.getOriginalY()).thenAnswer(i -> original[1]);
			when(widget.getOriginalWidth()).thenAnswer(i -> original[2]);
			when(widget.getOriginalHeight()).thenAnswer(i -> original[3]);
			when(widget.getRelativeX()).thenAnswer(i -> actual[0]);
			when(widget.getRelativeY()).thenAnswer(i -> actual[1]);
			when(widget.getWidth()).thenAnswer(i -> actual[2]);
			when(widget.getHeight()).thenAnswer(i -> actual[3]);
			doAnswer(i -> { original[0] = i.getArgument(0); return widget; }).when(widget).setOriginalX(anyInt());
			doAnswer(i -> { original[1] = i.getArgument(0); return widget; }).when(widget).setOriginalY(anyInt());
			doAnswer(i -> { original[2] = i.getArgument(0); return widget; }).when(widget).setOriginalWidth(anyInt());
			doAnswer(i -> { original[3] = i.getArgument(0); return widget; }).when(widget).setOriginalHeight(anyInt());
			doAnswer(i -> {
				forced[0] = i.getArgument(0); forced[1] = i.getArgument(1);
				actual[0] = forced[0] >= 0 ? forced[0] : original[0];
				actual[1] = forced[1] >= 0 ? forced[1] : original[1];
				return null;
			}).when(widget).setForcedPosition(anyInt(), anyInt());
			Runnable validate = () -> {
				actual[0] = forced[0] >= 0 ? forced[0] : original[0];
				actual[1] = forced[1] >= 0 ? forced[1] : original[1];
				actual[2] = original[2]; actual[3] = original[3];
			};
			doAnswer(i -> { validate.run(); return null; }).when(widget).revalidate();
			doAnswer(i -> { validate.run(); return null; }).when(widget).revalidateScroll();
			when(widget.isSelfHidden()).thenAnswer(i -> hidden[0]);
			doAnswer(i -> { hidden[0] = i.getArgument(0); return null; }).when(widget).setHidden(anyBoolean());
			when(client.getWidget(id)).thenReturn(widget);
			return widget;
		}
	}
}
