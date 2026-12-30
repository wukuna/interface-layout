package com.interfacelayout.layout.orbs;

import com.interfacelayout.layout.orbs.OrbLayout;
import com.interfacelayout.layout.orbs.OrbController;
import com.interfacelayout.InterfaceLayoutConfig;
import com.interfacelayout.layout.orbs.widget.TargetWidget;
import com.interfacelayout.layout.orbs.widget.WidgetManager;
import com.interfacelayout.layout.orbs.widget.elements.Orbs;
import com.interfacelayout.layout.orbs.widget.elements.Minimap;
import com.interfacelayout.layout.orbs.widget.elements.Compass;
import com.interfacelayout.layout.orbs.widget.elements.Gravestone;
import com.interfacelayout.layout.orbs.widget.elements.WildernessIndicator;
import com.interfacelayout.layout.orbs.widget.layout.edit.EditManager;
import com.interfacelayout.util.LayoutGeometry;
import com.interfacelayout.util.WidgetBoundsExpander;
import com.interfacelayout.util.WidgetGeometry;
import com.interfacelayout.util.WidgetStateStore;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.config.ConfigManager;

@Singleton
public class FreePositionController
{
	public static final List<TargetWidget> EXTRA_TARGETS = List.of(Compass.CLASSIC_COMPASS, Compass.MODERN_COMPASS,
			Minimap.CLASSIC_MINIMAP_MASK, Minimap.MODERN_MINIMAP_MASK, Gravestone.FIXED, Gravestone.CLASSIC,
			Gravestone.MODERN, WildernessIndicator.INDICATOR, WildernessIndicator.LEVEL);
	@Inject
	private Client client;
	@Inject
	private InterfaceLayoutConfig config;
	@Inject
	private OrbController manager;
	@Inject
	private ConfigManager configs;
	@Inject
	private WidgetManager widgets;
	@Inject
	private EditManager editor;
	@Inject
	private WidgetStateStore states;
	@Inject
	private WidgetBoundsExpander expander;
	@Inject
	private com.interfacelayout.util.LayoutPositionStore savedPositions;
	@Inject
	private com.interfacelayout.layout.menu.MenuButtonSprites sprites;
	private final CircularOrbArtwork artwork = new CircularOrbArtwork();
	private final Map<String, Point> resolvedPositions = new LinkedHashMap<>();

	private final Map<TargetWidget, Rectangle> overlayBounds = new LinkedHashMap<>();
	private final Map<TargetWidget, Point> overlayOffsets = new LinkedHashMap<>();

	private final java.util.Set<TargetWidget> docked = new java.util.HashSet<>();
	private final Map<String, Point> anchorPositions = new LinkedHashMap<>();

	public static String anchorId(TargetWidget target)
	{
		if (target instanceof Compass)
			return "layout.compass";
		if (target instanceof Minimap)
			return "layout.minimap";
		if (target == WildernessIndicator.LEVEL)
			return "layout.wilderness_level";
		if (target == WildernessIndicator.INDICATOR)
			return "layout.wilderness";
		if (target instanceof Gravestone)
			return "layout.grave";
		OrbOrder orb = OrbOrder.forComponent(target.getComponentId());
		if (orb != null)
			return "layout.orb." + orb.name().toLowerCase(java.util.Locale.ROOT);
		return "layout.control." + ((Enum<?>) target).name().toLowerCase(java.util.Locale.ROOT);
	}

	public List<TargetWidget> anchorTargets()
	{
		List<TargetWidget> result = new ArrayList<>();
		for (TargetWidget[] choices : EditManager.EDIT_TARGETS)
			if (!choices[0].isMinimapButton() && !choices[0].isCompass())
				result.add(choices[0]);
		result.add(manager.isClassicResizable() ? Minimap.CLASSIC_MINIMAP_MASK : Minimap.MODERN_MINIMAP_MASK);
		result.add(compassTarget());
		result.add(manager.isFixedMode() ? Gravestone.FIXED
				: manager.isClassicResizable() ? Gravestone.CLASSIC : Gravestone.MODERN);
		result.add(WildernessIndicator.INDICATOR);
		if (config.separateWildernessLevel())
			result.add(WildernessIndicator.LEVEL);
		return result;
	}

