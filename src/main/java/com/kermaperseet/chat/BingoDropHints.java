package com.kermaperseet.chat;

import com.kermaperseet.DebugLog;
import com.kermaperseet.KermaperseetConfig;
import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.account.PlayerTracker;
import com.kermaperseet.model.Bingo;
import com.kermaperseet.model.ClanFeed;
import com.kermaperseet.model.ClanInfo;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.NpcLootReceived;
import net.runelite.client.events.PlayerLootReceived;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStack;
import net.runelite.client.plugins.loottracker.LootReceived;
import net.runelite.http.api.loottracker.LootRecordType;

/**
 * Tells the player in their own chat when a drop counts for one of their
 * bingo team's unfinished tiles. It only reads the clan data already loaded;
 * nothing is submitted anywhere.
 */
@Singleton
public class BingoDropHints
{
	private final EventBus eventBus;
	private final ClanFeed clanData;
	private final PlayerTracker playerInfo;
	private final ItemManager itemManager;
	private final ChatSender chatSender;
	private final KermaperseetConfig config;
	private final DebugLog devLog;

	@Inject
	BingoDropHints(EventBus eventBus, ClanFeed clanData, PlayerTracker playerInfo, ItemManager itemManager,
		ChatSender chatSender, KermaperseetConfig config, DebugLog devLog)
	{
		this.eventBus = eventBus;
		this.clanData = clanData;
		this.playerInfo = playerInfo;
		this.itemManager = itemManager;
		this.chatSender = chatSender;
		this.config = config;
		this.devLog = devLog;
	}

	public void start()
	{
		eventBus.register(this);
	}

	public void stop()
	{
		eventBus.unregister(this);
	}

	@Subscribe
	public void onNpcLootReceived(NpcLootReceived event)
	{
		check(event.getItems());
	}

	@Subscribe
	public void onPlayerLootReceived(PlayerLootReceived event)
	{
		check(event.getItems());
	}

	@Subscribe
	public void onLootReceived(LootReceived event)
	{
		// NPC and player loot already arrive through the two events above
		if (event.getType() != LootRecordType.NPC && event.getType() != LootRecordType.PLAYER)
		{
			check(event.getItems());
		}
	}

	private void check(Collection<ItemStack> items)
	{
		if (!config.bingoDropHints() || items == null || items.isEmpty() || !playerInfo.isClanMember())
		{
			return;
		}
		ClanInfo data = clanData.latest();
		Bingo bingo = data == null ? null : data.getBingo();
		if (bingo == null || bingo.getState() != Bingo.State.RUNNING)
		{
			return;
		}
		PlayerSnapshot player = playerInfo.get();
		Bingo.Team team = bingo.teamWithMember(player::isNamed);
		if (team == null)
		{
			return;
		}

		Set<Integer> seen = new LinkedHashSet<>();
		for (ItemStack item : items)
		{
			int id = itemManager.canonicalize(item.getId());
			if (!seen.add(id))
			{
				continue;
			}
			List<Bingo.Tile> tiles = bingo.openTilesFor(team, id);
			if (tiles.isEmpty())
			{
				continue;
			}

			Map<String, List<String>> values = new HashMap<>();
			values.put("item", Messages.one(itemManager.getItemComposition(id).getName()));
			values.put("tiles", new ArrayList<>(tiles.stream().map(BingoDropHints::tileName).collect(Collectors.toList())));
			String template = Messages.template(data, "bingo_drop");
			if (bingo.getSubmit() != null && !bingo.getSubmit().trim().isEmpty())
			{
				template = template + " | Submit: {submit}";
				values.put("submit", Messages.one(bingo.getSubmit().trim()));
			}
			devLog.log("bingo: drop hint, {}", Messages.plain(template, values));
			chatSender.send(template, values);
		}
	}

	static String tileName(Bingo.Tile tile)
	{
		return "tile " + tile.getNum() + (tile.getName() == null || tile.getName().isEmpty() ? "" : " (" + tile.getName() + ")");
	}
}
