package com.BarracudaTimer;

import com.google.inject.Provides;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Player;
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
	private final List<Long> splitTicks = new ArrayList<>();
	private List<Long> pbSplitTicks = new ArrayList<>();

	@Override
	protected void startUp(){
		loadPbSplits();
	}

	@Subscribe
	public void onChatMessage(ChatMessage event) {
		//log.debug("onChatMessage called");

		// Early returns
		if (event.getType() != ChatMessageType.GAMEMESSAGE || !isInGwenithGlide()) {
			//log.debug("event type not game message");
			return;
		}

		String trigger = Text.removeTags(event.getMessage());
		if (trigger.startsWith("Crystal")){
			log.debug("Message starts with crystal");
			return;
		}

		if(trigger.contains("You prepare to begin the Gwenith Glide...")){
//		if(trigger.contains("should hold")){
			// OR reset??
			log.debug("pbSplitTicks: {}", pbSplitTicks);
			Player player = client.getLocalPlayer();
			if (player != null)
			{
				startLocation = player.getWorldLocation();
				log.debug("Start location set!");
				client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "Crystal start location", null);
			}
		}
//		else if(trigger.contains("A flag given")){
		else if(trigger.contains("You imbue the Crystal")){

			long ticksSinceStart = client.getTickCount() - startTick;
			log.debug("ticksSinceStart: {}", ticksSinceStart);
			splitTicks.add(ticksSinceStart);
			int index = splitTicks.size() - 1;
			Long pbTime = null;
			String readableDiff = "";

			if (pbSplitTicks.size() > index) {
				pbTime = pbSplitTicks.get(index);
				long diff = compareTimerToPb(ticksSinceStart, pbTime);
				readableDiff = humanReadableTimeDifference(diff);

				String message = "Crystal " + splitTicks.size() + ": " + readableDiff;
				client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", message, null);
			}
		}
		else if(trigger.contains("Your Gwenith Glide completion count is")){
//		else if(trigger.contains("sail")){
			long ticksSinceStart = client.getTickCount() - startTick;
			long pbTime = pbSplitTicks.get(7);

			long diff = compareTimerToPb(ticksSinceStart, pbTime);

			if(diff < 0){
				storeNewPb();
			}

			reset();
		}
	}

	@Subscribe
	public void onGameTick(GameTick tick) {
		Player player = client.getLocalPlayer();
		if (player == null || startLocation == null) {
			return;
		}

		WorldPoint currentLocation = player.getWorldLocation();

		if (!currentLocation.equals(startLocation)) {
			startTick = client.getTickCount();
			startLocation = null;
			splitTicks.clear();
			log.debug("startTick set: {}", startTick);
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
		splitTicks.clear();
	}

	private long compareTimerToPb(long currentTime, long pbTime) {
		return currentTime - pbTime;
	}

	private String humanReadableTimeDifference(long diff) {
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
		log.debug("Storing new pb");
		pbSplitTicks = splitTicks;
		StringBuilder stringSplits = new StringBuilder();

		for(int i = 0; i < pbSplitTicks.size(); i++){
			stringSplits.append(pbSplitTicks.get(i));
			if(i != pbSplitTicks.size() - 1){
				stringSplits.append(",");
			}
		}

		log.debug("{}", stringSplits);

		configManager.setConfiguration(
				"barracudatrial",
				"pbSplits",
				stringSplits
		);
	}

	private void loadPbSplits()
	{
		log.debug("loadPbSplits called");
		pbSplitTicks.clear();

		String rawSplits = config.pbSplits();
		if (rawSplits == null || rawSplits.isEmpty())
		{
			return;
		}

		for (String part : rawSplits.split(","))
		{
			try
			{
				pbSplitTicks.add(Long.parseLong(part));
				log.debug("pbSplitTicks: {}", pbSplitTicks);
			}
			catch (NumberFormatException ignored) {}
		}
	}
}
