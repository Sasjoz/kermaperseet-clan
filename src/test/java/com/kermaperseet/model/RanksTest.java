package com.kermaperseet.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class RanksTest
{
	private static Competition boss(Object... nameAndGains)
	{
		Competition competition = new Competition();
		competition.setType("boss");
		competition.setName("Zalcano");
		for (int i = 0; i < nameAndGains.length; i += 2)
		{
			Standing standing = new Standing();
			standing.setName((String) nameAndGains[i]);
			standing.setGained((Integer) nameAndGains[i + 1]);
			competition.getStandings().add(standing);
		}
		return competition;
	}

	@Test
	public void emptyBoardHasNoText()
	{
		assertNull(Ranks.brief(boss(), n -> true));
		assertNull(Ranks.leader(boss()));
	}

	@Test
	public void leaderWhenPlayerNotOnBoard()
	{
		assertEquals("1st Alice · 50 kills", Ranks.brief(boss("Alice", 50, "Bob", 20), "Carol"::equals));
		assertEquals("1st Alice · 50 kills", Ranks.brief(boss("Alice", 50), null));
	}

	@Test
	public void gainAndLeader()
	{
		assertEquals("20 kills · 1st Alice 50", Ranks.brief(boss("Alice", 50, "Bob", 20), "Bob"::equals));
	}

	@Test
	public void leaderSeesTheGap()
	{
		assertEquals("Leading by 30 kills", Ranks.brief(boss("Alice", 50, "Bob", 20), "Alice"::equals));
		assertEquals("Leading", Ranks.brief(boss("Alice", 1), "Alice"::equals));
		assertEquals("1st, 1 kill", Ranks.place(boss("Alice", 1), "Alice"::equals));
	}
}
