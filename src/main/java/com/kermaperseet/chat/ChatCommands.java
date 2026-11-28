package com.kermaperseet.chat;

import com.kermaperseet.DebugLog;
import com.kermaperseet.model.ClanInfo;
import com.kermaperseet.model.ClanFeed;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Placing;
import com.kermaperseet.account.PlayerTracker;
import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.widgets.TimeFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.chat.ChatCommandManager;
import net.runelite.client.util.Text;

@Singleton
public class ChatCommands
{
	private static final String SOTW = "!sotw";
	private static final String BOTW = "!botw";

	private final ChatCommandManager chatCommandManager;
	private final ChatSender chatSender;
	private final ClanFeed clanData;
	private final PlayerTracker playerInfo;
	private final DebugLog devLog;

	@Inject
	ChatCommands(ChatCommandManager chatCommandManager, ChatSender chatSender, ClanFeed clanData,
		PlayerTracker playerInfo, DebugLog devLog)
	{
		this.chatCommandManager = chatCommandManager;
		this.chatSender = chatSender;
		this.clanData = clanData;
		this.playerInfo = playerInfo;
		this.devLog = devLog;
	}

	public void start()
	{
		chatCommandManager.registerCommand(SOTW, (chat, text) -> reply(chat, "skill", "cmd_sotw"));
		chatCommandManager.registerCommand(BOTW, (chat, text) -> reply(chat, "boss", "cmd_botw"));
	}

	public void stop()
	{
		chatCommandManager.unregisterCommand(SOTW);
		chatCommandManager.unregisterCommand(BOTW);
	}

	private void reply(ChatMessage chat, String type, String key)
	{
		PlayerSnapshot player = playerInfo.get();
		boolean own = chat.getType() == ChatMessageType.PRIVATECHATOUT || player.isNamed(Text.sanitize(chat.getName()));
		if (!own || !playerInfo.isClanMember())
		{
			return;
		}

		devLog.log("command: {} typed", key);
		clanData.recent("command", data -> answer(data, player, type, key));
	}

	private void answer(ClanInfo data, PlayerSnapshot player, String type, String key)
	{
		if (data == null)
		{
			devLog.log("command: no clan data");
			send("The clan data couldn't be loaded. Try again in a few minutes.", Map.of());
			return;
		}

		Competition competition = data.getCompetitions() == null ? null : data.getCompetitions().current(type);
		Competition next = competition != null || data.getCompetitions() == null ? null : data.getCompetitions().upcoming(type);
		Instant start = next == null ? null : TimeFormat.parse(next.getStartsAt());
		if (start != null)
		{
			send(next.getName() + " starts in " + TimeFormat.duration(Duration.between(Instant.now(), start)) + ".", Map.of());
			return;
		}
		if (competition == null)
		{
			devLog.log("command: no current {} challenge", type);
			send("There's no " + ("boss".equals(type) ? "Boss" : "Skill") + " of the Week right now.", Map.of());
			return;
		}

		Map<String, List<String>> values = Messages.challengeValues(data, type);
		placeAndScore(values, Placing.find(Placing.board(competition), player::isNamed), type);
		send(Messages.template(data, key), values);
	}

	private static void placeAndScore(Map<String, List<String>> values, Placing mine, String type)
	{
		if (mine == null)
		{
			values.put("place", Messages.one("not on the board yet"));
			values.put("gain", Messages.one("no gains yet"));
			values.put("you", Messages.one("skill".equals(type) ? "no xp yet" : "boss".equals(type) ? "no kills yet" : "no gains yet"));
			return;
		}

		String place = LabelUtil.ordinal(mine.getPlace());
		String score = LabelUtil.score(mine.getGained(), type);
		values.put("place", Messages.one(place));
		values.put("gain", Messages.one(score));
		values.put("you", Messages.one(place + ", " + score));
	}

	private void send(String template, Map<String, List<String>> values)
	{
		devLog.log("command: {}", Messages.plain(template, values));
		chatSender.send(template, values);
	}
}
