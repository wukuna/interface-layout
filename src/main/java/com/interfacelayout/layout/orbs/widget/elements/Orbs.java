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

package com.interfacelayout.layout.orbs.widget.elements;

import com.interfacelayout.layout.orbs.OrbConstants.Layout.Original;
import com.interfacelayout.layout.orbs.OrbConstants.Script;
import com.interfacelayout.layout.orbs.OrbConstants.Widgets.Modern;
import com.interfacelayout.util.SetValue;
import com.interfacelayout.util.ValueKey;
import static com.interfacelayout.util.ValueKey.HEIGHT;
import static com.interfacelayout.util.ValueKey.X;
import static com.interfacelayout.util.ValueKey.X_POSITION_MODE;
import static com.interfacelayout.util.ValueKey.Y;
import static com.interfacelayout.util.ValueKey.Y_POSITION_MODE;
import com.interfacelayout.layout.orbs.widget.TargetWidget;
import java.util.Map;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.WidgetPositionMode;

@Getter
@RequiredArgsConstructor
public enum Orbs implements TargetWidget
{
	// Coordinate columns follow the original, vertical, horizontal and horizontal-wide layouts.
	XP_DROPS_CONTAINER(InterfaceID.Orbs.XP_DROPS, -1, -1, -1, -1, -1, -1, -1,
			Map.of(X, new SetValue(0, 7, 179, 75), Y, new SetValue(17, 42, 25, 12))),
	HP_ORB_CONTAINER(InterfaceID.Orbs.ORB_HEALTH, -1, -1,
			InterfaceID.Orbs.HEALTH_BACKING, InterfaceID.Orbs.HEALTH_INDICATOR, InterfaceID.Orbs.HEALTHBUTTON,
			InterfaceID.Orbs.ORB_HEALTH_HEART_ICON, InterfaceID.Orbs.HEALTH_EMPTY_CONTENTS,
			Map.of(X, new SetValue(0, 39, 35, 0), Y, new SetValue(37, 39, 33, 45))),
	PRAYER_ORB_CONTAINER(InterfaceID.Orbs.ORB_PRAYER, -1, -1,
			InterfaceID.Orbs.PRAYER_BACKING, InterfaceID.Orbs.PRAYER_INDICATOR, InterfaceID.Orbs.PRAYERBUTTON,
			InterfaceID.Orbs.PRAYER_ICON, InterfaceID.Orbs.ORB_PRAYER_EMPTY_GRAPHIC0,
			Map.of(X, new SetValue(0, 39, 35, 57), Y, new SetValue(71, 73, 68, 45))),
	RUN_ORB_CONTAINER(InterfaceID.Orbs.ORB_RUNENERGY, -1, -1,
			InterfaceID.Orbs.RUNENERGY_BACKING, InterfaceID.Orbs.RUNENERGY_INDICATOR, InterfaceID.Orbs.RUNBUTTON,
			InterfaceID.Orbs.RUNENERGY_ICON, InterfaceID.Orbs.ORB_RUNENERGY_EMPTY_GRAPHIC0,
			Map.of(X, new SetValue(10, 39, 93, 114), Y, new SetValue(103, 107, 33, 45))),
	SPEC_ORB_CONTAINER(InterfaceID.Orbs.ORB_SPECENERGY, -1, -1,
			InterfaceID.Orbs.SPECENERGY_BACKING, InterfaceID.Orbs.SPECENERGY_INDICATOR, InterfaceID.Orbs.SPECBUTTON,
			InterfaceID.Orbs.SPECENERGY_ICON, InterfaceID.Orbs.ORB_SPECENERGY_EMPTY_GRAPHIC0,
			Map.of(X, new SetValue(32, 39, 93, 171), Y, new SetValue(128, 141, 68, 45))),
	STORE_ORB_CONTAINER(InterfaceID.Orbs.ORB_STORE, -1, Script.ORBS_UPDATE_STORE,
			InterfaceID.Orbs.STORE_BACKING, InterfaceID.Orbs.STORE_INDICATOR, -1,
			InterfaceID.Orbs.STORE_ICON, -1,
			Map.of(X, new SetValue(Original.STORE_ORB_X, 3, 0, 37),
					Y, new SetValue(Original.STORE_ORB_Y, 101, 34, 10))),
	ACTIVITY_ORB_CONTAINER(InterfaceID.Orbs.ORB_CONTENTRECOM, -1, Script.ORBS_UPDATE_ACTIVITY,
			InterfaceID.Orbs.CR_BACKING, InterfaceID.Orbs.CR_INDICATOR, -1,
			InterfaceID.Orbs.CR_ICON, -1,
			Map.of(X, new SetValue(55, 3, 0, 0), Y, new SetValue(162, 136, 68, 10))),
	WORLD_MAP_CONTAINER(InterfaceID.Orbs.ORB_WORLDMAP, -1, Script.WORLD_MAP_UPDATE,
			InterfaceID.Orbs.WORLDMAP_BACKING, -1, -1,
			InterfaceID.Orbs.WORLDMAP, -1,
			Map.of(X, new SetValue(0, 5, 146, 167), Y, new SetValue(115, 70, 16, 0),
					X_POSITION_MODE, new SetValue(WidgetPositionMode.ABSOLUTE_RIGHT, WidgetPositionMode.ABSOLUTE_LEFT))),
	WORLD_MAP_TOOLTIP(InterfaceID.Orbs.TOOLTIP, -1, Script.TOOLTIP_MOUSE_RELEASE, -1, -1, -1, -1, -1,
			Map.of()),
	WIKI_ICON_CONTAINER(InterfaceID.Orbs.WIKI, -1, Script.WIKI_ICON_UPDATE,
			-1, -1, InterfaceID.Orbs.WIKI_ICON_GRAPHIC, -1, -1,
			Map.of(X, new SetValue(0, 38, 151, 162), Y, new SetValue(135, 178, 88, 31),
					HEIGHT, new SetValue(Original.WIKI_HEIGHT, Original.WIKI_HEIGHT - 20),
					X_POSITION_MODE, new SetValue(WidgetPositionMode.ABSOLUTE_RIGHT, WidgetPositionMode.ABSOLUTE_LEFT))),
	WIKI_PLUGIN_ICON(InterfaceID.Orbs.WIKI, 0, Script.WIKI_ICON_UPDATE, -1, -1, -1, -1, -1,
			Map.of(X_POSITION_MODE, new SetValue(WidgetPositionMode.ABSOLUTE_CENTER, WidgetPositionMode.ABSOLUTE_LEFT),
					Y_POSITION_MODE, new SetValue(WidgetPositionMode.ABSOLUTE_CENTER, WidgetPositionMode.ABSOLUTE_TOP))),
	WIKI_VANILLA_CONTAINER(InterfaceID.Orbs.WIKI_ICON, -1, Script.WIKI_ICON_UPDATE, -1, -1, -1, -1, -1,
			Map.of(HEIGHT, new SetValue(Original.WIKI_HEIGHT - 10, Original.WIKI_HEIGHT - 20),
					X_POSITION_MODE, new SetValue(WidgetPositionMode.ABSOLUTE_CENTER, WidgetPositionMode.ABSOLUTE_LEFT),
					Y_POSITION_MODE, new SetValue(WidgetPositionMode.ABSOLUTE_CENTER, WidgetPositionMode.ABSOLUTE_TOP))),
	WIKI_VANILLA_ICON(InterfaceID.Orbs.WIKI_ICON_GRAPHIC, -1, Script.WIKI_ICON_UPDATE, -1, -1, -1, -1, -1,
			Map.of(X_POSITION_MODE, new SetValue(WidgetPositionMode.ABSOLUTE_CENTER, WidgetPositionMode.ABSOLUTE_LEFT),
					Y_POSITION_MODE, new SetValue(WidgetPositionMode.ABSOLUTE_CENTER, WidgetPositionMode.ABSOLUTE_TOP))),
	LOGOUT_X_ICON(Modern.LOGOUT_X_ICON, -1, -1, -1, -1, -1, -1, -1, logoutPosition()),
	LOGOUT_X_STONE(Modern.LOGOUT_X_STONE, -1, -1, -1, -1, -1, -1, -1, logoutPosition());

