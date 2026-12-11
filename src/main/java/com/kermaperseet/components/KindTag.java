package com.kermaperseet.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;
import net.runelite.client.ui.FontManager;

/** Small tinted label that marks what kind of thing a row is, e.g. SOTW. */
public class KindTag extends JComponent
{
	private static final int PAD_X = 4;
	private static final int HEIGHT = 13;
	private static final int TINT_ALPHA = 60;

	private final String text;
	private final Color colour;

	public KindTag(String text, Color colour)
	{
		this.text = text;
		this.colour = colour;
		setFont(FontManager.getRunescapeSmallFont());
		FontMetrics metrics = getFontMetrics(getFont());
		setPreferredSize(new Dimension(metrics.stringWidth(text) + 2 * PAD_X, HEIGHT));
		setToolTipText(text);
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(new Color(colour.getRed(), colour.getGreen(), colour.getBlue(), TINT_ALPHA));
		g2.fillRoundRect(0, 0, getWidth(), getHeight(), 4, 4);
		g2.setColor(colour);
		g2.setFont(getFont());
		FontMetrics metrics = g2.getFontMetrics();
		int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
		g2.drawString(text, PAD_X, y);
		g2.dispose();
	}
}
