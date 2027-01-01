# Interface Layout

Arrange RuneLite around the way you play. Move menu bars, detach tabs into rows or columns, position orbs and the compass, and choose which controls stay visible. Scale overlay menu buttons while keeping your resource-pack icons.

## Side panel

Use **Menu Tabs, Orbs, Anchors and General** for focused controls. Choose the orb from the dropdown below the tabs inside **Orbs**. The equipment **?** preview groups attack speed, set effects and additional bonuses into readable rows. **General → Overlay colors** uses RuneLite's overlay background by default, with optional custom background, text and accent colors.

## What you can do

- **Switch layouts.** Under **General → Saved layouts**, save each arrangement as Small or Large, finish editing, then enable **Switch by game size**. The displayed game size includes stretching. With limits of 800 × 600, a 767 × 535 game uses Small. Large takes over when both dimensions exceed the limits. Set an unused limit to zero. A manual load lasts until the next stable resize when switching is enabled. Save edits before resizing.
- **Move a control temporarily.** Enable **General → Keep anchor assignments**. While editing anchors, Alt-drag a member outside its anchor and Alt-right-click it to return. Use **Detach** to remove the assignment. In resizable modes, look for **Side panel (inventory)**.
- **Collapse tab groups.** In **Menu Tabs → Display**, choose **Free position** and enable **Tab drawers**. Native and overlay buttons both work. With **Edit interface** on, Shift-drag tabs to split or join groups. Finish editing and right-click a tab to choose **Make tab drawer**. Right-click the arrow to change direction, set the close behavior or clear the drawer. Near a screen edge the arrow follows the space available without changing your preferred direction.
- **Create anchor layouts** with controls, overlays and infoboxes in Free, Row, Column or Wrap containers. Choose **Position player relative** on an individual anchor to have it follow your character. In either resizable mode you can also anchor the side panel that holds your inventory.
- **Hide minimap icons** and choose which landmarks to keep, including banks, water sources, dungeons, quest starts, Achievement Diary taskmasters and agility icons.
- **Build menu layouts:** keep native rows, start with vertical bars, or create custom groups and detached buttons.
- **Scale overlay buttons:** adjust all menu buttons together from **25–200%**.
- **Keep your artwork:** **Resource pack** is the default icon source, including custom spellbooks. **Faithful contours** is an optional style and a fallback for missing pack replacements.
- **Position map controls:** move and anchor the native minimap, free orbs, compass and native Wilderness / PvP indicator in resizable modes.
- **Use circular rims:** Silver, Dark grey or Thin black frames, or no custom rim, with optional number-only, icon-only or combined circular-orb contents.
- **Size the native rings.** Enable **Orbs → Layout and appearance → Use vanilla orb rings** to keep RuneLite’s flashing prayer dose reminder, Prayer Flick line and regeneration rings inside the orbs. Leave it off to keep the current sizing. To hide the reminder entirely, turn off **Show prayer dose indicator** in RuneLite’s **Prayer** plugin.
- **Poison Ring** follows the HP orb automatically when the separate plugin is enabled. Set poison and venom colors, size and offsets in **Poison Ring**.
- **Track orb timers.** Optional Beta meters show HP, run energy, special energy, prayer drain and prayer-potion regeneration. Choose separate numeric infoboxes for the next restoration, full recovery or depletion.
- **Save each display mode:** Fixed, Resizable Classic and Resizable Modern keep separate menu layouts.
- **Control visibility:** hide individual tabs, map controls and decorative borders, with shortcuts and resets.

**Orbs** also provides separate run-energy recovery/depletion switches, **Hide compass with minimap**, and horizontal/vertical offsets for the extra special-attack bar. The regular plugin settings offer a **Compass** keyboard-shortcut action in resizable modes. Prayer Flick and Regeneration Meter Enhanced follow repositioned orbs; disable our matching HP/special timer to use the external timer instead. Existing settings are retained.

## Getting started

1. Enable **Interface Layout**, then open its minimap icon in RuneLite's side panel. If hidden, enable **Show side panel icon** in the regular plugin settings.
2. In **Orbs**, choose **Normal**, **Free placement** or **Compact orbs**. Normal restores native positioning without deleting your free layout.
3. In **Menu Tabs**, choose the arrangement, overlay buttons, artwork and size. Expand **Visible menu tabs** to show or hide individual buttons.
4. In **Orbs**, expand a control such as **Prayer** to adjust its visibility, mirroring and Beta timer together. Related settings appear when enabled.
5. In **Anchors**, create containers or import Custom UI Anchors. Enable **Edit anchors**, then hold your RuneLite drag hotkey and drop supported controls into a highlighted anchor. Ctrl-click or Shift-click member names to move or detach a selection together.
6. **General** contains interface editing, equipment options, borders and resets. Enable **Edit interface** for menu grouping; Alt-drag moves controls, and Shift-drag groups menu tabs. Turn editing off when finished.

