package com.kermaperseet.widgets;

import com.kermaperseet.bingo.TeamColours;
import com.kermaperseet.model.Bingo;
import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.components.Card;
import com.kermaperseet.components.Centred;
import com.kermaperseet.components.Divider;
import com.kermaperseet.components.Dots;
import com.kermaperseet.components.EmptyState;
import com.kermaperseet.components.Fonts;
import com.kermaperseet.components.ShapeIcon;
import com.kermaperseet.components.IconShapes;
import com.kermaperseet.components.IconButton;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.PlacePill;
import com.kermaperseet.components.ProgressBar;
import com.kermaperseet.components.RankBadge;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.SectionHeader;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.Palette;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

class BingoTeamWidget implements WidgetRenderer
{
	private static final int INNER_WIDTH = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;
	private static final int ROW_GAP = 8;
	private static final int SWITCHER_GAP = 6;
	private static final int TROPHY_SIZE = 28;
	private static final float WINNER_SIZE = 17f;
	private static final int RESULT_GAP = 6;
	private static final int MEMBER_COLUMN_GAP = 10;
	private static final int MEMBER_PADDING_X = 4;
	private static final int MEMBER_PADDING_Y = 3;
	private static final int OWN_TINT = 26;

	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		BingoView view = context.getBingoView();
		Bingo bingo = view.getBingo();
		if (bingo == null || view.getTeam() == null)
		{
			return null;
		}

		Palette colours = context.getColours();
		Instant start = TimeFormat.parse(bingo.getStartsAt());
		Instant end = TimeFormat.parse(bingo.getEndsAt());
		SectionHeader header = new SectionHeader(title(view), colours)
			.withTimeAside(() -> time(start, end), () -> started(start) && end != null && TimeFormat.endingSoon(end), colours);
		context.onUpdate(header::update);
		view.onChange(() -> header.setTitle(title(view)));
		Section team = new Section(header, context.followBingo(() -> card(view, bingo, context.getPlayer(), colours)));

