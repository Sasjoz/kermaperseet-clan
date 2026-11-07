package com.kermaperseet.components;

import java.awt.FlowLayout;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.FontManager;

public class LinkButton extends Card
{
	private static final int ICON_SIZE = 12;
	private static final int ICON_GAP = 6;

	public LinkButton(String text, String url, Palette colours)
	{
		super(new FlowLayout(FlowLayout.CENTER, 0, 0));
		LabelUtil.tooltip(this, url);
		onClick(() -> WebLinks.open(url));

		JLabel label = LabelUtil.plain(text, colours.getValue(), FontManager.getRunescapeFont());
		label.setIcon(new ShapeIcon(IconShapes.EXTERNAL, colours.getMuted(), ICON_SIZE));
		label.setHorizontalTextPosition(SwingConstants.LEFT);
		label.setIconTextGap(ICON_GAP);
		add(label);
	}
}