Regular plugin settings retain editing, keyboard shortcuts and sidebar visibility. Existing settings and saved layouts are preserved. Screenshots and recordings below show the earlier settings arrangement; use these tab names for the current controls.

## Resource packs and Faithful contours

**Menu Tabs → Icon artwork → Resource pack** follows active Resource Packs and Interface Styles replacements, including your spellbooks. Missing replacements fall back to Faithful contours. Choose **Game artwork** to use the current game or pack icons without redrawing their contours. Selecting **Faithful contours** uses the bundled artwork instead; active tab backgrounds still follow the current game or pack.

**Keep native icon size** keeps icons at normal size inside enlarged buttons. Below 100%, they shrink with the buttons. Packs must support the selected display mode. No resource pack is downloaded or redistributed by this plugin.

Native and overlay menu layouts are saved separately. Turning overlay buttons off restores the saved native layout.

<details>
<summary>Overlay menu buttons and icon-source settings</summary>

![Overlay menu buttons with Resource pack selected, resizing and native-size controls](docs/media/resource-pack-menu-settings.png)

Example from a local TEST build with Resource pack selected. The displayed artwork depends on the active pack.

</details>

## Free-position native minimap

In **Classic or Modern resizable**, choose **Orbs → Positioning → Free placement** and leave **Orbs → Minimap & compass → Show minimap** checked. Alt-drag the native minimap, or attach it through the built-in **Anchors** tab. **Custom UI Anchors** remains an optional alternative; give each control one layout owner.

[![Free-position minimap, separate compass and circular orbs with the Dark grey rim](docs/media/free-minimap-compass-orbs.png)](docs/media/free-minimap-and-orb-controls.mp4)

[Watch the 26-second demonstration](docs/media/free-minimap-and-orb-controls.mp4): circular-orb display choices, visibility toggles and native-minimap movement with anchor guides. Recorded in a local TEST build; the documentation copy has no audio.

The native map keeps its content and navigation. Choose **Orbs → Minimap & compass → Frame** to keep the **Native / resource pack** surround (the default), or use the selected **Shared circular rim**. Choose **None** for the rim to remove the custom border. The native surround moves with the map and retains its combined compass socket. The compass follows the map until moved independently; other orbs keep their own positions. The minimap frame does not require enabling circular-orb number-tab removal.

**Minimap & compass → Shape (Beta)** offers Round or **Square (wide)** in resizable modes. The wide view shows a 204×144 area at 100%, compared with the native 152×152 map. **Size (%)** changes the visible area from 75–150% at the same zoom, rather than stretching the image. Square and resized maps use the simple shared rim; return to Round at 100% to use the native/resource-pack surround. **Show frame** hides or restores the surround without changing your pack. Use one minimap-layout plugin at a time.

Hiding and showing the map retains its position. Resetting the element clears its custom position. Resetting the layout or disabling the plugin restores native layout behavior. Fixed mode retains its native constraints, and game-hidden controls remain hidden.

**Orbs → Legacy separate minimap → Show separate minimap** is a different option available in Compact orbs while the native map is hidden. That separate map does not include other plugins’ minimap overlays; this limitation is not a reason to replace the visible native map in the new Free Position workflow.

## Built-in anchors

The **Anchors** tab stores containers and their members in Interface Layout. Importing Custom UI Anchors previews the transfer and leaves that plugin's settings unchanged. Avoid assigning the same overlay to both systems at once.

Drag-to-attach works with Edit anchors enabled and your configured RuneLite drag hotkey. Free containers retain the drop offset; Row, Column and Wrap containers use member order. Arrangement, Enabled, Locked, spacing, size and appearance changes apply immediately. Text and typed numeric values use their normal Enter/focus-loss commit behavior. By default, dragging a member outside its anchor detaches it. With **Keep anchor assignments** on, the move is temporary. Select **Detach** to remove the assignment. **Undo** restores the previous edit. Hidden members retain their assignments.

With **Edit anchors** enabled, drag ordinary movable overlays or infobox groups straight into an anchor using your RuneLite drag hotkey. No selection under **Other overlays…** is required; that picker also lets you include overlays in the member list when editing is off. Detaching saves their new placement. World/actor overlays, tooltips, manually rendered overlays, ambiguous names and plugins that continually reposition themselves are not guaranteed compatible. Our supported menu groups, free map controls, Chat overlays, customized bank and Looting notifications use dedicated adapters.

To close gaps in **Row**, **Column** or **Wrap**, select a member under **Anchors** and uncheck **Reserve hidden space**. When the member disappears, the others close the gap. It returns in its saved order.

### Import an existing Custom UI Anchors layout

1. Open **Anchors** and choose the Custom UI Anchors import action. Review the preview before importing.
2. Keep one layout owner for each member. Import leaves the original plugin's saved setup intact; disable that plugin when switching to the built-in anchors.
3. Enable **Edit anchors**, then use your configured RuneLite drag hotkey (Alt by default) to move the imported anchors or drag additional members into them. Select **Detach** to remove a member from its anchor.

