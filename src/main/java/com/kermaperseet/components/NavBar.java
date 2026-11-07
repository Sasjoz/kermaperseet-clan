package com.kermaperseet.components;

import com.kermaperseet.model.Page;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.FontManager;

public class NavBar extends JPanel
{
	private static final int TAB_HEIGHT = 24;
	private static final int MAX_COLUMNS = 3;
	private static final int STRIPE = 2;

	private final Consumer<Page> onSelect;
	private final JLabel brand = new JLabel("KERMAPERSEET");
	private final IconButton refreshButton;
	private final JPanel tabs = new JPanel();
	private final Stripe stripe = new Stripe();
	private final List<Tab> tabList = new ArrayList<>();
	private List<Page> pages = Collections.emptyList();
	private Page selected;
	private Palette colours = Palette.from(null);

	public NavBar(Consumer<Page> onSelect, Runnable onRefresh)
	{
		super(new BorderLayout(0, Gaps.TITLE_GAP));
		this.onSelect = onSelect;
		setOpaque(false);

		refreshButton = new IconButton(IconShapes.REFRESH, "Refresh", onRefresh).small();
		brand.setFont(FontManager.getRunescapeBoldFont());
		brand.setForeground(colours.getHeader());

		JPanel top = new JPanel(new BorderLayout());
		top.setOpaque(false);
		top.add(brand, BorderLayout.CENTER);
		top.add(refreshButton, BorderLayout.EAST);

		JPanel head = new JPanel(new BorderLayout(0, Gaps.ITEM_GAP));
		head.setOpaque(false);
		head.add(top, BorderLayout.CENTER);
		head.add(stripe, BorderLayout.SOUTH);

		tabs.setOpaque(false);
		add(head, BorderLayout.NORTH);
		add(tabs, BorderLayout.CENTER);
	}

	public void setPages(List<Page> pages, Page selected, Palette colours)
	{
		this.pages = pages;
		this.colours = colours;
		brand.setForeground(colours.getHeader());
		stripe.repaint();

		tabs.removeAll();
		tabList.clear();
		int columns = Math.max(1, Math.min(MAX_COLUMNS, pages.size()));
		tabs.setLayout(new GridLayout(0, columns, Gaps.ITEM_GAP, Gaps.ITEM_GAP));
		for (Page page : pages)
		{
			Tab tab = new Tab(page);
			tabList.add(tab);
			tabs.add(tab);
		}
		show(selected);
		revalidate();
		repaint();
	}

	public List<Page> getPages()
	{
		return pages;
	}

	public Page getSelected()
	{
		return selected;
	}

	public void select(Page page)
	{
		show(page);
		onSelect.accept(page);
	}

	public void setShown(Page page)
	{
		show(page);
	}

	public void setLoading(boolean loading)
	{
		refreshButton.setSpinning(loading ? colours.getAccent() : null);
		refreshButton.setEnabled(!loading);
	}

	private void show(Page page)
	{
		selected = page;
		tabList.forEach(Tab::repaint);
	}

	private class Tab extends JComponent
	{
		private final Page page;
		private final JLabel label;
		private boolean hovered;

		Tab(Page page)
		{
			this.page = page;
			setLayout(new BorderLayout());
			setPreferredSize(new Dimension(0, TAB_HEIGHT));
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			setToolTipText(page.getTitle());

			label = new JLabel(page.getTitle(), SwingConstants.CENTER);
			LabelUtil.noHtml(label);
			label.setFont(FontManager.getRunescapeSmallFont());
			label.setBorder(new EmptyBorder(0, 2, STRIPE, 2));
			add(label, BorderLayout.CENTER);

			addMouseListener(new MouseAdapter()
			{
				@Override
				public void mouseReleased(MouseEvent e)
				{
					if (SwingUtilities.isLeftMouseButton(e) && contains(e.getPoint()))
					{
						select(page);
					}
				}

				@Override
				public void mouseEntered(MouseEvent e)
				{
					hovered = true;
					repaint();
				}

				@Override
				public void mouseExited(MouseEvent e)
				{
					hovered = false;
					repaint();
				}
			});
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			boolean active = page == selected;
			label.setForeground(active ? colours.getValue() : hovered ? Palette.TEXT : colours.getMuted());
			g.setColor(active ? Card.HOVER : hovered ? Card.BACKGROUND : Palette.SURFACE);
			g.fillRect(0, 0, getWidth(), getHeight());
			if (active)
			{
				g.setColor(colours.getAccent());
				g.fillRect(0, getHeight() - STRIPE, getWidth(), STRIPE);
			}
		}
	}

	private class Stripe extends JComponent
	{
		Stripe()
		{
			setPreferredSize(new Dimension(0, 3));
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			Graphics2D g2 = (Graphics2D) g.create();
			Color from = colours.getHeader();
			Color to = colours.getAccent();
			g2.setPaint(new GradientPaint(0, 0, from, getWidth(), 0, to));
			g2.fillRect(0, 0, getWidth(), getHeight());
			g2.dispose();
		}
	}
}