	public boolean anchorOwned(TargetWidget target)
	{
		return anchorPositions.containsKey(anchorId(target));
	}

	public boolean anchorMove(TargetWidget target, Point point)
	{
		return !point.equals(anchorPositions.put(anchorId(target), new Point(point)));
	}

	public void anchorRelease(TargetWidget target, boolean keep)
	{
		Point point = anchorPositions.remove(anchorId(target));
		if (keep && point != null)
		{
			Point offset = overlayOffsets.get(target);
			if (offset != null)
				point.translate(offset.x, offset.y);
			clearAlignment(target);
			save(target, point);
		}
	}

	public String anchorState(TargetWidget target, java.util.function.Predicate<Widget> covered)
	{
		if (!enabled() || !manager.isLoggedIn() || manager.isMinimapMinimized())
			return "UNAVAILABLE";
		if (manager.isFixedMode() && (target instanceof Compass || target instanceof Minimap))
			return "UNAVAILABLE";
		if (!targets().contains(target) || target instanceof Compass && (config.hideCompass() || config.hideCompassWithMinimap() && config.hideMinimap()))
			return "HIDDEN";
		if (target instanceof Orbs)
		{
			boolean hidden = false;
			switch ((Orbs) target)
			{
				case HP_ORB_CONTAINER:
					hidden = config.hideHp();
					break;
				case PRAYER_ORB_CONTAINER:
					hidden = config.hidePray();
					break;
				case RUN_ORB_CONTAINER:
					hidden = config.hideRun();
					break;
				case SPEC_ORB_CONTAINER:
					hidden = config.hideSpec();
					break;
				case STORE_ORB_CONTAINER:
					hidden = config.hideStore();
					break;
				case ACTIVITY_ORB_CONTAINER:
					hidden = config.hideActivity();
					break;
				case WORLD_MAP_CONTAINER:
					hidden = config.hideWorld();
					break;
				case WIKI_ICON_CONTAINER:
					hidden = config.hideWiki();
					break;
				case XP_DROPS_CONTAINER:
					hidden = config.hideXp();
					break;
				case LOGOUT_X_ICON:
					hidden = config.hideLogout();
					break;
				default:
					break;
			}
			if (hidden)
				return "HIDDEN";
		}
		Widget widget = widgets.getTargetWidget(target);
		if (widget == null)
			return "UNAVAILABLE";
		if (widget.isHidden())
			return covered.test(widget) ? "OCCLUDED" : "UNAVAILABLE";
		Rectangle area = overlayBounds.get(target);
		return area != null && com.interfacelayout.util.InterfaceWindows.covered(client, area) ? "OCCLUDED" : "VISIBLE";
	}

	public boolean enabled()
	{
		return config.layout() == OrbLayout.FREE_POSITION;
	}

	private List<TargetWidget> targets()
	{
		List<TargetWidget> result = new ArrayList<>();
		for (TargetWidget[] choices : EditManager.EDIT_TARGETS)
		{
			TargetWidget target = choices[0];
			if (target.isLogoutX() && com.interfacelayout.layout.menu.MenuStoneController.managesModernLogout(config)
					&& !manager.isFixedMode() && !manager.isClassicResizable())
				continue;
			if (!target.isMinimapButton() && !target.isCompass() && !editor.blockEditing(target))
				result.add(target);
		}
		if (!manager.isFixedMode())
		{
			if (!config.hideMinimap())
				result.add(manager.isClassicResizable() ? Minimap.CLASSIC_MINIMAP_MASK : Minimap.MODERN_MINIMAP_MASK);
			result.add(compassTarget());
		}
		if (!config.hideGravestone() && client.getVarbitValue(VarbitID.GRAVESTONE_VISIBLE) != 0)
			result.add(manager.isFixedMode() ? Gravestone.FIXED
					: manager.isClassicResizable() ? Gravestone.CLASSIC : Gravestone.MODERN);
		result.add(WildernessIndicator.INDICATOR);
		if (config.separateWildernessLevel())
			result.add(WildernessIndicator.LEVEL);
		return result;
	}

