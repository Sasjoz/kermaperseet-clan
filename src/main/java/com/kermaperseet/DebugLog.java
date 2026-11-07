package com.kermaperseet;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.util.Text;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;

@Slf4j
@Singleton
public class DebugLog
{
	private static final String PREFIX = "[Kermaperseet] ";

	private final ChatMessageManager chatMessageManager;
	private final boolean developerMode;

	@Inject
	DebugLog(ChatMessageManager chatMessageManager, @Named("developerMode") boolean developerMode)
	{
		this.chatMessageManager = chatMessageManager;
		this.developerMode = developerMode;
	}

	public boolean isEnabled()
	{
		return developerMode;
	}

	public void log(String format, Object... args)
	{
		FormattingTuple message = MessageFormatter.arrayFormat(format, args);
		log.debug(message.getMessage(), message.getThrowable());
		if (developerMode)
		{
			chatMessageManager.queue(QueuedMessage.builder()
				.type(ChatMessageType.CONSOLE)
				.value(Text.escapeJagex(PREFIX + message.getMessage()))
				.build());
		}
	}
}
