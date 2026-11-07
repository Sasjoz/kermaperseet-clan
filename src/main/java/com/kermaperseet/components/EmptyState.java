package com.kermaperseet.components;

import java.awt.FlowLayout;
import java.awt.Shape;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

public class EmptyState extends Card
{
	private static final int ICON_SIZE = 26;
	private static final int TEXT_WIDTH = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;

	public EmptyState(Shape glyph, String title, String text, Palette colours)
	{
		super(new DynamicGridLayout(0, 1, 0, Gaps.TITLE_GAP));

		JPanel iconRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
		iconRow.setOpaque(false);
		iconRow.add(new JLabel(new ShapeIcon(glyph, colours.getMuted(), ICON_SIZE)));
		add(iconRow);

		if (title != null)
		{
			add(LabelUtil.label(title, colours.getValue(), FontManager.getRunescapeBoldFont(), TEXT_WIDTH, true));
		}
		add(LabelUtil.label(text, colours.getMuted(), FontManager.getRunescapeSmallFont(), TEXT_WIDTH, true));
		if (title == null)
		{
			add(LabelUtil.label(" ", colours.getValue(), FontManager.getRunescapeBoldFont(), TEXT_WIDTH, true));
		}
	}

	public static EmptyState quiet(Shape glyph, String text, Palette colours)
	{
		return new EmptyState(glyph, null, text, colours);
	}
}