	private TargetWidget compassTarget()
	{
		return manager.isClassicResizable() ? Compass.CLASSIC_COMPASS : Compass.MODERN_COMPASS;
	}

	private static boolean isMinimap(TargetWidget target)
	{
		return target == Minimap.CLASSIC_MINIMAP_MASK || target == Minimap.MODERN_MINIMAP_MASK;
	}

	private static Rectangle bounds(TargetWidget target, Widget widget)
	{
		Rectangle bounds = WidgetGeometry.bounds(widget);
		return isMinimap(target) && !bounds.isEmpty() ? MinimapViewport.frameBounds(bounds) : bounds;
	}

	private String key(TargetWidget target)
	{
		String mode = manager.isFixedMode() ? "fixed" : manager.isClassicResizable() ? "classic" : "modern";
		return "free_" + mode + "_" + target.getComponentId() + "_" + target.getArrayId();
	}

	public void apply()
	{
		docked.clear();
		overlayBounds.clear();
		overlayOffsets.clear();
		if (!enabled() || !manager.isLoggedIn() || manager.isMinimapMinimized())
			return;
		if (config.hideMinimap() && !manager.isFixedMode())
			for (TargetWidget component : Minimap.COMPONENTS)
				states.hide(widgets.getTargetWidget(component), true);
		if ((config.hideCompass() || config.hideCompassWithMinimap() && config.hideMinimap()))
			for (TargetWidget component : Compass.values())
				states.hide(widgets.getTargetWidget(component), true);
		if (config.hideWildernessSkull())
		{
			Widget level = client.getWidget(WildernessIndicator.LEVEL.getComponentId());
			if (level != null && !level.isHidden())
				states.hide(client.getWidget(net.runelite.api.gameval.InterfaceID.PvpIcons.PVP), true);
		}
		Map<TargetWidget, Point> positions = new LinkedHashMap<>();
		boolean hasSavedPosition = false;

		for (TargetWidget target : targets())
		{
			Widget widget = widgets.getTargetWidget(target);
			if (widget == null || widget.isHidden())
				continue;
			Rectangle area = bounds(target, widget);
			Point saved = resolvedPositions.get(key(target));
			if (saved == null)
				saved = savedPositions.load(key(target), area.width, area.height);
			boolean aligned = alignment(target) != null;
			hasSavedPosition |= saved != null || aligned;
			if (saved != null || aligned || target == Orbs.WORLD_MAP_CONTAINER || target == Orbs.WIKI_ICON_CONTAINER)
				positions.put(target, saved == null ? area.getLocation() : saved);
		}

		if (hasSavedPosition)
			positions.forEach(this::move);
		for (TargetWidget target : targets())
		{
			Point desired = anchorPositions.get(anchorId(target));
			Widget widget = widgets.getTargetWidget(target);
			if (desired == null || widget == null || widget.isHidden())
				continue;
			Rectangle nativeArea = bounds(target, widget), visible = visibleBounds(target, widget);
			move(target, new Point(desired.x + nativeArea.x - visible.x, desired.y + nativeArea.y - visible.y));
		}
		updateOverlayBounds();
	}

	private void updateOverlayBounds()
	{
		overlayBounds.clear();
		overlayOffsets.clear();
		for (Map.Entry<TargetWidget, Rectangle> entry : bounds().entrySet())
		{
			TargetWidget target = entry.getKey();
			Rectangle nativeBounds = entry.getValue();
			Rectangle visible = anchorOwned(target) || isMinimap(target) || target instanceof WildernessIndicator ? visibleBounds(target, widgets.getTargetWidget(target))
					: config.hideOrbTabs() && !config.editInterface()
							&& OrbOrder.forComponent(target.getComponentId()) != null
									? visibleBounds(target, widgets.getTargetWidget(target))
									: nativeBounds;
			overlayBounds.put(target, new Rectangle(visible));
			overlayOffsets.put(target, new Point(nativeBounds.x - visible.x, nativeBounds.y - visible.y));
		}
	}

