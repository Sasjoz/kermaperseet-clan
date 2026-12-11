package com.kermaperseet.alerts;

import com.kermaperseet.DebugLog;
import com.kermaperseet.KermaperseetConfig;
import com.kermaperseet.SavedState;
import com.kermaperseet.model.ClanEvent;
import com.kermaperseet.model.ClanFeed;
import com.kermaperseet.model.ClanInfo;
import com.kermaperseet.widgets.TimeFormat;
import com.kermaperseet.widgets.TimedEvent;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.Notifier;

@Singleton
public class EventNotifier
{
	private static final Duration START_WINDOW = Duration.ofMinutes(5);
	private static final Duration FORGET_AFTER = Duration.ofHours(6);
	private static final Duration KEEP_REMINDER = Duration.ofDays(1);

	private final ClanFeed clanData;
	private final Notifier notifier;
	private final KermaperseetConfig config;
	private final ScheduledExecutorService executor;
	private final DebugLog devLog;
	private final SavedState saved;

	private final Map<String, Instant> sent = new HashMap<>();
	private ScheduledFuture<?> task;

	@Inject
	EventNotifier(ClanFeed clanData, Notifier notifier, KermaperseetConfig config, ScheduledExecutorService executor, DebugLog devLog,
		SavedState saved)
	{
		this.saved = saved;
		this.clanData = clanData;
		this.notifier = notifier;
		this.config = config;
		this.executor = executor;
		this.devLog = devLog;
	}

	public void start()
	{
		task = executor.scheduleWithFixedDelay(this::tick, 15, 30, TimeUnit.SECONDS);
	}

	public void stop()
	{
		if (task != null)
		{
			task.cancel(false);
			task = null;
		}
		synchronized (sent)
		{
			sent.clear();
		}
	}

	private void tick()
	{
		boolean reminders = !saved.isEmpty(SavedState.REMINDERS);
		if (!config.notifyBefore() && !config.notifyAtStart() && !reminders)
		{
			return;
		}
		if (!config.notifyClanEvents() && !config.notifySotw() && !config.notifyBotw() && !config.notifyBingo() && !reminders)
		{
			return;
		}
		clanData.recent("notifications", this::check);
	}

	private void check(ClanInfo data)
	{
		if (data == null || data.getEvents() == null)
		{
			return;
		}

		Instant now = Instant.now();
		Duration lead = Duration.ofMinutes(config.notifyMinutesBefore());
		saved.retain(SavedState.REMINDERS, key -> keepReminder(key, now));
		synchronized (sent)
		{
			sent.values().removeIf(start -> start.plus(FORGET_AFTER).isBefore(now));
			for (ClanEvent event : data.getEvents())
			{
				TimedEvent timed = new TimedEvent(event, now);
				if (event.getName() == null || timed.start == null || timed.isAllDay())
				{
					continue;
				}
				boolean reminded = saved.contains(SavedState.REMINDERS, TimedEvent.reminderKey(event));
				if (!reminded && !wanted(event))
				{
					continue;
				}
				// a reminder with both timings turned off still notifies at the start
				boolean before = config.notifyBefore();
				boolean atStart = config.notifyAtStart() || (reminded && !before);

				Instant start = timed.start;
				if (before && now.isBefore(start) && !now.isBefore(start.minus(lead)))
				{
					String when = TimeFormat.duration(Duration.between(now, start).plusSeconds(59));
					send("before", event, start, event.getName() + " starts in " + when);
				}
				if (atStart && !now.isBefore(start) && now.isBefore(start.plus(START_WINDOW)))
				{
					send("start", event, start, event.getName() + " is starting now");
				}
			}
		}
	}

	private void send(String phase, ClanEvent event, Instant start, String message)
	{
		String key = phase + "|" + event.getName() + "|" + start;
		if (sent.putIfAbsent(key, start) == null)
		{
			devLog.log("notify: {}", message);
			notifier.notify(message);
		}
	}

	/** Keeps reminders until a day after their event started. */
	static boolean keepReminder(String key, Instant now)
	{
		int split = key.lastIndexOf('|');
		Instant start = split < 0 ? null : TimeFormat.parse(key.substring(split + 1));
		return start != null && start.plus(KEEP_REMINDER).isAfter(now);
	}

	private boolean wanted(ClanEvent event)
	{
		switch (TimedEvent.kind(event))
		{
			case "skill":
				return config.notifySotw();
			case "boss":
				return config.notifyBotw();
			case "bingo":
				return config.notifyBingo();
			default:
				return config.notifyClanEvents();
		}
	}
}
