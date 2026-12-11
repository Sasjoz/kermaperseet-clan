package com.kermaperseet.widgets;

import com.kermaperseet.components.Palette;
import com.kermaperseet.model.ClanEvent;
import java.awt.Color;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

public class TimedEvent
{
	public final ClanEvent event;
	public final Instant start;
	public final Instant end;
	final LocalDate startDay;
	public final boolean running;

	public TimedEvent(ClanEvent event, Instant now)
	{
		this.event = event;
		Instant sheetStart = TimeFormat.parse(event.getStartsAt());
		Instant sheetEnd = TimeFormat.parse(event.getEndsAt());
		if (event.isHasTime() || sheetStart == null)
		{
			startDay = null;
			start = sheetStart;
			end = sheetEnd;
		}
		else
		{
			startDay = TimeFormat.sheetDay(sheetStart);
			LocalDate dayAfter = startDay.plusDays(1);
			LocalDate endDay = sheetEnd == null ? dayAfter : TimeFormat.sheetDay(sheetEnd);
			start = TimeFormat.startOfDay(startDay);
			end = TimeFormat.startOfDay(endDay.isBefore(dayAfter) ? dayAfter : endDay);
		}
		this.running = start != null && !now.isBefore(start) && (end == null || now.isBefore(end));
	}

	public boolean isAllDay()
	{
		return startDay != null;
	}

	String timeText()
	{
		if (running)
		{
			return end == null ? null : TimeFormat.left(end);
		}
		return startDay != null ? TimeFormat.day(startDay) : TimeFormat.date(start, true);
	}

	boolean endingSoon()
	{
		return running && end != null && TimeFormat.endingSoon(end);
	}

	public static String kind(ClanEvent event)
	{
		String kind = Objects.toString(event.getKind(), "").trim().toLowerCase(Locale.ENGLISH);
		return kind.isEmpty() ? "event" : kind;
	}

	/** Identifies one event for reminders, stable across refreshes. */
	public static String reminderKey(ClanEvent event)
	{
		return event.getName() + "|" + event.getStartsAt();
	}

	public boolean isCompetition()
	{
		String kind = kind(event);
		return kind.equals("skill") || kind.equals("boss");
	}

	/** Short type name for tight rows: SOTW, BOTW, Bingo or Event. */
	public static String shortCaption(ClanEvent event)
	{
		switch (kind(event))
		{
			case "skill":
				return "SOTW";
			case "boss":
				return "BOTW";
			case "bingo":
				return "Bingo";
			default:
				return "Event";
		}
	}

	/** Colour that marks the kind of event in tags. */
	public static Color kindColour(ClanEvent event)
	{
		switch (kind(event))
		{
			case "skill":
				return Palette.KIND_SKILL;
			case "boss":
				return Palette.KIND_BOSS;
			case "bingo":
				return Palette.KIND_BINGO;
			default:
				return Palette.KIND_EVENT;
		}
	}

	public static String caption(ClanEvent event)
	{
		switch (kind(event))
		{
			case "skill":
				return "Skill of the Week";
			case "boss":
				return "Boss of the Week";
			case "bingo":
				return "Bingo";
			default:
				return "Event";
		}
	}
}