	public boolean dockingEnabled()
	{
		return enabled() && config.dockMapAboveTabs() && manager.isLoggedIn() && !manager.isMinimapMinimized()
				&& !manager.isFixedMode() && !manager.isClassicResizable() && manager.isSidePanelHidden()
				&& !config.hideMinimapWithSidePanel() && !config.editInterface();
	}

	boolean docked(TargetWidget target)
	{
		return docked.contains(target);
	}

	public void dockAboveTabs(Rectangle tabs, java.util.function.Predicate<TargetWidget> externallyAnchored)
	{
		if (!dockingEnabled())
			return;
		Map<TargetWidget, Rectangle> visible = new LinkedHashMap<>();
		for (TargetWidget target : List.of(Minimap.MODERN_MINIMAP_MASK, Compass.MODERN_COMPASS,
				Orbs.HP_ORB_CONTAINER, Orbs.PRAYER_ORB_CONTAINER, Orbs.RUN_ORB_CONTAINER, Orbs.SPEC_ORB_CONTAINER))
		{
			Widget widget = widgets.getTargetWidget(target);
			if (widget == null || widget.isHidden())
				continue;
			if ((anchorOwned(target) && !config.dockAnchored()) || externallyAnchored.test(target))
				continue;
			Rectangle bounds = visibleBounds(target, widget);
			if (!bounds.isEmpty())
				visible.put(target, bounds);
		}
		if (visible.isEmpty() || (!config.hideMinimap() && !visible.containsKey(Minimap.MODERN_MINIMAP_MASK)))
			return;
		if (tabs == null || tabs.isEmpty())
			tabs = nativeTabs();
		Map<TargetWidget, Point> moves = MinimapDock.moves(visible, tabs, client.getCanvasWidth(), client.getCanvasHeight(),
				config.dockOffsetX(), config.dockGap());
		for (var move : moves.entrySet())
		{
			TargetWidget target = move.getKey();
			Point delta = move.getValue();
			shift(target, delta);
			docked.add(target);
			if (isMinimap(target))
			{
				for (TargetWidget part : Minimap.COMPONENTS)
					if (part != target && part.getComponentId() >>> 16 == target.getComponentId() >>> 16)
						shift(part, delta);
			}
			if (target == Compass.MODERN_COMPASS)
				shift(Compass.MODERN_COMPASS_OPTIONS, delta);
		}
		if (!moves.isEmpty())
			updateOverlayBounds();
	}

	private void shift(TargetWidget target, Point delta)
	{
		Widget widget = widgets.getTargetWidget(target);
		if (widget == null || widget.isHidden())
			return;
		Point location = WidgetGeometry.location(widget);
		location.translate(delta.x, delta.y);
		positionWidget(widget, location);
	}

	private Rectangle nativeTabs()
	{
		Rectangle tabs = new Rectangle(0, 0, -1, -1);
		for (int id : new int[] { net.runelite.api.gameval.InterfaceID.ToplevelPreEoc.SIDE_STATIC,
				net.runelite.api.gameval.InterfaceID.ToplevelPreEoc.SIDE_MOVABLE })
		{
			Widget nativeTabs = client.getWidget(id);
			if (nativeTabs != null && !nativeTabs.isHidden())
				tabs.add(WidgetGeometry.bounds(nativeTabs));
		}
		return tabs;
	}

	public Map<TargetWidget, Rectangle> bounds()
	{
		Map<TargetWidget, Rectangle> result = new LinkedHashMap<>();
		if (!enabled() || !manager.isLoggedIn() || manager.isMinimapMinimized())
			return result;
		for (TargetWidget target : targets())
		{
			Widget widget = widgets.getTargetWidget(target);
			if (widget != null && !widget.isHidden())
				result.put(target, bounds(target, widget));
		}
		return result;
	}

	public Map<TargetWidget, Rectangle> overlayBounds()
	{
		return new LinkedHashMap<>(overlayBounds);
	}

