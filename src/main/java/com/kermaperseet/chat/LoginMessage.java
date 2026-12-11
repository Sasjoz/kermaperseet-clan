package com.kermaperseet.chat;

import com.kermaperseet.DebugLog;
import com.kermaperseet.KermaperseetConfig;
import com.kermaperseet.account.PlayerTracker;
import com.kermaperseet.model.ClanInfo;
import com.kermaperseet.model.ClanFeed;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public class LoginMessage
{
	private static final int MEMBERSHIP_WAIT_TICKS = 50;

	private final ClanFeed clanData;
	private final Client client;
	private final ClientThread clientThread;
	private final ChatSender chatSender;
	private final EventBus eventBus;
	private final KermaperseetConfig config;
	private final DebugLog devLog;
	private final PlayerTracker playerInfo;
	private final WeekEndSummary weekEndSummary;

	private boolean greeted;
	private int waitTicks;

	@Inject
	LoginMessage(ClanFeed clanData, Client client, ClientThread clientThread, ChatSender chatSender,
		EventBus eventBus, KermaperseetConfig config, DebugLog devLog, PlayerTracker playerInfo, WeekEndSummary weekEndSummary)
	{
		this.weekEndSummary = weekEndSummary;
		this.playerInfo = playerInfo;
		this.clanData = clanData;
		this.client = client;
		this.clientThread = clientThread;
		this.chatSender = chatSender;
		this.eventBus = eventBus;
		this.config = config;
		this.devLog = devLog;
	}

	public void start()
	{
		eventBus.register(this);
		clientThread.invoke(() ->
		{
			greeted = client.getGameState() == GameState.LOGGED_IN;
		});
	}

	public void stop()
	{
		eventBus.unregister(this);
		waitTicks = 0;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			greeted = false;
			waitTicks = 0;
		}
		else if (event.getGameState() == GameState.LOGGED_IN && !greeted)
		{
			greeted = true;
			if (!needsLoginLoad())
			{
				devLog.log("login: nothing needs the clan data, not loading it");
				return;
			}
			// The clan channel arrives a few ticks after login, so wait for it.
			waitTicks = MEMBERSHIP_WAIT_TICKS;
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (waitTicks <= 0)
		{
			return;
		}
		if (playerInfo.isClanMember())
		{
			waitTicks = 0;
			clanData.recent("login", this::greet);
		}
		else if (--waitTicks == 0)
		{
			devLog.log("login: not a clan member, not loading the clan data");
		}
	}

	private boolean needsLoginLoad()
	{
		return config.loginMessage() || config.teamIconsInChat() || config.teamIconsAboveHeads()
			|| config.bingoTeamOverlay() || config.weekEndSummary() || config.bingoDropHints();
	}

	private void greet(ClanInfo data)
	{
		if (data == null)
		{
			devLog.log("login: no clan data");
			return;
		}
		weekEndSummary.show(data);
		if (!config.loginMessage())
		{
			devLog.log("login: message turned off");
			return;
		}

		String template = Messages.template(data, "login");
		Map<String, List<String>> values = Messages.challengeValues(data);
		devLog.log("login: {}", Messages.plain(template, values));
		chatSender.send(template, values);
	}
}
