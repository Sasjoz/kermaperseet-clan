package com.kermaperseet.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

public class EntryRow extends Card
{
	public static final int ICON_SIZE = 20;
	private static final int ICON_SLOT = 24;

	private final JPanel lines = new JPanel(new DynamicGridLayout(0, 1, 0, 1));
	private final int textWidth;
	private final int fullWidth;
	private JPanel bottom;

	public EntryRow(JComponent icon, String name, Color nameColour, int width)
	{
		this(icon, name, nameColour, width, null);
	}

	/** aside, when given, sits at the right of the name, e.g. a reminder bell. */
	public EntryRow(JComponent icon, String name, Color nameColour, int width, JComponent aside)
	{
		super(new BorderLayout(0, Gaps.ITEM_GAP), false);
		setBorder(new EmptyBorder(Gaps.ITEM_GAP, Gaps.ITEM_GAP, Gaps.ITEM_GAP, Gaps.ITEM_GAP));
		int asideWidth = aside == null ? 0 : aside.getPreferredSize().width + Gaps.ITEM_GAP;
		fullWidth = width - 2 * Gaps.ITEM_GAP - Gaps.PADDING;
		textWidth = width - 2 * Gaps.ITEM_GAP - ICON_SLOT - Gaps.PADDING - asideWidth;

		JPanel slot = new JPanel(new GridBagLayout());
		slot.setOpaque(false);
		slot.setPreferredSize(new Dimension(ICON_SLOT, ICON_SIZE));
		if (icon != null)
		{
			slot.add(icon);
		}

		lines.setOpaque(false);
		lines.add(LabelUtil.clamped(name, nameColour, Fonts.name(), textWidth, false, LabelUtil.NAME_LINES));

		JPanel top = new JPanel(new BorderLayout(Gaps.PADDING, 0));
		top.setOpaque(false);
		top.add(slot, BorderLayout.WEST);
		top.add(lines, BorderLayout.CENTER);
		if (aside != null)
		{
			JPanel asideSlot = new JPanel(new BorderLayout());
			asideSlot.setOpaque(false);
			asideSlot.add(aside, BorderLayout.NORTH);
			top.add(asideSlot, BorderLayout.EAST);
		}
		add(top, BorderLayout.CENTER);
	}

	public int getTextWidth()
	{
		return textWidth;
	}

	public void addCaption(String text, Palette colours)
	{
		addLine(LabelUtil.label(text, colours.getMuted(), FontManager.getRunescapeSmallFont(), textWidth, false));
	}

	public void addLine(JComponent line)
	{
		lines.add(line);
	}

	/** Width a line added with addFooter can use: the whole row. */
	public int getFullWidth()
	{
		return fullWidth;
	}

	/** A line under the icon and name, as wide as the row, above any bar. */
	public void addFooter(JComponent line)
	{
		bottom().add(line);
	}

	public void setBar(JComponent bar)
	{
		bottom().add(bar);
	}

	private JPanel bottom()
	{
		if (bottom == null)
		{
			bottom = new JPanel(new DynamicGridLayout(0, 1, 0, Gaps.ITEM_GAP));
			bottom.setOpaque(false);
			add(bottom, BorderLayout.SOUTH);
		}
		return bottom;
	}
}