	public void applyOverlayPosition(TargetWidget target, Point point)
	{
		Point nativePoint = new Point(point), offset = overlayOffsets.get(target);
		if (offset != null)
			nativePoint.translate(offset.x, offset.y);
		applyPosition(target, nativePoint);
	}

	public void move(TargetWidget target, Point desired)
	{
		if (target instanceof Gravestone && client.getVarbitValue(VarbitID.GRAVESTONE_VISIBLE) == 0)
			return;
		if (target.isLogoutX() && com.interfacelayout.layout.menu.MenuStoneController.managesModernLogout(config)
				&& !manager.isFixedMode() && !manager.isClassicResizable())
			return;
		Widget widget = widgets.getTargetWidget(target);
		if (widget == null || widget.isHidden())
			return;
		Rectangle bounds = bounds(target, widget);
		Point original = WidgetGeometry.location(widget);
		Rectangle visible = visibleBounds(target, widget);
		Point visibleDesired = new Point(desired.x + visible.x - bounds.x, desired.y + visible.y - bounds.y);
		Point location = LayoutGeometry.clamp(visibleDesired, visible.width, visible.height, client.getCanvasWidth(),
				client.getCanvasHeight());
		location.translate(bounds.x - visible.x, bounds.y - visible.y);
		EdgeAlignment edge = anchorOwned(target) ? null : alignment(target);
		if (edge != null)
			location = edge.place(bounds, visibleBounds(target, widget), desired, client.getCanvasWidth(),
					client.getCanvasHeight());
		location.translate(original.x - bounds.x, original.y - bounds.y);
		Widget attachedCompass = isMinimap(target) && !resolvedPositions.containsKey(key(compassTarget()))
				&& savedPosition(compassTarget()) == null ? widgets.getTargetWidget(compassTarget()) : null;
		Point compassLocation = attachedCompass == null || attachedCompass.isHidden() ? null
				: WidgetGeometry.location(attachedCompass);
		Widget related = target.isLogoutX() ? widgets.getTargetWidget(Orbs.LOGOUT_X_STONE)
				: target == Compass.MODERN_COMPASS ? widgets.getTargetWidget(Compass.MODERN_COMPASS_OPTIONS)
						: target == Compass.CLASSIC_COMPASS ? widgets.getTargetWidget(Compass.CLASSIC_COMPASS_OPTIONS)
								: null;
		Point delta = related == null ? new Point()
				: new Point(WidgetGeometry.location(related).x - WidgetGeometry.location(widget).x,
						WidgetGeometry.location(related).y - WidgetGeometry.location(widget).y);
		Map<Widget, Point> surround = new LinkedHashMap<>();
		if (isMinimap(target) && config.minimapFrame() == InterfaceLayoutConfig.MinimapFrame.NATIVE && config.showMinimapFrame()
				&& config.minimapShape() == InterfaceLayoutConfig.MinimapShape.ROUND && config.minimapSize() == 100)
			for (TargetWidget part : Minimap.COMPONENTS)
			{
				if (isMinimap(part) || (part.getComponentId() >>> 16) != (target.getComponentId() >>> 16))
					continue;
				Widget decoration = widgets.getTargetWidget(part);
				if (decoration == null || decoration.isHidden())
					continue;
				Point point = WidgetGeometry.location(decoration);
				point.translate(location.x - original.x, location.y - original.y);
				surround.put(decoration, point);
			}
		if (target == WildernessIndicator.INDICATOR)
			for (int id : WildernessIndicator.LABELS)
			{
				if (config.separateWildernessLevel() && id == WildernessIndicator.LEVEL.getComponentId())
					continue;
				Widget label = client.getWidget(id);
				if (label == null || label.isHidden())
					continue;
				Point point = WidgetGeometry.location(label);
				point.translate(location.x - original.x, location.y - original.y);
				surround.put(label, point);
			}
		moveWidget(widget, location);
		surround.forEach(this::positionWidget);
		if (related != null)
			moveWidget(related, new Point(location.x + delta.x, location.y + delta.y));
		if (compassLocation != null)
		{
			compassLocation.translate(location.x - original.x, location.y - original.y);
			move(compassTarget(), compassLocation);
		}
	}

