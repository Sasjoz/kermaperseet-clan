package com.kermaperseet.bingo;

import com.kermaperseet.DebugLog;
import com.kermaperseet.KermaperseetConfig;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.MessageNode;
import net.runelite.api.events.ClanChannelChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ScriptCallbackEvent;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;

@Singleton
public class TeamChatIcons
{
	private static final Set<ChatMessageType> TYPES = EnumSet.of(ChatMessageType.PUBLICCHAT, ChatMessageType.MODCHAT,
		ChatMessageType.CLAN_CHAT);
	private static final String CHAT_MESSAGE_BUILDING = "chatMessageBuilding";
	private static final int NAME_FROM_TOP = 3;

	private final Client client;
	private final ClientThread clientThread;
	private final EventBus eventBus;
	private final TeamRoster roster;
	private final TeamDots dots;
	private final KermaperseetConfig config;
	private final DebugLog devLog;

	private String pvpHidden;

	@Inject
	TeamChatIcons(Client client, ClientThread clientThread, EventBus eventBus, TeamRoster roster, TeamDots dots,
		KermaperseetConfig config, DebugLog devLog)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.eventBus = eventBus;
		this.roster = roster;
		this.dots = dots;
		this.config = config;
		this.devLog = devLog;
	}

	public void start()
	{
		eventBus.register(this);
		roster.onChange(this::redraw);
	}

	public void stop()
	{
		eventBus.unregister(this);
		clientThread.invoke(() ->
		{
			pvpHidden = null;
			client.refreshChat();
		});
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (KermaperseetConfig.GROUP.equals(event.getGroup()) && "teamIconsInChat".equals(event.getKey()))
		{
			devLog.log("chat icons: turned {}", config.teamIconsInChat() ? "on" : "off");
			clientThread.invoke(this::redraw);
		}
	}

	@Subscribe
	public void onClanChannelChanged(ClanChannelChanged event)
	{
		client.refreshChat();
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		String hidden = TeamDots.hiddenForPvp(client);
		if (!Objects.equals(hidden, pvpHidden))
		{
			pvpHidden = hidden;
			devLog.log("chat icons: {}", hidden == null ? "shown again" : "hidden, " + hidden);
			client.refreshChat();
		}
	}

	@Subscribe
	public void onScriptCallbackEvent(ScriptCallbackEvent event)
	{
		if (!CHAT_MESSAGE_BUILDING.equals(event.getEventName()) || !config.teamIconsInChat() || roster.isEmpty()
			|| pvpHidden != null)
		{
			return;
		}

		int uid = client.getIntStack()[client.getIntStackSize() - 1];
		MessageNode node = client.getMessages().get(uid);
		if (node == null || !TYPES.contains(node.getType()))
		{
			return;
		}

		TeamRoster.Team team = roster.clanTeamOf(node.getName());
		String tag = team == null ? "" : dots.chatTag(team.getColour());
		if (!tag.isEmpty())
		{
			Object[] stack = client.getObjectStack();
			int name = client.getObjectStackSize() - NAME_FROM_TOP;
			stack[name] = tag + stack[name];
		}
	}

	private void redraw()
	{
		roster.teams().forEach(team -> dots.chatTag(team.getColour()));
		client.refreshChat();
	}
}
