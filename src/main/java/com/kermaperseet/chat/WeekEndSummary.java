package com.kermaperseet.chat;

import com.kermaperseet.DebugLog;
import com.kermaperseet.KermaperseetConfig;
import com.kermaperseet.SavedState;
import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.account.PlayerTracker;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.model.ClanFeed;
import com.kermaperseet.model.ClanInfo;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Placing;
import com.kermaperseet.model.Ranks;
import com.kermaperseet.widgets.TimeFormat;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Shows the final top 3 and the player's place once, after a Skill or Boss
 * of the Week ends. Needs the script to send recently ended competitions.
 */
@Singleton
public class WeekEndSummary
{
	private static final Duration RECENT = Duration.ofDays(7);
	private static final int TOP = 3;

	private final ClanFeed clanData;
	private final PlayerTracker playerInfo;
	private final ChatSender chatSender;
	private final KermaperseetConfig config;
	private final SavedState saved;
	private final DebugLog devLog;
	private final Runnable onData = this::showLatest;

	@Inject
	WeekEndSummary(ClanFeed clanData, PlayerTracker playerInfo, ChatSender chatSender, KermaperseetConfig config,
		SavedState saved, DebugLog devLog)
	{
		this.clanData = clanData;
		this.playerInfo = playerInfo;
		this.chatSender = chatSender;
		this.config = config;
		this.saved = saved;
		this.devLog = devLog;
	}

	public void start()
	{
		clanData.onData(onData);
	}

	public void stop()
	{
		clanData.removeOnData(onData);
	}

	private void showLatest()
	{
		show(clanData.latest());
	}

	/** Shows summaries not shown before. Safe to call from any thread. */
	public synchronized void show(ClanInfo data)
	{
		PlayerSnapshot player = playerInfo.get();
		if (!config.weekEndSummary() || data == null || data.getCompetitions() == null
			|| data.getCompetitions().getEnded() == null || !playerInfo.isClanMember() || !player.isLoggedIn())
		{
			return;
		}

		Instant now = Instant.now();
		for (Competition competition : data.getCompetitions().getEnded())
		{
			if (!isRecent(competition, now))
			{
				continue;
			}
			String key = String.valueOf(competition.getWomId());
			if (saved.contains(SavedState.SUMMARIZED, key))
			{
				continue;
			}
			saved.add(SavedState.SUMMARIZED, key);

			Map<String, List<String>> values = values(competition, player);
			String template = Messages.template(data, "week_end");
			devLog.log("summary: {}", Messages.plain(template, values));
			chatSender.send(template, values);
		}
	}

	static boolean isRecent(Competition competition, Instant now)
	{
		Instant end = competition == null || competition.getWomId() <= 0 ? null : TimeFormat.parse(competition.getEndsAt());
		return end != null && end.isBefore(now) && end.plus(RECENT).isAfter(now);
	}

	static Map<String, List<String>> values(Competition competition, PlayerSnapshot player)
	{
		Map<String, List<String>> values = new HashMap<>();
		String kind = "skill".equalsIgnoreCase(competition.getType()) ? "Skill of the Week"
			: "boss".equalsIgnoreCase(competition.getType()) ? "Boss of the Week" : "Competition";
		values.put("competition", Messages.one(kind + ": " + competition.getName()));

		List<String> top = new ArrayList<>();
		for (Placing placing : Placing.board(competition))
		{
			if (placing.getPlace() > TOP)
			{
				break;
			}
			top.add(LabelUtil.ordinal(placing.getPlace()) + " " + placing.getName());
		}
		values.put("top", top.isEmpty() ? Messages.one("nobody gained") : top);
		values.put("who", Messages.one("You"));
		String mine = Ranks.place(competition, player::isNamed);
		values.put("you", Messages.one(mine == null ? "no gains" : mine));
		return values;
	}
}
