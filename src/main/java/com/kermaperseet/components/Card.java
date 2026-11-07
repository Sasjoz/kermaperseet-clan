package com.kermaperseet.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

public class Card extends JPanel
{
	static final Color BACKGROUND = new Color(0x221F28);
	static final Color HOVER = new Color(0x2C2834);
	static final Color BORDER = new Color(0x34303D);

	private static final float[] DASH = {4, 3};

	private final boolean bordered;
	private boolean hovered;
	private Color outline = BORDER;
	private int arc = Gaps.ARC;
	private boolean dashed;

	public Card(LayoutManager layout)
	{
		this(layout, true);
	}

	public Card(LayoutManager layout, boolean bordered)
	{
		super(layout);
		this.bordered = bordered;
		setOpaque(false);
		setBackground(BACKGROUND);
		setBorder(new EmptyBorder(Gaps.PADDING, Gaps.PADDING, Gaps.PADDING, Gaps.PADDING));
	}

	public void setOutline(Color colour)
	{
		outline = colour == null ? BORDER : colour;
		repaint();
	}

	public void setArc(int arc)
	{
		this.arc = arc;
		repaint();
	}

	public void setDashed(boolean dashed)
	{
		this.dashed = dashed;
		repaint();
	}

	public void onClick(Runnable action)
	{
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (isEnabled() && SwingUtilities.isLeftMouseButton(e) && contains(e.getPoint()))
				{
					action.run();
				}
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				if (isEnabled())
				{
					setHovered(true);
				}
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				setHovered(false);
			}
		});
	}

	@Override
	public void setEnabled(boolean enabled)
	{
		super.setEnabled(enabled);
		if (!enabled)
		{
			setHovered(false);
		}
	}

	protected boolean isHovered()
	{
		return hovered;
	}

	private void setHovered(boolean hovered)
	{
		this.hovered = hovered;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g)
	{
		Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(hovered ? HOVER : getBackground());
		g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
		if (bordered)
		{
			g2.setColor(outline);
			if (dashed)
			{
				g2.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, DASH, 0));
			}
			g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
		}
		g2.dispose();
	}
}
