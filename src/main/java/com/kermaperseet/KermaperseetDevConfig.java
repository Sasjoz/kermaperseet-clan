package com.kermaperseet;

import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(KermaperseetConfig.GROUP)
public interface KermaperseetDevConfig extends KermaperseetConfig
{
	@ConfigSection(
		name = "Debug",
		description = "Developer mode only",
		position = 99,
		closedByDefault = true
	)
	String debugSection = "debug";

	@ConfigItem(
		keyName = "endpointOverride",
		name = "Endpoint override",
		description = "Use a different data URL",
		section = debugSection
	)
	default String endpointOverride()
	{
		return "";
	}
}
