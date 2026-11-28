package com.kermaperseet.model;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.kermaperseet.DebugLog;
import com.kermaperseet.KermaperseetConfig;
import com.kermaperseet.KermaperseetDevConfig;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

@Slf4j
@Singleton
public class ClanFeed
{
	private static final Duration FRESH = Duration.ofMinutes(10);
	private static final Duration MIN_GAP = Duration.ofSeconds(60);
	private static final Duration READ_TIMEOUT = Duration.ofSeconds(30);
	private static final Duration[] BACK_OFF = {Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(15)};
	private static final String ENDPOINT = "https://script.google.com/macros/s/AKfycbxXWvpSTe4kYKI7DPekq4z3lNwSPOPckt-_XfUBHw3U_3JioFyWRMparNJWHD-lXV4g/exec";

	private final OkHttpClient okHttpClient;
	private final Gson gson;
	private final KermaperseetConfig config;
	private final FeedCache savedCopy;
	private final ScheduledExecutorService executor;
	private final DebugLog devLog;

	private volatile boolean allowed;
	private volatile ClanInfo latest;
	private volatile Instant latestAt;
	private volatile Instant loadedAt;
	private int failures;
	private Instant retryAt;
	private final List<Runnable> listeners = new CopyOnWriteArrayList<>();
	private List<Consumer<ClanInfo>> waiting;

	@Inject
	ClanFeed(OkHttpClient okHttpClient, Gson gson, KermaperseetConfig config, FeedCache savedCopy, ScheduledExecutorService executor, DebugLog devLog)
	{
		this.okHttpClient = okHttpClient.newBuilder()
			.readTimeout(READ_TIMEOUT)
			.build();
		this.gson = gson;
		this.config = config;
		this.savedCopy = savedCopy;
		this.executor = executor;
		this.devLog = devLog;
	}

	public void onData(Runnable listener)
	{
		listeners.add(listener);
	}

	public void removeOnData(Runnable listener)
	{
		listeners.remove(listener);
	}

	/**
	 * Only clan members may load or see the clan data. Turning this off drops the
	 * data held in memory and tells listeners, so overlays clear too.
	 */
	public void setAllowed(boolean allowed)
	{
		this.allowed = allowed;
		if (!allowed)
		{
			clear();
			listeners.forEach(Runnable::run);
		}
	}

	public boolean isAllowed()
	{
		return allowed;
	}

	public synchronized void clear()
	{
		latest = null;
		latestAt = null;
		loadedAt = null;
		failures = 0;
		retryAt = null;
	}

	public synchronized boolean mayLoad(boolean manual)
	{
		Instant now = Instant.now();
		if (loadedAt != null && now.isBefore(loadedAt.plus(MIN_GAP)))
		{
			return false;
		}
		return manual || retryAt == null || !now.isBefore(retryAt);
	}

	public Instant loadedAt()
	{
		return loadedAt;
	}

