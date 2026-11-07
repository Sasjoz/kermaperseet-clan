package com.kermaperseet.components;

import java.awt.Font;
import net.runelite.client.ui.FontManager;

public final class Fonts
{
	private Fonts()
	{
	}

	public static Font name()
	{
		return FontManager.getRunescapeFont();
	}

	public static Font boldName()
	{
		return name().deriveFont(Font.BOLD);
	}

	public static Font body()
	{
		return name();
	}

	public static Font smallBold()
	{
		return FontManager.getRunescapeSmallFont().deriveFont(Font.BOLD);
	}
}
