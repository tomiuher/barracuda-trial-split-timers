package com.BarracudaTimer;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("barracudatrial")
public interface BarracudaTimerConfig extends Config
{
	@ConfigItem(
			keyName = "pbSplits",
			name = "Personal Best Splits",
			description = "Comma-separated list of PB split ticks"
//			hidden = true
	)
	default String pbSplits() {
		return "65,129,210,269,372,478,572,800";
	}
}
