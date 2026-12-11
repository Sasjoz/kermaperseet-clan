package com.kermaperseet;

import static org.junit.Assert.assertEquals;
import java.util.LinkedHashSet;
import java.util.Set;
import org.junit.Test;

public class SavedStateTest
{
	@Test
	public void roundTrip()
	{
		Set<String> values = new LinkedHashSet<>();
		values.add("home|This week");
		values.add("Zalcano|2026-12-12T18:00:00Z");
		assertEquals(values, SavedState.decode(SavedState.encode(values)));
	}

	@Test
	public void emptyText()
	{
		assertEquals(0, SavedState.decode(null).size());
		assertEquals(0, SavedState.decode("").size());
	}

	@Test
	public void keepsNewestEntriesOnly()
	{
		Set<String> values = new LinkedHashSet<>();
		for (int i = 0; i < SavedState.MAX_ENTRIES + 5; i++)
		{
			values.add("e" + i);
		}
		Set<String> kept = SavedState.decode(SavedState.encode(values));
		assertEquals(SavedState.MAX_ENTRIES, kept.size());
		assertEquals("e5", kept.iterator().next());
	}

	@Test
	public void cleanRemovesLineBreaks()
	{
		assertEquals("a b", SavedState.clean(" a\nb "));
	}
}