	private final int componentId;
	private final int arrayId;
	private final int scriptId;
	private final int backingId;
	private final int indicatorId;
	private final int buttonId;
	private final int iconId;
	private final int emptyId;

	private final Map<ValueKey, SetValue> valueMap;

	public static final TargetWidget[] SWAPPABLE_ORBS = { HP_ORB_CONTAINER, PRAYER_ORB_CONTAINER, RUN_ORB_CONTAINER,
			SPEC_ORB_CONTAINER };

	private static Map<ValueKey, SetValue> logoutPosition()
	{
		return Map.of(X, new SetValue(Original.LOGOUT_X, 71, 182, 200),
				Y, new SetValue(Original.LOGOUT_Y, 2, 1, 2),
				X_POSITION_MODE, new SetValue(WidgetPositionMode.ABSOLUTE_RIGHT, WidgetPositionMode.ABSOLUTE_LEFT));
	}

	public static boolean isSwappableOrb(int componentId)
	{
		for (TargetWidget orb : SWAPPABLE_ORBS)
		{
			if (orb.getComponentId() == componentId)
			{
				return true;
			}
		}
		return false;
	}

	@Override
	public boolean isLogoutX()
	{
		return this == LOGOUT_X_STONE || this == LOGOUT_X_ICON;
	}

	@Override
	public boolean isWiki()
	{
		return this == WIKI_ICON_CONTAINER;
	}

	@Override
	public boolean isSpec()
	{
		return this == SPEC_ORB_CONTAINER;
	}
}
