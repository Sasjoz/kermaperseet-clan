package com.kermaperseet.components;

import java.awt.BorderLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

public class Section extends JPanel
{
	public Section(SectionHeader title, JComponent content)
	{
		super(new BorderLayout(0, Gaps.TITLE_GAP));
		setOpaque(false);
		if (title != null)
		{
			add(title, BorderLayout.NORTH);
		}
		add(content, BorderLayout.CENTER);
	}

	public static Section titled(String title, JComponent content, Palette colours)
	{
		return new Section(title == null ? null : new SectionHeader(title, colours), content);
	}
}
