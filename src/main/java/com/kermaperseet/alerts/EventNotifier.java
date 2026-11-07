package com.kermaperseet.alerts;

import com.kermaperseet.DebugLog;
import com.kermaperseet.KermaperseetConfig;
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

	private final ClanFeed clanData;
	private final Notifier notifier;
	private final KermaperseetConfig config;
	private final ScheduledExecutorService executor;
	private final DebugLog devLog;

	private final Map<String, Instant> sent = new HashMap<>();
	private ScheduledFuture<?> task;

	@Inject
	EventNotifier(ClanFeed clanData, Notifier notifier, KermaperseetConfig config, ScheduledExecutorService executor, DebugLog devLog)
	{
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
		if (!config.notifyBefore() && !config.notifyAtStart())
		{
			return;
		}
		if (!config.notifyClanEvents() && !config.notifySotw() && !config.notifyBotw() && !config.notifyBingo())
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
		synchronized (sent)
		{
			sent.values().removeIf(start -> start.plus(FORGET_AFTER).isBefore(now));
			for (ClanEvent event : data.getEvents())
			{
				TimedEvent timed = new TimedEvent(event, now);
				if (event.getName() == null || timed.start == null || timed.isAllDay() || !wanted(event))
				{
					continue;
				}

				Instant start = timed.start;
				if (config.notifyBefore() && now.isBefore(start) && !now.isBefore(start.minus(lead)))
				{
					String when = TimeFormat.duration(Duration.between(now, start).plusSeconds(59));
					send("before", event, start, event.getName() + " starts in " + when);
				}
				if (config.notifyAtStart() && !now.isBefore(start) && now.isBefore(start.plus(START_WINDOW)))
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
