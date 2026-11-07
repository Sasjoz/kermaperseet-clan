package com.kermaperseet.widgets;

import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.components.Card;
import com.kermaperseet.components.Divider;
import com.kermaperseet.components.EmptyState;
import com.kermaperseet.components.Fonts;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.IconShapes;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.Palette;
import com.kermaperseet.components.RankBadge;
import com.kermaperseet.components.Section;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Placing;
import com.kermaperseet.model.WidgetSpec;
import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JComponent;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

class MyRanksWidget implements WidgetRenderer
{
	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		Palette colours = context.getColours();
		String title = block.setting("title", "Your week");
		PlayerSnapshot player = context.getPlayer();
		if (!player.isLoggedIn() || player.getName() == null)
		{
			return Section.titled(title, EmptyState.quiet(IconShapes.USER, "Log in to see your ranks", colours), colours);
		}

		Card card = new Card(new DynamicGridLayout(0, 1, 0, Gaps.TITLE_GAP));
		for (String setting : block.setting("competitions", "weekly_ehp,weekly_ehb").split(","))
		{
			Competition competition = context.competition(setting.trim());
			if (competition == null)
			{
				continue;
			}
			if (card.getComponentCount() > 0)
			{
				card.add(new Divider(colours.getMuted()));
			}
			card.add(row(competition, player, colours));
		}
		return card.getComponentCount() == 0 ? null : Section.titled(title, card, colours);
	}

	private static JPanel row(Competition competition, PlayerSnapshot player, Palette colours)
	{
		String type = competition.getType();
		List<Placing> board = Placing.board(competition);
		Placing mine = Placing.find(board, player::isNamed);

		String line;
		String value;
		JComponent badge = null;
		if (mine == null)
		{
			line = "No gains yet";
			value = "0";
		}
		else
		{
			double behind = board.get(0).getGained() - mine.getGained();
			line = (behind > 0 ? LabelUtil.brief(behind, type) + " to 1st" : "Leading") + " · " + board.size() + " gained";
			value = LabelUtil.brief(mine.getGained(), type);
			badge = RankBadge.of(mine.getPlace(), mine.getPlace() <= RankBadge.medalPlaces(), colours);
		}

		JPanel text = new JPanel(new DynamicGridLayout(0, 1, 0, 0));
		text.setOpaque(false);
		text.add(LabelUtil.plain(competition.getName(), colours.getValue(), Fonts.boldName()));
		text.add(LabelUtil.plain(line, colours.getMuted(), FontManager.getRunescapeSmallFont()));

		JPanel row = new JPanel(new BorderLayout(2 * Gaps.ITEM_GAP, 0));
		row.setOpaque(false);
		if (badge != null)
		{
			row.add(badge, BorderLayout.WEST);
		}
		row.add(text, BorderLayout.CENTER);
		row.add(LabelUtil.plain(value, colours.getValue(), Fonts.boldName()), BorderLayout.EAST);
		return row;
	}
}
