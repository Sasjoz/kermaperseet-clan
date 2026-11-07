package com.kermaperseet.widgets;

import com.kermaperseet.model.Bingo;
import com.kermaperseet.components.Card;
import com.kermaperseet.components.Centred;
import com.kermaperseet.components.CheckMark;
import com.kermaperseet.components.Divider;
import com.kermaperseet.components.Fonts;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.Pill;
import com.kermaperseet.components.ProgressBar;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.Palette;
import java.awt.BorderLayout;
import java.awt.Color;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

final class BingoTileDetail
{
	private static final int INNER_WIDTH = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;
	private static final int ICON_SIZE = 26;
	private static final int PART_ICON_SIZE = 16;
	private static final int MARK_SIZE = 14;
	private static final int ROW_GAP = 8;
	private static final int HEAD_GAP = 10;

	private BingoTileDetail()
	{
	}

	static Card of(Bingo bingo, Bingo.Team team, Bingo.Tile tile, WidgetContext context)
	{
		Palette colours = context.getColours();
		if (tile == null)
		{
			Card hint = new Card(new BorderLayout());
			hint.setDashed(true);
			hint.add(small("Select a tile to view it", colours.getMuted(), true));
			return hint;
		}

		Bingo.Progress progress = team.getProgress().stream()
			.filter(p -> p.getNum() == tile.getNum())
			.findFirst()
			.orElse(null);

		Card card = new Card(new DynamicGridLayout(0, 1, 0, ROW_GAP));
		card.add(head(tile, progress != null && progress.getStatus() == Bingo.Status.DONE, context));
		if (tile.getDescription() != null && !tile.getDescription().trim().isEmpty())
		{
			card.add(LabelUtil.label(tile.getDescription(), Palette.TEXT, Fonts.body(), INNER_WIDTH, false));
		}
		card.add(new Divider(colours.getMuted()));

		if (progress == null)
		{
			notStarted(card, bingo, colours);
		}
		else if (progress.getStatus() == Bingo.Status.DONE)
		{
			done(card, tile, progress, colours);
		}
		else
		{
			inProgress(card, tile, progress, context);
		}
		return card;
	}

	private static JComponent head(Bingo.Tile tile, boolean done, WidgetContext context)
	{
		Palette colours = context.getColours();
		Color highlight = done ? Palette.DONE : colours.getValue();
		Pill pill = new Pill("+" + LabelUtil.decimal(tile.getPoints()), highlight, null).bold();
		int textWidth = INNER_WIDTH - ICON_SIZE - pill.getPreferredSize().width - 2 * HEAD_GAP;

		JPanel text = new JPanel(new BorderLayout(0, 1));
		text.setOpaque(false);
		text.add(LabelUtil.label(Objects.toString(tile.getName(), ""), highlight, Fonts.boldName(), textWidth, false), BorderLayout.CENTER);
		text.add(small("Tile " + tile.getNum(), colours.getMuted(), false), BorderLayout.SOUTH);

		JPanel head = new JPanel(new BorderLayout(HEAD_GAP, 0));
		head.setOpaque(false);
		head.add(context.getIcons().item(tile.getItemId(), ICON_SIZE), BorderLayout.WEST);
		head.add(text, BorderLayout.CENTER);
		head.add(new Centred(pill), BorderLayout.EAST);
		return head;
	}

	private static void notStarted(Card card, Bingo bingo, Palette colours)
	{
		String submit = bingo.getSubmit() == null || bingo.getSubmit().trim().isEmpty() ? "" : " in " + bingo.getSubmit().trim();
		card.add(LabelUtil.plain("Not started", colours.getMuted(), FontManager.getRunescapeBoldFont()));
		card.add(small("Got it? Post a screenshot" + submit + " on Discord.", colours.getMuted(), false));
	}

