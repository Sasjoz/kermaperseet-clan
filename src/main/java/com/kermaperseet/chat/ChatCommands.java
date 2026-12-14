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
import net.runelite.api.Client;
import net.runelite.api.MessageNode;
import net.runelite.api.events.ChatMessage;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatCommandManager;
import net.runelite.client.util.Text;

/**
 * Answers !sotw, !botw, !next and !bingo the way RuneLite's !kc does: the
 * chat line with the command is replaced, on this client only, by the answer.
 * Every clanmate with the plugin sees the answer in place of the command,
 * worked out from their own copy of the clan data. Nothing is typed or sent
 * to the game or any server. Clanmates' commands in clan, public, friends
 * and private chat are answered too, if turned on.
 */
@Singleton
public class ChatCommands
{
	private static final String SOTW = "!sotw";
	private static final String BOTW = "!botw";
	private static final String NEXT = "!next";
	private static final String BINGO = "!bingo";

	private final Client client;
	private final ClientThread clientThread;
	private final ChatCommandManager chatCommandManager;
	private final ChatSender chatSender;
	private final ClanFeed clanData;
	private final PlayerTracker playerInfo;
	private final KermaperseetConfig config;
	private final DebugLog devLog;

	@Inject
	ChatCommands(Client client, ClientThread clientThread, ChatCommandManager chatCommandManager, ChatSender chatSender, ClanFeed clanData,
		PlayerTracker playerInfo, KermaperseetConfig config, DebugLog devLog)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.chatCommandManager = chatCommandManager;
		this.chatSender = chatSender;
		this.clanData = clanData;
		this.playerInfo = playerInfo;
		this.config = config;
		this.devLog = devLog;
	}

	public void start()
	{
		chatCommandManager.registerCommand(SOTW, (chat, text) -> reply(chat, SOTW, (data, asker, out) -> competition(data, asker, out, "skill", "cmd_sotw")));
		chatCommandManager.registerCommand(BOTW, (chat, text) -> reply(chat, BOTW, (data, asker, out) -> competition(data, asker, out, "boss", "cmd_botw")));
		chatCommandManager.registerCommand(NEXT, (chat, text) -> reply(chat, NEXT, this::next));
		chatCommandManager.registerCommand(BINGO, (chat, text) -> reply(chat, BINGO, this::bingo));
	}

	public void stop()
	{
		chatCommandManager.unregisterCommand(SOTW);
		chatCommandManager.unregisterCommand(BOTW);
		chatCommandManager.unregisterCommand(NEXT);
		chatCommandManager.unregisterCommand(BINGO);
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
		void give(ClanInfo data, Asker asker, Out out);
	}

	/** Where an answer goes: into the command's own chat line. */
	private interface Out
	{
		void send(String template, Map<String, List<String>> values);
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
		else if (config.answerClanCommands() && !sender.isEmpty() && fromClanmate(chat.getType(), sender))
		{
			asker = new Asker(sender, false);
		}
		else
		{
			return;
		}

		devLog.log("command: {} typed by {}", command, own ? "you" : "a clanmate");
		MessageNode line = chat.getMessageNode();
		clanData.recent("command", data ->
		{
			if (data == null)
			{
				devLog.log("command: no clan data");
				if (asker.self)
				{
					chatSender.send(clanData.isAllowed()
						? "The clan data couldn't be loaded. Try again in a few minutes."
						: "Turn on \"Load clan data\" in the Kermaperseet Clan settings to use clan commands.", Map.of());
				}
				return;
			}
			answer.give(data, asker, (template, values) -> replace(line, template, values));
		});
	}

	/**
	 * Clanmates' commands are answered in clan, public, friends and private
	 * chat. Outside clan chat the sender must be on the clan's member list,
	 * so random players in public chat get no answer.
	 */
	private boolean fromClanmate(ChatMessageType type, String sender)
	{
		switch (type)
		{
			case CLAN_CHAT:
				return true;
			case PUBLICCHAT:
			case MODCHAT:
			case FRIENDSCHAT:
			case PRIVATECHAT:
			case MODPRIVATECHAT:
				return playerInfo.isClanmate(sender);
			default:
				return false;
		}
	}

	/** Shows the answer in place of the command, like RuneLite's !kc. */
	private void replace(MessageNode line, String template, Map<String, List<String>> values)
	{
		devLog.log("command: {}", Messages.plain(template, values));
		String text = Messages.chatLine(template, values);
		clientThread.invoke(() ->
		{
			line.setRuneLiteFormatMessage(text);
			client.refreshChat();
		});
	}

	private void competition(ClanInfo data, Asker asker, Out out, String type, String key)
	{
		Competition competition = data.getCompetitions() == null ? null : data.getCompetitions().current(type);
		Competition next = competition != null || data.getCompetitions() == null ? null : data.getCompetitions().upcoming(type);
		Instant start = next == null ? null : TimeFormat.parse(next.getStartsAt());
		if (start != null)
		{
			out.send(next.getName() + " starts in " + TimeFormat.duration(Duration.between(Instant.now(), start)) + ".", Map.of());
			return;
		}
		if (competition == null)
		{
			devLog.log("command: no current {} challenge", type);
			out.send("There's no " + ("boss".equals(type) ? "Boss" : "Skill") + " of the Week right now.", Map.of());
			return;
		}

		Map<String, List<String>> values = Messages.challengeValues(data, type);
		placeAndScore(values, Placing.find(Placing.board(competition), asker::is), type);
		values.put("who", Messages.one(asker.who()));
		String leader = Ranks.leader(competition);
		values.put("leader", Messages.one(leader == null ? "nobody yet" : leader));
		out.send(Messages.template(data, key), values);
	}

	private void next(ClanInfo data, Asker asker, Out out)
	{
		TimedEvent next = nextEvent(data.getEvents(), Instant.now());
		if (next == null)
		{
			out.send("There are no clan events planned right now.", Map.of());
			return;
		}

		Map<String, List<String>> values = new HashMap<>();
		values.put("event", Messages.one(next.event.getName()));
		values.put("when", Messages.one(whenText(next, Instant.now())));
		out.send(Messages.template(data, "cmd_next"), values);
	}

	static TimedEvent nextEvent(List<ClanEvent> events, Instant now)
	{
		return (events == null ? List.<ClanEvent>of() : events).stream()
			// competitions and bingo have their own commands
			.filter(e -> e != null && e.getName() != null && "event".equals(TimedEvent.kind(e)))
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

	private void bingo(ClanInfo data, Asker asker, Out out)
	{
		Bingo bingo = data.getBingo();
		if (bingo == null || bingo.getState() == null || bingo.getTeams() == null || bingo.getTeams().isEmpty())
		{
			out.send("There's no clan bingo right now.", Map.of());
			return;
		}

		Bingo.Team team = bingo.teamWithMember(asker::is);
		if (team == null)
		{
			out.send(asker.self ? "You're not on a bingo team." : asker.name + " isn't on a bingo team.", Map.of());
			return;
		}

		Map<String, List<String>> values = new HashMap<>();
		values.put("who", Messages.one(asker.who()));
		values.put("team", Messages.one(team.getName()));
		values.put("place", Messages.one(team.getRank() > 0 ? LabelUtil.ordinal(team.getRank()) : "unranked"));
		values.put("points", Messages.one(LabelUtil.decimal(team.getPoints()) + " pts"));
		values.put("tiles", Messages.one(team.getTilesDone() + "/" + bingo.getTiles().size()));
		out.send(Messages.template(data, "cmd_bingo"), values);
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
}
