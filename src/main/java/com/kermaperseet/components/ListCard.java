package com.kermaperseet.components;

import java.awt.Color;
import javax.swing.JComponent;
import net.runelite.client.ui.DynamicGridLayout;

public class ListCard extends Card
{
	private final Color divider;

	public ListCard(Palette colours)
	{
		super(new DynamicGridLayout(0, 1, 0, Gaps.ITEM_GAP));
		divider = colours.getMuted();
	}

	public void addEntry(JComponent entry)
	{
		if (getComponentCount() > 0)
		{
			add(new Divider(divider));
		}
		add(entry);
	}
}
