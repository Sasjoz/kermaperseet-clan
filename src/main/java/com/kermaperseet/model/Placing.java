package com.kermaperseet.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.Value;

@Value
public class Placing
{
	String name;
	double gained;
	int place;

	public static List<Placing> board(Competition competition)
	{
		if (competition == null || competition.getStandings() == null)
		{
			return Collections.emptyList();
		}

		List<Standing> gainers = competition.getStandings().stream()
			.filter(s -> s != null && s.getName() != null && s.getGained() > 0)
			.sorted(Comparator.comparingDouble(Standing::getGained).reversed())
			.collect(Collectors.toList());

		List<Placing> board = new ArrayList<>(gainers.size());
		for (int i = 0; i < gainers.size(); i++)
		{
			Standing standing = gainers.get(i);
			boolean tied = i > 0 && standing.getGained() == gainers.get(i - 1).getGained();
			int place = tied ? board.get(i - 1).getPlace() : i + 1;
			board.add(new Placing(standing.getName(), standing.getGained(), place));
		}
		return board;
	}

	public static Placing find(List<Placing> board, Predicate<String> isName)
	{
		return board.stream()
			.filter(p -> isName.test(p.getName()))
			.findFirst()
			.orElse(null);
	}

	public boolean isShared(List<Placing> board)
	{
		return board.stream().filter(p -> p.getPlace() == place).count() > 1;
	}
}
