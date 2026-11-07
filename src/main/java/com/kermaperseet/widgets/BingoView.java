package com.kermaperseet.widgets;

import com.kermaperseet.DebugLog;
import com.kermaperseet.model.Bingo;
import com.kermaperseet.account.PlayerSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class BingoView
{
	private final DebugLog devLog;
	private final List<Runnable> listeners = new ArrayList<>();

	private Bingo bingo;
	private Bingo.Team ownTeam;
	private String chosenTeam;
	private Integer selectedTile;
	private String logged;

	public BingoView(DebugLog devLog)
	{
		this.devLog = devLog;
	}

	public void update(Bingo bingo, PlayerSnapshot player)
	{
		this.bingo = bingo;
		ownTeam = bingo == null ? null : bingo.getTeams().stream()
			.filter(team -> team.getMembers().stream().anyMatch(member -> player.isNamed(member.getName())))
			.findFirst()
			.orElse(null);
		if (bingo == null || bingo.team(chosenTeam) == null)
		{
			chosenTeam = null;
		}
		if (bingo == null || selectedTile != null && bingo.tile(selectedTile) == null)
		{
			selectedTile = null;
		}

		String state = bingo == null ? "none"
			: bingo.getState() + ", own team " + name(ownTeam) + ", viewing " + name(getTeam()) + ", tile " + (selectedTile == null ? "none" : selectedTile);
		if (!state.equals(logged))
		{
			logged = state;
			devLog.log("bingo: {}", state);
		}
	}

	public Bingo getBingo()
	{
		return bingo;
	}

	public Bingo.Team getOwnTeam()
	{
		return ownTeam;
	}

	public boolean isOwnTeam(Bingo.Team team)
	{
		return team != null && team == ownTeam;
	}

	public Bingo.Team getTeam()
	{
		if (bingo == null)
		{
			return null;
		}

		Bingo.Team chosen = bingo.team(chosenTeam);
		if (chosen != null)
		{
			return chosen;
		}
		if (ownTeam != null)
		{
			return ownTeam;
		}
		return bingo.getTeams().isEmpty() ? null : bingo.getTeams().get(0);
	}

	public void selectTeam(Bingo.Team team)
	{
		if (team == null || team == getTeam())
		{
			return;
		}

		chosenTeam = team == ownTeam ? null : team.getName();
		devLog.log("bingo: viewing {}", team.getName());
		changed();
	}

	public Bingo.Tile getTile()
	{
		return bingo == null || selectedTile == null ? null : bingo.tile(selectedTile);
	}

	public void selectTile(Bingo.Tile tile)
	{
		Integer num = tile == null ? null : tile.getNum();
		if (Objects.equals(num, selectedTile))
		{
			return;
		}

		selectedTile = num;
		devLog.log("bingo: tile {}", num == null ? "cleared" : num + " selected");
		changed();
	}

	public void onChange(Runnable listener)
	{
		listeners.add(listener);
	}

	public void clearListeners()
	{
		listeners.clear();
	}

	private void changed()
	{
		new ArrayList<>(listeners).forEach(Runnable::run);
	}

	private static String name(Bingo.Team team)
	{
		return team == null ? "none" : team.getName();
	}
}
