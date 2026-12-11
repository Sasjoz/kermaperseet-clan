package com.kermaperseet.chat;

import com.kermaperseet.widgets.TimeFormat;
import com.kermaperseet.model.ClanInfo;
import com.kermaperseet.model.Competition;
import com.kermaperseet.model.Competitions;
import java.awt.Color;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;
import net.runelite.client.chat.ChatColorType;
import net.runelite.client.chat.ChatMessageBuilder;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.util.Text;

final class Messages
{
	private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\w+)}");
	private static final String SEPARATOR = ", ";
	private static final Map<String, String> DEFAULTS = Map.of(
		"login", "Kermaperseet | SOTW: {skill} | BOTW: {boss} | {timeLeft} left",
		"cmd_sotw", "{skill} | {timeLeft} left | {who}: {you} | 1st: {leader}",
		"cmd_botw", "{boss} | {timeLeft} left | {who}: {you} | 1st: {leader}",
		"cmd_next", "Next: {event} | {when}",
		"cmd_bingo", "{who}: {team} | {place}, {points} | {tiles} tiles done",
		"week_end", "{competition} has ended | {top} | {who}: {you}",
		"bingo_drop", "Bingo: {item} counts for {tiles}");

	private Messages()
	{
	}

	static String template(ClanInfo data, String key)
	{
		String wording = data.getMessages() == null ? null : data.getMessages().get(key);
		return wording == null || wording.trim().isEmpty() ? DEFAULTS.get(key) : wording.trim();
	}

	static Map<String, List<String>> challengeValues(ClanInfo data)
	{
		return challengeValues(data, "skill");
	}

	static Map<String, List<String>> challengeValues(ClanInfo data, String timeFrom)
	{
		Map<String, List<String>> values = new HashMap<>();
		Competitions competitions = data.getCompetitions();
		Competition skill = competitions == null ? null : competitions.current("skill");
		Competition boss = competitions == null ? null : competitions.current("boss");
		if (skill != null && skill.getName() != null)
		{
			values.put("skill", one(skill.getName()));
		}
		if (boss != null && boss.getName() != null)
		{
			values.put("boss", one(boss.getName()));
		}

		Competition timed = "boss".equals(timeFrom) ? (boss != null ? boss : skill) : (skill != null ? skill : boss);
		Instant end = timed == null ? null : TimeFormat.parse(timed.getEndsAt());
		if (end != null)
		{
			values.put("timeLeft", one(TimeFormat.duration(Duration.between(Instant.now(), end))));
		}
		return values;
	}

	static List<String> one(String value)
	{
		return Collections.singletonList(value);
	}

	static String plain(String template, Map<String, List<String>> values)
	{
		StringBuilder text = new StringBuilder();
		Matcher matcher = PLACEHOLDER.matcher(template);
		int at = 0;
		while (matcher.find())
		{
			List<String> value = values.get(matcher.group(1));
			text.append(template, at, matcher.start()).append(value == null ? matcher.group() : String.join(SEPARATOR, value));
			at = matcher.end();
		}
		return text.append(template.substring(at)).toString();
	}

	static QueuedMessage message(String template, Map<String, List<String>> values, Color highlight)
	{
		// game messages treat text before the first | as a prefix
		ChatMessageBuilder builder = new ChatMessageBuilder().append("|").append(ChatColorType.NORMAL);
		appendFilled(builder, template, values, highlight);
		return QueuedMessage.builder()
			.type(ChatMessageType.GAMEMESSAGE)
			.runeLiteFormattedMessage(builder.build())
			.build();
	}

	/**
	 * Text for replacing a player's chat line, like RuneLite's own !kc
	 * answers. Values use the chat's highlight colour for that line's type.
	 */
	static String chatLine(String template, Map<String, List<String>> values)
	{
		ChatMessageBuilder builder = new ChatMessageBuilder().append(ChatColorType.NORMAL);
		appendFilled(builder, template, values, null);
		return builder.build();
	}

	private static void appendFilled(ChatMessageBuilder builder, String template, Map<String, List<String>> values, Color highlight)
	{
		Matcher matcher = PLACEHOLDER.matcher(template);
		int at = 0;
		while (matcher.find())
		{
			builder.append(template.substring(at, matcher.start()));
			List<String> value = values.get(matcher.group(1));
			if (value == null)
			{
				builder.append(matcher.group());
			}
			else
			{
				for (int i = 0; i < value.size(); i++)
				{
					builder.append(i == 0 ? "" : SEPARATOR)
						.append(ChatColorType.NORMAL);
					if (highlight == null)
					{
						builder.append(ChatColorType.HIGHLIGHT).append(value.get(i));
					}
					else
					{
						builder.append(highlight, Text.escapeJagex(value.get(i)));
					}
					builder.append(ChatColorType.NORMAL);
				}
			}
			at = matcher.end();
		}
		builder.append(template.substring(at));
	}
}
