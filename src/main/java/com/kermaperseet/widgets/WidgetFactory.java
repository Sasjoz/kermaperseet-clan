package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import java.util.HashMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.JComponent;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Singleton
public class WidgetFactory
{
	private final Map<String, WidgetRenderer> renderers = new HashMap<>();

	@Inject
	WidgetFactory()
	{
		renderers.put("header", new HeaderWidget());
		renderers.put("heading", new HeadingWidget());
		renderers.put("text", new TextWidget());
		renderers.put("separator", new SeparatorWidget());
		renderers.put("message", new MessageWidget());
		renderers.put("links", new LinksWidget());
		renderers.put("events", new EventsWidget());
		renderers.put("next_event", new NextEventWidget());
		renderers.put("week", new WeekWidget());
		renderers.put("competition", new CompetitionWidget());
		renderers.put("leaderboard", new LeaderboardWidget());
		renderers.put("player", new PlayerWidget());
		renderers.put("my_ranks", new MyRanksWidget());
		renderers.put("table", new TableWidget());
		renderers.put("stat", new StatWidget());
		renderers.put("countdown", new CountdownWidget());
		renderers.put("bingo_team", new BingoTeamWidget());
		renderers.put("bingo_board", new BingoBoardWidget());
		renderers.put("bingo_members", new BingoMembersWidget());
		renderers.put("bingo_teams", new BingoTeamsWidget());
	}

	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		WidgetRenderer renderer = renderers.get(block.getType());
		if (renderer == null)
		{
			log.debug("Skipping unknown block type {}", block.getType());
			return null;
		}
		try
		{
			return renderer.render(block, context);
		}
		catch (RuntimeException e)
		{
			log.debug("Skipping {} block that failed to draw {}", block.getType(), block.getSettings(), e);
			return null;
		}
	}
}