	private static void done(Card card, Bingo.Tile tile, Bingo.Progress progress, Palette colours)
	{
		card.add(statusLine("Completed", Palette.DONE, "+" + LabelUtil.decimal(tile.getPoints()) + " pts", Palette.DONE));

		Instant at = TimeFormat.parse(progress.getCompletedAt());
		String when = at == null ? null : TimeFormat.date(at, true);
		String by = progress.getCompletedBy();
		String line = when != null && by != null ? when + " · by " + by
			: when != null ? when
			: by != null ? "By " + by
			: null;
		if (line != null)
		{
			card.add(small(line, colours.getMuted(), false));
		}
	}

	private static void inProgress(Card card, Bingo.Tile tile, Bingo.Progress progress, WidgetContext context)
	{
		Palette colours = context.getColours();
		long needed = Math.max(1, tile.getNeeded());
		long amount = Math.min(progress.getAmount(), needed);
		card.add(statusLine("In progress", Palette.IN_PROGRESS, LabelUtil.fraction(amount, needed, tile.getUnit()), colours.getValue()));
		card.add(new ProgressBar((double) amount / needed, Palette.IN_PROGRESS));

		if (tile.getParts().isEmpty())
		{
			for (Bingo.Contributor contributor : progress.getContributors())
			{
				String note = contributor.getNote();
				String what = note != null && !note.trim().isEmpty() ? note.trim() : LabelUtil.amount(contributor.getAmount(), tile.getUnit());
				card.add(row(null, contributor.getName(), what, colours));
			}
			return;
		}

		Map<String, Bingo.PartProgress> parts = progress.getParts().stream()
			.filter(part -> part.getName() != null)
			.collect(Collectors.toMap(Bingo.PartProgress::getName, Function.identity(), (a, b) -> a));
		for (Bingo.Part part : tile.getParts())
		{
			card.add(partRow(part, parts.get(part.getName()), context));
		}
	}

	private static JComponent partRow(Bingo.Part part, Bingo.PartProgress progress, WidgetContext context)
	{
		Palette colours = context.getColours();
		boolean done = progress != null && progress.isDone();
		long needed = Math.max(1, part.getNeeded());

		JPanel lead = new JPanel(new BorderLayout(Gaps.ITEM_GAP, 0));
		lead.setOpaque(false);
		if (part.getItemId() > 0)
		{
			lead.add(context.getIcons().item(part.getItemId(), PART_ICON_SIZE), BorderLayout.WEST);
		}
		lead.add(done || needed == 1 ? new JLabel(new CheckMark(done, MARK_SIZE))
			: LabelUtil.plain((progress == null ? 0 : progress.getAmount()) + " / " + needed, colours.getMuted(), FontManager.getRunescapeSmallFont()),
			BorderLayout.CENTER);

		String who = progress == null ? "" : progress.getContributors().stream()
			.map(Bingo.Contributor::getName)
			.filter(Objects::nonNull)
			.distinct()
			.collect(Collectors.joining(", "));
		return row(lead, part.getName(), who, colours);
	}

	private static JComponent row(JComponent lead, String name, String note, Palette colours)
	{
		JPanel row = new JPanel(new BorderLayout(ROW_GAP, 0));
		row.setOpaque(false);
		if (lead != null)
		{
			row.add(lead, BorderLayout.WEST);
		}
		row.add(LabelUtil.plain(Objects.toString(name, ""), Palette.TEXT, Fonts.name()), BorderLayout.CENTER);
		row.add(LabelUtil.plain(note, colours.getMuted(), FontManager.getRunescapeSmallFont()), BorderLayout.EAST);
		return row;
	}

	private static JComponent statusLine(String status, Color colour, String value, Color valueColour)
	{
		JPanel row = new JPanel(new BorderLayout(ROW_GAP, 0));
		row.setOpaque(false);
		row.add(LabelUtil.plain(status, colour, FontManager.getRunescapeBoldFont()), BorderLayout.WEST);
		row.add(LabelUtil.plain(value, valueColour, FontManager.getRunescapeSmallFont()), BorderLayout.EAST);
		return row;
	}

	private static JLabel small(String text, Color colour, boolean centred)
	{
		return LabelUtil.label(text, colour, FontManager.getRunescapeSmallFont(), INNER_WIDTH, centred);
	}
}
