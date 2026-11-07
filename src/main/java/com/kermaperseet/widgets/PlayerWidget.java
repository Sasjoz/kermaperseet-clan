package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Placing;
import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.RankBadge;
import com.kermaperseet.components.StandingCard;
import com.kermaperseet.components.Palette;
import java.util.List;
import javax.swing.JComponent;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.ui.FontManager;

@Slf4j
class PlayerWidget implements WidgetRenderer
{
	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		PlayerSnapshot player = context.getPlayer();
		if (!player.isLoggedIn() || player.getName() == null)
		{
			return null;
		}

		Competition competition = context.competition(block.setting("competition", "current_skill"));
		if (competition == null)
		{
			log.debug("No competition for player block {}", block.getSettings());
			return null;
		}

		List<Placing> board = Placing.board(competition);
		return board.isEmpty() ? null : placeView(board, player, competition, block, context);
	}

	private static JComponent placeView(List<Placing> board, PlayerSnapshot player, Competition competition, WidgetSpec block, WidgetContext context)
	{
		Palette colours = context.getColours();
		Placing mine = Placing.find(board, player::isNamed);
		if (mine == null)
		{
			context.getDevLog().log("player: {}, not on the board of {}", player.getName(), board.size());
			return LabelUtil.label("You're not on the board yet", colours.getMuted(), FontManager.getRunescapeSmallFont(), LabelUtil.CONTENT_WIDTH, true);
		}

		int place = mine.getPlace();
		context.getDevLog().log("player: {}, {} of {}", player.getName(), LabelUtil.ordinal(place), board.size());
		double behind = board.get(0).getGained() - mine.getGained();
		String line = behind > 0 ? LabelUtil.brief(behind, competition.getType()) + " to 1st" : mine.isShared(board) ? "Level with 1st" : "Leading";
		boolean medal = place <= Math.min(RankBadge.medalPlaces(), Math.max(0, block.intSetting("podium", 3)));
		return new StandingCard(place, medal, mine.getName(), line, LabelUtil.brief(mine.getGained(), competition.getType()) + LabelUtil.unit(mine.getGained(), competition.getType()), colours);
	}
}
