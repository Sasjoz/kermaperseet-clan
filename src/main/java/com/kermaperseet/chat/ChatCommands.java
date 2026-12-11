package com.kermaperseet.chat;

import com.kermaperseet.DebugLog;
import com.kermaperseet.KermaperseetConfig;
import com.kermaperseet.model.Bingo;
import com.kermaperseet.model.ClanEvent;
import com.kermaperseet.model.ClanInfo;
import com.kermaperseet.model.ClanFeed;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Placing;
import com.kermaperseet.model.Ranks;
import com.kermaperseet.account.PlayerTracker;
import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.widgets.TimeFormat;
import com.kermaperseet.widgets.TimedEvent;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.chat.ChatCommandManager;
import net.runelite.client.util.Text;

/**
 * Answers !sotw, !botw, !next and !bingo. The answer is only shown in this
 * player's own chat: nothing is typed or sent to the game or any server.
 * Clanmates' commands in clan chat are answered too, if turned on.
 */
@Singleton
public class ChatCommands
{
	private static final String SOTW = "!sotw";
	private static final String BOTW = "!botw";
	private static final String NEXT = "!next";
	private static final String BINGO = "!bingo";
	// stops one clanmate spamming a command from flooding everyone's chat
	private static final Duration CLAN_COOLDOWN = Duration.ofSeconds(10);

	private final ChatCommandManager chatCommandManager;
	private final ChatSender chatSender;
	private final ClanFeed clanData;
	private final PlayerTracker playerInfo;
	private final KermaperseetConfig config;
	private final DebugLog devLog;
	private final Map<String, Instant> lastClanAnswer = new HashMap<>();

	@Inject
	ChatCommands(ChatCommandManager chatCommandManager, ChatSender chatSender, ClanFeed clanData,
		PlayerTracker playerInfo, KermaperseetConfig config, DebugLog devLog)
	{
		this.chatCommandManager = chatCommandManager;
		this.chatSender = chatSender;
		this.clanData = clanData;
		this.playerInfo = playerInfo;
		this.config = config;
		this.devLog = devLog;
	}

	public void start()
	{
		chatCommandManager.registerCommand(SOTW, (chat, text) -> reply(chat, SOTW, (data, asker) -> competition(data, asker, "skill", "cmd_sotw")));
		chatCommandManager.registerCommand(BOTW, (chat, text) -> reply(chat, BOTW, (data, asker) -> competition(data, asker, "boss", "cmd_botw")));
		chatCommandManager.registerCommand(NEXT, (chat, text) -> reply(chat, NEXT, this::next));
		chatCommandManager.registerCommand(BINGO, (chat, text) -> reply(chat, BINGO, this::bingo));
	}

	public void stop()
	{
		chatCommandManager.unregisterCommand(SOTW);
		chatCommandManager.unregisterCommand(BOTW);
		chatCommandManager.unregisterCommand(NEXT);
		chatCommandManager.unregisterCommand(BINGO);
		synchronized (lastClanAnswer)
		{
			lastClanAnswer.clear();
		}
	}

	/** Who asked: "You" for this player, otherwise the clanmate's name. */
	static final class Asker
	{
		final String name;
		final boolean self;

		Asker(String name, boolean self)
		{
			this.name = name;
			this.self = self;
		}

		String who()
		{
			return self ? "You" : name;
		}

		boolean is(String other)
		{
			return name != null && other != null && PlayerSnapshot.nameKey(name).equals(PlayerSnapshot.nameKey(other));
		}
	}

	private interface Answer
	{
		void give(ClanInfo data, Asker asker);
	}

