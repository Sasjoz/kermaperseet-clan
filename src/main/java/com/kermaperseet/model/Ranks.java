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
	 * Short line for a row that already shows the player's place as a badge:
	 * "1 kill · 1st Jhonnywo 34", "Leading by 14 kills", or
	 * "1st Jhonnywo · 34 kills" when the player isn't on the board.
	 * Null when nobody has gained.
	 */
	public static String brief(Competition competition, Predicate<String> isPlayer)
	{
		List<Placing> board = Placing.board(competition);
		if (board.isEmpty())
		{
			return null;
		}
		String type = competition.getType();
		Placing first = board.get(0);
		Placing mine = isPlayer == null ? null : Placing.find(board, isPlayer);
		if (mine == null)
		{
			return "1st " + first.getName() + " · " + amount(first.getGained(), type);
		}
		if (mine.getPlace() == 1)
		{
			Placing second = board.stream().filter(p -> p.getPlace() > 1).findFirst().orElse(null);
			return second == null ? "Leading" : "Leading by " + amount(mine.getGained() - second.getGained(), type);
		}
		return amount(mine.getGained(), type) + " · 1st " + first.getName() + " " + LabelUtil.brief(first.getGained(), type);
	}

	static String amount(double value, String type)
	{
		return LabelUtil.brief(value, type) + LabelUtil.unit(value, type);
	}
}
