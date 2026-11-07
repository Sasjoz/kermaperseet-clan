package com.kermaperseet.widgets;

import com.kermaperseet.model.Bingo;
import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.model.Competition;
import com.kermaperseet.components.PageHeader;
import com.kermaperseet.components.Pill;
import com.kermaperseet.components.Palette;
import java.time.Instant;
import javax.swing.JComponent;

class HeaderWidget implements WidgetRenderer
{
	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		Bingo bingo = isBingo(block) ? context.getBingoView().getBingo() : null;
		String title = block.setting("title", bingo == null ? null : bingo.getName());
		if (title == null)
		{
			return null;
		}

		Palette colours = context.getColours();
		String pillText = block.setting("pill", null);
		Pill pill = pillText == null ? null
			: new Pill(pillText, colours.getValue(), context.mutedGlyph(block.setting("icon", null), Pill.ICON_SIZE));
		return new PageHeader(title, HeadingWidget.size(block), subtitle(block, context), pill, colours);
	}

	private static String subtitle(WidgetSpec block, WidgetContext context)
	{
		Instant start;
		Instant end;
		if (isBingo(block))
		{
			Bingo bingo = context.getBingoView().getBingo();
			start = bingo == null ? null : TimeFormat.parse(bingo.getStartsAt());
			end = bingo == null ? null : TimeFormat.parse(bingo.getEndsAt());
		}
		else
		{
			Competition competition = context.currentCompetition(block.setting("dates", null));
			start = competition == null ? null : TimeFormat.parse(competition.getStartsAt());
			end = competition == null ? null : TimeFormat.parse(competition.getEndsAt());
		}
		return start != null && end != null ? TimeFormat.range(start, end) : block.setting("subtitle", null);
	}

	private static boolean isBingo(WidgetSpec block)
	{
		return "bingo".equalsIgnoreCase(block.setting("dates", null));
	}
}
