package com.kermaperseet.widgets;

import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.api.Skill;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SkillIconManager;
import net.runelite.client.util.AsyncBufferedImage;

@Singleton
public class MetricIcons
{
	private static final String ICON_BASE = "https://raw.githubusercontent.com/wise-old-man/wise-old-man/master/app/public/img/metrics/";

	private static final Pattern METRIC_NAME = Pattern.compile("[a-z0-9_]+");

	private final SkillIconManager skillIcons;
	private final ItemManager itemManager;
	private final ImageLoader images;
	private final Map<String, ImageIcon> scaledSkills = ImageLoader.bounded();
	private final Map<String, ImageIcon> scaledItems = ImageLoader.bounded();

	@Inject
	MetricIcons(SkillIconManager skillIcons, ItemManager itemManager, ImageLoader images)
	{
		this.skillIcons = skillIcons;
		this.itemManager = itemManager;
		this.images = images;
	}

	/** Lets icons that failed to download be tried again on the next render. */
	public void retryFailed()
	{
		images.retryFailed();
	}

	public void clear()
	{
		scaledSkills.clear();
		scaledItems.clear();
		images.clear();
	}

	public JLabel metric(String metric, int size)
	{
		return metric(metric, size, null);
	}

	/**
	 * Icon for a skill or Wise Old Man metric. Shows fallback when there is no
	 * icon for the metric, or leaves the label empty when fallback is null.
	 */
	public JLabel metric(String metric, int size, Icon fallback)
	{
		metric = normalize(metric);
		Skill skill = skill(metric);
		if (skill != null)
		{
			ImageIcon icon = scaledSkills.computeIfAbsent(skill.name() + "@" + size,
				k -> ImageLoader.scaled(skillIcons.getSkillImage(skill), size));
			return new JLabel(icon);
		}
		// plain metric names only, no paths
		boolean plain = metric != null && METRIC_NAME.matcher(metric).matches();
		return images.icon(plain ? ICON_BASE + metric + ".png" : null, size, fallback);
	}

	/**
	 * Turns names like "Corporeal Beast" or "Vet'ion" into Wise Old Man
	 * metric names ("corporeal_beast", "vetion"). Returns null for blank input.
	 */
	static String normalize(String metric)
	{
		if (metric == null)
		{
			return null;
		}
		String name = metric.trim().toLowerCase(Locale.ENGLISH)
			.replace("'", "")
			.replaceAll("[\\s-]+", "_");
		return name.isEmpty() ? null : name;
	}

	public JLabel item(int itemId, int size)
	{
		JLabel label = ImageLoader.emptyLabel(size);
		loadItem(itemId, size, label::setIcon);
		return label;
	}

	public void loadItem(int itemId, int size, Consumer<ImageIcon> onLoad)
	{
		if (itemId <= 0)
		{
			return;
		}

		String key = itemId + "@" + size;
		ImageIcon cached = scaledItems.get(key);
		if (cached != null)
		{
			onLoad.accept(cached);
			return;
		}

		AsyncBufferedImage image = itemManager.getImage(itemId);
		image.onLoaded(() -> SwingUtilities.invokeLater(() ->
			onLoad.accept(scaledItems.computeIfAbsent(key, k -> ImageLoader.scaled(ImageLoader.trimmed(image), size)))));
	}

	private static Skill skill(String metric)
	{
		if (metric == null)
		{
			return null;
		}

		String name = metric.trim().toUpperCase();
		if (name.equals("OVERALL"))
		{
			return null;
		}
		if (name.equals("RUNECRAFTING"))
		{
			return Skill.RUNECRAFT;
		}

		for (Skill skill : Skill.values())
		{
			if (skill.name().equals(name))
			{
				return skill;
			}
		}
		return null;
	}
}
