package com.interfacelayout.layout.orbs.widget.elements;

import com.interfacelayout.layout.orbs.widget.TargetWidget;
import com.interfacelayout.util.SetValue;
import com.interfacelayout.util.ValueKey;
import java.util.Map;
import net.runelite.api.gameval.InterfaceID;

public enum WildernessIndicator implements TargetWidget
{
	INDICATOR(InterfaceID.PvpIcons.ICON_CONTAINER);

	private final int component;

	WildernessIndicator(int component)
	{
		this.component = component;
	}

	@Override
	public int getComponentId()
	{
		return component;
	}

	@Override
	public Map<ValueKey, SetValue> getValueMap()
	{
		return Map.of();
	}
}
