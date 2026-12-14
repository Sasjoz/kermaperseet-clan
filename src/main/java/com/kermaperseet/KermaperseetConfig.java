package com.kermaperseet;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(KermaperseetConfig.GROUP)
public interface KermaperseetConfig extends Config
{
	String GROUP = "kermaperseet";
	String LOAD_CLAN_DATA = "loadClanData";

	@ConfigItem(
		keyName = LOAD_CLAN_DATA,
		name = "Load clan data",
		description = "Load the clan's events, competitions and bingo from the clan's Google Apps Script. The panel, chat commands and notifications need this",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers",
		position = -1
	)
	default boolean loadClanData()
	{
		// on by default: the Plugin Hub shows the same warning when installing
		return true;
	}

	@ConfigItem(
		keyName = "showTimesInUtc",
		name = "Show times in UTC",
		description = "Show times in UTC instead of local time",
		position = 0
	)
	default boolean showTimesInUtc()
	{
		return false;
	}

	@ConfigItem(
		keyName = "loginMessage",
		name = "Login message",
		description = "Show this week's SOTW and BOTW in chat when you log in",
		position = 1
	)
	default boolean loginMessage()
	{
		return false;
	}

	@ConfigItem(
		keyName = "answerClanCommands",
		name = "Answer clanmates' commands",
		description = "When a clanmate types !sotw, !botw, !next or !bingo in clan, public, friends or private chat, replace their message with the answer, like !kc. Only changes what you see",
		position = 2
	)
	default boolean answerClanCommands()
	{
		return true;
	}

	@ConfigItem(
		keyName = "weekEndSummary",
		name = "Week-end summary",
		description = "When Skill or Boss of the Week ends, show the top 3 and your place in chat once",
		position = 3
	)
	default boolean weekEndSummary()
	{
		return true;
	}

	@ConfigItem(
		keyName = "updateWomOnLogout",
		name = "Update Wise Old Man on logout",
		description = "The clan's Skill of the Week, Boss of the Week and rankings use Wise Old Man. Turning this on keeps your Wise Old Man xp tracker up to date whenever you log out",
		warning = "This feature submits your IP address to a 3rd-party server not controlled or verified by RuneLite developers",
		position = 4
	)
	default boolean updateWomOnLogout()
	{
		return false;
	}

	@ConfigSection(
		name = "Bingo",
		description = "Bingo team icons and overlay",
		position = 5
	)
	String bingoSection = "bingo";

	@ConfigItem(
		keyName = "teamIconsInChat",
		name = "Team icons in chat",
		description = "Show a team coloured dot before bingo players' names in chat",
		position = 0,
		section = bingoSection
	)
	default boolean teamIconsInChat()
	{
		return true;
	}

	@ConfigItem(
		keyName = "teamIconsAboveHeads",
		name = "Team icons above heads",
		description = "Show a team coloured dot next to player names. Requires Player Indicators",
		position = 1,
		section = bingoSection
	)
	default boolean teamIconsAboveHeads()
	{
		return true;
	}

	@ConfigItem(
		keyName = "bingoTeamOverlay",
		name = "Bingo team overlay",
		description = "Show your team and the UTC time on screen for screenshot proof",
		position = 2,
		section = bingoSection
	)
	default boolean bingoTeamOverlay()
	{
		return true;
	}

	@ConfigItem(
		keyName = "bingoDropHints",
		name = "Drop hints",
		description = "Tell you in chat when a drop counts for one of your team's unfinished tiles",
		position = 3,
		section = bingoSection
	)
	default boolean bingoDropHints()
	{
		return true;
	}

	@ConfigSection(
		name = "Event notifications",
		description = "Notifications before and when clan events start",
		position = 6
	)
	String notificationSection = "notifications";

	@ConfigItem(
		keyName = "notifyClanEvents",
		name = "Clan events",
		description = "Notify for clan events such as raids and masses",
		position = 0,
		section = notificationSection
	)
	default boolean notifyClanEvents()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifySotw",
		name = "Skill of the Week",
		description = "Notify when Skill of the Week is about to start",
		position = 1,
		section = notificationSection
	)
	default boolean notifySotw()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyBotw",
		name = "Boss of the Week",
		description = "Notify when Boss of the Week is about to start",
		position = 2,
		section = notificationSection
	)
	default boolean notifyBotw()
	{
		return false;
	}

	@ConfigItem(
		keyName = "notifyBingo",
		name = "Bingo",
		description = "Notify when a clan bingo is about to start",
		position = 3,
		section = notificationSection
	)
	default boolean notifyBingo()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyBefore",
		name = "Before start",
		description = "Notify a while before the event starts",
		position = 4,
		section = notificationSection
	)
	default boolean notifyBefore()
	{
		return true;
	}

	@Range(min = 1, max = 180)
	@Units(Units.MINUTES)
	@ConfigItem(
		keyName = "notifyMinutesBefore",
		name = "Minutes before",
		description = "How long before the start to notify",
		position = 5,
		section = notificationSection
	)
	default int notifyMinutesBefore()
	{
		return 30;
	}

	@ConfigItem(
		keyName = "notifyAtStart",
		name = "When it starts",
		description = "Notify when the event starts",
		position = 6,
		section = notificationSection
	)
	default boolean notifyAtStart()
	{
		return true;
	}
}
