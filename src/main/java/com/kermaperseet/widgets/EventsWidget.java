package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.model.ClanEvent;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Ranks;
import com.kermaperseet.components.EntryRow;
import com.kermaperseet.components.ShapeIcon;
import com.kermaperseet.components.IconShapes;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.ListCard;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.SectionHeader;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.Palette;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import javax.swing.JComponent;
import javax.swing.JLabel;
import net.runelite.client.ui.FontManager;

class EventsWidget implements WidgetRenderer
{
	private static final int ROW_WIDTH = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;
	private static final int GLYPH_SIZE = 18;

	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		String when = block.setting("when", "upcoming").toLowerCase();
		boolean both = when.equals("both");
		boolean showRunning = both || when.equals("running");
		boolean showUpcoming = both || !showRunning;
		Set<String> kinds = kinds(block.setting("kind", "all"));

		Instant now = Instant.now();
		List<TimedEvent> running = new ArrayList<>();
		List<TimedEvent> upcoming = new ArrayList<>();
		List<ClanEvent> events = context.getData().getEvents();
		for (ClanEvent event : events == null ? List.<ClanEvent>of() : events)
		{
			TimedEvent timed = new TimedEvent(event, now);
			if (timed.start == null || event.getName() == null || (kinds != null && !kinds.contains(TimedEvent.kind(event))))
			{
				continue;
			}
			if (showRunning && timed.running)
			{
				running.add(timed);
			}
			else if (showUpcoming && now.isBefore(timed.start))
			{
				upcoming.add(timed);
			}
		}
		running.sort(Comparator.comparing(e -> e.end == null ? Instant.MAX : e.end));
		upcoming.sort(Comparator.comparing(e -> e.start));

		List<TimedEvent> shown = new ArrayList<>(running);
		shown.addAll(upcoming);
		int offset = Math.min(shown.size(), Math.max(0, block.intSetting("offset", 0)));
		shown = shown.subList(offset, Math.min(shown.size(), offset + Math.max(0, block.intSetting("limit", 4))));
		if (shown.isEmpty())
		{
			return null;
		}

		Palette colours = context.getColours();
		String title = block.setting("title", null);
		TimedEvent first = shown.get(0);
		boolean shared = title != null && first.timeText() != null && shown.stream()
			.map(e -> Arrays.asList(e.running, e.running ? e.end : e.start, e.event.isHasTime()))
			.distinct()
			.count() == 1;

		ListCard card = new ListCard(colours);
		for (TimedEvent event : shown)
		{
			card.addEntry(entry(event, !shared, block, context));
		}

		SectionHeader header = null;
		if (title != null)
		{
			header = new SectionHeader(title, colours);
			if (shared)
			{
				header.withTimeAside(first::timeText, first::endingSoon, colours);
				context.onUpdate(header::update);
			}
		}
		return new Section(header, card);
	}

	static EntryRow entry(TimedEvent timed, boolean showTime, WidgetSpec block, WidgetContext context)
	{
		ClanEvent event = timed.event;
		Palette colours = context.getColours();
		boolean bingo = TimedEvent.kind(event).equals("bingo");
		ShapeIcon glyph = new ShapeIcon(bingo ? IconShapes.GRID : IconShapes.CALENDAR, colours.getMuted(), GLYPH_SIZE);
		JComponent icon = event.getMetric() == null || event.getMetric().isEmpty()
			? new JLabel(glyph)
			: context.metricIcon(event.getMetric(), EntryRow.ICON_SIZE, glyph);
		boolean upcoming = timed.start != null && !timed.isAllDay() && Instant.now().isBefore(timed.start);
		JComponent bell = upcoming && block.booleanSetting("reminders", true) ? context.reminderBell(event) : null;

		EntryRow row = new EntryRow(icon, event.getName(), colours.resolve(event.getColour(), colours.getValue()), ROW_WIDTH, bell);
		row.addCaption(TimedEvent.caption(event), colours);
		if (showTime && !timed.running)
		{
			row.addLine(context.liveLabel(timed::timeText, colours.getMuted(), FontManager.getRunescapeSmallFont(), row.getTextWidth(), false));
		}
		if (timed.running && block.booleanSetting("ranks", true))
		{
			Competition competition = context.competitionFor(event);
			String ranks = competition == null ? null
				: Ranks.line(competition, context.getPlayer().isLoggedIn() ? context.getPlayer()::isNamed : null);
			if (ranks != null)
			{
				row.addLine(LabelUtil.label(ranks, colours.getValue(), FontManager.getRunescapeSmallFont(), row.getTextWidth(), false));
			}
		}

		if (timed.running || bingo)
		{
			context.linkToPage(row, block, TimedEvent.kind(event));
		}
		if (timed.running)
		{
			if (timed.end != null)
			{
				row.setBar(context.runningBar(timed.start, timed.end, null, showTime));
			}
		}
		return row;
	}

	static Set<String> kinds(String setting)
	{
		Set<String> kinds = Arrays.stream(setting.split(","))
			.map(k -> k.trim().toLowerCase(Locale.ENGLISH))
			.filter(k -> !k.isEmpty())
			.collect(Collectors.toSet());
		return kinds.isEmpty() || kinds.contains("all") ? null : kinds;
	}
}
