package com.kermaperseet.widgets;

import com.kermaperseet.model.Bingo;
import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.RankTable;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.SectionHeader;
import com.kermaperseet.components.Palette;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.swing.JComponent;

class BingoMembersWidget implements WidgetRenderer
{
	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		BingoView view = context.getBingoView();
		if (view.getBingo() == null || view.getTeam() == null)
		{
			return null;
		}

		boolean points = block.booleanSetting("points", true) && view.getBingo().getTeams().stream()
			.flatMap(team -> team.getMembers().stream())
			.anyMatch(member -> member.getPoints() != null);
		Palette colours = context.getColours();
		String title = block.setting("title", null);
		SectionHeader header = title == null ? null : new SectionHeader(title, colours);
		if (header != null && points)
		{
			header.withAside(() -> "Points", colours);
		}
		return new Section(header, context.followBingo(() -> table(view.getTeam(), points, context.getPlayer(), colours)));
	}

	private static JComponent table(Bingo.Team team, boolean points, PlayerSnapshot player, Palette colours)
	{
		List<Bingo.Member> members = team.getMembers().stream()
			.filter(member -> member.getName() != null)
			.sorted(Comparator.comparing((Bingo.Member member) -> Objects.requireNonNullElse(member.getPoints(), 0.0)).reversed())
			.collect(Collectors.toList());
		if (members.isEmpty())
		{
			return null;
		}

		RankTable table = new RankTable(colours);
		for (Bingo.Member member : members)
		{
			boolean you = player.isNamed(member.getName());
			table.addRow(RankTable.Row.builder()
				.name(member.getName())
				.suffix(you ? "(you)" : null)
				.caption(member.getTiles() + (member.getTiles() == 1 ? " tile" : " tiles"))
				.value(points && member.getPoints() != null ? LabelUtil.decimal(member.getPoints()) : null)
				.highlight(you)
				.build());
		}
		return table;
	}
}
