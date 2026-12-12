package com.interfacelayout.layout.menu;

import com.interfacelayout.util.WidgetGeometry;
import com.interfacelayout.util.WidgetStateStore;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public class MenuTabHighlights
{
	private static final int SET_SIZE_AND_POSITION = 8475;
	private static final int UPDATE_VISIBILITY = 8479;
	@Inject
	private Client client;
	private final WidgetStateStore states = new WidgetStateStore();
	private final Map<Widget, Highlight> highlights = new IdentityHashMap<>();
	private final Set<Widget> resized = Collections.newSetFromMap(new IdentityHashMap<>());

	public static boolean layoutScript(int id)
	{
		return id == SET_SIZE_AND_POSITION || id == UPDATE_VISIBILITY;
	}

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		if (event.getScriptId() != SET_SIZE_AND_POSITION)
			return;
		Widget widget = client.getScriptActiveWidget(), target = client.getScriptDotWidget();
		if (widget == null || target == null || !current(widget) || !current(target))
			return;
		int root = client.getTopLevelInterfaceId();
		int container = root == InterfaceID.TOPLEVEL ? InterfaceID.Toplevel.UI_HIGHLIGHTS
				: root == InterfaceID.TOPLEVEL_OSRS_STRETCH ? InterfaceID.ToplevelOsrsStretch.UI_HIGHLIGHTS
				: root == InterfaceID.TOPLEVEL_PRE_EOC ? InterfaceID.ToplevelPreEoc.UI_HIGHLIGHTS : -1;
		if (widget.getId() != container || target.getId() >>> 16 != root)
			return;
		int[][] registry = root == InterfaceID.TOPLEVEL ? MenuStoneRegistry.FIXED
				: root == InterfaceID.TOPLEVEL_OSRS_STRETCH ? MenuStoneRegistry.CLASSIC : MenuStoneRegistry.MODERN;
		for (int index = 0; index < registry.length; index++)
			if (target.getId() == registry[index][0] || target.getId() == registry[index][1])
			{
				Rectangle bounds = WidgetGeometry.bounds(target);
				if (bounds.width > 0 && bounds.height > 0)
					highlights.put(widget, new Highlight(target, index, bounds, WidgetGeometry.bounds(widget)));
				return;
			}
	}

	public void apply(Map<Integer, Rectangle> tabs, boolean overlay)
	{
		highlights.entrySet().removeIf(entry -> !current(entry.getKey()) || !current(entry.getValue().target)
				|| entry.getValue().target.getId() >>> 16 != client.getTopLevelInterfaceId());
		highlights.forEach((widget, highlight) ->
		{
			Rectangle tab = tabs.get(highlight.index);
			if (tab == null)
			{
				states.hide(widget, true);
				return;
			}
			Rectangle target = overlay ? tab : WidgetGeometry.bounds(highlight.target);
			double sx = (double) target.width / highlight.targetBounds.width;
			double sy = (double) target.height / highlight.targetBounds.height;
			Rectangle bounds = new Rectangle(
					target.x + (int) Math.round((highlight.bounds.x - highlight.targetBounds.x) * sx),
					target.y + (int) Math.round((highlight.bounds.y - highlight.targetBounds.y) * sy),
					Math.max(1, (int) Math.round(highlight.bounds.width * sx)),
					Math.max(1, (int) Math.round(highlight.bounds.height * sy)));
			if (bounds.equals(WidgetGeometry.bounds(widget)))
				return;
			states.capture(widget);
			if (bounds.width != widget.getWidth() || bounds.height != widget.getHeight())
			{
				widget.setWidthMode(0).setHeightMode(0).setOriginalWidth(bounds.width).setOriginalHeight(bounds.height);
				resized.add(widget);
			}
			Widget parent = widget.getParent();
			Point origin = parent == null ? new Point() : WidgetGeometry.location(parent);
			states.positionUnclipped(widget, bounds.x - origin.x + (parent == null ? 0 : parent.getScrollX()),
					bounds.y - origin.y + (parent == null ? 0 : parent.getScrollY()));
			widget.revalidateScroll();
		});
	}

	public void restore()
	{
		states.restore();
		resized.stream().filter(this::current).forEach(Widget::revalidateScroll);
		resized.clear();
	}

	public void clear()
	{
		highlights.clear();
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN)
			clear();
	}

	private boolean current(Widget widget)
	{
		Widget owner = client.getWidget(widget.getId());
		return (owner != null && widget.getIndex() >= 0 ? owner.getChild(widget.getIndex()) : owner) == widget;
	}

	private static final class Highlight
	{
		final Widget target;
		final int index;
		final Rectangle targetBounds, bounds;

		Highlight(Widget target, int index, Rectangle targetBounds, Rectangle bounds)
		{
			this.target = target;
			this.index = index;
			this.targetBounds = targetBounds;
			this.bounds = bounds;
		}
	}
}
