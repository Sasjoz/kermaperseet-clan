package com.kermaperseet.components;

import java.awt.BorderLayout;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

public class StandingCard extends Card
{
	public StandingCard(int rank, boolean medal, String name, String line, String value, Palette colours)
	{
		super(new BorderLayout(2 * Gaps.ITEM_GAP, 0));
		setOutline(colours.getAccent());

		JPanel who = new JPanel(new DynamicGridLayout(0, 1, 0, 0));
		who.setOpaque(false);
		who.add(LabelUtil.plain(name, RankTable.NAME, Fonts.boldName()));
		who.add(LabelUtil.plain(line, colours.getMuted(), FontManager.getRunescapeSmallFont()));

		add(RankBadge.of(rank, medal, colours), BorderLayout.WEST);
		add(who, BorderLayout.CENTER);
		add(LabelUtil.plain(value, colours.getValue(), Fonts.boldName()), BorderLayout.EAST);
	}
}
