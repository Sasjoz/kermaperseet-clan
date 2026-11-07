package com.kermaperseet.widgets;

import com.kermaperseet.model.Bingo;
import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.RankBadge;
import com.kermaperseet.components.RankTable;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.SectionHeader;
import com.kermaperseet.components.Palette;
import javax.swing.JComponent;

class BingoTeamsWidget implements WidgetRenderer
{
	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		BingoView view = context.getBingoView();
		Bingo bingo = view.getBingo();
		if (bingo == null || bingo.getTeams().isEmpty())
		{
			return null;
		}

		Palette colours = context.getColours();
		String title = block.setting("title", null);
		SectionHeader header = title == null ? null : new SectionHeader(title, colours).withAside(() -> "Points", colours);
		return new Section(header, context.followBingo(() -> table(view, bingo, colours)));
	}

	private static RankTable table(BingoView view, Bingo bingo, Palette colours)
	{
		RankTable table = new RankTable(colours);
		for (Bingo.Team team : bingo.getTeams())
		{
			int rank = team.getRank();
			table.addRow(RankTable.Row.builder()
				.rank(rank)
				.medal(rank >= 1 && rank <= RankBadge.medalPlaces())
				.name(team.getName())
				.caption(team.getTilesDone() + (team.getTilesDone() == 1 ? " tile" : " tiles"))
				.value(LabelUtil.decimal(team.getPoints()))
				.highlight(view.isOwnTeam(team))
				.outline(team == view.getTeam() ? colours.getAccent() : null)
				.onClick(() -> view.selectTeam(team))
				.build());
		}
		return table;
	}
}
