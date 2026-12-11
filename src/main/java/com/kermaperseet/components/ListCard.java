package com.kermaperseet.components;

import java.awt.Color;
import javax.swing.JComponent;
import net.runelite.client.ui.DynamicGridLayout;

public class ListCard extends Card
{
	private final Color divider;
	private boolean afterHeading;

	public ListCard(Palette colours)
	{
		super(new DynamicGridLayout(0, 1, 0, Gaps.ITEM_GAP));
		divider = colours.getMuted();
	}

	public void addEntry(JComponent entry)
	{
		if (getComponentCount() > 0 && !afterHeading)
		{
			add(new Divider(divider));
		}
		afterHeading = false;
		add(entry);
	}

	/** Adds a small label that starts a group of entries; no divider between it and the first entry. */
	public void addHeading(JComponent heading)
	{
		if (getComponentCount() > 0)
		{
			add(new Divider(divider));
		}
		add(heading);
		afterHeading = true;
	}
}
