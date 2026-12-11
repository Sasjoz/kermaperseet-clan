package com.kermaperseet.widgets;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;

public final class TimeFormat
{
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH);
	private static final DateTimeFormatter WEEKDAY = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH);
	private static final DateTimeFormatter DAY_MONTH = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("EEE d MMM uuuu, HH:mm 'UTC'", Locale.ENGLISH)
		.withZone(ZoneOffset.UTC);
	private static final Duration ENDING_SOON = Duration.ofHours(24);
	private static final Duration DAILY_SEGMENTS = Duration.ofDays(14);
	private static final Duration MAX_SEGMENTED = Duration.ofDays(60);

	private static volatile boolean utc;

	private TimeFormat()
	{
	}

	public static void setUtc(boolean utc)
	{
		TimeFormat.utc = utc;
	}

	public static String utcStamp(Instant instant)
	{
		return STAMP.format(instant);
	}

	public static Instant parse(String iso)
	{
		if (iso == null || iso.isEmpty())
		{
			return null;
		}

		try
		{
			return Instant.parse(iso);
		}
		catch (DateTimeParseException e)
		{
			return null;
		}
	}

	public static String date(Instant instant, boolean withTime)
	{
		String dayText = day(instant.atZone(zone()).toLocalDate());
		return withTime ? dayText + ", " + time(instant) : dayText;
	}

	public static String day(LocalDate day)
	{
		LocalDate today = LocalDate.now(zone());
		return day.equals(today) ? "Today"
			: day.equals(today.plusDays(1)) ? "Tomorrow"
			: DAY.format(day);
	}

	public static LocalDate sheetDay(Instant instant)
	{
		return instant.atZone(ZoneOffset.UTC).toLocalDate();
	}

	public static Instant startOfDay(LocalDate day)
	{
		return day.atStartOfDay(zone()).toInstant();
	}

	/**
	 * Start of the week that is weeksAhead weeks from the one holding now,
	 * at midnight on firstDay in the shown time zone.
	 */
	public static Instant weekStart(Instant now, int weeksAhead, DayOfWeek firstDay)
	{
		ZoneId zone = zone();
		LocalDate start = now.atZone(zone).toLocalDate()
			.with(TemporalAdjusters.previousOrSame(firstDay))
			.plusWeeks(weeksAhead);
		return start.atStartOfDay(zone).toInstant();
	}

	/** "7–13 Dec", or "29 Dec – 4 Jan" across months. */
	public static String shortRange(Instant start, Instant end)
	{
		ZoneId zone = zone();
		LocalDate first = start.atZone(zone).toLocalDate();
		LocalDate last = end.atZone(zone).toLocalDate();
		if (first.getMonth() == last.getMonth() && first.getYear() == last.getYear())
		{
			return first.getDayOfMonth() + "–" + DAY_MONTH.format(last);
		}
		return DAY_MONTH.format(first) + " – " + DAY_MONTH.format(last);
	}

	/** "Today 18:00", "Tomorrow 18:00" or "Sun 18:00"; for dates within the week. */
	public static String weekdayTime(Instant instant, boolean withTime)
	{
		LocalDate day = instant.atZone(zone()).toLocalDate();
		LocalDate today = LocalDate.now(zone());
		String name = day.equals(today) ? "Today" : day.equals(today.plusDays(1)) ? "Tomorrow" : WEEKDAY.format(day);
		return withTime ? name + " " + time(instant) : name;
	}

	public static String range(Instant start, Instant end)
	{
		ZoneId zone = zone();
		return DAY.format(start.atZone(zone)) + " – " + DAY.format(end.atZone(zone));
	}

	public static String time(Instant instant)
	{
		return TIME.format(instant.atZone(zone())) + (utc ? " UTC" : "");
	}

	public static double progress(Instant start, Instant end)
	{
		long total = Duration.between(start, end).toMillis();
		return total <= 0 ? 1 : (double) Duration.between(start, Instant.now()).toMillis() / total;
	}

	public static int segments(Instant start, Instant end)
	{
		Duration span = Duration.between(start, end);
		if (span.compareTo(MAX_SEGMENTED) > 0)
		{
			return 1;
		}
		Duration unit = span.compareTo(DAILY_SEGMENTS) > 0 ? Duration.ofDays(7) : Duration.ofDays(1);
		return (int) Math.max(1, (span.toMillis() + unit.toMillis() - 1) / unit.toMillis());
	}

	public static boolean endingSoon(Instant end)
	{
		Instant now = Instant.now();
		return now.isBefore(end) && Duration.between(now, end).compareTo(ENDING_SOON) < 0;
	}

	public static String left(Instant end)
	{
		String duration = duration(Duration.between(Instant.now(), end));
		return endingSoon(end) ? "Ends in " + duration : duration + " left";
	}

	public static String startsIn(Duration duration)
	{
		return "Starts in " + duration(duration);
	}

	public static String duration(Duration duration)
	{
		long minutes = Math.max(0, duration.toMinutes());
		long days = minutes / (24 * 60);
		long hours = minutes / 60 % 24;

		if (days > 0)
		{
			return days + "d " + hours + "h";
		}
		if (hours > 0)
		{
			return hours + "h " + minutes % 60 + "m";
		}
		return minutes > 0 ? minutes + "m" : "<1m";
	}

	private static ZoneId zone()
	{
		return utc ? ZoneOffset.UTC : ZoneId.systemDefault();
	}
}
