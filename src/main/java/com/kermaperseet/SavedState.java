package com.kermaperseet;

import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigManager;

/**
 * Small lists the plugin remembers between sessions, kept as hidden config
 * values: collapsed panel sections, event reminders and shown summaries.
 */
@Singleton
public class SavedState
{
	public static final String COLLAPSED = "collapsedSections";
	public static final String REMINDERS = "eventReminders";
	public static final String SUMMARIZED = "summarizedCompetitions";

	static final int MAX_ENTRIES = 100;

	private final ConfigManager configManager;

	@Inject
	SavedState(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	public synchronized boolean contains(String list, String value)
	{
		return value != null && read(list).contains(clean(value));
	}

	public synchronized boolean isEmpty(String list)
	{
		return read(list).isEmpty();
	}

	/** Adds or removes value and returns whether it is now in the list. */
	public synchronized boolean toggle(String list, String value)
	{
		Set<String> values = read(list);
		String entry = clean(value);
		boolean added = values.add(entry);
		if (!added)
		{
			values.remove(entry);
		}
		write(list, values);
		return added;
	}

	public synchronized void add(String list, String value)
	{
		Set<String> values = read(list);
		if (values.add(clean(value)))
		{
			write(list, values);
		}
	}

	/** Drops entries that keep says no to. */
	public synchronized void retain(String list, Predicate<String> keep)
	{
		Set<String> values = read(list);
		if (values.removeIf(keep.negate()))
		{
			write(list, values);
		}
	}

	private Set<String> read(String list)
	{
		return decode(configManager.getConfiguration(KermaperseetConfig.GROUP, list));
	}

	private void write(String list, Set<String> values)
	{
		String text = encode(values);
		if (text.isEmpty())
		{
			configManager.unsetConfiguration(KermaperseetConfig.GROUP, list);
		}
		else
		{
			configManager.setConfiguration(KermaperseetConfig.GROUP, list, text);
		}
	}

	static Set<String> decode(String text)
	{
		if (text == null || text.isEmpty())
		{
			return new LinkedHashSet<>();
		}
		return Arrays.stream(text.split("\n"))
			.filter(s -> !s.isEmpty())
			.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	/** Joins values one per line, keeping only the newest MAX_ENTRIES. */
	static String encode(Set<String> values)
	{
		Iterator<String> oldest = values.iterator();
		for (int extra = values.size() - MAX_ENTRIES; extra > 0; extra--)
		{
			oldest.next();
			oldest.remove();
		}
		return String.join("\n", values);
	}

	static String clean(String value)
	{
		return value == null ? "" : value.replace('\n', ' ').replace('\r', ' ').trim();
	}
}
