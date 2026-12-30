package com.interfacelayout.ui;

import com.interfacelayout.InterfaceLayoutConfig;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import static com.interfacelayout.layout.orbs.OrbConstants.ConfigGroup.GROUP_NAME;

@Singleton
public final class InterfaceLayoutSidebar
{
	@Inject
	com.interfacelayout.anchors.AnchorCoordinator anchors;
	@Inject
	com.interfacelayout.anchors.AnchorTransfers transfers;
	@Inject
	com.interfacelayout.anchors.AnchorTemplates templates;
	@Inject
	com.interfacelayout.anchors.ExternalAnchorAdapter external;
	@Inject
	InterfaceLayoutConfig config;
	@Inject
	LayoutSettings settings;
	@Inject
	ClientToolbar toolbar;
	private InterfaceLayoutPanel panel;
	private NavigationButton navigation;
	private volatile boolean active;
	private volatile int generation;
	private boolean added;
	private final AtomicBoolean refreshQueued = new AtomicBoolean();

	public void start()
	{
		active = true;
		generation++;
		settings.layouts.reset();
		settings.start();
		panel = new InterfaceLayoutPanel(config, settings);
		panel.addAnchors(anchors, transfers, templates, external);
		navigation = NavigationButton.builder().tooltip("Interface Layout").icon(icon()).priority(8).panel(panel)
				.build();
		refresh();
	}

	public void stop()
	{
		active = false;
		generation++;
		refreshQueued.set(false);
		settings.stop();
		if (added)
			toolbar.removeNavigation(navigation);
		added = false;
		panel = null;
		navigation = null;
	}

	@Subscribe
	public void onGameTick(net.runelite.api.events.GameTick event)
	{
		if (!active)
			return;
		String previous = settings.layouts.status;
		settings.layouts.checkSize();
		if (!previous.equals(settings.layouts.status))
			queueRefresh();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (GROUP_NAME.equals(event.getGroup()))
			queueRefresh();
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		settings.profileChanged();
		queueRefresh();
	}

	private void queueRefresh()
	{
		if (!active || !refreshQueued.compareAndSet(false, true))
			return;
		int token = generation;
		SwingUtilities.invokeLater(() ->
		{
			refreshQueued.set(false);
			if (active && token == generation)
				refresh();
		});
	}

	private void refresh()
	{
		if (!active)
			return;
		boolean show = config.showSidePanel();
		if (show != added)
		{
			if (show)
				toolbar.addNavigation(navigation);
			else
				toolbar.removeNavigation(navigation);
			added = show;
		}
		panel.refresh();
	}

	private static BufferedImage icon()
	{
		return net.runelite.client.util.ImageUtil.loadImageResource(InterfaceLayoutSidebar.class, "sidebar-icon.png");
	}
}
