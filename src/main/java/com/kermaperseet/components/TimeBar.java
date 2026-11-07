package com.kermaperseet.components;

import java.awt.BorderLayout;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.FontManager;

public class TimeBar extends JPanel
{
	private final DayBar bar;
	private final Supplier<String> right;
	private final BooleanSupplier endingSoon;
	private final Palette colours;
	private final JLabel rightLabel;
	private boolean shownSoon;

	public TimeBar(DayBar bar, String left, Supplier<String> right, BooleanSupplier endingSoon, Palette colours)
	{
		super(new BorderLayout(0, Gaps.ITEM_GAP));
		setOpaque(false);
		this.bar = bar;
		this.right = right;
		this.endingSoon = endingSoon == null ? () -> false : endingSoon;
		this.colours = colours;

		if (bar != null)
		{
			add(bar, BorderLayout.NORTH);
		}

		rightLabel = right == null ? null : caption(null, SwingConstants.RIGHT, colours);
		if (left != null || rightLabel != null)
		{
			JPanel captions = new JPanel(new BorderLayout(Gaps.ITEM_GAP, 0));
			captions.setOpaque(false);
			if (left != null)
			{
				captions.add(caption(left, SwingConstants.LEFT, colours), BorderLayout.WEST);
			}
			if (rightLabel != null)
			{
				captions.add(rightLabel, BorderLayout.CENTER);
			}
			add(captions, BorderLayout.CENTER);
		}
		update();
	}

	public void update()
	{
		if (bar != null)
		{
			bar.update();
		}
		if (rightLabel != null)
		{
			String next = Objects.toString(right.get(), "");
			boolean soon = endingSoon.getAsBoolean();
			if (!next.equals(rightLabel.getText()) || soon != shownSoon)
			{
				shownSoon = soon;
				rightLabel.setText(next);
				LabelUtil.styleTime(rightLabel, soon, colours);
				revalidate();
			}
		}
	}

	private static JLabel caption(String text, int alignment, Palette colours)
	{
		return LabelUtil.plain(Objects.toString(text, ""), colours.getMuted(), FontManager.getRunescapeSmallFont(), alignment);
	}
}
