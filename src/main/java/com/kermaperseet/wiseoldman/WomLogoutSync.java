package com.kermaperseet.wiseoldman;

import com.kermaperseet.DebugLog;
import com.kermaperseet.KermaperseetConfig;
import com.kermaperseet.account.PlayerTracker;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.WorldType;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.xpupdater.XpUpdaterConfig;
import net.runelite.client.plugins.xpupdater.XpUpdaterPlugin;
import net.runelite.client.util.Text;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

@Singleton
public class WomLogoutSync
{
	private static final HttpUrl PLAYERS_URL = HttpUrl.get("https://api.wiseoldman.net/v2/players");
	private static final String USER_AGENT = "Kermaperseet-RuneLite-Plugin/1.0";
	private static final Duration MIN_GAP = Duration.ofMinutes(10);
	private static final long XP_THRESHOLD = 10_000;
	private static final String SENT_KEY_PREFIX = "womUpdatedAt_";
	private static final Set<WorldType> SKIPPED_WORLDS = EnumSet.of(WorldType.SEASONAL, WorldType.DEADMAN,
		WorldType.TOURNAMENT_WORLD, WorldType.BETA_WORLD, WorldType.FRESH_START_WORLD, WorldType.NOSAVE_MODE);
	private static final Pattern COUNT_MESSAGE = Pattern.compile(
		"Your (?:completion count for |subdued |completed )?.+? (?:(?:kill|harvest|lap|completion) )?(?:count )?is: [0-9,]+");

	private final Client client;
	private final ClientThread clientThread;
	private final EventBus eventBus;
	private final PlayerTracker playerInfo;
	private final OkHttpClient okHttpClient;
	private final KermaperseetConfig config;
	private final ConfigManager configManager;
	private final PluginManager pluginManager;
	private final XpUpdaterConfig xpUpdaterConfig;
	private final DebugLog devLog;

	private boolean loggedIn;
	private long startXp = -1;
	private long latestXp;
	private boolean countSeen;
	private boolean normalWorld;

	@Inject
	WomLogoutSync(Client client, ClientThread clientThread, EventBus eventBus, PlayerTracker playerInfo, OkHttpClient okHttpClient,
		KermaperseetConfig config, ConfigManager configManager, PluginManager pluginManager, DebugLog devLog)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.eventBus = eventBus;
		this.playerInfo = playerInfo;
		this.okHttpClient = okHttpClient;
		this.config = config;
		this.configManager = configManager;
		this.pluginManager = pluginManager;
		this.xpUpdaterConfig = configManager.getConfig(XpUpdaterConfig.class);
		this.devLog = devLog;
	}

	public void start()
	{
		eventBus.register(this);
		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				startSession();
			}
		});
	}

	public void stop()
	{
		eventBus.unregister(this);
		loggedIn = false;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			if (!loggedIn)
			{
				startSession();
			}
			normalWorld = isNormalWorld();
		}
		else if (event.getGameState() == GameState.LOGIN_SCREEN && loggedIn)
		{
			loggedIn = false;
			if (!config.updateWomOnLogout())
			{
				return;
			}
			if (!playerInfo.isClanMember())
			{
				devLog.log("wom: not a clan member, skipped");
				return;
			}
			update(playerInfo.lastName());
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (loggedIn && startXp < 0)
		{
			startXp = client.getOverallExperience();
			latestXp = startXp;
		}
	}

	@Subscribe
	public void onStatChanged(StatChanged event)
	{
		if (loggedIn && startXp >= 0)
		{
			latestXp = client.getOverallExperience();
		}
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (loggedIn && !countSeen
			&& (event.getType() == ChatMessageType.GAMEMESSAGE || event.getType() == ChatMessageType.SPAM)
			&& COUNT_MESSAGE.matcher(Text.removeTags(event.getMessage())).find())
		{
			countSeen = true;
			devLog.log("wom: count message seen");
		}
	}

	private void startSession()
	{
		loggedIn = true;
		startXp = -1;
		latestXp = 0;
		countSeen = false;
		normalWorld = isNormalWorld();
	}

	private boolean isNormalWorld()
	{
		return client.getWorldType().stream().noneMatch(SKIPPED_WORLDS::contains);
	}

	private void update(String name)
	{
		if (name == null)
		{
			return;
		}

		String player = Text.toJagexName(name);
		long gained = startXp < 0 ? 0 : latestXp - startXp;
		if (!countSeen && gained <= XP_THRESHOLD)
		{
			devLog.log("wom: {} made too little progress ({} xp, no counts), skipped", player, gained);
			return;
		}
		if (!normalWorld)
		{
			devLog.log("wom: not a normal world, skipped");
			return;
		}
		if (xpUpdaterSends())
		{
			devLog.log("wom: XP Updater already updates Wise Old Man, skipped");
			return;
		}

		String key = SENT_KEY_PREFIX + Text.standardize(player).replace(' ', '_');
		Instant now = Instant.now();
		Long last = configManager.getConfiguration(KermaperseetConfig.GROUP, key, Long.class);
		if (last != null && now.isBefore(Instant.ofEpochMilli(last).plus(MIN_GAP)))
		{
			devLog.log("wom: {} was updated less than 10 minutes ago, skipped", player);
			return;
		}
		configManager.setConfiguration(KermaperseetConfig.GROUP, key, now.toEpochMilli());
		send(player);
	}

	private boolean xpUpdaterSends()
	{
		Plugin plugin = pluginManager.getPlugins().stream()
			.filter(p -> p instanceof XpUpdaterPlugin)
			.findFirst()
			.orElse(null);
		return plugin != null && pluginManager.isPluginActive(plugin) && xpUpdaterConfig.wiseoldman();
	}

	private void send(String player)
	{
		devLog.log("wom: updating {}", player);
		Request request = new Request.Builder()
			.url(PLAYERS_URL.newBuilder().addPathSegment(player).build())
			.header("User-Agent", USER_AGENT)
			.post(RequestBody.create(null, new byte[0]))
			.build();

		okHttpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				devLog.log("wom: update for {} failed, {}", player, e.getMessage(), e);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				response.close();
				if (response.isSuccessful())
				{
					devLog.log("wom: {} updated", player);
				}
				else
				{
					devLog.log("wom: update for {} failed, response {}", player, response.code());
				}
			}
		});
	}
}