		JComponent above = above(view, bingo, end, context);
		if (above == null)
		{
			return team;
		}
		JPanel stack = new JPanel(new BorderLayout(0, Gaps.BLOCK_GAP));
		stack.setOpaque(false);
		stack.add(above, BorderLayout.NORTH);
		stack.add(team, BorderLayout.CENTER);
		return stack;
	}

	private static JComponent above(BingoView view, Bingo bingo, Instant end, WidgetContext context)
	{
		Palette colours = context.getColours();
		Bingo.State state = bingo.getState();
		if (state == Bingo.State.TALLYING || state == Bingo.State.FINAL)
		{
			SectionHeader header = new SectionHeader("Result", colours)
				.withAside(() -> end == null ? "" : "Ended " + TimeFormat.date(end, false), colours);
			return new Section(header, state == Bingo.State.TALLYING
				? new EmptyState(IconShapes.HOURGLASS, "Tallying results", "Points below may still change.", colours)
				: result(view, bingo, colours));
		}
		if (!context.getPlayer().isLoggedIn())
		{
			return new EmptyState(IconShapes.USER, "Log in to see your team", "The teams and their points still show below.", colours);
		}
		if (view.getOwnTeam() == null)
		{
			return new EmptyState(IconShapes.GROUP, "You're not on a team", "Ask an admin to add you. You can still follow the teams below.", colours);
		}
		return null;
	}

	private static Card result(BingoView view, Bingo bingo, Palette colours)
	{
		List<Bingo.Team> winners = bingo.getTeams().stream()
			.filter(team -> team.getRank() == 1)
			.collect(Collectors.toList());
		if (winners.isEmpty())
		{
			winners = bingo.getTeams().subList(0, 1);
		}
		Color gold = RankBadge.medalColour(1);
		int total = bingo.getBoardSize() * bingo.getBoardSize();

		Card card = new Card(new DynamicGridLayout(0, 1, 0, RESULT_GAP));
		card.add(new JLabel(new ShapeIcon(IconShapes.TROPHY, gold, TROPHY_SIZE)));
		String names = winners.stream().map(team -> Objects.toString(team.getName(), "")).collect(Collectors.joining(" & "));
		card.add(LabelUtil.label(names + " won", gold, Fonts.boldName().deriveFont(WINNER_SIZE), INNER_WIDTH, true));
		Bingo.Team winner = winners.get(0);
		card.add(LabelUtil.label(LabelUtil.decimal(winner.getPoints()) + " pts · " + winner.getTilesDone() + " of " + total + " tiles",
			colours.getMuted(), FontManager.getRunescapeSmallFont(), INNER_WIDTH, true));

		Bingo.Team own = view.getOwnTeam();
		if (own != null)
		{
			card.add(new Divider(colours.getMuted()));
			JPanel row = new JPanel(new BorderLayout(ROW_GAP, 0));
			row.setOpaque(false);
			JLabel yours = LabelUtil.plain("Your team, " + own.getName(), Palette.TEXT, FontManager.getRunescapeSmallFont());
			row.add(yours, BorderLayout.CENTER);
			JLabel place = LabelUtil.plain(LabelUtil.ordinal(own.getRank()) + " · " + LabelUtil.decimal(own.getPoints()) + " pts",
				colours.getValue(), FontManager.getRunescapeSmallFont());
			row.add(place, BorderLayout.EAST);
			card.add(row);
		}
		return card;
	}

	private static String title(BingoView view)
	{
		return view.isOwnTeam(view.getTeam()) ? "Your Team" : "Team";
	}

	private static String time(Instant start, Instant end)
	{
		Instant now = Instant.now();
		if (!started(start))
		{
			return "Starts in " + TimeFormat.duration(Duration.between(now, start));
		}
		if (end == null)
		{
			return "";
		}
		return now.isBefore(end) ? TimeFormat.left(end) : "Ended";
	}

	private static boolean started(Instant start)
	{
		return start == null || !Instant.now().isBefore(start);
	}

	private static Card card(BingoView view, Bingo bingo, PlayerSnapshot player, Palette colours)
	{
		Bingo.Team team = view.getTeam();
		int total = bingo.getBoardSize() * bingo.getBoardSize();

		Card card = new Card(new DynamicGridLayout(0, 1, 0, ROW_GAP));
		card.add(switcher(view, bingo.getTeams(), team, colours));
		if (bingo.getState() != Bingo.State.UPCOMING)
		{
			card.add(standing(team, total, colours));
			card.add(new ProgressBar(total == 0 ? 0 : (double) team.getTilesDone() / total, Palette.DONE));
		}
		if (!team.getMembers().isEmpty())
		{
			card.add(new Divider(colours.getMuted()));
			card.add(members(team, player, colours));
		}
		return card;
	}

	private static JComponent members(Bingo.Team team, PlayerSnapshot player, Palette colours)
	{
		JPanel heading = new JPanel(new BorderLayout());
		heading.setOpaque(false);
		heading.setBorder(new EmptyBorder(0, MEMBER_PADDING_X, 0, MEMBER_PADDING_X));
		heading.add(muted("Members", colours), BorderLayout.WEST);
		heading.add(muted(String.valueOf(team.getMembers().size()), colours), BorderLayout.EAST);

		int nameWidth = (INNER_WIDTH - MEMBER_COLUMN_GAP) / 2 - 2 * MEMBER_PADDING_X;
		Color tint = colours.getAccent();
		JPanel names = new JPanel(new GridLayout(0, 2, MEMBER_COLUMN_GAP, 1));
		names.setOpaque(false);
		for (Bingo.Member member : team.getMembers())
		{
			String name = Objects.toString(member.getName(), "");
			boolean own = player.isNamed(name);
			Card cell = new Card(new BorderLayout(), false);
			cell.setBorder(new EmptyBorder(MEMBER_PADDING_Y, MEMBER_PADDING_X, MEMBER_PADDING_Y, MEMBER_PADDING_X));
			cell.setArc(Gaps.CONTROL_ARC);
			cell.setBackground(own ? new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), OWN_TINT) : new Color(0, 0, 0, 0));

			JLabel label = LabelUtil.plain(name, own ? colours.getValue() : Palette.TEXT, Fonts.name());
			if (label.getPreferredSize().width > nameWidth)
			{
				LabelUtil.tooltip(label, name);
			}
			cell.add(label, BorderLayout.CENTER);
			names.add(cell);
		}

		JPanel section = new JPanel(new BorderLayout(0, 2));
		section.setOpaque(false);
		section.add(heading, BorderLayout.NORTH);
		section.add(names, BorderLayout.CENTER);
		return section;
	}

	private static JLabel muted(String text, Palette colours)
	{
		return LabelUtil.plain(text, colours.getMuted(), FontManager.getRunescapeSmallFont());
	}

	private static JComponent switcher(BingoView view, List<Bingo.Team> all, Bingo.Team team, Palette colours)
	{
		List<Bingo.Team> teams = all.stream()
			.sorted(Comparator.comparingInt(t -> t.getRank() >= 1 ? t.getRank() : Integer.MAX_VALUE))
			.collect(Collectors.toList());
		int count = teams.size();
		int index = teams.indexOf(team);
		int nameWidth = count > 1 ? INNER_WIDTH - 2 * (IconButton.SMALL_SIZE + SWITCHER_GAP) : INNER_WIDTH;

		JPanel middle = new JPanel(new BorderLayout(0, Gaps.ITEM_GAP));
		middle.setOpaque(false);
		middle.add(LabelUtil.clamped(Objects.toString(team.getName(), ""), TeamColours.of(all, team),
			Fonts.boldName(), nameWidth, true, LabelUtil.NAME_LINES), BorderLayout.CENTER);

		JPanel row = new JPanel(new BorderLayout(SWITCHER_GAP, 0));
		row.setOpaque(false);
		row.add(middle, BorderLayout.CENTER);
		if (count > 1)
		{
			List<Color> places = teams.stream().map(t -> RankBadge.placeColour(t.getRank())).collect(Collectors.toList());
			middle.add(new Dots(places, index), BorderLayout.SOUTH);
			row.add(new Centred(new IconButton(IconShapes.CHEVRON_LEFT, "Previous team",
				() -> view.selectTeam(teams.get((index + count - 1) % count))).small()), BorderLayout.WEST);
			row.add(new Centred(new IconButton(IconShapes.CHEVRON_RIGHT, "Next team",
				() -> view.selectTeam(teams.get((index + 1) % count))).small()), BorderLayout.EAST);
		}
		return row;
	}

	private static JComponent standing(Bingo.Team team, int total, Palette colours)
	{
		int rank = team.getRank();
		JPanel row = new JPanel(new BorderLayout(ROW_GAP, 0));
		row.setOpaque(false);
		if (rank >= 1)
		{
			row.add(new Centred(new PlacePill(rank)), BorderLayout.WEST);
		}

		JLabel tiles = LabelUtil.plain(team.getTilesDone() + " of " + total + " tiles", colours.getMuted(), FontManager.getRunescapeSmallFont());
		row.add(tiles, BorderLayout.CENTER);

		JLabel points = LabelUtil.plain(LabelUtil.decimal(team.getPoints()) + " pts", colours.getValue(), Fonts.boldName());
		row.add(points, BorderLayout.EAST);
		return row;
	}
}
