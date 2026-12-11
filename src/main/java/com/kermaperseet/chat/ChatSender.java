package com.kermaperseet.chat;

import java.awt.Color;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.chat.ChatMessageManager;
import net.runelite.client.config.ChatColorConfig;

@Singleton
public class ChatSender
{
	private final Client client;
	private final ClientThread clientThread;
	private final ChatColorConfig chatColors;
	private final ChatMessageManager chatMessageManager;

	@Inject
	ChatSender(Client client, ClientThread clientThread, ChatColorConfig chatColors, ChatMessageManager chatMessageManager)
	{
		this.client = client;
		this.clientThread = clientThread;
		this.chatColors = chatColors;
		this.chatMessageManager = chatMessageManager;
	}

	public void send(String template, Map<String, List<String>> values)
	{
		clientThread.invoke(() -> chatMessageManager.queue(Messages.message(template, values, highlight())));
	}

	private Color highlight()
	{
		boolean transparent = client.isResized() && client.getVarbitValue(VarbitID.CHATBOX_TRANSPARENCY) != 0;
		return transparent ? chatColors.transparentGameMessageHighlight() : chatColors.opaqueGameMessageHighlight();
	}
}
