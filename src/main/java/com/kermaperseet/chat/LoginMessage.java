package com.kermaperseet.chat;

import com.kermaperseet.DebugLog;
import com.kermaperseet.KermaperseetConfig;
import com.kermaperseet.model.ClanInfo;
import com.kermaperseet.model.ClanFeed;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;

@Singleton
public class LoginMessage
{
	private final ClanFeed clanData;
	private final Client client;
	private final ClientThread clientThread;
	private final ChatSender chatSender;
	private final EventBus eventBus;
	private final KermaperseetConfig config;
	private final DebugLog devLog;

	private boolean greeted;

	@Inject
	LoginMessage(ClanFeed clanData, Client client, ClientThread clientThread, ChatSender chatSender,
		EventBus eventBus, KermaperseetConfig config, DebugLog devLog)
	{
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
		if (clanData.latest() == null)
		{
			clanData.loadSaved((data, savedAt) -> {});
		}
	}

	public void stop()
	{
		eventBus.unregister(this);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			greeted = false;
		}
		else if (event.getGameState() == GameState.LOGGED_IN && !greeted)
		{
			greeted = true;
			if (!needsLoginLoad())
			{
				devLog.log("login: nothing needs the clan data, not loading it");
				return;
			}
			clanData.recent("login", this::greet);
		}
	}

	private boolean needsLoginLoad()
	{
		return config.loginMessage() || config.teamIconsInChat() || config.teamIconsAboveHeads()
			|| config.bingoTeamOverlay();
	}

	private void greet(ClanInfo data)
	{
		if (data == null)
		{
			devLog.log("login: no clan data");
			return;
		}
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
