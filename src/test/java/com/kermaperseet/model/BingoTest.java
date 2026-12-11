package com.kermaperseet.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.Before;
import org.junit.Test;

public class BingoTest
{
	private Bingo bingo;
	private Bingo.Team team;

	@Before
	public void setUp()
	{
		bingo = new Bingo();
		bingo.getTiles().add(tile(1, 100));
		bingo.getTiles().add(tile(2, 100));
		Bingo.Tile parts = tile(3, 0);
		parts.getParts().add(part("Head", 200));
		parts.getParts().add(part("Body", 201));
		bingo.getTiles().add(parts);

		team = new Bingo.Team();
		team.setName("Red");
		Bingo.Member member = new Bingo.Member();
		member.setName("Alice");
		team.getMembers().add(member);
		bingo.getTeams().add(team);
	}

	private static Bingo.Tile tile(int num, int itemId)
	{
		Bingo.Tile tile = new Bingo.Tile();
		tile.setNum(num);
		tile.setName("Tile " + num);
		tile.setItemId(itemId);
		return tile;
	}

	private static Bingo.Part part(String name, int itemId)
	{
		Bingo.Part part = new Bingo.Part();
		part.setName(name);
		part.setItemId(itemId);
		return part;
	}

	private List<Integer> open(int itemId)
	{
		return bingo.openTilesFor(team, itemId).stream().map(Bingo.Tile::getNum).collect(Collectors.toList());
	}

	@Test
	public void findsTeamByMember()
	{
		assertSame(team, bingo.teamWithMember("Alice"::equals));
		assertNull(bingo.teamWithMember("Bob"::equals));
	}

	@Test
	public void itemCountsForEveryOpenTile()
	{
		assertEquals(List.of(1, 2), open(100));
		assertEquals(List.of(), open(999));
	}

	@Test
	public void doneTilesAreSkipped()
	{
		Bingo.Progress done = new Bingo.Progress();
		done.setNum(1);
		done.setStatus(Bingo.Status.DONE);
		team.getProgress().add(done);
		assertEquals(List.of(2), open(100));
	}

	@Test
	public void donePartsAreSkipped()
	{
		assertEquals(List.of(3), open(200));

		Bingo.Progress progress = new Bingo.Progress();
		progress.setNum(3);
		progress.setStatus(Bingo.Status.PROGRESS);
		Bingo.PartProgress head = new Bingo.PartProgress();
		head.setName("Head");
		head.setDone(true);
		progress.getParts().add(head);
		team.getProgress().add(progress);

		assertEquals(List.of(), open(200));
		assertEquals(List.of(3), open(201));
	}
}
