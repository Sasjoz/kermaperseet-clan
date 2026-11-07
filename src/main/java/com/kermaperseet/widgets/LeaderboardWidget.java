package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Placing;
import com.kermaperseet.components.EmptyState;
import com.kermaperseet.components.IconShapes;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.LinkButton;
import com.kermaperseet.components.RankBadge;
import com.kermaperseet.components.RankTable;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.SectionHeader;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.Palette;
import java.util.List;
import java.util.stream.Collectors;
import javax.swing.JComponent;
import javax.swing.JPanel;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.ui.DynamicGridLayout;

@Slf4j
class LeaderboardWidget implements WidgetRenderer
{
	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		Competition competition = context.competition(block.setting("competition", "current_skill"));
		if (competition == null)
		{
			log.debug("No competition for leaderboard {}", block.getSettings());
			return null;
		}

		Palette colours = context.getColours();
		String label = block.setting("label", isBoss(competition) ? "Kills" : isSkill(competition) ? "XP gained" : LabelUtil.isHours(competition.getType()) ? competition.getType().toUpperCase() : "Gained");
		SectionHeader header = new SectionHeader(block.setting("title", "Standings"), colours).withAside(() -> label, colours);
		return new Section(header, standingsView(competition, block, context));
	}

	private static JComponent standingsView(Competition competition, WidgetSpec block, WidgetContext context)
	{
		Palette colours = context.getColours();
		List<Placing> board = Placing.board(competition).stream()
			.limit(Math.max(0, block.intSetting("rows", 20)))
			.collect(Collectors.toList());
		if (board.isEmpty())
		{
			return new EmptyState(IconShapes.TROPHY, isBoss(competition) ? "No kills yet" : "No gains yet", emptyText(competition, block), colours);
		}

		String prefix = block.setting("prefix", "");
		int medals = Math.min(RankBadge.medalPlaces(), Math.max(0, block.intSetting("podium", 3)));
		RankTable table = new RankTable(colours);
		for (Placing placing : board)
		{
			table.addRow(placing.getPlace(), placing.getName(), prefix + LabelUtil.gain(placing.getGained(), competition.getType()),
				placing.getPlace() <= medals, context.getPlayer().isNamed(placing.getName()));
		}

		String button = block.setting("button", null);
		if (button == null || competition.getWomId() <= 0)
		{
			return table;
		}

		JPanel view = new JPanel(new DynamicGridLayout(0, 1, 0, Gaps.BLOCK_GAP));
		view.setOpaque(false);
		view.add(table);
		view.add(new LinkButton(button, competition.womPage(), colours));
		return view;
	}

	private static String emptyText(Competition competition, WidgetSpec block)
	{
		String fallback = isBoss(competition) ? "Kill {name} this week to get on the board."
			: isSkill(competition) ? "Train {name} this week to get on the board."
			: "Take part this week to get on the board.";
		String name = competition.getName() == null ? "the competition" : competition.getName();
		return block.setting("empty", fallback).replace("{name}", name);
	}

	private static boolean isSkill(Competition competition)
	{
		return "skill".equalsIgnoreCase(competition.getType());
	}

	private static boolean isBoss(Competition competition)
	{
		return "boss".equalsIgnoreCase(competition.getType());
	}
}
