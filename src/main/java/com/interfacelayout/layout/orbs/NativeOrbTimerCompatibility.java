package com.interfacelayout.layout.orbs;

import com.interfacelayout.InterfaceLayoutConfig;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayManager;

final class NativeOrbTimerCompatibility
{
	private static final int NATIVE_DIAMETER = 26;
	private static final String REGEN = "net.runelite.client.plugins.regenmeter.RegenMeterOverlay";
	private static final String DOSE = "net.runelite.client.plugins.prayer.PrayerDoseOverlay";
	private static final String FLICK = "net.runelite.client.plugins.prayer.PrayerFlickOverlay";
	private static final String ENHANCED = "com.regenmeterenhanced.RegenMeterEnhancedOverlay";
	private static final String POISON = "com.github.corhen.poisonring.PoisonRingOverlay";
	private final OverlayDiscovery discovery = new OverlayDiscovery(REGEN, DOSE, FLICK, ENHANCED, POISON);
	@Inject
	Client client;
	@Inject
	InterfaceLayoutConfig config;
	@Inject
	OverlayManager overlays;
	private final Map<Overlay, OverlayLayer> owned = new IdentityHashMap<>();

	void refresh(boolean enabled)
	{
		if (!enabled)
		{
			restore();
			return;
		}
		java.util.List<Overlay> found = discovery.find(overlays, client.getGameCycle());
		for (Overlay overlay : new ArrayList<>(owned.keySet()))
			if (!found.contains(overlay))
				release(overlay, false);
		for (Overlay overlay : found)
			if (overlay.getLayer() != OverlayLayer.MANUAL)
			{
				owned.put(overlay, overlay.getLayer());
				overlays.remove(overlay);
				overlay.setLayer(OverlayLayer.MANUAL);
				overlays.add(overlay);
			}
	}

	void invalidate()
	{
		discovery.clear();
	}

	void restore()
	{
		invalidate();
		for (Overlay overlay : new ArrayList<>(owned.keySet()))
			release(overlay, true);
	}

	private void release(Overlay overlay, boolean registered)
	{
		OverlayLayer layer = owned.remove(overlay);
		if (overlay.getLayer() != OverlayLayer.MANUAL)
			return;
		boolean present = registered && overlays.remove(overlay);
		overlay.setLayer(layer);
		if (present)
			overlays.add(overlay);
	}

	void paint(Graphics2D graphics, int component, Rectangle circle, boolean replaceSpecial)
	{
		boolean prayer = component == InterfaceID.Orbs.ORB_PRAYER;
		boolean health = component == InterfaceID.Orbs.ORB_HEALTH;
		if (!prayer && !health && component != InterfaceID.Orbs.ORB_SPECENERGY)
			return;
		boolean replaceRegen = !prayer && (replaceSpecial
				|| !config.disableOrbTimers() && (health ? config.orbHitpointsTimer() : config.orbSpecialTimer()));
		Widget widget = client.getWidget(prayer ? InterfaceID.Orbs.PRAYERBUTTON : component);
		if (widget == null || widget.isHidden())
			return;
		Rectangle bounds = widget.getBounds();
		double diameter = prayer ? bounds.height : NATIVE_DIAMETER;
		if (diameter <= 0)
			return;
		double x = prayer ? bounds.x + 24 : bounds.x + 27;
		double y = prayer ? bounds.y - 1 : bounds.y + (bounds.height - NATIVE_DIAMETER) / 2.0;
		for (Overlay overlay : owned.keySet())
		{
			String name = overlay.getClass().getName();
			if (health && POISON.equals(name))
				paintPoisonRing(graphics, overlay, bounds, circle);
			else if (prayer ? DOSE.equals(name) || FLICK.equals(name)
					: !replaceRegen && (REGEN.equals(name) || ENHANCED.equals(name)))
			{
				double target = prayer ? circle.width + 2 : circle.width - 8;
				boolean vanilla = (prayer || REGEN.equals(name)) && config.vanillaOrbRings();
				if (vanilla)
					target = Math.min(NATIVE_DIAMETER, circle.width - 8);
				if (target <= 0)
					continue;
				Graphics2D draw = (Graphics2D) graphics.create();
				try
				{
					// A scaled one-pixel flick line can fall between pixels.
					if (vanilla && FLICK.equals(name))
						draw.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
					double inset = (circle.width - target) / 2;
					draw.clip(new Ellipse2D.Double(circle.x + inset - 2, circle.y + inset - 2, target + 4, target + 4));
					draw.translate(circle.x + inset, circle.y + inset);
					draw.scale(target / diameter, target / diameter);
					draw.translate(-x, -y);
					overlay.render(draw);
				}
				finally
				{
					draw.dispose();
				}
			}
		}
	}

	private static void paintPoisonRing(Graphics2D graphics, Overlay overlay, Rectangle bounds, Rectangle circle)
	{
		// Poison Ring centers on the native HP widget at x + 40. Move that center only,
		// leaving the plugin's outer diameter, offsets, colors and timing intact.
		Graphics2D draw = (Graphics2D) graphics.create();
		try
		{
			draw.translate(circle.x + circle.width / 2 - (bounds.x + 40),
					circle.y + circle.height / 2 - (bounds.y + bounds.height / 2));
			overlay.render(draw);
		}
		finally
		{
			draw.dispose();
		}
	}
}
