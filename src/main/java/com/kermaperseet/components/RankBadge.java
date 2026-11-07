package com.kermaperseet.components;

import java.awt.Color;
import java.awt.Dimension;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.FontManager;

public final class RankBadge
{
	private static final Color[] MEDALS = {
		new Color(0xFFD700),
		new Color(0xC0C0C0),
		new Color(0xCD7F32),
	};
	private static final Color PLACE_GREY = new Color(0x9E9E9E);
	private static final String WIDEST_PLAIN = "20th";

	private RankBadge()
	{
	}

	public static int medalPlaces()
	{
		return MEDALS.length;
	}

	public static Color medalColour(int rank)
	{
		return MEDALS[rank - 1];
	}

	public static Color placeColour(int rank)
	{
		return rank >= 1 && rank <= MEDALS.length ? medalColour(rank) : PLACE_GREY;
	}

	public static JComponent of(int rank, boolean medal, Palette colours)
	{
		JComponent place = medal ? new PlacePill(rank) : plain(LabelUtil.ordinal(rank), colours);
		Centred slot = new Centred(place);
		slot.setPreferredSize(new Dimension(slotWidth(colours), Math.max(PlacePill.HEIGHT, place.getPreferredSize().height)));
		return slot;
	}

	private static int slotWidth(Palette colours)
	{
		int width = plain(WIDEST_PLAIN, colours).getPreferredSize().width;
		for (int rank = 1; rank <= MEDALS.length; rank++)
		{
			width = Math.max(width, new PlacePill(rank).getPreferredSize().width);
		}
		return width;
	}

	private static JLabel plain(String text, Palette colours)
	{
		return LabelUtil.plain(text, colours.getMuted(), FontManager.getRunescapeSmallFont(), SwingConstants.CENTER);
	}
}
