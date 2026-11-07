package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.model.Link;
import com.kermaperseet.components.Card;
import com.kermaperseet.components.ShapeIcon;
import com.kermaperseet.components.IconShapes;
import com.kermaperseet.components.IconCaption;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.Palette;
import com.kermaperseet.components.WebLinks;
import java.awt.BorderLayout;
import java.awt.Shape;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.ui.FontManager;

@Slf4j
class LinksWidget implements WidgetRenderer
{
	private static final int COLUMNS = 2;
	private static final int ICON_SIZE = 18;
	private static final int LABEL_WIDTH = (LabelUtil.CONTENT_WIDTH - Gaps.TITLE_GAP * (COLUMNS - 1)) / COLUMNS - 2 * Gaps.PADDING;

	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		List<Link> links = context.getData().getLinks();
		if (links == null || links.isEmpty())
		{
			return null;
		}

		JPanel grid = new JPanel(new GridLayout(0, COLUMNS, Gaps.TITLE_GAP, Gaps.TITLE_GAP));
		grid.setOpaque(false);
		for (Link link : links)
		{
			// whitelisted sites only
			if (WebLinks.isAllowed(link.getUrl()))
			{
				grid.add(linkButton(link, context));
			}
			else
			{
				log.debug("Skipping link {}, not on a known site: {}", link.getLabel(), link.getUrl());
			}
		}
		if (grid.getComponentCount() == 0)
		{
			return null;
		}

		return Section.titled(block.setting("title", null), grid, context.getColours());
	}

	private static Card linkButton(Link link, WidgetContext context)
	{
		Palette colours = context.getColours();
		Card card = new Card(new BorderLayout());
		LabelUtil.tooltip(card, link.getUrl());
		card.onClick(() -> WebLinks.open(link.getUrl()));

		String label = link.getLabel() == null ? link.getUrl() : link.getLabel();
		card.add(new IconCaption(null, icon(link.getIcon(), colours), label, colours.getValue(), FontManager.getRunescapeFont(), LABEL_WIDTH, colours), BorderLayout.CENTER);
		return card;
	}

	private static JComponent icon(String setting, Palette colours)
	{
		if (setting == null || setting.trim().isEmpty())
		{
			return null;
		}

		String[] parts = setting.split(":", 2);
		Shape glyph = IconShapes.named(parts[0]);
		if (glyph == null)
		{
			log.debug("Unknown link icon {}", setting);
			return null;
		}
		return new JLabel(new ShapeIcon(glyph, colours.resolve(parts.length > 1 ? parts[1] : null, colours.getValue()), ICON_SIZE));
	}
}
