package com.kermaperseet.model;

import com.kermaperseet.components.LabelUtil;
import java.util.List;
import java.util.function.Predicate;

/** Short text about who leads a competition and where a player stands. */
public final class Ranks
{
	private Ranks()
	{
	}

	/** "Name (1.2k xp)" for first place, or null when nobody has gained yet. */
	public static String leader(Competition competition)
	{
		List<Placing> board = Placing.board(competition);
		if (board.isEmpty())
		{
			return null;
		}
		Placing first = board.get(0);
		return first.getName() + " (" + amount(first.getGained(), competition.getType()) + ")";
	}

	/** "5th, 1.2k xp" for the player, or null when they are not on the board. */
	public static String place(Competition competition, Predicate<String> isPlayer)
	{
		Placing mine = Placing.find(Placing.board(competition), isPlayer);
		return mine == null ? null : LabelUtil.ordinal(mine.getPlace()) + ", " + amount(mine.getGained(), competition.getType());
	}

	/**
	 * One line for a list row: your place and the leader, e.g.
	 * "You: 5th, 1.2k xp · 1st: Name (3.4k xp)". Null when nobody has gained.
	 */
	public static String line(Competition competition, Predicate<String> isPlayer)
	{
		List<Placing> board = Placing.board(competition);
		if (board.isEmpty())
		{
			return null;
		}
		Placing first = board.get(0);
		Placing mine = isPlayer == null ? null : Placing.find(board, isPlayer);
		String leader = "1st: " + first.getName() + " (" + amount(first.getGained(), competition.getType()) + ")";
		if (mine == null)
		{
			return leader;
		}
		String you = "You: " + LabelUtil.ordinal(mine.getPlace()) + ", " + amount(mine.getGained(), competition.getType());
		return mine.getPlace() == 1 ? you : you + " · " + leader;
	}

	static String amount(double value, String type)
	{
		return LabelUtil.brief(value, type) + LabelUtil.unit(value, type);
	}
}