	private void moveWidget(Widget widget, Point location)
	{
		positionWidget(widget, location);
		widget.setNoClickThrough(true);
	}

	private void positionWidget(Widget widget, Point location)
	{
		expander.allowCanvasPosition(widget);
		Point relative = LayoutGeometry.relative(location, WidgetGeometry.bounds(widget.getParent()));
		if (config.hideOrbTabs() && OrbOrder.forComponent(widget.getId()) != null)
			states.positionUnclipped(widget, relative.x, relative.y);
		else
			states.position(widget, relative.x, relative.y);
	}

	public Point savedPosition(TargetWidget target)
	{
		return configs.getConfiguration("interfacelayout", key(target), Point.class);
	}

	public EdgeAlignment alignment(TargetWidget target)
	{
		return EdgeAlignment.parse(configs.getConfiguration("interfacelayout", key(target) + "_edge"));
	}

	public void align(TargetWidget target, EdgeAlignment edge)
	{
		resolvedPositions.remove(key(target));
		configs.setConfiguration("interfacelayout", key(target) + "_edge", edge);
	}

	public void clearAlignment(TargetWidget target)
	{
		configs.unsetConfiguration("interfacelayout", key(target) + "_edge");
	}

	public Rectangle anchorBounds(TargetWidget target)
	{
		Widget widget = widgets.getTargetWidget(target);
		Rectangle measured = overlayBounds.get(target);
		if (widget != null && widget.isHidden() && measured != null)
			return new Rectangle(measured);
		return widget == null ? new Rectangle() : visibleBounds(target, widget);
	}

	private Rectangle visibleBounds(TargetWidget target, Widget widget)
	{
		Rectangle area = bounds(target, widget);
		if (target == WildernessIndicator.INDICATOR)
			for (int id : WildernessIndicator.LABELS)
			{
				if (config.separateWildernessLevel() && id == WildernessIndicator.LEVEL.getComponentId())
					continue;
				Widget label = client.getWidget(id);
				if (label != null && !label.isHidden())
					area = area.union(WidgetGeometry.bounds(label));
			}
		if (isMinimap(target) && config.minimapFrame() == InterfaceLayoutConfig.MinimapFrame.NATIVE && config.showMinimapFrame()
				&& config.minimapShape() == InterfaceLayoutConfig.MinimapShape.ROUND && config.minimapSize() == 100 && sprites != null)
		{
			for (TargetWidget part : Minimap.COMPONENTS)
			{
				if (isMinimap(part) || (part.getComponentId() >>> 16) != (target.getComponentId() >>> 16))
					continue;
				Widget decoration = widgets.getTargetWidget(part);
				if (decoration == null || decoration.isHidden())
					continue;
				java.awt.image.BufferedImage image = sprites.getPadded(decoration);
				if (image != null)
					area = area.union(spriteBounds(decoration, image, false));
			}
			return area;
		}
		if (isMinimap(target))
		{
			return WidgetGeometry.bounds(widget);
		}
		if (target == Compass.CLASSIC_COMPASS || target == Compass.MODERN_COMPASS)
			return config.minimapFrame() == InterfaceLayoutConfig.MinimapFrame.CIRCULAR
					? CircularOrbArtwork.around(area)
					: area;
		OrbOrder orb = OrbOrder.forComponent(target.getComponentId());
		if (orb == null || sprites == null)
			return area;
		Widget fill = client.getWidget(target.getIndicatorId());
		if (config.hideOrbTabs() && fill != null)
		{
			Rectangle circle = artwork.aroundFill(WidgetGeometry.bounds(fill), sprites.getPadded(fill));
			int timerHeight = NativeOrbTimers.extraHeight(config, target.getComponentId());
			boolean tag = timerHeight > 0;
			Rectangle visible = new Rectangle(circle);
			visible.height += timerHeight;
			if (orb == OrbOrder.SPECIAL && !config.hideExtraSpecialAttackBar())
			{
				CircularSpecialMeter meter = CircularSpecialMeter.capture(widget, circle, tag ? 7 : 3, sprites);
				if (meter != null)
				{
					meter.offset(config);
					visible = visible.union(meter.bounds);
				}
			}
			return visible;
		}
		Widget backing = client.getWidget(target.getBackingId());
		java.awt.image.BufferedImage image = sprites.getPadded(backing);
		if (backing == null || image == null)
			return area;
		Rectangle visible = spriteBounds(backing, image, orb.mirrored(config));
		if (!config.disableOrbTimers() && OrbTimerStyles.resolve(config,
				target.getComponentId()) == InterfaceLayoutConfig.NativeTimerStyle.QUIET_RIMS && fill != null)
		{
			Rectangle timer = artwork.aroundFill(WidgetGeometry.bounds(fill), sprites.getPadded(fill));
			if (orb.mirrored(config))
				timer = CircularOrbInput.reflected(WidgetGeometry.bounds(widget), timer);
			visible = visible.union(timer);
		}
		if (orb == OrbOrder.SPECIAL && !config.hideExtraSpecialAttackBar() && fill != null)
		{
			Rectangle circle = artwork.aroundFill(WidgetGeometry.bounds(fill), sprites.getPadded(fill));
			if (orb.mirrored(config))
				circle = CircularOrbInput.reflected(WidgetGeometry.bounds(widget), circle);
			CircularSpecialMeter meter = CircularSpecialMeter.capture(widget, circle, 3, sprites);
			if (meter != null)
			{
				meter.offset(config);
				visible = visible.union(meter.bounds);
			}
		}
		return visible;
	}

