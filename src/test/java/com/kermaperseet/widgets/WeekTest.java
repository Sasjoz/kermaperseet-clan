package com.kermaperseet.widgets;

import static org.junit.Assert.assertEquals;
import com.kermaperseet.model.ClanEvent;
import java.time.DayOfWeek;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class WeekTest
{
	// Wednesday 10 Dec 2025, 12:00 UTC
	private static final Instant NOW = Instant.parse("2025-12-10T12:00:00Z");

	@Before
	public void utc()
	{
		TimeFormat.setUtc(true);
	}

	@After
	public void local()
	{
		TimeFormat.setUtc(false);
	}

	private static ClanEvent event(String name, String kind, String start, String end)
	{
		ClanEvent event = new ClanEvent();
		event.setName(name);
		event.setKind(kind);
		event.setStartsAt(start);
		event.setEndsAt(end);
		event.setHasTime(true);
		return event;
	}

	private static final List<ClanEvent> EVENTS = List.of(
		event("Past", "event", "2025-12-08T18:00:00Z", "2025-12-08T20:00:00Z"),
		event("SOTW", "skill", "2025-12-07T00:00:00Z", "2025-12-14T00:00:00Z"),
		event("Zalcano", "event", "2025-12-12T18:00:00Z", null),
		event("Sunday raid", "event", "2025-12-14T20:00:00Z", null),
		event("BOTW", "boss", "2025-12-15T00:00:00Z", "2025-12-22T00:00:00Z"),
		event("Next Friday", "event", "2025-12-19T18:00:00Z", null),
		event("Far away", "event", "2025-12-29T18:00:00Z", null));

	private static List<String> names(boolean next, String kinds)
	{
		Instant from = TimeFormat.weekStart(NOW, next ? 1 : 0, DayOfWeek.MONDAY);
		Instant to = TimeFormat.weekStart(NOW, next ? 2 : 1, DayOfWeek.MONDAY);
		return WeekWidget.pick(EVENTS, EventsWidget.kinds(kinds), next, NOW, from, to).stream()
			.map(t -> t.event.getName())
			.collect(Collectors.toList());
	}

	@Test
	public void weekStartsOnMonday()
	{
		assertEquals(Instant.parse("2025-12-08T00:00:00Z"), TimeFormat.weekStart(NOW, 0, DayOfWeek.MONDAY));
		assertEquals(Instant.parse("2025-12-15T00:00:00Z"), TimeFormat.weekStart(NOW, 1, DayOfWeek.MONDAY));
		assertEquals(Instant.parse("2025-12-07T00:00:00Z"), TimeFormat.weekStart(NOW, 0, DayOfWeek.SUNDAY));
	}

	@Test
	public void shortRanges()
	{
		assertEquals("8–14 Dec", TimeFormat.shortRange(Instant.parse("2025-12-08T00:00:00Z"), Instant.parse("2025-12-14T23:59:59Z")));
		assertEquals("29 Dec – 4 Jan", TimeFormat.shortRange(Instant.parse("2025-12-29T00:00:00Z"), Instant.parse("2026-01-04T23:59:59Z")));
	}

	@Test
	public void thisWeekShowsRunningThenComing()
	{
		assertEquals(List.of("SOTW", "Zalcano", "Sunday raid"), names(false, "all"));
	}

	@Test
	public void nextWeekShowsWhatStartsThen()
	{
		assertEquals(List.of("BOTW", "Next Friday"), names(true, "all"));
	}

	@Test
	public void kindFilter()
	{
		assertEquals(List.of("Zalcano", "Sunday raid"), names(false, "event"));
	}
}
