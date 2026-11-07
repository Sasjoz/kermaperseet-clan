package com.kermaperseet.bingo;

import com.kermaperseet.DebugLog;
import com.kermaperseet.widgets.TimeFormat;
import com.kermaperseet.model.Bingo;
import com.kermaperseet.model.ClanInfo;
import com.kermaperseet.model.ClanFeed;
import com.kermaperseet.account.PlayerSnapshot;
import java.awt.Color;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Value;
import net.runelite.api.Client;
import net.runelite.api.clan.ClanMember;
import net.runelite.api.clan.ClanSettings;
import net.runelite.api.events.GameTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.util.Text;

@Singleton
public class TeamRoster
{
	@Value
	public static class Team
	{
		String name;
		Color colour;
	}

	private final ClanFeed clanData;
	private final Client client;
	private final ClientThread clientThread;
	private final Runnable onData = this::dataLoaded;
	private final EventBus eventBus;
	private final DebugLog devLog;
	private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

	private volatile Map<String, Team> teams = Collections.emptyMap();
	private ClanInfo builtFrom;
	private Instant endsAt;
	private String logged;
	private Set<String> clanMembers = Collections.emptySet();
	private ClanSettings clanMembersFrom;

	@Inject
	TeamRoster(ClanFeed clanData, Client client, ClientThread clientThread, EventBus eventBus, DebugLog devLog)
	{
		this.clanData = clanData;
		this.client = client;
		this.clientThread = clientThread;
		this.eventBus = eventBus;
		this.devLog = devLog;
	}

	public void start()
	{
		eventBus.register(this);
		clanData.onData(onData);
		dataLoaded();
	}

	public void stop()
	{
		clanData.removeOnData(onData);
		eventBus.unregister(this);
		listeners.clear();
		teams = Collections.emptyMap();
		builtFrom = null;
		endsAt = null;
		logged = null;
		clanMembers = Collections.emptySet();
		clanMembersFrom = null;
	}

	public void onChange(Runnable listener)
	{
		listeners.add(listener);
	}

	public Team teamOf(String name)
	{
		return name == null || teams.isEmpty() ? null : teams.get(PlayerSnapshot.nameKey(Text.removeTags(name)));
	}

	public Team clanTeamOf(String name)
	{
		Team team = teamOf(name);
		return team != null && isClanMember(name) ? team : null;
	}

	private boolean isClanMember(String name)
	{
		ClanSettings settings = client.getClanSettings();
		if (settings == null)
		{
			return false;
		}
		if (settings != clanMembersFrom)
		{
			clanMembersFrom = settings;
			clanMembers = settings.getMembers().stream()
				.map(ClanMember::getName)
				.filter(Objects::nonNull)
				.map(PlayerSnapshot::nameKey)
				.collect(Collectors.toSet());
		}
		return clanMembers.contains(PlayerSnapshot.nameKey(Text.removeTags(name)));
	}

	public Collection<Team> teams()
	{
		return new HashSet<>(teams.values());
	}

	public boolean isEmpty()
	{
		return teams.isEmpty();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (endsAt != null && !Instant.now().isBefore(endsAt))
		{
			log("none, the bingo has ended");
			set(Collections.emptyMap(), null);
		}
	}

	private void dataLoaded()
	{
		clientThread.invoke(() ->
		{
			ClanInfo data = clanData.latest();
			if (data != builtFrom)
			{
				builtFrom = data;
				build(data == null ? null : data.getBingo());
			}
		});
	}

	private void build(Bingo bingo)
	{
		Instant end = bingo == null ? null : TimeFormat.parse(bingo.getEndsAt());
		if (bingo == null || bingo.getState() != Bingo.State.RUNNING || end != null && !Instant.now().isBefore(end))
		{
			log(bingo == null ? "none, no bingo"
				: bingo.getState() != Bingo.State.RUNNING ? "none, bingo " + bingo.getState() : "none, the bingo has ended");
			set(Collections.emptyMap(), null);
			return;
		}

		Map<String, Team> next = new HashMap<>();
		for (Bingo.Team team : bingo.getTeams())
		{
			Team entry = new Team(team.getName(), TeamColours.of(bingo.getTeams(), team));
			for (Bingo.Member member : team.getMembers())
			{
				if (member.getName() != null)
				{
					next.putIfAbsent(PlayerSnapshot.nameKey(member.getName()), entry);
				}
			}
		}
		log(bingo.getTeams().size() + " teams, " + next.size() + " players, until " + bingo.getEndsAt());
		set(Collections.unmodifiableMap(next), end);
	}

	private void log(String roster)
	{
		if (!roster.equals(logged))
		{
			logged = roster;
			devLog.log("bingo roster: {}", roster);
		}
	}

	private void set(Map<String, Team> next, Instant end)
	{
		endsAt = end;
		if (next.equals(teams))
		{
			return;
		}
		teams = next;
		listeners.forEach(Runnable::run);
	}
}