	private Rectangle spriteBounds(Widget widget, java.awt.image.BufferedImage image, boolean mirrored)
	{
		Rectangle frame = WidgetGeometry.bounds(widget), pixels = artwork.visibleFill(image);
		int x = mirrored ? image.getWidth() - pixels.x - pixels.width : pixels.x;
		return new Rectangle(frame.x + x * frame.width / image.getWidth(),
				frame.y + pixels.y * frame.height / image.getHeight(),
				(pixels.width * frame.width + image.getWidth() - 1) / image.getWidth(),
				(pixels.height * frame.height + image.getHeight() - 1) / image.getHeight());
	}

	public void applyPosition(TargetWidget target, Point point)
	{
		resolvedPositions.put(key(target), new Point(point));
	}

	public void clearPosition(TargetWidget target)
	{
		resolvedPositions.remove(key(target));
	}

	public void resetSession()
	{
		docked.clear();
		resolvedPositions.clear();
		overlayBounds.clear();
		overlayOffsets.clear();
	}

	public void save(TargetWidget target, Point point)
	{
		resolvedPositions.remove(key(target));
		savedPositions.save(key(target), point);
	}

	public void reset(TargetWidget target)
	{
		clearAlignment(target);
		resolvedPositions.remove(key(target));
		savedPositions.reset(key(target));
	}

	public void resetAll()
	{
		resetSession();
		for (TargetWidget[] choices : EditManager.EDIT_TARGETS)
			for (String mode : new String[] { "fixed", "classic", "modern" })
				savedPositions
						.reset("free_" + mode + "_" + choices[0].getComponentId() + "_" + choices[0].getArrayId());
		for (TargetWidget target : EXTRA_TARGETS)
			for (String mode : new String[] { "fixed", "classic", "modern" })
				savedPositions.reset("free_" + mode + "_" + target.getComponentId() + "_" + target.getArrayId());
		List<TargetWidget> all = new ArrayList<>(EXTRA_TARGETS);
		for (TargetWidget[] choices : EditManager.EDIT_TARGETS)
			all.add(choices[0]);
		for (TargetWidget target : all)
			for (String mode : new String[] { "fixed", "classic", "modern" })
				configs.unsetConfiguration("interfacelayout",
						"free_" + mode + "_" + target.getComponentId() + "_" + target.getArrayId() + "_edge");
	}
}