	private void reply(ChatMessage chat, String command, Answer answer)
	{
		if (!playerInfo.isClanMember())
		{
			return;
		}
		PlayerSnapshot player = playerInfo.get();
		String sender = Text.sanitize(Text.removeTags(chat.getName()));
		boolean own = chat.getType() == ChatMessageType.PRIVATECHATOUT || player.isNamed(sender);
		Asker asker;
		if (own)
		{
			asker = new Asker(player.getName(), true);
		}
		else if (chat.getType() == ChatMessageType.CLAN_CHAT && config.answerClanCommands() && !sender.isEmpty() && !coolingDown(command))
		{
			asker = new Asker(sender, false);
		}
		else
		{
			return;
		}

		devLog.log("command: {} typed by {}", command, own ? "you" : "a clanmate");
		clanData.recent("command", data ->
		{
			if (data == null)
			{
				devLog.log("command: no clan data");
				if (asker.self)
				{
					send("The clan data couldn't be loaded. Try again in a few minutes.", Map.of());
				}
				return;
			}
			answer.give(data, asker);
		});
	}

	private boolean coolingDown(String command)
	{
		Instant now = Instant.now();
		synchronized (lastClanAnswer)
		{
			Instant last = lastClanAnswer.get(command);
			if (last != null && now.isBefore(last.plus(CLAN_COOLDOWN)))
			{
				return true;
			}
			lastClanAnswer.put(command, now);
			return false;
		}
	}

	private void competition(ClanInfo data, Asker asker, String type, String key)
	{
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
		placeAndScore(values, Placing.find(Placing.board(competition), asker::is), type);
		values.put("who", Messages.one(asker.who()));
		String leader = Ranks.leader(competition);
		values.put("leader", Messages.one(leader == null ? "nobody yet" : leader));
		send(Messages.template(data, key), values);
	}

	private void next(ClanInfo data, Asker asker)
	{
		TimedEvent next = nextEvent(data.getEvents(), Instant.now());
		if (next == null)
		{
			send("There are no clan events planned right now.", Map.of());
			return;
		}

		Map<String, List<String>> values = new HashMap<>();
		values.put("event", Messages.one(next.event.getName()));
		values.put("when", Messages.one(whenText(next, Instant.now())));
		send(Messages.template(data, "cmd_next"), values);
	}

	static TimedEvent nextEvent(List<ClanEvent> events, Instant now)
	{
		return (events == null ? List.<ClanEvent>of() : events).stream()
			.filter(e -> e != null && e.getName() != null)
			.map(e -> new TimedEvent(e, now))
			.filter(t -> t.start != null && (t.running || now.isBefore(t.start)))
			.min(Comparator.comparing((TimedEvent t) -> !t.running).thenComparing(t -> t.start))
			.orElse(null);
	}

	static String whenText(TimedEvent event, Instant now)
	{
		if (event.running)
		{
			return event.end == null ? "happening now" : "happening now, " + TimeFormat.duration(Duration.between(now, event.end)) + " left";
		}
		return "starts in " + TimeFormat.duration(Duration.between(now, event.start)) + " (" + TimeFormat.date(event.start, !event.isAllDay()) + ")";
	}

	private void bingo(ClanInfo data, Asker asker)
	{
		Bingo bingo = data.getBingo();
		if (bingo == null || bingo.getState() == null || bingo.getTeams() == null || bingo.getTeams().isEmpty())
		{
			send("There's no clan bingo right now.", Map.of());
			return;
		}

		Bingo.Team team = bingo.teamWithMember(asker::is);
		if (team == null)
		{
			send(asker.self ? "You're not on a bingo team." : asker.name + " isn't on a bingo team.", Map.of());
			return;
		}

		Map<String, List<String>> values = new HashMap<>();
		values.put("who", Messages.one(asker.who()));
		values.put("team", Messages.one(team.getName()));
		values.put("place", Messages.one(team.getRank() > 0 ? LabelUtil.ordinal(team.getRank()) : "unranked"));
		values.put("points", Messages.one(LabelUtil.decimal(team.getPoints()) + " pts"));
		values.put("tiles", Messages.one(team.getTilesDone() + "/" + bingo.getTiles().size()));
		send(Messages.template(data, "cmd_bingo"), values);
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
