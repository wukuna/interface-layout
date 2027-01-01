package com.interfacelayout.anchors;

import java.awt.Dimension;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import static com.interfacelayout.anchors.AnchorLayout.*;

public final class AnchorGeometry
{
	public enum State
	{
		VISIBLE, OCCLUDED, HIDDEN, UNAVAILABLE, DISABLED, EMPTY;

		boolean positionable()
		{
			return this == VISIBLE || this == OCCLUDED || this == EMPTY;
		}
	}

	public static final class Target
	{
		public final String id, name, generation;
		public final Rectangle bounds;
		public final Rectangle limits;
		public final State state;
		public final boolean movable, resizable;

		public Target(String id, String name, Rectangle bounds, State state, boolean movable, boolean resizable)
		{
			this(id, name, bounds, state, movable, resizable, null);
		}

		public Target(String id, String name, Rectangle bounds, State state, boolean movable, boolean resizable,
				Rectangle limits)
		{
			this(id, name, bounds, state, movable, resizable, limits, "");
		}

		public Target(String id, String name, Rectangle bounds, State state, boolean movable, boolean resizable,
				Rectangle limits, String generation)
		{
			this.generation = generation;
			this.id = id;
			this.name = name;
			this.bounds = new Rectangle(bounds);
			this.state = state;
			this.movable = movable;
			this.resizable = resizable;
			this.limits = limits == null ? null : new Rectangle(limits);
		}

		@Override
		public String toString()
		{
			return name;
		}
	}

	public static final class Result
	{
		final PlayerAnchor player;
		public final Map<String, Rectangle> anchors = new LinkedHashMap<>();
		public final Map<String, Rectangle> targets = new LinkedHashMap<>();
		final List<String> temporary = new ArrayList<>();
		public final List<String> overflow = new ArrayList<>();

		public Result()
		{
			this(null);
		}

		Result(PlayerAnchor player)
		{
			this.player = player;
		}

		Rectangle reference(Anchor anchor, Map<String, Target> measured, Dimension canvas)
		{
			if (anchor.playerRelative)
				return player == null ? null : player.origin(anchor.playerSide);
			if (anchor.parent.isEmpty())
				return new Rectangle(canvas);
			Target parent = measured.get(anchor.parent);
			if (parent == null || !parent.state.positionable())
				return null;
			return targets.getOrDefault(anchor.parent, parent.bounds);
		}
	}

	private static final class Cell
	{
		final Member member;
		final Dimension size;
		final Target target;
		final boolean collapsed;
		final Point position = new Point();

		Cell(Member member, Target target, boolean collapsed)
		{
			this.member = member;
			this.target = target;
			this.collapsed = collapsed;
			this.size = target == null || target.bounds.isEmpty() ? new Dimension(member.width, member.height)
					: target.bounds.getSize();
		}
	}

	public Result solve(AnchorLayout layout, Map<String, Target> targets, Dimension canvas)
	{
		return solve(layout, targets, canvas, null);
	}

	Result solve(AnchorLayout layout, Map<String, Target> targets, Dimension canvas, PlayerAnchor player)
	{
		layout.validate();
		Result result = new Result(player);
		if (canvas.width <= 0 || canvas.height <= 0)
			return result;
		Map<String, Anchor> ownership = new LinkedHashMap<>();
		for (Anchor anchor : layout.anchors)
			for (Member member : anchor.members)
				ownership.put(member.target, anchor);
		List<Anchor> pending = new ArrayList<>(layout.anchors);
		for (int pass = 0; pass < layout.anchors.size(); pass++)
		{
			boolean progress = false;
			for (java.util.Iterator<Anchor> iterator = pending.iterator(); iterator.hasNext();)
			{
				Anchor anchor = iterator.next();
				if (!anchor.enabled)
				{
					iterator.remove();
					continue;
				}
				if (!anchor.playerRelative && ownership.containsKey(anchor.parent) && !result.targets.containsKey(anchor.parent))
					continue;
				Rectangle reference = result.reference(anchor, targets, canvas);
				if (reference == null)
					continue;
				place(anchor, targets, reference, canvas, result);
				iterator.remove();
				progress = true;
			}
			if (!progress)
				break;
		}
		return result;
	}

