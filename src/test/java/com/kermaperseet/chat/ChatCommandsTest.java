package com.kermaperseet.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.model.ClanEvent;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Standing;
import com.kermaperseet.widgets.TimedEvent;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class ChatCommandsTest
{
	private static final Instant NOW = Instant.parse("2025-12-10T12:00:00Z");

	private static ClanEvent event(String name, String start, String end)
	{
		ClanEvent event = new ClanEvent();
		event.setName(name);
		event.setStartsAt(start);
		event.setEndsAt(end);
		event.setHasTime(true);
		return event;
	}

	@Test
	public void nextPrefersRunningEvent()
	{
		List<ClanEvent> events = List.of(
			event("Later", "2025-12-11T18:00:00Z", null),
			event("Now", "2025-12-10T11:00:00Z", "2025-12-10T14:00:00Z"),
			event("Done", "2025-12-09T11:00:00Z", "2025-12-09T14:00:00Z"));
		TimedEvent next = ChatCommands.nextEvent(events, NOW);
		assertEquals("Now", next.event.getName());
		assertEquals("happening now, 2h 0m left", ChatCommands.whenText(next, NOW));
	}

	@Test
	public void nextUpcoming()
	{
		TimedEvent next = ChatCommands.nextEvent(List.of(event("Zalcano", "2025-12-11T18:00:00Z", null)), NOW);
		assertTrue(ChatCommands.whenText(next, NOW).startsWith("starts in 1d 6h ("));
		assertNull(ChatCommands.nextEvent(List.of(), NOW));
		assertNull(ChatCommands.nextEvent(null, NOW));
	}

	@Test
	public void askerMatchesNamesLoosely()
	{
		ChatCommands.Asker asker = new ChatCommands.Asker("Some Name", false);
		assertTrue(asker.is("some_name"));
		assertEquals("Some Name", asker.who());
		assertEquals("You", new ChatCommands.Asker("x", true).who());
	}

	@Test
	public void weekEndSummaryValues()
	{
		Competition competition = new Competition();
		competition.setType("skill");
		competition.setName("Fishing");
		competition.setWomId(7);
		competition.setEndsAt("2025-12-09T00:00:00Z");
		for (String[] row : new String[][]{{"A", "300"}, {"B", "200"}, {"C", "100"}, {"Me", "50"}})
		{
			Standing standing = new Standing();
			standing.setName(row[0]);
			standing.setGained(Double.parseDouble(row[1]));
			competition.getStandings().add(standing);
		}
		PlayerSnapshot me = new PlayerSnapshot(true, "Me", 301, null, null, Collections.emptyMap());

		assertTrue(WeekEndSummary.isRecent(competition, NOW));
		Map<String, List<String>> values = WeekEndSummary.values(competition, me);
		assertEquals(List.of("Skill of the Week: Fishing"), values.get("competition"));
		assertEquals(List.of("1st A", "2nd B", "3rd C"), values.get("top"));
		assertEquals(List.of("4th, 50 xp"), values.get("you"));
	}

	@Test
	public void oldCompetitionIsNotRecent()
	{
		Competition competition = new Competition();
		competition.setWomId(7);
		competition.setEndsAt("2025-12-01T00:00:00Z");
		assertTrue(!WeekEndSummary.isRecent(competition, NOW));
	}

	@Test
	public void chatLineHighlightsAndEscapesValues()
	{
		String line = Messages.chatLine("Next: {event} | {when}",
			Map.of("event", List.of("Zalcano <3"), "when", List.of("starts in 2h")));
		assertTrue(line, !line.startsWith("|"));
		assertTrue(line, line.contains("<colHIGHLIGHT>Zalcano <lt>3"));
		assertTrue(line, line.contains("<colHIGHLIGHT>starts in 2h"));
		assertTrue(line, !line.contains("<lt>lt"));

		String game = Messages.message("Next: {event}", Map.of("event", List.of("Zalcano <3")), java.awt.Color.RED).getRuneLiteFormattedMessage();
		assertTrue(game, game.contains("Zalcano <lt>3") && !game.contains("<lt>lt"));
	}

	@Test
	public void nextSkipsCompetitions()
	{
		ClanEvent botw = event("Theatre of Blood", "2025-12-10T11:00:00Z", "2025-12-12T11:00:00Z");
		botw.setKind("boss");
		ClanEvent later = event("Zalcano - Event", "2025-12-11T18:00:00Z", null);
		later.setKind("event");
		TimedEvent next = ChatCommands.nextEvent(List.of(botw, later), NOW);
		assertEquals("Zalcano - Event", next.event.getName());
	}
}
