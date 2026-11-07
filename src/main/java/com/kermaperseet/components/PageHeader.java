package com.kermaperseet.components;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import net.runelite.client.ui.FontManager;

public class PageHeader extends JPanel
{
	private static final int SUBTITLE_GAP = 2;
	private static final int BAR_GAP = 6;
	private static final int BAR_WIDTH = 48;
	private static final int BAR_HEIGHT = 3;

	public PageHeader(String title, float size, String subtitle, Pill pill, Palette colours)
	{
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setOpaque(false);

		addLeft(SectionHeader.pageTitle(title, colours.getHeader(), size));
		if (subtitle != null)
		{
			add(Box.createVerticalStrut(SUBTITLE_GAP));
			addLeft(LabelUtil.label(subtitle, colours.getMuted(), FontManager.getRunescapeSmallFont(), LabelUtil.CONTENT_WIDTH, false));
		}
		add(Box.createVerticalStrut(BAR_GAP));
		addLeft(new Bar(colours));
		if (pill != null)
		{
			JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
			row.setOpaque(false);
			row.add(pill);
			add(Box.createVerticalStrut(BAR_GAP));
			addLeft(row);
		}
	}

	private void addLeft(JComponent component)
	{
		component.setAlignmentX(LEFT_ALIGNMENT);
		add(component);
	}

	private static class Bar extends JComponent
	{
		private final Palette colours;

		Bar(Palette colours)
		{
			this.colours = colours;
			Dimension size = new Dimension(BAR_WIDTH, BAR_HEIGHT);
			setPreferredSize(size);
			setMaximumSize(size);
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			g2.setPaint(new GradientPaint(0, 0, colours.getHeader(), getWidth(), 0, colours.getAccent()));
			g2.fillRect(0, 0, getWidth(), getHeight());
			g2.dispose();
		}
	}
}
