package com.kermaperseet.widgets;

import com.kermaperseet.DebugLog;
import com.kermaperseet.SavedState;
import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.model.ClanEvent;
import com.kermaperseet.model.ClanInfo;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Competitions;
import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.components.Card;
import com.kermaperseet.components.DayBar;
import com.kermaperseet.components.ShapeIcon;
import com.kermaperseet.components.IconShapes;
import com.kermaperseet.components.LiveLabel;
import com.kermaperseet.components.Palette;
import com.kermaperseet.components.TimeBar;
import com.kermaperseet.components.ToggleGlyph;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Shape;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.function.Supplier;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Value
public class WidgetContext
{
	ClanInfo data;
	Palette colours;
	MetricIcons icons;
	PageOpener pages;
	PlayerSnapshot player;
	DebugLog devLog;
	BingoView bingoView;
	List<Runnable> liveUpdates;
	SavedState saved;

	public JLabel metricIcon(String metric, int size)
	{
		return icons.metric(metric, size);
	}

	public JLabel metricIcon(String metric, int size, Icon fallback)
	{
		return icons.metric(metric, size, fallback);
	}

	public Competition currentCompetition(String setting)
	{
		Competitions competitions = data.getCompetitions();
		if (competitions == null || setting == null)
		{
			return null;
		}
		String key = setting.trim().toLowerCase();
		if (key.startsWith("weekly_"))
		{
			return competitions.weekly(key.substring("weekly_".length()));
		}
		String type = "current_skill".equals(key) ? "skill"
			: "current_boss".equals(key) ? "boss"
			: null;
		Competition current = competitions.current(type);
		return current != null ? current : competitions.upcoming(type);
	}

	public Competition competition(String setting)
	{
		Competition current = currentCompetition(setting);
		Competitions competitions = data.getCompetitions();
		if (current != null || setting == null || competitions == null || competitions.getCurrent() == null)
		{
			return current;
		}
		return competitions.getCurrent().stream()
			.filter(c -> c.getWomId() > 0 && setting.trim().equals(String.valueOf(c.getWomId())))
			.findFirst()
			.orElse(null);
	}

	/**
	 * The competition a Skill or Boss of the Week event stands for, or null.
	 * Events made from competitions share their type and start time.
	 */
	public Competition competitionFor(ClanEvent event)
	{
		Competitions competitions = data.getCompetitions();
		String kind = TimedEvent.kind(event);
		if (competitions == null || !(kind.equals("skill") || kind.equals("boss")))
		{
			return null;
		}
		return Stream.of(competitions.getCurrent(), competitions.getUpcoming())
			.filter(Objects::nonNull)
			.flatMap(List::stream)
			.filter(c -> kind.equalsIgnoreCase(c.getType()))
			.filter(c -> Objects.equals(c.getStartsAt(), event.getStartsAt()) || Objects.equals(c.getName(), event.getName()))
			.findFirst()
			.orElse(null);
	}

	/** Bell that turns a reminder for this event on and off. */
	public ToggleGlyph reminderBell(ClanEvent event)
	{
		String key = TimedEvent.reminderKey(event);
		return new ToggleGlyph(IconShapes.BELL, saved.contains(SavedState.REMINDERS, key), colours,
			"Reminder on, click to turn off", "Remind me", () -> saved.toggle(SavedState.REMINDERS, key));
	}

	public ShapeIcon mutedGlyph(String name, int size)
	{
		if (name == null)
		{
			return null;
		}

		Shape glyph = IconShapes.named(name);
		if (glyph == null)
		{
			log.debug("Unknown icon {}", name);
			return null;
		}
		return new ShapeIcon(glyph, colours.getMuted(), size);
	}

	public void linkToPage(Card card, WidgetSpec block, String type)
	{
		String pageId = type == null ? null : block.setting(type.toLowerCase() + "_page", null);
		if (pageId != null && pages.canOpen(pageId))
		{
			card.onClick(() -> pages.open(pageId));
		}
	}

	public LiveLabel liveLabel(Supplier<String> text, Color colour, Font font, int width, boolean centred)
	{
		LiveLabel label = new LiveLabel(text, colour, font, width, centred);
		onUpdate(label::update);
		return label;
	}

	public TimeBar runningBar(Instant start, Instant end, String left, boolean timeLeft)
	{
		DayBar bar = new DayBar(TimeFormat.segments(start, end), () -> TimeFormat.progress(start, end), () -> TimeFormat.endingSoon(end), colours);
		TimeBar timeBar = new TimeBar(bar, left, timeLeft ? () -> TimeFormat.left(end) : null, () -> TimeFormat.endingSoon(end), colours);
		onUpdate(timeBar::update);
		return timeBar;
	}

	public JComponent followBingo(Supplier<JComponent> build)
	{
		JPanel holder = new JPanel(new BorderLayout());
		holder.setOpaque(false);
		Runnable fill = () ->
		{
			holder.removeAll();
			JComponent content = build.get();
			if (content != null)
			{
				holder.add(content);
			}
			holder.revalidate();
			holder.repaint();
		};
		fill.run();
		bingoView.onChange(fill);
		return holder;
	}

	public void onUpdate(Runnable update)
	{
		liveUpdates.add(update);
	}
}
