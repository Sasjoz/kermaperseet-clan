package com.kermaperseet.account;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import lombok.Value;
import net.runelite.api.clan.ClanRank;
import net.runelite.client.util.Text;

@Value
public class PlayerSnapshot
{
	public static final PlayerSnapshot LOGGED_OUT = new PlayerSnapshot(false, null, 0, null, null, Collections.emptyMap());

	boolean loggedIn;
	String name;
	int world;
	ClanRank rank;
	String rankTitle;
	Map<String, Integer> rankTitles;

	public boolean isNamed(String other)
	{
		return name != null && other != null && nameKey(name).equals(nameKey(other));
	}

	public boolean hasRank(String required)
	{
		if (required == null || required.trim().isEmpty())
		{
			return true;
		}
		if (rank == null)
		{
			return false;
		}

		Integer needed;
		try
		{
			needed = Integer.parseInt(required.trim());
		}
		catch (NumberFormatException e)
		{
			needed = rankTitles.get(required.trim().toLowerCase(Locale.ENGLISH));
		}
		return needed != null && rank.getRank() >= needed;
	}

	public static String nameKey(String name)
	{
		return Text.toJagexName(Text.standardize(name));
	}
}
