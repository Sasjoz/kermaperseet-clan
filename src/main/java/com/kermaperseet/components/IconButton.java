package com.kermaperseet.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Shape;
import javax.swing.Timer;

public class IconButton extends Card
{
	public static final int SIZE = 30;
	public static final int SMALL_SIZE = 26;
	private static final int ICON_SIZE = 16;
	private static final int SMALL_ICON_SIZE = 12;
	private static final Color ICON = new Color(187, 187, 187);
	private static final Color SMALL_BACKGROUND = new Color(0x221F28);
	private static final Color SMALL_BORDER = new Color(0x34303D);
	private static final int SPIN_INTERVAL_MS = 40;
	private static final double SPIN_STEP = Math.PI / 12;

	private final Shape glyph;
	private final Timer spinner = new Timer(SPIN_INTERVAL_MS, e -> spin());
	private Color iconColour = ICON;
	private Color spinColour;
	private int iconSize = ICON_SIZE;
	private double angle;

	public IconButton(Shape glyph, String name, Runnable action)
	{
		super(new FlowLayout());
		this.glyph = glyph;
		setArc(Gaps.CONTROL_ARC);
		setPreferredSize(new Dimension(SIZE, SIZE));
		setToolTipText(name);
		getAccessibleContext().setAccessibleName(name);
		onClick(action);
	}

	public IconButton small()
	{
		iconSize = SMALL_ICON_SIZE;
		setPreferredSize(new Dimension(SMALL_SIZE, SMALL_SIZE));
		setBackground(SMALL_BACKGROUND);
		setOutline(SMALL_BORDER);
		return this;
	}

	public void setHighlight(Color colour)
	{
		iconColour = colour == null ? ICON : colour;
		setOutline(colour);
	}

	public void setSpinning(Color colour)
	{
		if (colour != null)
		{
			spinColour = colour;
			spinner.start();
		}
		else
		{
			spinColour = null;
			spinner.stop();
			angle = 0;
		}
		repaint();
	}

	private void spin()
	{
		angle = (angle + SPIN_STEP) % (2 * Math.PI);
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		super.paintComponent(g);
		IconShapes.draw(g, glyph, spinColour == null ? iconColour : spinColour, iconSize, getWidth() / 2.0, getHeight() / 2.0, angle);
	}
}
