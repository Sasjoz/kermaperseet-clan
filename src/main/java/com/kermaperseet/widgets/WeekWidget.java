package com.kermaperseet.widgets;

import com.kermaperseet.components.Card;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.ListCard;
import com.kermaperseet.components.Palette;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.SectionHeader;
import com.kermaperseet.model.ClanEvent;
import com.kermaperseet.model.WidgetSpec;
import java.awt.BorderLayout;
import java.time.DayOfWeek;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

/**
 * Events and competitions for one week: "This week" lists what is running
 * now or still to come before the week ends, "Next week" what starts during
 * the following week.
 *
 * Settings: week=this|next, kind=all|event,bingo,skill,boss, limit,
 * first_day=monday, title, ranks=true|false, reminders=true|false.
 */
class WeekWidget implements WidgetRenderer
{
	private static final int DEFAULT_LIMIT = 8;
	private static final int GROUP_GAP = 3;
	private static final int ROW_WIDTH = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;

	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		boolean next = block.setting("week", "this").equalsIgnoreCase("next");
		Set<String> kinds = EventsWidget.kinds(block.setting("kind", "all"));
		DayOfWeek firstDay = firstDay(block.setting("first_day", "monday"));

		Instant now = Instant.now();
		Instant from = TimeFormat.weekStart(now, next ? 1 : 0, firstDay);
		Instant to = TimeFormat.weekStart(now, next ? 2 : 1, firstDay);

		List<ClanEvent> events = context.getData().getEvents();
		List<TimedEvent> shown = pick(events == null ? List.of() : events, kinds, next, now, from, to);
		shown = shown.subList(0, Math.min(shown.size(), Math.max(1, block.intSetting("limit", DEFAULT_LIMIT))));

		Palette colours = context.getColours();
		String title = block.setting("title", next ? "Next week" : "This week");
		Instant lastDay = to.minusSeconds(1);
		SectionHeader header = new SectionHeader(title, colours).withAside(() -> TimeFormat.shortRange(from, lastDay), colours);
		if (shown.isEmpty())
		{
			String empty = next ? "Nothing planned yet" : "Nothing else this week";
			Card card = new Card(new BorderLayout());
			card.add(LabelUtil.label(empty, colours.getMuted(), FontManager.getRunescapeSmallFont(), ROW_WIDTH, true));
			return new Section(header, card);
		}

		List<TimedEvent> competitions = new ArrayList<>();
		List<TimedEvent> others = new ArrayList<>();
		for (TimedEvent event : shown)
		{
			(event.isCompetition() ? competitions : others).add(event);
		}
		if (competitions.isEmpty() || others.isEmpty())
		{
			return new Section(header, listCard(shown, block, context));
		}

		// both kinds: give each its own labelled card so they are easy to tell apart
		JPanel groups = new JPanel(new DynamicGridLayout(0, 1, 0, GROUP_GAP));
		groups.setOpaque(false);
		groups.add(groupLabel("Competitions", colours));
		groups.add(listCard(competitions, block, context));
		groups.add(groupLabel("Events", colours));
		groups.add(listCard(others, block, context));
		return new Section(header, groups);
	}

	private static ListCard listCard(List<TimedEvent> events, WidgetSpec block, WidgetContext context)
	{
		ListCard card = new ListCard(context.getColours());
		for (TimedEvent event : events)
		{
			card.addEntry(EventsWidget.entry(event, true, block, context));
		}
		return card;
	}

	private static JComponent groupLabel(String text, Palette colours)
	{
		JLabel label = LabelUtil.label(text, colours.getMuted(), FontManager.getRunescapeSmallFont(), LabelUtil.CONTENT_WIDTH, false);
		label.setBorder(BorderFactory.createEmptyBorder(GROUP_GAP, 2, 0, 0));
		return label;
	}

	static List<TimedEvent> pick(List<ClanEvent> events, Set<String> kinds, boolean next, Instant now, Instant from, Instant to)
	{
		List<TimedEvent> running = new ArrayList<>();
		List<TimedEvent> coming = new ArrayList<>();
		for (ClanEvent event : events)
		{
			if (event == null || event.getName() == null || (kinds != null && !kinds.contains(TimedEvent.kind(event))))
			{
				continue;
			}
			TimedEvent timed = new TimedEvent(event, now);
			if (timed.start == null || !timed.start.isBefore(to))
			{
				continue;
			}
			if (next)
			{
				if (!timed.start.isBefore(from))
				{
					coming.add(timed);
				}
			}
			else if (timed.running)
			{
				running.add(timed);
			}
			else if (!timed.start.isBefore(now))
			{
				coming.add(timed);
			}
		}
		running.sort(Comparator.comparing(e -> e.end == null ? Instant.MAX : e.end));
		coming.sort(Comparator.comparing(e -> e.start));
		running.addAll(coming);
		return running;
	}

	private static DayOfWeek firstDay(String name)
	{
		try
		{
			return DayOfWeek.valueOf(name.trim().toUpperCase(Locale.ENGLISH));
		}
		catch (IllegalArgumentException e)
		{
			return DayOfWeek.MONDAY;
		}
	}
}
