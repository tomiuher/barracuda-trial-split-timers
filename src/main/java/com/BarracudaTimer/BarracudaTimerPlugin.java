package com.BarracudaTimer;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameTick;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.util.Text;
import java.util.ArrayList;
import java.util.List;


@Slf4j
@PluginDescriptor(
	name = "Barracuda test"
)
public class BarracudaTimerPlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private BarracudaTimerConfig config;

	@Inject
	private ConfigManager configManager;

	private WorldPoint startLocation = null;
	private long startTick;
	private final List<Long> currentSplits = new ArrayList<>();
	private final List<Long> pbSplits = new ArrayList<>();

	@Override
	protected void startUp(){
		loadPbSplits();
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		if (event.getType() != ChatMessageType.GAMEMESSAGE || !isInGwenithGlide()) {
			return;
		}

		String trigger = Text.removeTags(event.getMessage());
		if (trigger.startsWith("Crystal")){
			return;
		}

		if(trigger.contains("You prepare to begin the Gwenith Glide...")){
			startLocation = client.getLocalPlayer().getWorldLocation();
		}
		else if(trigger.contains("You imbue the Crystal")){
			long ticksSinceStart = client.getTickCount() - startTick;
			currentSplits.add(ticksSinceStart);
			int index = currentSplits.size() - 1;

			if (pbSplits.size() > index) {
				Long pbTime = pbSplits.get(index);
				long diff = compareTimerToPb(ticksSinceStart, pbTime);

				String humanReadableDiff = getHumanReadableDiff(diff);

				String message = "Crystal " + currentSplits.size() + ": " + humanReadableDiff;
				client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", message, null);
			}
		}
		else if(trigger.contains("You reset your progress in the Gwenith Glide")){
			reset();
			startLocation = client.getLocalPlayer().getWorldLocation();
		}
		else if(trigger.contains("Your Gwenith Glide completion count is")){
			long currentTime = currentSplits.get(7);
			long pbTime = pbSplits.get(7);

			long diff = compareTimerToPb(currentTime, pbTime);

			if(diff < 0){
				storeNewPb();
			}

			reset();
		}
	}

	@Subscribe
	public void onGameTick(GameTick tick) {
		if(startLocation == null){
			return;
		}

		WorldPoint currentLocation = client.getLocalPlayer().getWorldLocation();

		if (!currentLocation.equals(startLocation)) {
			startTick = client.getTickCount();
			startLocation = null;
			currentSplits.clear();
		}
	}

	@Provides
	BarracudaTimerConfig provideConfig(ConfigManager configManager)	{
		return configManager.getConfig(BarracudaTimerConfig.class);
	}

	private boolean isInGwenithGlide() {
		return true;
	}

	private void reset() {
		startLocation = null;
		startTick = 0;
		currentSplits.clear();
	}

	private long compareTimerToPb(long currentTime, long pbTime) {
		return currentTime - pbTime;
	}

	private String getHumanReadableDiff(long diff) {
		String humanReadableDiff = "";

		if(diff < 0){
			humanReadableDiff = "<col=00ff00>" + formatTick(diff) + "</col>"; // green
		}
		else if(diff > 0){
			humanReadableDiff = "<col=ff0000>" + formatTick(diff) + "</col>"; // red
		}
		else{
			humanReadableDiff = formatTick(diff);
		}

		return humanReadableDiff;
	}

	private String formatTick(long tick) {
		String prefix = tick > 0 ? "+" : "-";

		double totalSeconds = tick * 0.6;
		double minutes = Math.floor(Math.abs(totalSeconds / 60));
		double seconds = Math.abs(totalSeconds % 60);

		String formattedTick = "";

		if(minutes == 0){
			formattedTick = String.format("%s%05.2f", prefix, seconds);
		}
		else{
			formattedTick = String.format("%s%.0f:%05.2f", prefix, minutes, seconds);
		}

		return formattedTick;
	}

	private void storeNewPb() {
		pbSplits.clear();
		pbSplits.addAll(currentSplits);
		StringBuilder stringSplits = new StringBuilder();

		for(int i = 0; i < pbSplits.size(); i++){
			stringSplits.append(pbSplits.get(i));
			if(i != pbSplits.size() - 1){
				stringSplits.append(",");
			}
		}

		configManager.setConfiguration(
				"barracudatrial",
				"pbSplits",
				stringSplits
		);
	}

	private void loadPbSplits()	{
		pbSplits.clear();

		String rawSplits = config.pbSplits();
		if (rawSplits == null || rawSplits.isEmpty())
		{
			return;
		}

		for (String part : rawSplits.split(","))
		{
			try
			{
				pbSplits.add(Long.parseLong(part));
			}
			catch (NumberFormatException ignored) {}
		}
	}
}
