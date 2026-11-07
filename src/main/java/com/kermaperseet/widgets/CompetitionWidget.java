package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Competitions;
import com.kermaperseet.components.Card;
import com.kermaperseet.components.Divider;
import com.kermaperseet.components.Fonts;
import com.kermaperseet.components.IconCaption;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.SectionHeader;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.Palette;
import com.kermaperseet.components.TimeBar;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.swing.JComponent;
import javax.swing.border.EmptyBorder;

class CompetitionWidget implements WidgetRenderer
{
	private static final int SIDE_ICON_SIZE = 32;
	private static final int HERO_ICON_SIZE = 48;
	private static final float HERO_NAME_SIZE = 20f;
	private static final int INNER_WIDTH = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;

	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		String which = block.setting("which", "current").toLowerCase();
		String type = block.setting("type", "all").toLowerCase();

		Competitions competitions = context.getData().getCompetitions();
		if (competitions == null)
		{
			return null;
		}

		List<Competition> matching = which.equals("upcoming") ? Collections.emptyList() : matching(competitions.getCurrent(), type);
		boolean upcoming = matching.isEmpty() && !which.equals("current_only");
		if (upcoming)
		{
			matching = matching(competitions.getUpcoming(), type);
		}
		if (matching.isEmpty())
		{
			return null;
		}

		Palette colours = context.getColours();
		String title = block.setting("title", null);
		if (block.setting("layout", "side").equalsIgnoreCase("hero"))
		{
			return Section.titled(title, hero(matching.get(0), upcoming, block, context), colours);
		}

		SectionHeader header = null;
		if (title != null)
		{
			header = new SectionHeader(title, colours);
			Competition first = matching.get(0);
			Instant time = TimeFormat.parse(upcoming ? first.getStartsAt() : first.getEndsAt());
			if (time != null)
			{
				header.withTimeAside(
					upcoming ? () -> TimeFormat.date(time, true) : () -> TimeFormat.left(time),
					() -> !upcoming && TimeFormat.endingSoon(time),
					colours);
				context.onUpdate(header::update);
			}
		}
		return new Section(header, side(matching, block, context));
	}

	private static Card side(List<Competition> competitions, WidgetSpec block, WidgetContext context)
	{
		Palette colours = context.getColours();
		int count = competitions.size();
		int dividerWidth = 1 + 2 * Gaps.ITEM_GAP;
		int columnWidth = (INNER_WIDTH - dividerWidth * (count - 1)) / count - 2 * Gaps.ITEM_GAP;

		Card card = new Card(new GridBagLayout());
		GridBagConstraints constraints = new GridBagConstraints();
		constraints.gridx = 0;
		constraints.gridy = 0;
		constraints.fill = GridBagConstraints.BOTH;
		constraints.weighty = 1;
		for (Competition competition : competitions)
		{
			if (constraints.gridx > 0)
			{
				constraints.weightx = 0;
				constraints.insets = new Insets(Gaps.ITEM_GAP, Gaps.ITEM_GAP, Gaps.ITEM_GAP, Gaps.ITEM_GAP);
				card.add(Divider.vertical(colours.getMuted()), constraints);
				constraints.gridx++;
			}

			Card column = new Card(new BorderLayout(), false);
			column.setBorder(new EmptyBorder(Gaps.ITEM_GAP, Gaps.ITEM_GAP, Gaps.ITEM_GAP, Gaps.ITEM_GAP));
			context.linkToPage(column, block, competition.getType());
			column.add(new IconCaption(
				kind(competition),
				context.metricIcon(competition.getMetric(), SIDE_ICON_SIZE),
				competition.getName(),
				colours.resolve(competition.getColour(), colours.getValue()),
				columnWidth,
				colours), BorderLayout.NORTH);

			constraints.weightx = 1;
			constraints.insets = new Insets(0, 0, 0, 0);
			card.add(column, constraints);
			constraints.gridx++;
		}
		return card;
	}

	private static Card hero(Competition competition, boolean upcoming, WidgetSpec block, WidgetContext context)
	{
		Palette colours = context.getColours();
		Card card = new Card(new BorderLayout(0, Gaps.TITLE_GAP));
		context.linkToPage(card, block, competition.getType());
		card.add(new IconCaption(
			null,
			context.metricIcon(competition.getMetric(), HERO_ICON_SIZE),
			competition.getName(),
			colours.resolve(competition.getColour(), colours.getValue()),
			Fonts.boldName().deriveFont(HERO_NAME_SIZE),
			INNER_WIDTH,
			colours), BorderLayout.NORTH);

		Instant start = TimeFormat.parse(competition.getStartsAt());
		Instant end = TimeFormat.parse(competition.getEndsAt());
		if (upcoming && start != null)
		{
			TimeBar bar = new TimeBar(null, TimeFormat.date(start, true),
				() -> "Starts in " + TimeFormat.duration(Duration.between(Instant.now(), start)), null, colours);
			context.onUpdate(bar::update);
			card.add(bar, BorderLayout.SOUTH);
		}
		else if (!upcoming && start != null && end != null)
		{
			card.add(context.runningBar(start, end, TimeFormat.date(end, true), true), BorderLayout.SOUTH);
		}
		return card;
	}

	private static List<Competition> matching(List<Competition> source, String type)
	{
		return source == null ? Collections.emptyList() : source.stream()
			.filter(c -> c.getName() != null)
			.filter(c -> type.equals("all") || type.equalsIgnoreCase(c.getType()))
			.collect(Collectors.toList());
	}

	private static String kind(Competition competition)
	{
		String type = Objects.toString(competition.getType(), "");
		if (type.equalsIgnoreCase("skill"))
		{
			return "Skill";
		}
		return type.equalsIgnoreCase("boss") ? "Boss" : null;
	}
}
