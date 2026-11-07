package com.kermaperseet.components;

import java.awt.Color;
import javax.swing.JLabel;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

public class Notice extends Card
{
	private static final int TEXT_WIDTH = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;

	public Notice()
	{
		super(new DynamicGridLayout(0, 1, 0, Gaps.ITEM_GAP));
		setVisible(false);
	}

	public Line addLine()
	{
		Line line = new Line();
		add(line);
		return line;
	}

	private void updateVisibility()
	{
		boolean any = false;
		for (int i = 0; i < getComponentCount(); i++)
		{
			any |= getComponent(i).isVisible();
		}
		setVisible(any);
		revalidate();
		repaint();
	}

	public class Line extends JLabel
	{
		private Line()
		{
			setFont(FontManager.getRunescapeSmallFont());
			setVisible(false);
		}

		public void setMessage(String text, Color colour)
		{
			setForeground(colour);
			LabelUtil.setText(this, text, TEXT_WIDTH, false);
			setVisible(true);
			updateVisibility();
		}

		public void clear()
		{
			setVisible(false);
			updateVisibility();
		}
	}
}