	private void place(Anchor anchor, Map<String, Target> targets, Rectangle reference, Dimension canvas, Result result)
	{
		List<Cell> cells = new ArrayList<>();
		for (Member member : anchor.members)
		{
			Target target = targets.get(member.target);
			if (target != null && target.state == State.HIDDEN && !member.reserveHidden)
				continue;
			boolean compact = anchor.arrangement != Arrangement.FREE && !member.reserveHidden;
			if (compact && (target == null || !target.state.positionable()))
				continue;
			cells.add(new Cell(member, target, compact && target.state == State.EMPTY));
		}
		int width = Math.max(anchor.width, anchor.padding * 2 + 1);
		int height = Math.max(anchor.height, anchor.padding * 2 + 1);
		int x = anchor.padding, y = anchor.padding, rowHeight = 0;
		int maxX = width, maxY = height;
		for (Cell cell : cells)
		{
			if (anchor.arrangement == Arrangement.FREE)
			{
				cell.position.setLocation(anchor.padding + cell.member.x, anchor.padding + cell.member.y);
			}
			else
			{
				boolean wrap = anchor.arrangement == Arrangement.WRAP && x > anchor.padding
						&& x + cell.size.width + anchor.padding > width;
				// Keep the overlay and its children anchored without advancing the stack or starting a row.
				if (cell.collapsed)
				{
					cell.position.setLocation(wrap ? anchor.padding : x, wrap ? y + rowHeight + anchor.gap : y);
					continue;
				}
				if (wrap)
				{
					x = anchor.padding;
					y += rowHeight + anchor.gap;
					rowHeight = 0;
				}
				cell.position.setLocation(x, y);
				if (anchor.arrangement == Arrangement.COLUMN)
					y += cell.size.height + anchor.gap;
				else
					x += cell.size.width + anchor.gap;
				rowHeight = Math.max(rowHeight, cell.size.height);
			}
			maxX = Math.max(maxX, cell.position.x + cell.size.width + anchor.padding);
			maxY = Math.max(maxY, cell.position.y + cell.size.height + anchor.padding);
		}
		int minX = 0, minY = 0;
		for (Cell cell : cells)
		{
			minX = Math.min(minX, cell.position.x - anchor.padding);
			minY = Math.min(minY, cell.position.y - anchor.padding);
		}
		width = maxX - minX;
		height = maxY - minY;
		if (minX != 0 || minY != 0)
			for (Cell cell : cells)
				cell.position.translate(-minX, -minY);
		if (anchor.arrangement == Arrangement.WRAP)
		{
			Map<Integer, Integer> rows = new LinkedHashMap<>();
			for (Cell cell : cells)
				if (!cell.collapsed)
					rows.merge(cell.position.y, cell.position.x + cell.size.width, Math::max);
			for (Cell cell : cells)
			{
				int end = Math.max(rows.getOrDefault(cell.position.y, 0), cell.position.x + cell.size.width);
				cell.position.x += align(width - anchor.padding - end, anchor.alignment);
			}
		}
		for (Cell cell : cells)
		{
			if (anchor.arrangement == Arrangement.ROW)
				cell.position.y = anchor.padding
						+ align(height - 2 * anchor.padding - cell.size.height, anchor.alignment);
			if (anchor.arrangement == Arrangement.COLUMN)
				cell.position.x = anchor.padding
						+ align(width - 2 * anchor.padding - cell.size.width, anchor.alignment);
		}
		Reference pin = anchor.pin();
		int originX = reference.x + (int) Math.round((reference.width - width) * pin.x) + anchor.offsetX();
		int originY = reference.y + (int) Math.round((reference.height - height) * pin.y) + anchor.offsetY();
		Rectangle area = anchor.playerRelative ? result.player.viewport.intersection(new Rectangle(canvas)) : new Rectangle(canvas);
		originX = Math.max(area.x, Math.min(area.x + area.width - width, originX));
		originY = Math.max(area.y, Math.min(area.y + area.height - height, originY));
		Rectangle bounds = new Rectangle(originX, originY, width, height);
		result.anchors.put(anchor.id, bounds);
		for (Cell cell : cells)
		{
			Rectangle target = new Rectangle(originX + cell.position.x, originY + cell.position.y, cell.size.width,
					cell.size.height);
			if (cell.target != null && cell.target.limits != null)
			{
				Rectangle limit = cell.target.limits;
				target.x = Math.max(limit.x, Math.min(limit.x + Math.max(0, limit.width - target.width), target.x));
				target.y = Math.max(limit.y, Math.min(limit.y + Math.max(0, limit.height - target.height), target.y));
			}
			if (!cell.collapsed && !new Rectangle(canvas).contains(target))
				result.overflow.add(cell.member.target);
			if (cell.target != null && cell.target.movable && cell.target.state.positionable())
				result.targets.put(cell.member.target, target);
		}
	}

	private static int align(int space, Alignment alignment)
	{
		return alignment == Alignment.CENTER ? space / 2 : alignment == Alignment.END ? space : 0;
	}
}
