package com.kermaperseet.components;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BooleanSupplier;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/**
 * A small clickable icon that is either on (accent colour) or off (muted),
 * such as the reminder bell on event rows.
 */
public class ToggleGlyph extends JLabel
{
	public static final int SIZE = 14;
	private static final int SLOT = 20;

	private final Shape glyph;
	private final Color on;
	private final Color off;
	private final String onTip;
	private final String offTip;

	/** toggle flips the state and returns the new one. */
	public ToggleGlyph(Shape glyph, boolean initial, Palette colours, String onTip, String offTip, BooleanSupplier toggle)
	{
		this.glyph = glyph;
		this.on = colours.getAccent();
		this.off = colours.getMuted();
		this.onTip = onTip;
		this.offTip = offTip;
		setHorizontalAlignment(SwingConstants.CENTER);
		setPreferredSize(new Dimension(SLOT, SLOT));
		setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		showState(initial);
		addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseReleased(MouseEvent e)
			{
				if (contains(e.getPoint()))
				{
					showState(toggle.getAsBoolean());
				}
			}
		});
	}

	public static int width()
	{
		return SLOT;
	}

	private void showState(boolean state)
	{
		setIcon(new ShapeIcon(glyph, state ? on : off, SIZE));
		String tip = state ? onTip : offTip;
		setToolTipText(tip);
		getAccessibleContext().setAccessibleName(tip);
	}
}
