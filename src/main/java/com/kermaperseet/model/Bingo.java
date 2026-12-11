package com.kermaperseet.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.Data;

@Data
public class Bingo
{
	private String name;
	private String startsAt;
	private String endsAt;
	private State state;
	private int boardSize = 5;
	private String submit;
	private List<Tile> tiles = new ArrayList<>();
	private List<Team> teams = new ArrayList<>();

	public enum State
	{
		@SerializedName("upcoming") UPCOMING,
		@SerializedName("running") RUNNING,
		@SerializedName("tallying") TALLYING,
		@SerializedName("final") FINAL
	}

	public enum Status
	{
		@SerializedName("progress") PROGRESS,
		@SerializedName("done") DONE
	}

	public Team team(String teamName)
	{
		return teams.stream()
			.filter(team -> team.getName() != null && team.getName().equals(teamName))
			.findFirst()
			.orElse(null);
	}

	/** The team that has a member isPlayer says yes to, or null. */
	public Team teamWithMember(Predicate<String> isPlayer)
	{
		return teams == null ? null : teams.stream()
			.filter(team -> team.getMembers() != null && team.getMembers().stream().anyMatch(m -> isPlayer.test(m.getName())))
			.findFirst()
			.orElse(null);
	}

	/**
	 * Tiles that itemId counts for and that team hasn't finished: either the
	 * tile's own item, or the item of a part the team hasn't finished.
	 */
	public List<Tile> openTilesFor(Team team, int itemId)
	{
		if (tiles == null || itemId <= 0)
		{
			return new ArrayList<>();
		}
		return tiles.stream()
			.filter(tile -> !isDone(team, tile.getNum()))
			.filter(tile -> tile.getItemId() == itemId || (tile.getParts() != null && tile.getParts().stream()
				.anyMatch(part -> part.getItemId() == itemId && !isPartDone(team, tile.getNum(), part.getName()))))
			.collect(Collectors.toList());
	}

	private static Progress progress(Team team, int num)
	{
		return team == null || team.getProgress() == null ? null : team.getProgress().stream()
			.filter(p -> p.getNum() == num)
			.findFirst()
			.orElse(null);
	}

	private static boolean isDone(Team team, int num)
	{
		Progress progress = progress(team, num);
		return progress != null && progress.getStatus() == Status.DONE;
	}

	private static boolean isPartDone(Team team, int num, String partName)
	{
		Progress progress = progress(team, num);
		return progress != null && progress.getParts() != null && progress.getParts().stream()
			.anyMatch(part -> part.isDone() && Objects.equals(part.getName(), partName));
	}

	public Tile tile(int num)
	{
		return tiles.stream()
			.filter(tile -> tile.getNum() == num)
			.findFirst()
			.orElse(null);
	}

	@Data
	public static class Tile
	{
		private int num;
		private String name;
		private String description;
		private int itemId;
		private double points;
		private long needed = 1;
		private String unit;
		private List<Part> parts = new ArrayList<>();
	}

	@Data
	public static class Part
	{
		private String name;
		private long needed = 1;
		private int itemId;
	}

	@Data
	public static class Team
	{
		private String name;
		private String colour;
		private int rank;
		private double points;
		private int tilesDone;
		private List<Member> members = new ArrayList<>();
		private List<Progress> progress = new ArrayList<>();
	}

	@Data
	public static class Member
	{
		private String name;
		private Double points;
		private int tiles;
	}

	@Data
	public static class Progress
	{
		private int num;
		private Status status;
		private long amount;
		private String completedAt;
		private String completedBy;
		private List<Contributor> contributors = new ArrayList<>();
		private List<PartProgress> parts = new ArrayList<>();
	}

	@Data
	public static class PartProgress
	{
		private String name;
		private long needed = 1;
		private long amount;
		private boolean done;
		private List<Contributor> contributors = new ArrayList<>();
	}

	@Data
	public static class Contributor
	{
		private String name;
		private long amount;
		private String note;
	}
}
