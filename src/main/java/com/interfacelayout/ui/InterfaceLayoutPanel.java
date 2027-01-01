package com.interfacelayout.ui;

import com.interfacelayout.InterfaceLayoutConfig;
import com.interfacelayout.InterfaceLayoutConfig.*;
import com.interfacelayout.layout.menu.MenuStoneController;
import com.interfacelayout.layout.orbs.OrbLayout;
import com.interfacelayout.layout.orbs.OrbTimerStyles;
import net.runelite.api.gameval.InterfaceID;
import java.awt.BorderLayout;
import javax.swing.JTabbedPane;
import javax.swing.JComboBox;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.PluginPanel;

public final class InterfaceLayoutPanel extends PluginPanel
{
	private final InterfaceLayoutConfig config;
	private final LayoutSettings settings;
	private final LayoutControls controls;
	private final javax.swing.JLabel sizeStatus = new javax.swing.JLabel();
	private final JTabbedPane navigation = new JTabbedPane();
	private final Map<String, JPanel> pages = new LinkedHashMap<>();

	InterfaceLayoutPanel(InterfaceLayoutConfig config, LayoutSettings settings)
	{
		super(false);
		this.config = config;
		this.settings = settings;
		controls = new LayoutControls(settings);
		buildHeader();
		for (String name : new String[] { "Menu Tabs", "Orbs", "Anchors", "General" })
		{
			JPanel page = LayoutControls.column();
			pages.put(name, page);
			navigation.addTab(name, SidebarStyle.scroll(page));
		}
		add(navigation, BorderLayout.CENTER);
		menuPage(pages.get("Menu Tabs"));
		orbPage(pages.get("Orbs"));
		generalPage(pages.get("General"));
		navigation.setEnabledAt(2, false);
		show("Orbs");
		refresh();
	}

	public void addAnchors(com.interfacelayout.anchors.AnchorCoordinator anchors,
			com.interfacelayout.anchors.AnchorTransfers transfers,
			com.interfacelayout.anchors.AnchorTemplates templates,
			com.interfacelayout.anchors.ExternalAnchorAdapter external)
	{
		JPanel page = new com.interfacelayout.anchors.AnchorPanel(anchors, transfers, templates, external);
		pages.put("Anchors", page);
		navigation.setComponentAt(2, SidebarStyle.scroll(page));
		navigation.setEnabledAt(2, true);
	}

	public void refresh()
	{
		controls.refresh();
		sizeStatus.setText("<html><body style='width:138px'>" + settings.layouts.status + "</body></html>");
		revalidate();
		repaint();
	}

	@Override
	public void onActivate()
	{
		refresh();
	}

