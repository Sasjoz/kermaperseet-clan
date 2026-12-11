package com.kermaperseet.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Cursor;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.FontManager;

public class SectionHeader extends JPanel
{
	private static final int LINE_GAP = 4;
	private static final int CHEVRON_SIZE = 8;

	private final JLabel title = new JLabel();
	private final String name;
	private String text;
	private JLabel chevron;
	private Color chevronColour;
	private final int width;
	private final boolean centred;
	private JLabel asideLabel;
	private Supplier<String> asideText;
	private BooleanSupplier asideEndingSoon;
	private Palette colours;
	private boolean shownSoon;
	private Color line;

	public SectionHeader(String text, Palette colours)
	{
		this(upper(text), colours.getAccent(), Fonts.smallBold(), LabelUtil.CONTENT_WIDTH, false);
		line = colours.getAccent();
		setBorder(new EmptyBorder(0, 0, LINE_GAP, 0));
	}

	private SectionHeader(String text, Color colour, Font font, int width, boolean centred)
	{
		super(new BorderLayout(Gaps.ITEM_GAP, 0));
		setOpaque(false);
		this.name = text;
		this.text = text;
		this.width = width;
		this.centred = centred;

		title.setForeground(colour);
		title.setFont(font);
		title.setHorizontalAlignment(centred ? SwingConstants.CENTER : SwingConstants.LEFT);
		LabelUtil.setText(title, text, width, centred);
		add(title, BorderLayout.CENTER);
	}

	/** The title as given, used to remember this section's state. */
	public String getName()
	{
		return name;
	}

	/**
	 * Adds an arrow and makes the header clickable; onToggle runs on each click.
	 */
	void makeCollapsible(boolean collapsed, Color colour, Runnable onToggle)
	{
		chevronColour = colour;
		chevron = new JLabel();
		add(chevron, BorderLayout.WEST);
		showCollapsed(collapsed);
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (contains(e.getPoint()))
				{
					onToggle.run();
				}
			}
		});
		fitTitle();
	}

	void showCollapsed(boolean collapsed)
	{
		if (chevron == null)
		{
			return;
		}
		chevron.setIcon(new ShapeIcon(collapsed ? IconShapes.CHEVRON_RIGHT : IconShapes.CHEVRON, chevronColour, CHEVRON_SIZE));
		String tip = collapsed ? "Show" : "Hide";
		setToolTipText(tip);
		getAccessibleContext().setAccessibleName(tip + " " + name);
	}

	public static SectionHeader pageTitle(String text, Color colour, float size)
	{
		return new SectionHeader(text, colour, bold(size), LabelUtil.CONTENT_WIDTH, false);
	}

	public SectionHeader withAside(Supplier<String> aside, Palette colours)
	{
		return withTimeAside(aside, () -> false, colours);
	}

	public SectionHeader withTimeAside(Supplier<String> aside, BooleanSupplier endingSoon, Palette colours)
	{
		asideText = aside;
		asideEndingSoon = endingSoon;
		this.colours = colours;
		asideLabel = new JLabel();
		LabelUtil.noHtml(asideLabel);
		LabelUtil.styleTime(asideLabel, false, colours);
		asideLabel.setVerticalAlignment(SwingConstants.BOTTOM);
		add(asideLabel, BorderLayout.EAST);
		update();
		return this;
	}

	public void update()
	{
		if (asideLabel == null)
		{
			return;
		}

		String next = Objects.toString(asideText.get(), "");
		boolean soon = asideEndingSoon.getAsBoolean();
		if (!next.equals(asideLabel.getText()) || soon != shownSoon)
		{
			shownSoon = soon;
			asideLabel.setText(next);
			LabelUtil.styleTime(asideLabel, soon, colours);
			fitTitle();
		}
	}

	public void setTitle(String text)
	{
		String shown = line == null ? text : upper(text);
		if (!Objects.equals(shown, this.text))
		{
			this.text = shown;
			fitTitle();
		}
	}

	private void fitTitle()
	{
		int asideWidth = asideLabel == null ? 0 : asideLabel.getPreferredSize().width + Gaps.ITEM_GAP;
		int chevronWidth = chevron == null ? 0 : CHEVRON_SIZE + Gaps.ITEM_GAP;
		LabelUtil.setText(title, text, width - asideWidth - chevronWidth, centred);
		revalidate();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		super.paintComponent(g);
		if (line == null)
		{
			return;
		}
		Graphics2D g2 = (Graphics2D) g.create();
		Color faded = new Color(line.getRed(), line.getGreen(), line.getBlue(), 0);
		g2.setPaint(new GradientPaint(0, 0, line, getWidth(), 0, faded));
		g2.fillRect(0, getHeight() - 1, getWidth(), 1);
		g2.dispose();
	}

	private static String upper(String text)
	{
		return text == null ? null : text.toUpperCase();
	}

	private static Font bold(float size)
	{
		return FontManager.getRunescapeBoldFont().deriveFont(size);
	}
}
