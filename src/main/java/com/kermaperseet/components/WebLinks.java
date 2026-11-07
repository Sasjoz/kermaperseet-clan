package com.kermaperseet.components;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.runelite.client.util.LinkBrowser;
import okhttp3.HttpUrl;

public final class WebLinks
{
	private static final List<String> SITES = Arrays.asList(
		"discord.gg",
		"discord.com",
		"wiseoldman.net",
		"oldschool.runescape.wiki",
		"runescape.com");

	private WebLinks()
	{
	}

	public static boolean isAllowed(String url)
	{
		HttpUrl httpUrl = url == null ? null : HttpUrl.parse(url.trim());
		if (httpUrl == null || !httpUrl.isHttps())
		{
			return false;
		}
		String host = httpUrl.host().toLowerCase(Locale.ENGLISH);
		return SITES.stream().anyMatch(site -> host.equals(site) || host.endsWith("." + site));
	}

	public static void open(String url)
	{
		if (isAllowed(url))
		{
			LinkBrowser.browse(url.trim());
		}
	}
}
