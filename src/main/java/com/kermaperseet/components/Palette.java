package com.kermaperseet.components;

import com.kermaperseet.model.Theme;
import java.awt.Color;
import lombok.Value;
import net.runelite.client.util.ColorUtil;

@Value
public class Palette
{
	public static final Color ENDING_SOON = new Color(0xFF9800);
	public static final Color TEXT = new Color(221, 221, 221);
	public static final Color BACKGROUND = new Color(0x16141A);
	public static final Color SURFACE = new Color(0x1D1A22);
	private static final Color CLAN_ORANGE = new Color(0xFB923C);
	private static final Color CLAN_PURPLE = new Color(0xA855F7);
	public static final Color DONE = new Color(0x4CAF50);
	public static final Color IN_PROGRESS = ENDING_SOON;
	public static final Color KIND_SKILL = new Color(0x66BB6A);
	public static final Color KIND_BOSS = new Color(0xEF5350);
	public static final Color KIND_EVENT = new Color(0x42A5F5);
	public static final Color KIND_BINGO = new Color(0xBA68C8);

	Color header;
	Color accent;
	Color value;
	Color muted;

	public static Palette from(Theme theme)
	{
		if (theme == null)
		{
			theme = new Theme();
		}

		return new Palette(
			parse(theme.getHeader(), CLAN_ORANGE),
			parse(theme.getAccent(), CLAN_PURPLE),
			parse(theme.getValue(), Color.WHITE),
			parse(theme.getMuted(), new Color(0xA1A1AA)));
	}

	public Color resolve(String name, Color fallback)
	{
		if (name == null)
		{
			return fallback;
		}

		switch (name.trim().toLowerCase())
		{
			case "header":
				return header;
			case "accent":
				return accent;
			case "value":
				return value;
			case "muted":
				return muted;
			default:
				return parse(name.trim(), fallback);
		}
	}

	private static Color parse(String hex, Color fallback)
	{
		Color colour = hex == null ? null : ColorUtil.fromHex(hex);
		return colour == null ? fallback : colour;
	}
}
