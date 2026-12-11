package com.kermaperseet.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class Competitions
{
	private List<Competition> current = new ArrayList<>();
	private List<Competition> upcoming = new ArrayList<>();
	private List<Competition> weekly = new ArrayList<>();
	private List<Competition> ended = new ArrayList<>();

	public Competition current(String type)
	{
		return find(current, type);
	}

	public Competition upcoming(String type)
	{
		return find(upcoming, type);
	}

	public Competition weekly(String type)
	{
		return find(weekly, type);
	}

	private static Competition find(List<Competition> list, String type)
	{
		if (type == null || list == null)
		{
			return null;
		}
		return list.stream()
			.filter(c -> type.equalsIgnoreCase(c.getType()))
			.findFirst()
			.orElse(null);
	}
}
