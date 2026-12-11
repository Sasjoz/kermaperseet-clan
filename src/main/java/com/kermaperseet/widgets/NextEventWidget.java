package com.kermaperseet.widgets;

import com.kermaperseet.components.Card;
import com.kermaperseet.components.Fonts;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.IconCaption;
import com.kermaperseet.components.IconShapes;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.Palette;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.ShapeIcon;
import com.kermaperseet.components.TimeBar;
import com.kermaperseet.components.ToggleGlyph;
import com.kermaperseet.model.ClanEvent;
import com.kermaperseet.model.WidgetSpec;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;

class NextEventWidget implements WidgetRenderer
{
	private static final int INNER_WIDTH = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;
	private static final int ICON_SIZE = 32;
	private static final float NAME_SIZE = 18f;

	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		Set<String> kinds = EventsWidget.kinds(block.setting("kind", "event,bingo"));
		Instant now = Instant.now();
		List<ClanEvent> events = context.getData().getEvents();
		TimedEvent next = (events == null ? List.<ClanEvent>of() : events).stream()
			.filter(e -> e.getName() != null)
			.filter(e -> kinds == null || kinds.contains(TimedEvent.kind(e)))
			.map(e -> new TimedEvent(e, now))
			.filter(t -> t.start != null && (t.running || now.isBefore(t.start)))
			.min(Comparator.comparing((TimedEvent t) -> !t.running).thenComparing(t -> t.start))
			.orElse(null);
		if (next == null)
		{
			return null;
		}

		Palette colours = context.getColours();
		ClanEvent event = next.event;
		ShapeIcon glyph = new ShapeIcon(IconShapes.CALENDAR, colours.getAccent(), ICON_SIZE);
		JComponent icon = event.getMetric() == null || event.getMetric().isEmpty()
			? new JLabel(glyph)
			: context.metricIcon(event.getMetric(), ICON_SIZE, glyph);

		Card card = new Card(new BorderLayout(0, Gaps.TITLE_GAP));
		card.setOutline(colours.getAccent());
		String caption = next.running ? "Happening now" : TimedEvent.caption(event);
		boolean bell = !next.running && !next.isAllDay() && block.booleanSetting("reminders", true);
		int captionWidth = bell ? INNER_WIDTH - 2 * (ToggleGlyph.width() + Gaps.ITEM_GAP) : INNER_WIDTH;
		IconCaption title = new IconCaption(caption, icon, event.getName(), colours.resolve(event.getColour(), colours.getValue()),
			Fonts.boldName().deriveFont(NAME_SIZE), captionWidth, colours);
		if (bell)
		{
			// equal slots on both sides keep the title centred
			JPanel top = new JPanel(new BorderLayout(Gaps.ITEM_GAP, 0));
			top.setOpaque(false);
			JPanel balance = new JPanel();
			balance.setOpaque(false);
			balance.setPreferredSize(new Dimension(ToggleGlyph.width(), ToggleGlyph.width()));
			JPanel bellSlot = new JPanel(new BorderLayout());
			bellSlot.setOpaque(false);
			bellSlot.add(context.reminderBell(event), BorderLayout.NORTH);
			top.add(balance, BorderLayout.WEST);
			top.add(title, BorderLayout.CENTER);
			top.add(bellSlot, BorderLayout.EAST);
			card.add(top, BorderLayout.NORTH);
		}
		else
		{
			card.add(title, BorderLayout.NORTH);
		}

		JPanel details = new JPanel(new DynamicGridLayout(0, 1, 0, 2));
		details.setOpaque(false);
		if (event.getHost() != null && !event.getHost().trim().isEmpty())
		{
			details.add(LabelUtil.label("Hosted by " + event.getHost().trim(), colours.getValue(), FontManager.getRunescapeSmallFont(), INNER_WIDTH, true));
		}
		if (event.getDescription() != null && !event.getDescription().trim().isEmpty())
		{
			details.add(LabelUtil.label(event.getDescription().trim(), colours.getMuted(), FontManager.getRunescapeSmallFont(), INNER_WIDTH, true));
		}
		if (details.getComponentCount() > 0)
		{
			card.add(details, BorderLayout.CENTER);
		}

		if (next.running && next.end != null)
		{
			card.add(context.runningBar(next.start, next.end, TimeFormat.date(next.end, true), true), BorderLayout.SOUTH);
		}
		else if (!next.running)
		{
			Instant start = next.start;
			TimeBar bar = new TimeBar(null, next.timeText(),
				() -> Instant.now().isBefore(start) ? TimeFormat.startsIn(Duration.between(Instant.now(), start)) : "Starting now",
				() -> Duration.between(Instant.now(), start).toMinutes() < 60,
				colours);
			context.onUpdate(bar::update);
			card.add(bar, BorderLayout.SOUTH);
		}
		return Section.titled(block.setting("title", "Next up"), card, colours);
	}
}
