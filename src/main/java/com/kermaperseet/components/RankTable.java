package com.kermaperseet.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import lombok.Builder;
import lombok.Value;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

public class RankTable extends Card
{
	static final Color NAME = Palette.TEXT;
	private static final Color STRIPE = new Color(0x26232D);
	private static final int MEDAL_ROW_PADDING = 7;
	private static final int PLAIN_ROW_PADDING = 5;
	private static final int CAPTIONED_VALUE_WIDTH = 36;

	private final Palette colours;
	private boolean lastWasMedal;
	private int rows;

	@Value
	@Builder
	public static class Row
	{
		int rank;
		boolean medal;
		String name;
		String suffix;
		String caption;
		String value;
		boolean highlight;
		Color outline;
		Runnable onClick;
	}

	public RankTable(Palette colours)
	{
		super(new DynamicGridLayout(0, 1, 0, 0));
		setBorder(new EmptyBorder(Gaps.ITEM_GAP, Gaps.PADDING - Gaps.ITEM_GAP, Gaps.ITEM_GAP, Gaps.PADDING - Gaps.ITEM_GAP));
		this.colours = colours;
	}

	public void addRow(int rank, String name, String value, boolean medal, boolean highlight)
	{
		addRow(Row.builder().rank(rank).name(name).value(value).medal(medal).highlight(highlight).build());
	}

	public void addRow(Row row)
	{
		boolean medal = row.isMedal();
		if (lastWasMedal && !medal)
		{
			JPanel line = new JPanel(new BorderLayout());
			line.setOpaque(false);
			line.setBorder(new EmptyBorder(0, Gaps.ITEM_GAP, 0, Gaps.ITEM_GAP));
			line.add(new Divider(colours.getMuted()));
			add(line);
		}
		lastWasMedal = medal;

		Card panel = new Card(new BorderLayout(2 * Gaps.ITEM_GAP, 0), row.getOutline() != null);
		panel.setArc(0);
		panel.setOutline(row.getOutline());
		panel.setBackground(row.isHighlight() ? tint(colours.getAccent()) : rows++ % 2 == 0 ? BACKGROUND : STRIPE);
		if (row.getOnClick() != null)
		{
			panel.onClick(row.getOnClick());
		}
		int padding = medal ? MEDAL_ROW_PADDING : PLAIN_ROW_PADDING;
		panel.setBorder(new EmptyBorder(padding, Gaps.ITEM_GAP, padding, Gaps.ITEM_GAP));

		if (row.getRank() > 0)
		{
			panel.add(RankBadge.of(row.getRank(), medal, colours), BorderLayout.WEST);
		}
		panel.add(name(row), BorderLayout.CENTER);

		JPanel end = new JPanel(new BorderLayout(2 * Gaps.ITEM_GAP, 0));
		end.setOpaque(false);
		if (row.getCaption() != null)
		{
			end.add(LabelUtil.plain(row.getCaption(), colours.getMuted(), FontManager.getRunescapeSmallFont(), SwingConstants.RIGHT), BorderLayout.CENTER);
		}
		if (row.getValue() != null)
		{
			JLabel value = LabelUtil.plain(row.getValue(), colours.getValue(), Fonts.name(), SwingConstants.RIGHT);
			if (row.getCaption() != null)
			{
				Dimension size = value.getPreferredSize();
				value.setPreferredSize(new Dimension(Math.max(size.width, CAPTIONED_VALUE_WIDTH), size.height));
			}
			end.add(value, BorderLayout.EAST);
		}
		panel.add(end, BorderLayout.EAST);
		add(panel);
	}

	private static Color tint(Color accent)
	{
		Color base = BACKGROUND;
		float mix = 0.3f;
		return new Color(
			Math.round(base.getRed() + (accent.getRed() - base.getRed()) * mix),
			Math.round(base.getGreen() + (accent.getGreen() - base.getGreen()) * mix),
			Math.round(base.getBlue() + (accent.getBlue() - base.getBlue()) * mix));
	}

	private JPanel name(Row row)
	{
		JLabel name = LabelUtil.plain(row.getName(), row.isMedal() ? RankBadge.medalColour(row.getRank()) : NAME, Fonts.name(), SwingConstants.LEFT);
		name.setMinimumSize(new Dimension(0, name.getPreferredSize().height));
		name.setMaximumSize(name.getPreferredSize());

		JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
		panel.setOpaque(false);
		panel.add(name);
		if (row.getSuffix() != null)
		{
			panel.add(Box.createHorizontalStrut(Gaps.ITEM_GAP));
			panel.add(LabelUtil.plain(row.getSuffix(), colours.getMuted(), FontManager.getRunescapeSmallFont(), SwingConstants.LEFT));
		}
		panel.add(Box.createHorizontalGlue());
		return panel;
	}
}