**Enabled** releases or reclaims an anchor's members. **Locked** keeps them arranged while preventing edits. Ctrl-click or Shift-click names to reorder a selection. Hidden or temporarily covered members keep their assignments. Shared templates are optional; applying one is separate from automatically sharing every profile's window size or settings.

## Movement, anchors and resets

| Control | Action |
| --- | --- |
| Alt-drag | Move a whole bar, detached tab or supported free-position control. |
| Shift-drag with Edit interface | Detach or join a stone in a custom menu arrangement. |
| Shift-right-click a stone | Return it to its main group. |
| Alt-right-click | Open RuneLite’s overlay reset controls for the element. |
| Reset positions and groups | Reset saved positions/groups after confirmation; retain visibility choices. |

If you changed RuneLite’s overlay movement hotkey, use that modifier instead of Alt. Free-position overlays have their own anchor points and can use the built-in Anchors tab or Custom UI Anchors. Ordinary inventory interaction remains protected; orb and minimap click protection is always active, and allowing clicks through gaps between menu tabs does not turn inventory items into click-through space.

Free-position controls and menu groups follow their saved screen edge or center when the game canvas changes size. Explicit RuneLite origins and Custom UI Anchors keep controlling attached elements. Controls are kept within the available canvas; returning to the larger size restores their placement without saving the temporary clamped position. Changing monitors alone does not move the layout if the game canvas stays the same size. Existing absolute layouts learn their reference size when first loaded within the visible canvas, so open the update at your usual size before moving to a smaller display.

## Beta appearance and timers

Each resource's **Orbs** section includes timer color pickers with transparency. HP offers separate ring/meter and sweep/slices colors. Prayer offers separate ring/sweep, amount, countdown and regeneration colors. Run and Special each have their own timer color. Existing colors remain the defaults, and these choices work in both Number tabs and Circles only.

**Orbs → Orb appearance** offers **Number tabs** or **Circles only**. **Orbs → Special attack** contains the optional shield special orb and extra special-attack meter. The extra meter sits below the special orb in Circles only, separated from its timer. **General → Equipment · Beta** contains the optional enhanced equipment panel and reduced tooltips; native equipment slots and the expanded equipment window remain unchanged.

Under **Orbs → Hitpoints / Prayer / Run energy / Special attack**, choose **Inset sweep**, **Tag meters**, **Quiet rims** or **Eight slices** independently for each orb. All four styles work with Number tabs and Circles only. HP and Special show regeneration progress. Prayer's countdown empties counterclockwise toward the next point drained, follows active prayers and equipped prayer bonus, and stops when prayers are inactive.

Prayer **Tag meters** and **Eight slices** can display the actual remaining prayer amount, the next-point drain countdown, or both. The blue inset and native prayer symbol stay visible. Existing circular prayer rings retain their appearance until a different style is selected. Native low-prayer flashes and existing potion-dose reminders retain their settings. Timers do not require Regeneration Meter; timing is estimated, especially when enabling mid-session or rapidly changing prayers.


The gold **Run energy** timer fills toward the next energy percentage while recovering and empties while draining. Recovery accounts for current Agility and Graceful equipment; depletion follows observed energy loss, including stamina and Ring of Endurance effects. It pauses when energy is unchanged and ignores large potion boosts.

**Prayer → Potion regeneration meter** adds a separate green meter for the next prayer-regeneration-potion restoration. It uses the selected prayer style without replacing drain, remaining amount or dose reminders. The prayer-empty estimate includes known remaining potion restores. When enabled mid-potion, it waits for the next server duration change to synchronize.

Each resource section has independent, off-by-default infobox choices. They work even when orb timers are disabled:

| Resource | Optional numeric infoboxes |
| --- | --- |
| Hitpoints | Next regeneration; full recovery |
| Special attack | Next 10%; full recovery |
| Run energy | Full recovery; time until empty |
| Prayer | Time until empty; next potion restoration |

Infobox icons distinguish next restoration (**N**), full recovery (**F**), depletion (**E**) and potion restoration (**+**). Inactive or completed countdowns disappear. Run recovery shows **Paused** when energy is not recovering; an unknown potion phase shows **Sync**. These are estimates for your own character under current conditions: HP assumes no further damage, and run depletion does not predict changes of route or future stamina expiry. RuneLite's infobox controls can move or group them, including through Interface Layout anchors.

## Guide, compatibility and support

See the [full guide](docs/guide.md) for presets, individual visibility controls, equipment limitations, anchors and conflicting layout plugins. The guide retains an [example movement recording](docs/media/move-detach-reattach.mp4) from a local TEST build; it demonstrates menu grouping, not the new native-minimap movement.

[Report an issue or suggest a feature](https://github.com/wukuna/interface-layout/issues). Include the display mode, native/overlay menu setting, resource pack, anchor setup and affected control.

## License and attribution

See [LICENSE](LICENSE) and the [full attribution](docs/guide.md#license-and-attribution). Existing code and third-party notices are retained.
