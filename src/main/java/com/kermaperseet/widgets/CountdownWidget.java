package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.components.Card;
import com.kermaperseet.components.Fonts;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.Palette;
import com.kermaperseet.components.TimeBar;
import java.awt.BorderLayout;
import java.time.Duration;
import java.time.Instant;
import javax.swing.JComponent;
import lombok.extern.slf4j.Slf4j;

@Slf4j
class CountdownWidget implements WidgetRenderer
{
	private static final int INNER_WIDTH = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;

	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		String label = block.setting("label", null);
		Instant until = TimeFormat.parse(block.setting("until", null));
		if (label == null || until == null)
		{
			log.debug("Countdown needs a label and an ISO time: {}", block.getSettings());
			return null;
		}
		if (!Instant.now().isBefore(until))
		{
			return null;
		}

		Palette colours = context.getColours();
		TimeBar time = new TimeBar(null, TimeFormat.date(until, true),
			() -> Instant.now().isBefore(until) ? TimeFormat.duration(Duration.between(Instant.now(), until)) : "Now",
			() -> TimeFormat.endingSoon(until),
			colours);
		context.onUpdate(time::update);

		Card card = new Card(new BorderLayout(0, Gaps.TITLE_GAP));
		card.add(LabelUtil.label(label, colours.getValue(), Fonts.name(), INNER_WIDTH, false), BorderLayout.NORTH);
		card.add(time, BorderLayout.SOUTH);
		return Section.titled(block.setting("title", null), card, colours);
	}
}
