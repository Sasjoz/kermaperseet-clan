package com.kermaperseet.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.JComponent;
import javax.swing.JPanel;
import net.runelite.client.ui.FontManager;

public class IconCaption extends JPanel
{
	public IconCaption(String caption, JComponent icon, String name, Color nameColour, Font nameFont, int width, Palette colours)
	{
		super(new BorderLayout(0, Gaps.ITEM_GAP));
		setOpaque(false);

		if (caption != null)
		{
			add(LabelUtil.label(caption, colours.getMuted(), FontManager.getRunescapeSmallFont(), width, true), BorderLayout.NORTH);
		}

		if (icon != null)
		{
			JPanel iconRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
			iconRow.setOpaque(false);
			iconRow.add(icon);
			add(iconRow, BorderLayout.CENTER);
		}

		add(LabelUtil.clamped(name, nameColour, nameFont, width, true, LabelUtil.NAME_LINES), BorderLayout.SOUTH);
	}

	public IconCaption(String caption, JComponent icon, String name, Color nameColour, int width, Palette colours)
	{
		this(caption, icon, name, nameColour, Fonts.name(), width, colours);
	}
}
