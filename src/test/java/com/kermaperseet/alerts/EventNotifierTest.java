package com.kermaperseet.alerts;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import java.time.Instant;
import org.junit.Test;

public class EventNotifierTest
{
	private static final Instant NOW = Instant.parse("2025-12-10T12:00:00Z");

	@Test
	public void keepsUpcomingAndRecentReminders()
	{
		assertTrue(EventNotifier.keepReminder("Zalcano|2025-12-12T18:00:00Z", NOW));
		assertTrue(EventNotifier.keepReminder("Raid|2025-12-10T06:00:00Z", NOW));
	}

	@Test
	public void dropsOldOrBrokenReminders()
	{
		assertFalse(EventNotifier.keepReminder("Old|2025-12-08T06:00:00Z", NOW));
		assertFalse(EventNotifier.keepReminder("No date|null", NOW));
		assertFalse(EventNotifier.keepReminder("nothing", NOW));
	}
}
