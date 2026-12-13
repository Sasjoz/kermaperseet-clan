package com.kermaperseet;

import com.google.inject.Injector;
import com.google.inject.Provides;
import com.kermaperseet.alerts.EventNotifier;
import com.kermaperseet.bingo.TeamChatIcons;
import com.kermaperseet.bingo.TeamDots;
import com.kermaperseet.bingo.TeamHeadOverlay;
import com.kermaperseet.bingo.TeamOverlay;
import com.kermaperseet.bingo.TeamRoster;
import com.kermaperseet.widgets.MetricIcons;
import com.kermaperseet.widgets.TimeFormat;
import com.kermaperseet.chat.BingoDropHints;
import com.kermaperseet.chat.ChatCommands;
import com.kermaperseet.chat.LoginMessage;
import com.kermaperseet.chat.WeekEndSummary;
import com.kermaperseet.model.ClanFeed;
import com.kermaperseet.model.FeedCache;
import com.kermaperseet.account.PlayerTracker;
import com.kermaperseet.wiseoldman.WomLogoutSync;
import java.awt.image.BufferedImage;
import java.io.IOException;
import javax.inject.Inject;
import javax.inject.Named;
import lombok.extern.slf4j.Slf4j;
import javax.swing.SwingUtilities;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;

@Slf4j
@PluginDescriptor(
	name = "Kermaperseet Clan",
	internalName = "kermaperseet",
	description = "Clan panel for Kermaperseet: SOTW, BOTW, events and bingo",
	tags = {"clan", "sotw", "botw", "events", "wom"}
)
public class KermaperseetPlugin extends Plugin
{
	// The sidebar sorts buttons by priority, lowest first, so this keeps ours at the bottom.
	private static final int NAV_PRIORITY = Integer.MAX_VALUE;

	@Inject
	private Injector injector;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private FeedCache savedCopy;

	@Inject
	private KermaperseetConfig config;

	@Inject
	private PlayerTracker playerInfo;

	@Inject
	private ChatCommands chatCommands;

	@Inject
	private LoginMessage loginMessage;

	@Inject
	private BingoDropHints dropHints;

	@Inject
	private WeekEndSummary weekEndSummary;

	@Inject
	private WomLogoutSync logoutUpdate;

	@Inject
	private TeamRoster teamRoster;

	@Inject
	private TeamChatIcons teamChatIcons;

	@Inject
	private TeamHeadOverlay teamHeadOverlay;

	@Inject
	private TeamOverlay teamOverlay;

	@Inject
	private ClanFeed clanData;

	@Inject
	private EventNotifier eventNotifier;

	@Inject
	private MetricIcons icons;

	@Inject
	private TeamDots teamDots;

	@Inject
	private ClientThread clientThread;

	private ClanPanel panel;
	private NavigationButton navButton;

	@Override
	protected void startUp() throws Exception
	{
		try
		{
			savedCopy.setDirectory(getPluginDirectory());
		}
		catch (IOException e)
		{
			log.debug("No plugin folder, so the clan data will not be saved", e);
		}

		TimeFormat.setUtc(config.showTimesInUtc());
		final BufferedImage icon = ImageUtil.loadImageResource(getClass(), "icon.png");
		panel = injector.getInstance(ClanPanel.class);

		navButton = NavigationButton.builder()
			.tooltip("Kermaperseet")
			.icon(icon)
			.priority(NAV_PRIORITY)
			.panel(panel)
			.build();

		clientToolbar.addNavigation(navButton);
		playerInfo.onMembershipChanged(this::membershipChanged);
		playerInfo.start(panel::playerChanged);
		chatCommands.start();
		loginMessage.start();
		dropHints.start();
		weekEndSummary.start();
		logoutUpdate.start();
		teamRoster.start();
		teamChatIcons.start();
		teamHeadOverlay.start();
		teamOverlay.start();
		eventNotifier.start();
		log.debug("Kermaperseet started");
	}

	@Override
	protected void shutDown() throws Exception
	{
		eventNotifier.stop();
		playerInfo.stop();
		chatCommands.stop();
		loginMessage.stop();
		dropHints.stop();
		weekEndSummary.stop();
		logoutUpdate.stop();
		teamOverlay.stop();
		teamHeadOverlay.stop();
		teamChatIcons.stop();
		teamRoster.stop();
		clientToolbar.removeNavigation(navButton);
		panel.stopUpdates();
		navButton = null;
		panel = null;

		clanData.setAllowed(false);
		SwingUtilities.invokeLater(icons::clear);
		clientThread.invoke(teamDots::clear);
		log.debug("Kermaperseet stopped");
	}

	private volatile boolean member;

	private void membershipChanged(boolean member)
	{
		this.member = member;
		accessChanged();
	}

	/** Clan data is only loaded for clan members who turned on "Load clan data". */
	private void accessChanged()
	{
		boolean member = this.member;
		boolean allowed = member && config.loadClanData();
		clanData.setAllowed(allowed);
		if (allowed && clanData.latest() == null)
		{
			// Lets the bingo icons work from the saved copy before the first load.
			clanData.loadSaved((data, savedAt) -> {});
		}
		SwingUtilities.invokeLater(() ->
		{
			if (panel != null)
			{
				panel.accessChanged(member, allowed);
			}
		});
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (KermaperseetConfig.GROUP.equals(event.getGroup()) && KermaperseetConfig.LOAD_CLAN_DATA.equals(event.getKey()))
		{
			accessChanged();
		}
		if (KermaperseetConfig.GROUP.equals(event.getGroup()) && "showTimesInUtc".equals(event.getKey()))
		{
			TimeFormat.setUtc(config.showTimesInUtc());
			SwingUtilities.invokeLater(() ->
			{
				if (panel != null)
				{
					panel.redraw();
				}
			});
		}
	}

	@Provides
	KermaperseetConfig provideConfig(ConfigManager configManager, @Named("developerMode") boolean developerMode)
	{
		return developerMode ? configManager.getConfig(KermaperseetDevConfig.class) : configManager.getConfig(KermaperseetConfig.class);
	}
}
