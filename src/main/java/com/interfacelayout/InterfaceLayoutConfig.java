/*
 * Copyright (c) 2025, cue <https://github.com/its-cue>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package com.interfacelayout;

import com.interfacelayout.layout.orbs.OrbLayout;

import static com.interfacelayout.layout.orbs.OrbConstants.ConfigGroup.GROUP_NAME;
import com.interfacelayout.layout.orbs.OrbConstants.ConfigKeys;
import com.interfacelayout.layout.orbs.OrbConstants.Layout;
import com.interfacelayout.layout.orbs.widget.elements.Orbs;
import java.awt.event.KeyEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;

@ConfigGroup(GROUP_NAME)
public interface InterfaceLayoutConfig extends Config
{

	@net.runelite.client.config.ConfigSection(name = "Overlay colors", description = "Equipment panel and preview colors", position = 6, closedByDefault = true)
	String overlayColors = "overlayColors";

	@ConfigItem(keyName = "customOverlayColors", name = "Custom overlay colors", description = "Use custom colors instead of RuneLite's overlay background and the default text colors.", section = overlayColors, position = 0, hidden = true)
	default boolean customOverlayColors()
	{
		return false;
	}

	@net.runelite.client.config.Alpha
	@ConfigItem(keyName = "overlayBackgroundColor", name = "Background", description = "Custom overlay background and opacity.", section = overlayColors, position = 1, hidden = true)
	default java.awt.Color overlayBackgroundColor()
	{
		return new java.awt.Color(25, 28, 27, 248);
	}

	@ConfigItem(keyName = "overlayTextColor", name = "Text", description = "Custom overlay text color.", section = overlayColors, position = 2, hidden = true)
	default java.awt.Color overlayTextColor()
	{
		return new java.awt.Color(216, 216, 204);
	}

	@ConfigItem(keyName = "overlayHeadingColor", name = "Headings and accents", description = "Custom headings, borders and button text.", section = overlayColors, position = 3, hidden = true)
	default java.awt.Color overlayHeadingColor()
	{
		return new java.awt.Color(239, 210, 139);
	}

	@ConfigSection(name = "<html>Settings have been moved<br>to the side panel</html>", description = "Enable the sidebar icon below to open Menu Tabs, Orbs, Anchors and General.", position = -5, closedByDefault = false)
	String editorInfo = "editorInfo";

	@ConfigItem(keyName = "showSidePanel", name = "Show side panel icon", description = "Show the Interface Layout editor in the sidebar.", section = editorInfo, position = -3)
	default boolean showSidePanel()
	{
		return true;
	}

	enum NativeTimerStyle
	{
		INSET_SWEEP("Inset sweep"), TAG_METERS("Tag meters"), QUIET_RIMS("Quiet rims"), EIGHT_SLICES("Eight slices");

		private final String label;

		NativeTimerStyle(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum PrayerDisplay
	{
		DRAIN("Drain only"), AMOUNT("Amount only"), BOTH("Amount + drain");

		private final String label;

		PrayerDisplay(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum OrbTimerStyle
	{
		CURRENT, INSET_SWEEP, TAG_METERS, QUIET_RIMS, EIGHT_SLICES
	}

	@net.runelite.client.config.Alpha
	@ConfigItem(keyName = "hitpointsTimerColor", name = "HP ring / meter color", description = "Color and transparency of this timer layer.", hidden = true)
	default java.awt.Color hitpointsTimerColor()
	{
		return new java.awt.Color(255, 12, 5);
	}

	@net.runelite.client.config.Alpha
	@ConfigItem(keyName = "hitpointsTimerFillColor", name = "HP sweep / slices color", description = "Color and transparency of this timer layer.", hidden = true)
	default java.awt.Color hitpointsTimerFillColor()
	{
		return new java.awt.Color(255, 216, 170);
	}

	@net.runelite.client.config.Alpha
	@ConfigItem(keyName = "prayerTimerColor", name = "Prayer ring / sweep color", description = "Color and transparency of this timer layer.", hidden = true)
	default java.awt.Color prayerTimerColor()
	{
		return new java.awt.Color(120, 185, 255);
	}

	@net.runelite.client.config.Alpha
	@ConfigItem(keyName = "prayerAmountColor", name = "Prayer amount color", description = "Color and transparency of this timer layer.", hidden = true)
	default java.awt.Color prayerAmountColor()
	{
		return new java.awt.Color(125, 219, 231);
	}

	@net.runelite.client.config.Alpha
	@ConfigItem(keyName = "prayerCountdownColor", name = "Prayer countdown color", description = "Color and transparency of this timer layer.", hidden = true)
	default java.awt.Color prayerCountdownColor()
	{
		return new java.awt.Color(240, 238, 227);
	}

	@net.runelite.client.config.Alpha
	@ConfigItem(keyName = "prayerRegenerationColor", name = "Prayer regeneration color", description = "Color and transparency of this timer layer.", hidden = true)
	default java.awt.Color prayerRegenerationColor()
	{
		return new java.awt.Color(139, 231, 174);
	}

	@net.runelite.client.config.Alpha
	@ConfigItem(keyName = "runTimerColor", name = "Run timer color", description = "Color and transparency of this timer layer.", hidden = true)
	default java.awt.Color runTimerColor()
	{
		return new java.awt.Color(239, 208, 87);
	}

	@net.runelite.client.config.Alpha
	@ConfigItem(keyName = "specialTimerColor", name = "Special timer color", description = "Color and transparency of this timer layer.", hidden = true)
	default java.awt.Color specialTimerColor()
	{
		return new java.awt.Color(0, 207, 255);
	}

	@ConfigItem(keyName = "hitpointsTimerStyle", name = "HP timer style", description = "Beta timer style for the hitpoints orb.", hidden = true)
	default OrbTimerStyle hitpointsTimerStyle()
	{
		return OrbTimerStyle.CURRENT;
	}

	@ConfigItem(keyName = "prayerTimerStyle", name = "Prayer timer style", description = "Beta timer style for the prayer orb.", hidden = true)
	default OrbTimerStyle prayerTimerStyle()
	{
		return OrbTimerStyle.CURRENT;
	}

	@ConfigItem(keyName = "specialTimerStyle", name = "Special timer style", description = "Beta timer style for the special-attack orb.", hidden = true)
	default OrbTimerStyle specialTimerStyle()
	{
		return OrbTimerStyle.CURRENT;
	}

	@ConfigItem(keyName = "runRecoveryTimer", name = "Run recovery", description = "Show the run-energy ring while energy recovers.", hidden = true)
	default boolean runRecoveryTimer()
	{
		return true;
	}

	@ConfigItem(keyName = "runDepletionTimer", name = "Run depletion", description = "Show the run-energy ring while energy drains.", hidden = true)
	default boolean runDepletionTimer()
	{
		return true;
	}

	@ConfigItem(keyName = "orbRunTimer", name = "Run energy timer", description = "Show recovery or depletion toward the next percentage point in the run orb.", hidden = true)
	default boolean orbRunTimer()
	{
		return false;
	}

	@ConfigItem(keyName = "orbPrayerRegenerationTimer", name = "Prayer regeneration timer", description = "Show a separate meter toward the next prayer-regeneration potion pulse.", hidden = true)
	default boolean orbPrayerRegenerationTimer()
	{
		return false;
	}

	@ConfigItem(keyName = "hpNextInfoBox", name = "HP next regeneration infobox", description = "Show time until the next natural hitpoints restoration.", hidden = true)
	default boolean hpNextInfoBox()
	{
		return false;
	}

	@ConfigItem(keyName = "hpFullInfoBox", name = "HP full recovery infobox", description = "Estimate time until full hitpoints with current natural regeneration and equipment.", hidden = true)
	default boolean hpFullInfoBox()
	{
		return false;
	}

	@ConfigItem(keyName = "specialNextInfoBox", name = "Special next regeneration infobox", description = "Show time until the next 10 percent special-energy restoration.", hidden = true)
	default boolean specialNextInfoBox()
	{
		return false;
	}

	@ConfigItem(keyName = "specialFullInfoBox", name = "Special full recovery infobox", description = "Estimate time until full special energy.", hidden = true)
	default boolean specialFullInfoBox()
	{
		return false;
	}

	@ConfigItem(keyName = "runFullInfoBox", name = "Run full recovery infobox", description = "Estimate time until full run energy while recovering; pause while running.", hidden = true)
	default boolean runFullInfoBox()
	{
		return false;
	}

	@ConfigItem(keyName = "runEmptyInfoBox", name = "Run depletion infobox", description = "Estimate time until run energy runs out using the observed depletion rate.", hidden = true)
	default boolean runEmptyInfoBox()
	{
		return false;
	}

	@ConfigItem(keyName = "prayerEmptyInfoBox", name = "Prayer depletion infobox", description = "Estimate time until prayer runs out with current prayers, bonus and known potion regeneration.", hidden = true)
	default boolean prayerEmptyInfoBox()
	{
		return false;
	}

	@ConfigItem(keyName = "prayerRegenerationInfoBox", name = "Prayer regeneration infobox", description = "Show time until the next prayer-regeneration potion pulse.", hidden = true)
	default boolean prayerRegenerationInfoBox()
	{
		return false;
	}

	@ConfigItem(keyName = "runTimerStyle", name = "Run timer style", description = "Beta timer style for the run-energy orb.", hidden = true)
	default OrbTimerStyle runTimerStyle()
	{
		return OrbTimerStyle.CURRENT;
	}

	@ConfigItem(keyName = "vanillaOrbRings", name = "Use vanilla orb rings", description = "Fit RuneLite’s prayer dose reminder, Prayer Flick line and regeneration rings inside the orbs.", hidden = true)
	default boolean vanillaOrbRings()
	{
		return false;
	}

	@ConfigItem(keyName = "disableOrbTimers", name = "Disable orb timers", description = "Pause custom orb timers without changing individual timer choices.", hidden = true)
	default boolean disableOrbTimers()
	{
		return false;
	}

	@ConfigItem(keyName = "nativeOrbTimerStyle", name = "Native orb timer style", description = "Beta timer appearance for native orbs with number tabs.", hidden = true)
	default NativeTimerStyle nativeOrbTimerStyle()
	{
		return NativeTimerStyle.INSET_SWEEP;
	}

	@ConfigItem(keyName = "prayerOrbDisplay", name = "Prayer display", description = "Prayer amount, next-point countdown, or both for Tag meters and Eight slices.", hidden = true)
	default PrayerDisplay prayerOrbDisplay()
	{
		return PrayerDisplay.BOTH;
	}

	@ConfigItem(keyName = "editorLastCompactLayout", name = "Last compact layout", description = "Remember the chosen compact preset when returning to the normal map.", hidden = true)
	default OrbLayout editorLastCompactLayout()
	{
		return OrbLayout.VERTICAL;
	}

	String betaFeatures = "betaFeatures";

	@ConfigItem(keyName = "betaEquipmentPanel", name = "Beta equipment panel", description = "Compact equipment bonuses and current spellbook on the equipment sidebar card. The top-left question mark explains set effects, target conditions and weapon speed adjusted for style and gear. Off by default.", section = betaFeatures, position = 0, hidden = true)
	default boolean betaEquipmentPanel()
	{
		return false;
	}

	@ConfigItem(keyName = "betaEquipmentReducedTooltips", name = "Reduced tooltips", description = "Shorten the numeric card and control tooltips. The question mark still shows equipment-effect details.", section = betaFeatures, position = 1, hidden = true)
	default boolean betaEquipmentReducedTooltips()
	{
		return false;
	}

	@ConfigItem(keyName = "specialBarOffsetX", name = "Extra bar horizontal offset", description = "Move the additional special-attack bar left or right relative to the orb.", hidden = true)
	default int specialBarOffsetX()
	{
		return 0;
	}

	@ConfigItem(keyName = "specialBarOffsetY", name = "Extra bar vertical offset", description = "Move the additional special-attack bar up or down relative to the orb.", hidden = true)
	default int specialBarOffsetY()
	{
		return 0;
	}

	@ConfigItem(keyName = "hideExtraSpecialAttackBar", name = "Hide extra special-attack bar", description = "Hide the small secondary meter beneath the special-attack orb. Keeps the orb, its number and normal special-attack controls.", section = betaFeatures, position = 2, hidden = true)
	default boolean hideExtraSpecialAttackBar()
	{
		return false;
	}

	@ConfigItem(keyName = "showShieldSpecialOrb", name = "Show shield special orb", description = "Show a movable shield-charge orb using the game's existing shield special action. The native special orb must remain visible. Uses the current resource pack; off by default.", section = betaFeatures, position = 3, hidden = true)
	default boolean showShieldSpecialOrb()
	{
		return false;
	}

	@ConfigItem(keyName = "hideOrbTabs", name = "Circular orbs (hide number tabs)", description = "Hide the number tabs beside HP, Prayer, Run and Special, with a clean circular rim and matching click areas. The free-position minimap frame setting controls the map and compass surround. Keeps native fill, icons and actions. Temporarily shows native artwork while editing the layout.", section = betaFeatures, position = 4, hidden = true)
	default boolean hideOrbTabs()
	{
		return false;
	}

	enum OrbContent
	{
		NUMBER_ONLY("Number only"), ICON_ONLY("Icon only"), ICON_AND_NUMBER("Small icon and number");

		private final String label;

		OrbContent(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigItem(keyName = "orbContent", name = "Circular orb contents", description = "Contents inside circular orbs: the native number, the icon, or a small icon above the number. Used with Circular orbs enabled.", section = betaFeatures, position = 5, hidden = true)
	default OrbContent orbContent()
	{
		return OrbContent.ICON_AND_NUMBER;
	}

	enum OrbRim
	{
		SILVER("Silver"), DARK_GREY("Dark grey"), NONE("None"), THIN_BLACK("Thin black");

		private final String label;

		OrbRim(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigItem(keyName = "orbRim", name = "Circular orb rim", description = "Rim color for circular frames, including Soulreaper and shield orbs. None removes the custom rim without changing the contents or actions.", section = betaFeatures, position = 6, hidden = true)
	default OrbRim orbRim()
	{
		return OrbRim.SILVER;
	}

	@ConfigItem(keyName = "orbHitpointsTimer", name = "HP regeneration timer", description = "Estimate the next natural HP change, accounting for Rapid Heal. Uses a translucent inset wedge on native orbs and an inner ring on circular orbs.", section = betaFeatures, position = 7, hidden = true)
	default boolean orbHitpointsTimer()
	{
		return true;
	}

	@ConfigItem(keyName = "orbSpecialTimer", name = "Special regeneration timer", description = "Estimate the next special-energy regeneration, accounting for Lightbearer. Uses a translucent inset wedge on native orbs and an inner ring on circular orbs.", section = betaFeatures, position = 8, hidden = true)
	default boolean orbSpecialTimer()
	{
		return true;
	}

	@ConfigItem(keyName = "orbPrayerTimer", name = "Prayer drain timer", description = "Count down counterclockwise to the next prayer point drained, using active prayers and equipment prayer bonus. Uses the selected Beta timer style with Number tabs or Circles only; keeps the potion-dose reminder separate.", section = betaFeatures, position = 9, hidden = true)
	default boolean orbPrayerTimer()
	{
		return true;
	}

	enum HorizontalAnchor
	{
		LEFT, RIGHT;

		public boolean isLeft()
		{
			return this == LEFT;
		}

		public boolean isRight()
		{
			return this == RIGHT;
		}
	}

	enum VerticalAnchor
	{
		TOP, BOTTOM;

		public boolean isTop()
		{
			return this == TOP;
		}

		public boolean isBottom()
		{
			return this == BOTTOM;
		}
	}

	@Getter
	@RequiredArgsConstructor
	enum TogglePlacement
	{
		DEFAULT(Layout.DEFAULT_MINIMAP_BUTTON_X, Layout.DEFAULT_MINIMAP_BUTTON_Y),
		ABOVE_XP(Layout.ABOVE_XP_MINIMAP_BUTTON_X, Layout.ABOVE_XP_MINIMAP_BUTTON_Y),
		BELOW_MAP(Layout.BELOW_MAP_MINIMAP_BUTTON_X, Layout.BELOW_MAP_MINIMAP_BUTTON_Y),
		BELOW_X(Layout.BELOW_X_MINIMAP_BUTTON_X, Layout.BELOW_X_MINIMAP_BUTTON_Y);

		private final int x;
		private final int y;
	}

	@Getter
	enum HotkeyOptions
	{
		MINIMAP_BUTTON, MINIMAP, DETACHED_MINIMAP, EDIT_MODE, COMPASS
	}

	@ConfigItem(keyName = ConfigKeys.ORB_LAYOUT, name = "Orb arrangement", description = "Free Position lets you Alt-drag and anchor the native minimap, individual orbs and compass in resizable modes. The compass follows the minimap until positioned separately. Preset arrangements apply when Hide minimap is enabled.", section = hideAndSwapUpdate, position = 0, hidden = true)
	default OrbLayout layout()
	{
		return OrbLayout.FREE_POSITION;
	}

	enum MinimapFrame
	{
		NATIVE("Native / resource pack"), CIRCULAR("Clean rims");

		private final String label;

		MinimapFrame(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigItem(keyName = "minimapFrame", name = "Free minimap frame", description = "Keep the native or resource-pack surround, or use the Circular orb rim for the free-position minimap and compass. The native surround moves with the minimap; its combined compass socket stays part of that artwork.", section = hideAndSwapUpdate, position = 13, hidden = true)
	default MinimapFrame minimapFrame()
	{
		return MinimapFrame.NATIVE;
	}

	enum MinimapShape
	{
		ROUND("Round"), SQUARE("Square (wide)");
		private final String label;

		MinimapShape(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigItem(keyName = "minimapShape", name = "Minimap shape", description = "Square shows a wider, shorter area at the same zoom. Resizable modes only.", section = hideAndSwapUpdate, hidden = true)
	default MinimapShape minimapShape()
	{
		return MinimapShape.ROUND;
	}

	@Range(min = 75, max = 150)
	@ConfigItem(keyName = "minimapSize", name = "Minimap size (%)", description = "Change the visible map area without stretching it. Custom sizes use a simple rim; 100% Round restores the native frame option.", section = hideAndSwapUpdate, hidden = true)
	default int minimapSize()
	{
		return 100;
	}

	@ConfigItem(keyName = "showMinimapFrame", name = "Show minimap frame", description = "Show or hide the map surround without changing resource pack settings.", section = hideAndSwapUpdate, hidden = true)
	default boolean showMinimapFrame()
	{
		return true;
	}

	@ConfigItem(keyName = "showCompassFrame", name = "Show compass frame", description = "Show the separate compass frame. The compass socket in Native minimap artwork remains part of that artwork; choose Clean rims to remove it.", section = hideAndSwapUpdate, hidden = true)
	default boolean showCompassFrame()
	{
		return true;
	}

	String layout = "layout";

	@Range(min = 0, max = 200)
	@ConfigItem(keyName = ConfigKeys.VERTICAL_Y_ADJUSTMENT, name = "Vertical offset", description = "Move a compact preset upward by this many pixels. Does not change Free Position.", section = layout, position = 1, hidden = true)
	default int verticalYAdjustment()
	{
		return 0;
	}

	@ConfigItem(keyName = ConfigKeys.VERTICAL_ANCHOR, name = "Vertical anchor", description = "Top or bottom edge used by compact presets. Does not change Free Position.", section = layout, position = 2, hidden = true)
	default VerticalAnchor verticalAnchor()
	{
		return VerticalAnchor.BOTTOM;
	}

	@ConfigItem(keyName = ConfigKeys.HORIZONTAL_ANCHOR, name = "Horizontal anchor", description = "Left or right edge used by compact presets. Does not change Free Position.", section = layout, position = 3, hidden = true)
	default HorizontalAnchor horizontalAnchor()
	{
		return HorizontalAnchor.RIGHT;
	}

	@ConfigItem(keyName = ConfigKeys.DISABLE_REORDERING, name = "Keep hidden orb slots", description = "Keep preset orb slots in place when an orb is hidden. Free-position orbs always keep their saved positions.", section = layout, position = 4, hidden = true)
	default boolean disableReordering()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.LEAVE_EMPTY_SPACE, name = "Keep preset container size", description = "Keep the preset container's empty space after hiding orbs. Does not change Free Position.", section = layout, position = 5, hidden = true)
	default boolean leaveEmptySpace()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.ENABLE_ORB_SWAPPING, name = "Swap preset orb slots", description = "In preset arrangements, enable Edit interface and drag HP, Prayer, Run or Special onto another orb to swap slots. Free Position uses RuneLite Alt-drag instead.", section = layout, position = 6, hidden = true)
	default boolean enableOrbSwapping()
	{
		return false;
	}

	@ConfigItem(keyName = "dockMapAboveTabs", name = "Dock above closed tabs", description = "Move visible map controls above closed tabs in Resizable Modern.", hidden = true)
	default boolean dockMapAboveTabs()
	{
		return false;
	}

	@ConfigItem(keyName = "dockAnchored", name = "Include anchored controls", description = "Temporarily dock map controls assigned to Interface Layout anchors.", hidden = true)
	default boolean dockAnchored()
	{
		return false;
	}

	@Range(min = -500, max = 500)
	@ConfigItem(keyName = "dockOffsetX", name = "Dock horizontal offset", description = "Move the dock left or right from the tab edge.", hidden = true)
	default int dockOffsetX()
	{
		return 0;
	}

	@Range(min = 0, max = 500)
	@ConfigItem(keyName = "dockGap", name = "Dock gap", description = "Pixels between the dock and the tabs.", hidden = true)
	default int dockGap()
	{
		return 4;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_MINIMAP_WITH_SIDE_PANEL, name = "Hide preset with side panel", description = "Hide the minimap, compass and orbs with the side panel, with or without Hide minimap enabled (resizable-modern only).", section = layout, position = 7, hidden = true)
	default boolean hideMinimapWithSidePanel()
	{
		return false;
	}

	String button = "button";

	@ConfigItem(keyName = ConfigKeys.MINIMAP_TOGGLE_BUTTON, name = "Hide the toggle button", description = "Hide/show the minimap toggle button", section = button, position = 0, hidden = true)
	default boolean hideMinimapToggle()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.RIGHT_CLICK_TOGGLE_BUTTONS, name = "Right click the toggle button", description = "Deprioritizes the toggle menu so it requires a right-click to interact with", section = button, position = 1, hidden = true)
	default boolean rightClickToggleButtons()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.MINIMAP_BUTTON_PLACEMENT, name = "Toggle location", description = "Select the desired location of the toggle button while the minimap is visible", section = button, position = 2, hidden = true)
	default TogglePlacement minimapTogglePlacement()
	{
		return TogglePlacement.DEFAULT;
	}

	@ConfigSection(name = "Keyboard shortcut", description = "Choose a shortcut and the action it controls.", closedByDefault = true, position = 9)
	String hotkey = "hotkey";

	@ConfigItem(keyName = ConfigKeys.HOTKEY_KEYBIND, name = "Keybind", description = "Shortcut for the selected action. Use a modifier such as Shift or Ctrl to avoid normal game keys.", section = hotkey, position = 0)
	default Keybind hotkeyKeybind()
	{
		return new Keybind(KeyEvent.VK_INSERT, KeyEvent.SHIFT_DOWN_MASK);
	}

	@ConfigItem(keyName = ConfigKeys.HOTKEY_TOGGLE_OPTION, name = "Select toggle", description = "Select what the hotkey will control", section = hotkey, position = 1)
	default HotkeyOptions toggleOption()
	{
		return HotkeyOptions.EDIT_MODE;
	}

	@ConfigItem(keyName = ConfigKeys.ENABLE_MINIMAP_OVERLAY, name = "Show separate minimap", description = "Show a separate minimap while Hide minimap is enabled in a resizable mode. Free Position can move the native minimap instead, retaining other plugins' minimap overlays.<br>"
			+ "Warning: this minimap is not supported by plugins that display overlays on the minimap (names, marker tiles, lines, etc.)", section = layout, position = 30, hidden = true)
	default boolean showMinimapInCompactView()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.ENABLE_OVERLAY_TOGGLE_OPTION, name = "Separate minimap toggle", description = "Display an option on the minimap button to hide/show the separate minimap", section = layout, position = 31, hidden = true)
	default boolean showToggleOnMinimapButton()
	{
		return true;
	}

	@ConfigItem(keyName = ConfigKeys.ENABLE_LOGOUT_X_OVERLAY, name = "Separate minimap Logout-X", description = "Show a functional Logout-X on the separate minimap (only works in resizable-modern) <br>", section = layout, position = 32, hidden = true)
	default boolean showOverlayLogoutX()
	{
		return false;
	}

	String hideAndSwapUpdate = "hideAndSwapUpdate";

	@ConfigItem(keyName = ConfigKeys.MINIMAP, name = "Hide minimap", description = "Hide the native minimap in resizable modes. Preset arrangements also compact the orbs; Free Position retains saved minimap, orb and compass positions when hidden.", section = hideAndSwapUpdate, position = 1, hidden = true)
	default boolean hideMinimap()
	{
		return false;
	}

	@ConfigItem(keyName = "hideMinimapIcons", name = "Hide minimap icons", description = "Hide landmarks only. Keeps dots, flags, and guidance arrows.", hidden = true)
	default boolean hideMinimapIcons()
	{
		return false;
	}

	@ConfigItem(keyName = "excludeBank", name = "Exclude bank", description = "Keep bank icons visible.", hidden = true)
	default boolean excludeBank()
	{
		return false;
	}

	@ConfigItem(keyName = "excludeWater", name = "Exclude water sources", description = "Keep water and stagnant water sources visible.", hidden = true)
	default boolean excludeWater()
	{
		return false;
	}

	@ConfigItem(keyName = "excludeDungeon", name = "Exclude dungeons", description = "Keep dungeon entrances visible.", hidden = true)
	default boolean excludeDungeon()
	{
		return false;
	}

	@ConfigItem(keyName = "excludeQuest", name = "Exclude quest icons", description = "Keep quest starts visible.", hidden = true)
	default boolean excludeQuest()
	{
		return false;
	}

	@ConfigItem(keyName = "excludeDiary", name = "Exclude achievement diary", description = "Keep Achievement Diary taskmasters visible.", hidden = true)
	default boolean excludeDiary()
	{
		return false;
	}

	@ConfigItem(keyName = "excludeAgility", name = "Exclude agility icons", description = "Keep agility courses and shortcuts visible.", hidden = true)
	default boolean excludeAgility()
	{
		return false;
	}

	@ConfigItem(keyName = "hideCompassWithMinimap", name = "Hide compass with minimap", description = "Hide the compass when Hide minimap is enabled. Keeps the separate compass setting.", hidden = true)
	default boolean hideCompassWithMinimap()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.COMPASS, name = "Hide compass", description = "Hide the compass. Show it again here; Free Position keeps its saved location.", section = hideAndSwapUpdate, position = 2, hidden = true)
	default boolean hideCompass()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HP_ORB_SLOT, name = "Compact HP slot", description = "", hidden = true)
	default Orbs orbInHPSlot()
	{
		return Orbs.HP_ORB_CONTAINER;
	}

	@ConfigItem(keyName = ConfigKeys.PRAYER_ORB_SLOT, name = "Compact Prayer slot", description = "", hidden = true)
	default Orbs orbInPrayerSlot()
	{
		return Orbs.PRAYER_ORB_CONTAINER;
	}

	@ConfigItem(keyName = ConfigKeys.RUN_ORB_SLOT, name = "Compact Run slot", description = "", hidden = true)
	default Orbs orbInRunSlot()
	{
		return Orbs.RUN_ORB_CONTAINER;
	}

	@ConfigItem(keyName = ConfigKeys.SPECIAL_ORB_SLOT, name = "Compact Spec slot", description = "", hidden = true)
	default Orbs orbInSpecialSlot()
	{
		return Orbs.SPEC_ORB_CONTAINER;
	}

	@ConfigItem(keyName = ConfigKeys.HP_ORB_SLOT_VANILLA, name = "Vanilla HP slot", description = "", hidden = true)
	default Orbs orbInHpSlotVanilla()
	{
		return Orbs.HP_ORB_CONTAINER;
	}

	@ConfigItem(keyName = ConfigKeys.PRAYER_ORB_SLOT_VANILLA, name = "Vanilla Prayer slot", description = "", hidden = true)
	default Orbs orbInPrayerSlotVanilla()
	{
		return Orbs.PRAYER_ORB_CONTAINER;
	}

	@ConfigItem(keyName = ConfigKeys.RUN_ORB_SLOT_VANILLA, name = "Vanilla Run slot", description = "", hidden = true)
	default Orbs orbInRunSlotVanilla()
	{
		return Orbs.RUN_ORB_CONTAINER;
	}

	@ConfigItem(keyName = ConfigKeys.SPECIAL_ORB_SLOT_VANILLA, name = "Vanilla Spec slot", description = "", hidden = true)
	default Orbs orbInSpecialSlotVanilla()
	{
		return Orbs.SPEC_ORB_CONTAINER;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_HP, name = "Hide HP", description = "Hide this control. Show it again here; Free Position keeps the saved location.", section = hideAndSwapUpdate, position = 3, hidden = true)
	default boolean hideHp()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_PRAYER, name = "Hide Prayer", description = "Hide this control. Show it again here; Free Position keeps the saved location.", section = hideAndSwapUpdate, position = 4, hidden = true)
	default boolean hidePray()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_RUN, name = "Hide Run", description = "Hide this control. Show it again here; Free Position keeps the saved location.", section = hideAndSwapUpdate, position = 5, hidden = true)
	default boolean hideRun()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_SPEC, name = "Hide Special", description = "Hide this control. Show it again here; Free Position keeps the saved location.", section = hideAndSwapUpdate, position = 6, hidden = true)
	default boolean hideSpec()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_XP, name = "Hide XP", description = "Hide this control. Show it again here; Free Position keeps the saved location.", section = hideAndSwapUpdate, position = 7, hidden = true)
	default boolean hideXp()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_WORLD, name = "Hide World Map", description = "Hide the World Map button. Show it again here if you need to open the map with the button.", section = hideAndSwapUpdate, position = 8, hidden = true)
	default boolean hideWorld()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_STORE, name = "Hide Store", description = "Hide this control. Show it again here; Free Position keeps the saved location.", section = hideAndSwapUpdate, position = 9, hidden = true)
	default boolean hideStore()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_ACTIVITY, name = "Hide Activity Advisor", description = "Hide this control. Show it again here; Free Position keeps the saved location.", section = hideAndSwapUpdate, position = 10, hidden = true)
	default boolean hideActivity()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_WIKI, name = "Hide Wiki banner", description = "Hide this control. Show it again here; Free Position keeps the saved location.", section = hideAndSwapUpdate, position = 11, hidden = true)
	default boolean hideWiki()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_LOGOUT_X, name = "Hide Logout-X (Modern)", description = "Hide the X beside the minimap in Resizable Modern. Fixed and Resizable Classic use the Logout menu tab instead.", section = hideAndSwapUpdate, position = 12, hidden = true)
	default boolean hideLogout()
	{
		return false;
	}

	@ConfigItem(keyName = ConfigKeys.HIDE_GRID, name = "Hide Grid Master (Legacy)", description = "", hidden = true)
	default boolean hideGrid()
	{
		return false;
	}

	String menu = "menu";

	@ConfigItem(keyName = "menuLayout", name = "Menu arrangement", description = "Alt-drag bars in any arrangement. Vertical left/right are initial positions, not locks. Use Shift-drag to detach or join stones in vertical or Free position groups.", section = menu, position = 0, hidden = true)
	default com.interfacelayout.layout.menu.MenuStoneController.Layout menuLayout()
	{
		return com.interfacelayout.layout.menu.MenuStoneController.Layout.VANILLA_HORIZONTAL;
	}

	@ConfigItem(keyName = "menuDirection", name = "Initial bar direction", description = "Initial direction in Free position. Existing bars keep their direction. Joining two separate stones side-by-side makes a row; above or below makes a column.", section = menu, position = 1, hidden = true)
	default com.interfacelayout.layout.menu.MenuStoneController.Direction menuDirection()
	{
		return com.interfacelayout.layout.menu.MenuStoneController.Direction.VERTICAL;
	}

	@ConfigItem(keyName = "menuOverlayButtons", name = "Use overlay menu buttons", description = "Replace visible menu tabs with scalable overlay buttons using your resource-pack icons by default, with optional Faithful contours artwork and active game/resource-pack backgrounds. Works in Fixed, Classic and Modern. Existing bars, hiding and grouping are retained; native interface contents are unchanged.", section = menu, position = 9, hidden = true)
	default boolean menuOverlayButtons()
	{
		return false;
	}

	@Range(min = 25, max = 200)
	@net.runelite.client.config.Units(net.runelite.client.config.Units.PERCENT)
	@ConfigItem(keyName = "menuGroupSize", name = "Resize menu tabs (%)", description = "Scale all replacement menu buttons and their click areas together. Only applies with Use overlay menu buttons enabled. 100% follows the native tab size. Orbs and interface contents are unchanged.", section = menu, position = 10, hidden = true)
	default int menuGroupSize()
	{
		return 100;
	}

	@ConfigItem(keyName = "menuKeepNativeIcons", name = "Keep icons at native size", description = "Keep overlay menu icons centred at their native size when buttons are enlarged. Below 100%, icons shrink with the buttons. Off scales the icons with the buttons at every size.", section = menu, position = 11, hidden = true)
	default boolean menuKeepNativeIcons()
	{
		return false;
	}

	enum DrawerDirection
	{
		UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);

		public final int dx, dy;

		DrawerDirection(int dx, int dy)
		{
			this.dx = dx;
			this.dy = dy;
		}

		@Override
		public String toString()
		{
			return name().charAt(0) + name().substring(1).toLowerCase(java.util.Locale.ROOT);
		}
	}

	@ConfigItem(keyName = "menuDrawers", name = "Tab drawers", description = "Right-click a group to make it a drawer.", hidden = true)
	default boolean menuDrawers()
	{
		return false;
	}

	@ConfigItem(keyName = "drawerDirection", name = "Open toward", description = "Preferred direction for expanding tab drawers.", hidden = true)
	default DrawerDirection drawerDirection()
	{
		return DrawerDirection.UP;
	}

	@ConfigItem(keyName = "collapseDrawer", name = "Close after selecting", description = "Close the drawer after selecting a tab.", hidden = true)
	default boolean collapseDrawer()
	{
		return true;
	}

	enum MenuIconStyle
	{
		RESOURCE_PACK("Resource pack"), FAITHFUL_CONTOURS("Faithful contours"), GAME("Game artwork");

		private final String label;

		MenuIconStyle(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigItem(keyName = "menuOverlayIconStyle", name = "Overlay icon style", description = "Resource pack uses active icon replacements, with Faithful contours for missing icons. Faithful contours always uses the bundled artwork where available. Game artwork uses the current game or pack icon without redrawing its contours. Tab backgrounds follow your active resource pack.", section = menu, position = 12, hidden = true)
	default MenuIconStyle menuOverlayIconStyle()
	{
		return MenuIconStyle.RESOURCE_PACK;
	}

	@Range(min = 0, max = 20)
	@ConfigItem(keyName = "menuSpacing", name = "Stone spacing", description = "Pixels between visible stones. Hidden stones close the gap without changing the group's saved position.", section = menu, position = 2, hidden = true)
	default int menuSpacing()
	{
		return 0;
	}

	@ConfigItem(keyName = "menuRestoreLogoutTab", name = "Restore logout stone (Modern)", description = "Move Modern's existing logout X onto a menu-tab background. Off uses the bare X. Both can join custom menu groups; Native rows leaves the bare X at the minimap. Native buttons retain the original click area; overlay buttons use the configured size. Hide Logout-X is retained. Fixed and Classic already have logout tabs.", section = menu, position = 8, hidden = true)
	default boolean restoreLogoutTab()
	{
		return false;
	}

	@ConfigItem(keyName = "allowClicksThroughGaps", name = "Allow clicks through gaps", description = "Allow game clicks between and immediately around visible menu stones. Disable to block these gaps without selecting a tab. Stone buttons are unchanged.", section = menu, position = 7, hidden = true)
	default boolean allowClicksThroughGaps()
	{
		return true;
	}

	@ConfigItem(keyName = "hideTopMenu", name = "Hide combat–spellbook tabs", description = "Hide Combat, Skills, Quests, Inventory, Equipment, Prayer and Spellbook wherever they are placed.", section = menu, position = 3, hidden = true)
	default boolean hideTopMenu()
	{
		return false;
	}

	@ConfigItem(keyName = "hideBottomMenu", name = "Hide clan–music tabs", description = "Hide Clan, Account Management, Friends, Logout, Settings, Emotes and Music wherever they are placed.", section = menu, position = 4, hidden = true)
	default boolean hideBottomMenu()
	{
		return false;
	}

	@ConfigItem(keyName = "hideLeftBar", name = "Hide classic left border", description = "Hide the decorative left border in resizable Classic mode.", section = menu, position = 5, hidden = true)
	default boolean hideLeftBar()
	{
		return false;
	}

	@ConfigItem(keyName = "hideRightBar", name = "Hide classic right border", description = "Hide the decorative right border in resizable Classic mode.", section = menu, position = 6, hidden = true)
	default boolean hideRightBar()
	{
		return false;
	}

	@Range(min = 0, max = 16383)
	@ConfigItem(keyName = "hiddenStones", hidden = true, name = "Hidden stone mask", description = "Optional individual visibility: bit 0 through bit 13 correspond to native stone order.", section = menu, position = 6)
	default int hiddenStones()
	{
		return 0;
	}

	@ConfigItem(keyName = "showMenuToggle", name = "Restore native menu shortcut", description = "Toggle a temporary view of the original menu tabs. Press again to return to your saved layout.", section = hotkey, position = 8)
	default Keybind showMenuToggle()
	{
		return Keybind.NOT_SET;
	}

	String editor = "interfaceEditor";

	@ConfigItem(keyName = "editInterface", name = "Edit interface", description = "Show editing outlines and guidance; enable Shift-drag stone grouping and preset orb slot swapping. Alt-drag bar positioning remains available with this off. Stone grouping is saved on release and cancelled by layout transitions.", position = 0)
	default boolean editInterface()
	{
		return false;
	}

	@Range(min = 1, max = 32)
	@ConfigItem(keyName = "editGrid", name = "Stone grouping grid", description = "Snap Shift-dragged stones to this pixel grid; 1 disables snapping. RuneLite controls Alt-drag positioning.", section = editor, position = 1, hidden = true)
	default int editGrid()
	{
		return 1;
	}

	@ConfigItem(keyName = "resetLayoutPositions", name = "Reset positions and groups", description = "Ask for confirmation before clearing saved positions and menu groups in every display mode. Cancel keeps the layout. Visibility choices are kept.", section = editor, position = 2, hidden = true)
	default boolean resetLayoutPositions()
	{
		return false;
	}

	String individualStones = "individualStones";

	@ConfigItem(keyName = "hideStone0", name = "Combat options", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 0, hidden = true)
	default boolean hideCombatStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone1", name = "Skills", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 1, hidden = true)
	default boolean hideSkillsStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone2", name = "Quests", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 2, hidden = true)
	default boolean hideQuestsStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone3", name = "Inventory", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 3, hidden = true)
	default boolean hideInventoryStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone4", name = "Equipment", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 4, hidden = true)
	default boolean hideEquipmentStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone5", name = "Prayer", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 5, hidden = true)
	default boolean hidePrayerStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone6", name = "Spellbook", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 6, hidden = true)
	default boolean hideSpellbookStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone7", name = "Clan", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 7, hidden = true)
	default boolean hideClanStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone8", name = "Account Management", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 8, hidden = true)
	default boolean hideAccountManagementStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone9", name = "Friends", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 9, hidden = true)
	default boolean hideFriendsStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone10", name = "Logout tab / Logout-X", description = "Fixed and Resizable Classic: hide the Logout tab in the bottom row. Resizable Modern: hide the Logout-X beside the minimap; that mode has no separate Logout tab in its native bottom row.", section = individualStones, position = 10, hidden = true)
	default boolean hideLogoutStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone11", name = "Settings", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 11, hidden = true)
	default boolean hideSettingsStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone12", name = "Emotes", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 12, hidden = true)
	default boolean hideEmotesStone()
	{
		return false;
	}

	@ConfigItem(keyName = "hideStone13", name = "Music", description = "Hide this tab, its icon and background. Remaining tabs close the gap and keep their saved position.", section = individualStones, position = 13, hidden = true)
	default boolean hideMusicStone()
	{
		return false;
	}

	@ConfigItem(keyName = "separateWildernessLevel", name = "Separate Wilderness level", description = "Move or anchor the level text independently in Free mode.", hidden = true)
	default boolean separateWildernessLevel()
	{
		return false;
	}

	@ConfigItem(keyName = "hideWildernessSkull", name = "Hide Wilderness skull", description = "Hide the Wilderness icon while keeping level text visible.", hidden = true)
	default boolean hideWildernessSkull()
	{
		return false;
	}

	@ConfigItem(keyName = "hideGravestone", name = "Hide grave indicator", description = "Hide the native active-grave indicator.", hidden = true)
	default boolean hideGravestone()
	{
		return false;
	}

	@ConfigItem(keyName = "mirrorHitpoints", name = "Mirror hitpoints", description = "Put the number tab on the other side of the orb.", hidden = true)
	default boolean mirrorHitpoints()
	{
		return false;
	}

	@ConfigItem(keyName = "mirrorPrayer", name = "Mirror prayer", description = "Put the number tab on the other side of the orb.", hidden = true)
	default boolean mirrorPrayer()
	{
		return false;
	}

	@ConfigItem(keyName = "mirrorRun", name = "Mirror run energy", description = "Put the number tab on the other side of the orb.", hidden = true)
	default boolean mirrorRun()
	{
		return false;
	}

	@ConfigItem(keyName = "mirrorSpecial", name = "Mirror special attack", description = "Put the number tab on the other side of the orb.", hidden = true)
	default boolean mirrorSpecial()
	{
		return false;
	}

	@ConfigItem(keyName = "orbStackOrder", name = "Orb stacking order", description = "Orb order from back to front.", hidden = true)
	default String orbStackOrder()
	{
		return "HITPOINTS,PRAYER,RUN,SPECIAL";
	}
}
