package com.kermaperseet;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class KermaperseetPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(KermaperseetPlugin.class);
		RuneLite.main(args);
	}
}