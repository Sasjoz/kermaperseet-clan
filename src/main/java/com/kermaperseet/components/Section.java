package com.kermaperseet.components;

import java.awt.BorderLayout;
import java.awt.Color;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JPanel;

public class Section extends JPanel
{
	private final SectionHeader header;
	private final JComponent content;
	private boolean collapsed;

	public Section(SectionHeader title, JComponent content)
	{
		super(new BorderLayout(0, Gaps.TITLE_GAP));
		setOpaque(false);
		this.header = title;
		this.content = content;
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

	public SectionHeader getHeader()
	{
		return header;
	}

	/**
	 * Lets the title hide and show the content. onChange gets the new state.
	 * Sections without a title can't be collapsed.
	 */
	public void makeCollapsible(boolean startCollapsed, Color arrow, Consumer<Boolean> onChange)
	{
		if (header == null)
		{
			return;
		}
		collapsed = startCollapsed;
		content.setVisible(!collapsed);
		header.makeCollapsible(collapsed, arrow, () ->
		{
			collapsed = !collapsed;
			content.setVisible(!collapsed);
			header.showCollapsed(collapsed);
			revalidate();
			repaint();
			onChange.accept(collapsed);
		});
	}
}