	private void buildHeader()
	{
		setLayout(new BorderLayout(0, 6));
		setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));
		setBackground(SidebarStyle.BACKGROUND);
		add(SidebarStyle.title("INTERFACE LAYOUT"), BorderLayout.NORTH);
		SidebarStyle.tabs(navigation);
	}

	private void show(String name)
	{
		navigation.setSelectedIndex(navigation.indexOfTab(name));
	}

	private void menuPage(JPanel p)
	{
		JPanel display = controls.section(p, "Display", true);
		controls.choice(display, "menuLayout", "Arrangement", MenuStoneController.Layout.values(), config::menuLayout);
		JPanel freeMenu = controls.when(display, () -> config.menuLayout() == MenuStoneController.Layout.FREE_POSITION);
		controls.choice(freeMenu, "menuDirection", "Initial direction", MenuStoneController.Direction.values(),
				config::menuDirection);
		controls.number(display, "menuSpacing", "Tab spacing", config::menuSpacing, 0, 20);
		controls.toggle(display, "menuOverlayButtons", "Use overlay menu buttons", config::menuOverlayButtons, false);
		JPanel buttons = controls.when(display, config::menuOverlayButtons);
		controls.number(buttons, "menuGroupSize", "Button size (%)", config::menuGroupSize, 25, 200);
		controls.choice(buttons, "menuOverlayIconStyle", "Icon artwork", MenuIconStyle.values(),
				config::menuOverlayIconStyle);
		controls.toggle(buttons, "menuKeepNativeIcons", "Keep native icon size", config::menuKeepNativeIcons, false);
		JPanel drawers = controls.when(display, () -> config.menuLayout() == MenuStoneController.Layout.FREE_POSITION);
		controls.toggle(drawers, "menuDrawers", "Tab drawers", config::menuDrawers, false);
		controls.heading(controls.when(drawers, config::menuDrawers), "Edit · Shift-drag to split tabs");
		controls.tooltip("menuDrawers", "In Edit interface, Shift-drag a tab away to split it or onto another group to join. Finish editing, then right-click the group to make a drawer. With overlay buttons on, choose Game artwork to keep the game or pack icons.");
		controls.toggle(display, "menuRestoreLogoutTab", "Restore logout tab (Modern only)", config::restoreLogoutTab, false);
		controls.toggle(display, "allowClicksThroughGaps", "Allow clicks through menu gaps", config::allowClicksThroughGaps,
				false);
		JPanel visibility = controls.section(p, "Visible menu tabs", false);
		controls.toggle(visibility, "hideTopMenu", "Combat–spellbook group", config::hideTopMenu, true);
		JPanel top = controls.when(visibility, () -> !config.hideTopMenu());
		controls.toggle(top, "hideStone0", "Combat", config::hideCombatStone, true);
		controls.toggle(top, "hideStone1", "Skills", config::hideSkillsStone, true);
		controls.toggle(top, "hideStone2", "Quests", config::hideQuestsStone, true);
		controls.toggle(top, "hideStone3", "Inventory", config::hideInventoryStone, true);
		controls.toggle(top, "hideStone4", "Equipment", config::hideEquipmentStone, true);
		controls.toggle(top, "hideStone5", "Prayer", config::hidePrayerStone, true);
		controls.toggle(top, "hideStone6", "Spellbook", config::hideSpellbookStone, true);
		controls.toggle(visibility, "hideBottomMenu", "Clan–music group", config::hideBottomMenu, true);
		JPanel bottom = controls.when(visibility, () -> !config.hideBottomMenu());
		controls.toggle(bottom, "hideStone7", "Clan", config::hideClanStone, true);
		controls.toggle(bottom, "hideStone8", "Account", config::hideAccountManagementStone, true);
		controls.toggle(bottom, "hideStone9", "Friends", config::hideFriendsStone, true);
		controls.toggle(bottom, "hideStone10", "Logout tab / Logout-X", config::hideLogoutStone, true);
		controls.toggle(bottom, "hideStone11", "Settings", config::hideSettingsStone, true);
		controls.toggle(bottom, "hideStone12", "Emotes", config::hideEmotesStone, true);
		controls.toggle(bottom, "hideStone13", "Music", config::hideMusicStone, true);
	}

	private void orbPage(JPanel p)
	{
		String[] choices = { "All orbs", "Minimap & compass", "Hitpoints", "Prayer", "Run energy", "Special attack" };
		JComboBox<String> selectedOrb = new JComboBox<>(choices);
		selectedOrb.setName("selectedOrb");
		SidebarStyle.row(p, "Edit", selectedOrb);
		JPanel shared = controls.section(p, "Layout and appearance", false);
		controls.choice(shared, "positionMode", "Positioning", LayoutSettings.Mode.values(), settings::mode, settings::mode);
		controls.tooltip("positionMode",
				"Normal restores the usual positions without clearing your free layout. Free placement supports Alt-drag in resizable modes, its own anchor points, or Custom UI Anchors.");
		JPanel compact = controls.when(shared, () -> settings.mode() == LayoutSettings.Mode.COMPACT);
		controls.choice(compact, "orbLayout", "Compact preset", new OrbLayout[] { OrbLayout.VERTICAL,
				OrbLayout.HORIZONTAL, OrbLayout.HORIZONTAL_WIDE, OrbLayout.CUSTOM }, config::layout);
		controls.choice(compact, "verticalAnchor", "Vertical anchor", VerticalAnchor.values(), config::verticalAnchor);
		controls.choice(compact, "horizontalAnchor", "Horizontal anchor", HorizontalAnchor.values(),
				config::horizontalAnchor);
		controls.number(compact, "verticalYAdjustment", "Vertical offset", config::verticalYAdjustment, 0, 200);
		controls.toggle(compact, "disableReordering", "Keep hidden orb slots", config::disableReordering, false);
		controls.toggle(compact, "leaveEmptySpace", "Keep preset container size", config::leaveEmptySpace, false);
		controls.toggle(compact, "enableOrbSwapping", "Allow preset slot swaps", config::enableOrbSwapping, false);
		controls.tooltip("enableOrbSwapping", "With Edit interface enabled, drag an orb onto another preset slot.");
		controls.heading(compact, "Legacy separate minimap");
		controls.toggle(compact, "enableMinimapOverlay", "Show separate minimap", config::showMinimapInCompactView,
				false);
		JPanel legacy = controls.when(compact, config::showMinimapInCompactView);
		controls.toggle(legacy, "enableOverlayToggleOption", "Include toggle action", config::showToggleOnMinimapButton,
				false);
		controls.toggle(legacy, "enableLogoutXOverlay", "Show Logout-X", config::showOverlayLogoutX, false);
		controls.tooltip("enableMinimapOverlay",
				"This legacy map does not support other plugins' minimap overlays. Free placement moves the native map.");
		controls.choice(shared, "orbAppearance", "Orb appearance", new String[] { "Number tabs", "Circles only" },
				() -> config.hideOrbTabs() ? "Circles only" : "Number tabs",
				v -> settings.set("hideOrbTabs", v.equals("Circles only")));
		JPanel circular = controls.when(shared, config::hideOrbTabs);
		controls.choice(circular, "orbContent", "Orb contents", OrbContent.values(), config::orbContent);
		controls.toggle(shared, "vanillaOrbRings", "Use vanilla orb rings", config::vanillaOrbRings, false);
		controls.tooltip("vanillaOrbRings",
				"Fit RuneLite’s dose reminder, Prayer Flick line and regeneration rings inside the orbs. Beta timers keep their own styles.");
		controls.toggle(shared, "disableOrbTimers", "Enable Beta orb timers", config::disableOrbTimers, true);
		JPanel map = controls.section(p, "Minimap & compass", true);
		controls.toggle(map, "hideMinimap", "Show minimap", config::hideMinimap, true);
		controls.toggle(map, "hideCompass", "Show compass", config::hideCompass, true);
		controls.toggle(map, "hideCompassWithMinimap", "Hide compass with minimap", config::hideCompassWithMinimap, false);
		controls.tooltip("hideCompassWithMinimap", "Links visibility without changing Show compass. A compass-only shortcut is also available in the plugin settings under Keyboard shortcut.");
		controls.toggle(map, "hideMinimapIcons", "Hide minimap icons", config::hideMinimapIcons, false);
		controls.tooltip("hideMinimapIcons", "Hide landmarks only. Keeps dots, flags, and guidance arrows.");
		JPanel icons = controls.when(map, config::hideMinimapIcons);
		controls.toggle(icons, "excludeBank", "Exclude bank", config::excludeBank, false);
		controls.toggle(icons, "excludeWater", "Exclude water sources", config::excludeWater, false);
		controls.toggle(icons, "excludeDungeon", "Exclude dungeons", config::excludeDungeon, false);
		controls.toggle(icons, "excludeQuest", "Exclude quest icons", config::excludeQuest, false);
		controls.toggle(icons, "excludeDiary", "Exclude achievement diary", config::excludeDiary, false);
		controls.toggle(icons, "excludeAgility", "Exclude agility icons", config::excludeAgility, false);
		controls.tooltip("excludeAgility", "Keep agility courses and shortcuts visible.");
		controls.choice(map, "minimapShape", "Shape (Beta)", MinimapShape.values(), config::minimapShape);
		controls.number(map, "minimapSize", "Size (%)", config::minimapSize, 75, 150);
		controls.tooltip("minimapSize", "Changes the visible area at the same zoom. Resizable modes only. Square and custom sizes use a simple rim.");
		controls.toggle(map, "showMinimapFrame", "Show minimap frame", config::showMinimapFrame, false);
		controls.toggle(map, "showCompassFrame", "Show compass frame", config::showCompassFrame, false);
		controls.tooltip("showCompassFrame", "Controls the separate compass frame. Choose Clean rims to remove the compass socket built into Native minimap artwork.");
		JPanel freeMap = controls.when(map, () -> settings.mode() == LayoutSettings.Mode.FREE);
		controls.choice(freeMap, "minimapFrame", "Frame", MinimapFrame.values(), config::minimapFrame);
		JPanel rims = controls.when(map, () -> config.minimapFrame() == MinimapFrame.CIRCULAR
				|| config.minimapShape() != MinimapShape.ROUND || config.minimapSize() != 100);
		controls.tooltip("minimapFrame",
				"Clean rims use custom rings. Native keeps the attached compass circle, even when the compass is positioned separately.");
		controls.choice(rims, "orbRim", "Shared circular rim", OrbRim.values(), config::orbRim);
		controls.tooltip("orbRim", "Applies to custom circular minimap, compass, shield and orb frames.");
		controls.toggle(map, "hideMinimapButton", "Minimap toggle button", config::hideMinimapToggle, true);
		JPanel eye = controls.when(map, () -> !config.hideMinimapToggle());
		controls.choice(eye, "minimapButtonPlacement", "Button location", TogglePlacement.values(),
				config::minimapTogglePlacement);
		controls.toggle(eye, "rightClickToggleButtons", "Require right-click", config::rightClickToggleButtons, false);
		controls.toggle(map, "hideMinimapWithSidePanel", "Hide with side panel", config::hideMinimapWithSidePanel,
				false);
		controls.tooltip("hideMinimapWithSidePanel",
				"Hides the map and orbs with the side panel in resizable Modern mode.");
		JPanel dock = controls.when(map, () -> settings.mode() == LayoutSettings.Mode.FREE && !config.hideMinimapWithSidePanel());
		controls.toggle(dock, "dockMapAboveTabs", "Dock above closed tabs", config::dockMapAboveTabs, false);
		controls.tooltip("dockMapAboveTabs", "Resizable Modern. Visible orbs can dock even with the map hidden. Pauses while a bank or other window is open.");
		JPanel placement = controls.when(dock, config::dockMapAboveTabs);
		controls.toggle(placement, "dockAnchored", "Include anchored controls", config::dockAnchored, false);
		controls.tooltip("dockAnchored", "Temporarily moves controls in Interface Layout anchors. Reopen a tab to restore them.");
		controls.number(placement, "dockOffsetX", "Horizontal offset (px)", config::dockOffsetX, -500, 500);
		controls.number(placement, "dockGap", "Gap from tabs (px)", config::dockGap, 0, 500);
		JPanel hp = controls.section(p, "Hitpoints", false);
		controls.toggle(hp, "hideHp", "Show hitpoints orb", config::hideHp, true);
		mirror(hp, "mirrorHitpoints", config::mirrorHitpoints);
		timer(hp, "orbHitpointsTimer", config::orbHitpointsTimer, "hitpointsTimerStyle", InterfaceID.Orbs.ORB_HEALTH);
		controls.toggle(hp, "hpNextInfoBox", "Infobox: next regeneration", config::hpNextInfoBox, false);
		controls.toggle(hp, "hpFullInfoBox", "Infobox: full recovery", config::hpFullInfoBox, false);
		JPanel prayer = controls.section(p, "Prayer", false);
		controls.toggle(prayer, "hidePrayer", "Show prayer orb", config::hidePray, true);
		controls.tooltip("hidePrayer", "For a smaller dose reminder, enable Use vanilla orb rings under Layout and appearance.");
		mirror(prayer, "mirrorPrayer", config::mirrorPrayer);
		controls.color(controls.when(hp, () -> !config.disableOrbTimers() && config.orbHitpointsTimer()), "hitpointsTimerColor", "Ring / meter color", config::hitpointsTimerColor);
		controls.color(controls.when(hp, () -> !config.disableOrbTimers() && config.orbHitpointsTimer()), "hitpointsTimerFillColor", "Sweep / slices color", config::hitpointsTimerFillColor);
		JPanel prayerTimer = timer(prayer, "orbPrayerTimer", config::orbPrayerTimer, "prayerTimerStyle",
				InterfaceID.Orbs.ORB_PRAYER, () -> config.orbPrayerTimer() || config.orbPrayerRegenerationTimer());
		controls.color(controls.when(prayerTimer, config::orbPrayerTimer), "prayerTimerColor", "Ring / sweep color", config::prayerTimerColor);
		JPanel prayerDisplay = controls.when(prayerTimer, () -> config.orbPrayerTimer() && (OrbTimerStyles
				.resolve(config, InterfaceID.Orbs.ORB_PRAYER) == NativeTimerStyle.TAG_METERS
				|| OrbTimerStyles.resolve(config, InterfaceID.Orbs.ORB_PRAYER) == NativeTimerStyle.EIGHT_SLICES));
		controls.choice(prayerDisplay, "prayerOrbDisplay", "Prayer display", PrayerDisplay.values(),
				config::prayerOrbDisplay);
		controls.tooltip("prayerOrbDisplay",
				"Amount tracks remaining prayer; Countdown tracks the next point drained. Both uses two tag meters, or amount slices with a thin countdown arc.");
		controls.color(prayerDisplay, "prayerAmountColor", "Amount color", config::prayerAmountColor);
		controls.color(prayerDisplay, "prayerCountdownColor", "Countdown color", config::prayerCountdownColor);
		controls.color(controls.when(prayer, () -> !config.disableOrbTimers() && config.orbPrayerRegenerationTimer()), "prayerRegenerationColor", "Regeneration color", config::prayerRegenerationColor);
		controls.tooltip("orbPrayerTimer",
				"Use vanilla orb rings moves the flashing ring inside. To hide it, turn off Show prayer dose indicator in RuneLite’s Prayer plugin.");
		controls.toggle(controls.when(prayer, () -> !config.disableOrbTimers()), "orbPrayerRegenerationTimer",
				"Potion regeneration meter", config::orbPrayerRegenerationTimer, false);
		controls.tooltip("orbPrayerRegenerationTimer",
				"Uses the selected prayer style in a separate green inner meter. Synchronizes to the next game update after login; leaves drain and dose reminders intact.");
		controls.toggle(prayer, "prayerEmptyInfoBox", "Infobox: time until empty", config::prayerEmptyInfoBox, false);
		controls.toggle(prayer, "prayerRegenerationInfoBox", "Infobox: next potion restore",
				config::prayerRegenerationInfoBox, false);
		JPanel run = controls.section(p, "Run energy", false);
		controls.toggle(run, "hideRun", "Show run energy orb", config::hideRun, true);
		mirror(run, "mirrorRun", config::mirrorRun);
		JPanel runTimer = timer(run, "orbRunTimer", config::orbRunTimer, "runTimerStyle", InterfaceID.Orbs.ORB_RUNENERGY);
		controls.toggle(runTimer, "runRecoveryTimer", "Show recovery", config::runRecoveryTimer, false);
		controls.toggle(runTimer, "runDepletionTimer", "Show depletion", config::runDepletionTimer, false);
		controls.color(controls.when(run, () -> !config.disableOrbTimers() && config.orbRunTimer()), "runTimerColor", "Timer color", config::runTimerColor);
		controls.tooltip("orbRunTimer",
				"Gold progress toward the next energy percentage: fills while recovering, empties while draining. Pauses when energy does not change.");
		controls.toggle(run, "runFullInfoBox", "Infobox: full recovery", config::runFullInfoBox, false);
		controls.toggle(run, "runEmptyInfoBox", "Infobox: time until empty", config::runEmptyInfoBox, false);
		JPanel special = controls.section(p, "Special attack", false);
		controls.toggle(special, "hideSpec", "Show special attack orb", config::hideSpec, true);
		mirror(special, "mirrorSpecial", config::mirrorSpecial);
		timer(special, "orbSpecialTimer", config::orbSpecialTimer, "specialTimerStyle",
				InterfaceID.Orbs.ORB_SPECENERGY);
		controls.color(controls.when(special, () -> !config.disableOrbTimers() && config.orbSpecialTimer()), "specialTimerColor", "Timer color", config::specialTimerColor);
		controls.toggle(special, "specialNextInfoBox", "Infobox: next regeneration", config::specialNextInfoBox, false);
		controls.toggle(special, "specialFullInfoBox", "Infobox: full recovery", config::specialFullInfoBox, false);
		JPanel specialExtras = controls.when(special, () -> !config.hideSpec());
		controls.toggle(specialExtras, "showShieldSpecialOrb", "Shield special orb · Beta",
				config::showShieldSpecialOrb, false);
		controls.toggle(specialExtras, "hideExtraSpecialAttackBar", "Extra special-attack bar",
				config::hideExtraSpecialAttackBar, true);
		controls.tooltip("hideExtraSpecialAttackBar",
				"Show the additional special-attack meter below the orb, separate from its timer.");
		JPanel specialBar = controls.when(specialExtras, () -> !config.hideExtraSpecialAttackBar());
		controls.number(specialBar, "specialBarOffsetX", "Bar horizontal offset", config::specialBarOffsetX, -200, 200);
		controls.number(specialBar, "specialBarOffsetY", "Bar vertical offset", config::specialBarOffsetY, -200, 200);
		Map<String, JPanel> orbPages = new LinkedHashMap<>();
		orbPages.put("Minimap & compass", map);
		orbPages.put("Hitpoints", hp);
		orbPages.put("Prayer", prayer);
		orbPages.put("Run energy", run);
		orbPages.put("Special attack", special);
		selectedOrb.addActionListener(event ->
		{
			String selected = (String) selectedOrb.getSelectedItem();
			orbPages.forEach((name, body) ->
			{
				body.getParent().setVisible("All orbs".equals(selected) || name.equals(selected));
				if (name.equals(selected) && !body.isVisible())
					((JButton) body.getParent().getComponent(0)).doClick();
			});
			p.revalidate();
			p.repaint();
		});
		JPanel more = controls.section(p, "More settings", false);
		JPanel other = controls.section(more, "Other map controls", false);
		JPanel wilderness = controls.when(other, () -> settings.mode() == LayoutSettings.Mode.FREE);
		controls.toggle(wilderness, "separateWildernessLevel", "Separate Wilderness level", config::separateWildernessLevel, false);
		controls.toggle(wilderness, "hideWildernessSkull", "Hide Wilderness skull", config::hideWildernessSkull, false);
		controls.toggle(other, "hideGravestone", "Grave indicator", config::hideGravestone, true);
		controls.toggle(other, "hideXp", "XP button", config::hideXp, true);
		controls.toggle(other, "hideWorld", "World map", config::hideWorld, true);
		controls.toggle(other, "hideStore", "Store", config::hideStore, true);
		controls.toggle(other, "hideActivity", "Activity advisor", config::hideActivity, true);
		controls.toggle(other, "hideWiki", "Wiki banner", config::hideWiki, true);
		controls.toggle(other, "hideLogoutX", "Logout-X (Modern)", config::hideLogout, true);
		JPanel stacking = controls.section(more, "Stacking · front first", false);
		controls.orbOrder(stacking, config::orbStackOrder);
		controls.tooltip("orbStackOrder",
				"The front orb receives clicks where orbs overlap. Icons, numbers and timers move together.");
	}

	private void saveLayout(String key, String name)
	{
		if (settings.saved(key) && JOptionPane.showConfirmDialog(this, "Replace the saved " + name + " layout?",
				"Interface Layout", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION)
			return;
		settings.apply(() -> layoutResult(settings.layouts.save(key)));
	}

	private void layoutResult(String error)
	{
		if (error != null)
			SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this, error, "Interface Layout",
					JOptionPane.WARNING_MESSAGE));
	}

	private void savedLayouts(JPanel page)
	{
		JPanel layouts = controls.section(page, "Saved layouts", false);
		controls.button(layouts, "Save current as Small", () -> saveLayout(SavedLayouts.SMALL, "Small"));
		controls.button(layouts, "Save current as Large", () -> saveLayout(SavedLayouts.LARGE, "Large"));
		loadButton(layouts, SavedLayouts.SMALL, "Load Small");
		loadButton(layouts, SavedLayouts.LARGE, "Load Large");
		loadButton(layouts, SavedLayouts.PREVIOUS, "Restore previous layout");
		JPanel modes = controls.when(layouts, () -> settings.saved(SavedLayouts.SMALL) && settings.saved(SavedLayouts.LARGE));
		controls.toggle(modes, SavedLayouts.AUTO, "Switch by game size", settings::automaticLayouts, false);
		controls.tooltip(SavedLayouts.AUTO, "Use Small at or below either limit. Set a limit to 0 to ignore it. Manual loads last until the next resize. Save edits before resizing.");
		JPanel limits = controls.when(modes, settings::automaticLayouts);
		sizeStatus.setAlignmentX(0);
		limits.add(sizeStatus);
		controls.heading(limits, "Small if either is at most");
		controls.number(limits, SavedLayouts.WIDTH, "Small width (px)", () -> settings.threshold(SavedLayouts.WIDTH), 0, 16384);
		controls.number(limits, SavedLayouts.HEIGHT, "Small height (px)", () -> settings.threshold(SavedLayouts.HEIGHT), 0, 16384);
	}

	private void loadButton(JPanel layouts, String key, String name)
	{
		controls.button(controls.when(layouts, () -> settings.saved(key)), name,
				() -> settings.apply(() -> layoutResult(settings.layouts.load(key, false))));
	}

	private void generalPage(JPanel p)
	{
		JPanel editing = controls.section(p, "Editing", true);
		controls.toggle(editing, "editInterface", "Edit interface", config::editInterface, false);
		controls.number(editing, "editGrid", "Grouping grid", config::editGrid, 1, 32);
		controls.tooltip("editInterface",
				"Alt-drag to move; Shift-drag to group tabs. Shift-right-click a free control to align it to an edge. Alt-drag releases alignment. Detach custom anchors before edge alignment; move the grave or Wilderness indicator while it is visible.");
		controls.toggle(editing, "keepAnchorAssignments", "Keep anchor assignments",
			settings::keepAssignments, false);
		controls.tooltip("keepAnchorAssignments", "In anchor edit mode, drag a member outside to move it temporarily. Alt-right-click it to return. Use Detach to remove it permanently.");
		savedLayouts(p);
		JPanel beta = controls.section(p, "Equipment · Beta", false);
		controls.toggle(beta, "betaEquipmentPanel", "Enhanced equipment panel", config::betaEquipmentPanel, false);
		JPanel equipment = controls.when(beta, config::betaEquipmentPanel);
		controls.toggle(equipment, "betaEquipmentReducedTooltips", "Reduced equipment tooltips",
				config::betaEquipmentReducedTooltips, false);
		JPanel palette = controls.section(p, "Overlay colors", false);
		controls.toggle(palette, "customOverlayColors", "Custom overlay colors", config::customOverlayColors, false);
		controls.tooltip("customOverlayColors", "Off uses RuneLite's overlay background and the default text colors.");
		JPanel colors = controls.when(palette, config::customOverlayColors);
		controls.color(colors, "overlayBackgroundColor", "Background", config::overlayBackgroundColor);
		controls.color(colors, "overlayTextColor", "Text", config::overlayTextColor);
		controls.color(colors, "overlayHeadingColor", "Headings and accents", config::overlayHeadingColor);
		JPanel borders = controls.section(p, "Classic borders", false);
		controls.toggle(borders, "hideLeftBar", "Left border", config::hideLeftBar, true);
		controls.toggle(borders, "hideRightBar", "Right border", config::hideRightBar, true);
		controls.button(p, "Reset positions and groups...", () -> settings.set("resetLayoutPositions", true));
	}

	private void mirror(JPanel p, String key, java.util.function.BooleanSupplier value)
	{
		controls.toggle(controls.when(p, () -> !config.hideOrbTabs()), key, "Mirror number tab", value, false);
		controls.tooltip(key, "Swap the orb and number tab while keeping symbols and numbers upright.");
	}

	private JPanel timer(JPanel p, String key, java.util.function.BooleanSupplier enabled, String style, int component)
	{
		return timer(p, key, enabled, style, component, enabled);
	}

	private JPanel timer(JPanel p, String key, java.util.function.BooleanSupplier enabled, String style, int component,
			java.util.function.BooleanSupplier styleEnabled)
	{
		JPanel timers = controls.when(p, () -> !config.disableOrbTimers());
		controls.toggle(timers, key, "Show Beta timer", enabled, false);
		JPanel options = controls.when(timers, styleEnabled);
		controls.choice(options, style, "Timer style", NativeTimerStyle.values(),
				() -> OrbTimerStyles.resolve(config, component),
				value -> settings.set(style, OrbTimerStyle.valueOf(value.name())));
		controls.tooltip(style,
				"Inset sweep shades the orb; Tag meters use small bars; Quiet rims use a thin arc; Eight slices use wedges. All styles support number tabs and circles. Tag meters sit below circles.");
		return options;
	}

}