	public void fetch(Consumer<ClanInfo> onSuccess, Consumer<Exception> onFailure)
	{
		if (!allowed)
		{
			onFailure.accept(new IOException("Not a clan member"));
			return;
		}
		Consumer<Exception> failed = e ->
		{
			countFailure();
			onFailure.accept(e);
		};
		String override = config instanceof KermaperseetDevConfig ? ((KermaperseetDevConfig) config).endpointOverride().trim() : "";
		HttpUrl url = HttpUrl.parse(override.isEmpty() ? ENDPOINT : override);
		if (url == null)
		{
			failed.accept(new IOException("Invalid endpoint: " + (override.isEmpty() ? ENDPOINT : override)));
			return;
		}
		if (!override.isEmpty())
		{
			log.debug("Using endpoint override {}", url);
		}

		Request request = new Request.Builder()
			.url(url)
			.build();

		okHttpClient.newCall(request).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				failed.accept(e);
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				try (ResponseBody body = response.body())
				{
					if (!response.isSuccessful() || body == null)
					{
						throw new IOException("Unexpected response " + response.code());
					}

					String json = body.string();
					ClanInfo data = parse(json);
					if (!allowed)
					{
						onFailure.accept(new IOException("No longer a clan member"));
						return;
					}
					if (override.isEmpty())
					{
						savedCopy.save(json);
					}
					Instant now = Instant.now();
					countSuccess(now);
					remember(data, now);
					onSuccess.accept(data);
				}
				catch (IOException | JsonParseException e)
				{
					failed.accept(e);
				}
			}
		});
	}

	public void loadSaved(BiConsumer<ClanInfo, Instant> onLoaded)
	{
		if (!allowed)
		{
			onLoaded.accept(null, null);
			return;
		}
		executor.execute(() ->
		{
			FeedCache.Saved saved = savedCopy.load();
			ClanInfo data = null;
			if (saved != null)
			{
				try
				{
					data = parse(saved.getJson());
					if (!allowed)
					{
						data = null;
					}
					else if (latest == null)
					{
						remember(data, saved.getSavedAt());
					}
				}
				catch (IOException | JsonParseException e)
				{
					log.debug("Saved clan data is unreadable", e);
				}
			}
			onLoaded.accept(data, data == null ? null : saved.getSavedAt());
		});
	}

	public ClanInfo latest()
	{
		return latest;
	}

	public void recent(String reason, Consumer<ClanInfo> onData)
	{
		if (!allowed)
		{
			devLog.log("{}: not a clan member, not loading", reason);
			onData.accept(null);
			return;
		}
		ClanInfo data = latest;
		Instant fetchedAt = latestAt;
		if (data != null && fetchedAt != null && Instant.now().isBefore(fetchedAt.plus(FRESH)))
		{
			onData.accept(data);
			return;
		}

		synchronized (this)
		{
			if (waiting != null)
			{
				waiting.add(onData);
				return;
			}
			waiting = new ArrayList<>();
			waiting.add(onData);
		}

		if (!mayLoad(false))
		{
			devLog.log("{}: not loading the endpoint yet, using the last data", reason);
			finishWithFallback();
			return;
		}

		devLog.log("{}: loading the endpoint", reason);
		fetch(this::finishRecent, e ->
		{
			devLog.log("{}: load failed, {}", reason, e.getMessage(), e);
			finishWithFallback();
		});
	}

	private void finishWithFallback()
	{
		ClanInfo fallback = latest;
		if (fallback != null)
		{
			finishRecent(fallback);
		}
		else
		{
			loadSaved((saved, savedAt) -> finishRecent(saved));
		}
	}

	private void finishRecent(ClanInfo data)
	{
		List<Consumer<ClanInfo>> callers;
		synchronized (this)
		{
			callers = waiting;
			waiting = null;
		}
		callers.forEach(caller -> caller.accept(data));
	}

	private synchronized void countSuccess(Instant now)
	{
		loadedAt = now;
		failures = 0;
		retryAt = null;
	}

	private synchronized void countFailure()
	{
		Duration wait = BACK_OFF[Math.min(failures, BACK_OFF.length - 1)];
		failures++;
		retryAt = Instant.now().plus(wait);
		devLog.log("load: failure {} in a row, next automatic try after {} minutes", failures, wait.toMinutes());
	}

	private void remember(ClanInfo data, Instant fetchedAt)
	{
		latestAt = fetchedAt;
		latest = data;
		listeners.forEach(Runnable::run);
	}

	private ClanInfo parse(String json) throws IOException
	{
		JsonObject root = gson.fromJson(json, JsonObject.class);
		if (root == null)
		{
			throw new IOException("Empty response");
		}

		ClanInfo data;
		try
		{
			data = gson.fromJson(root, ClanInfo.class);
		}
		catch (JsonParseException e)
		{
			data = gson.fromJson(readableSections(root), ClanInfo.class);
		}
		if (data.getError() != null)
		{
			throw new IOException("Endpoint error: " + data.getError());
		}
		fillMissing(data);
		return data;
	}

	private JsonObject readableSections(JsonObject root)
	{
		JsonObject readable = new JsonObject();
		for (Map.Entry<String, JsonElement> section : root.entrySet())
		{
			JsonObject alone = new JsonObject();
			alone.add(section.getKey(), section.getValue());
			try
			{
				gson.fromJson(alone, ClanInfo.class);
				readable.add(section.getKey(), section.getValue());
			}
			catch (JsonParseException e)
			{
				devLog.log("load: {} could not be read and was left out, {}", section.getKey(), e.getMessage(), e);
			}
		}
		return readable;
	}

	private static void fillMissing(ClanInfo data)
	{
		if (data.getPages() == null)
		{
			data.setPages(new ArrayList<>());
		}
		if (data.getCompetitions() == null)
		{
			data.setCompetitions(new Competitions());
		}
		if (data.getEvents() == null)
		{
			data.setEvents(new ArrayList<>());
		}
		if (data.getLinks() == null)
		{
			data.setLinks(new ArrayList<>());
		}
		if (data.getMessages() == null)
		{
			data.setMessages(new HashMap<>());
		}
	}
}
