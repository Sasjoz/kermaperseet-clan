package com.kermaperseet;

import com.kermaperseet.widgets.BingoView;
import com.kermaperseet.widgets.WidgetContext;
import com.kermaperseet.widgets.WidgetFactory;
import com.kermaperseet.widgets.MetricIcons;
import com.kermaperseet.widgets.PageOpener;
import com.kermaperseet.widgets.TimeFormat;
import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.model.ClanInfo;
import com.kermaperseet.model.ClanFeed;
import com.kermaperseet.model.Page;
import com.kermaperseet.account.PlayerTracker;
import com.kermaperseet.account.PlayerSnapshot;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.Notice;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.Palette;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.NavBar;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.DynamicGridLayout;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

class ClanPanel extends PluginPanel implements PageOpener
{
	private static final int SUPPORTED_VERSION = 1;
	private static final Duration COUNTDOWN_INTERVAL = Duration.ofMinutes(1);
	private static final Duration REFRESH_INTERVAL = Duration.ofMinutes(10);
	private static final String NOT_MEMBER = "Log in on an account in the " + PlayerTracker.CLAN_NAME
		+ " clan to see the clan panel.";
	private static final String NOT_ENABLED = "Turn on \"Load clan data\" in the plugin settings to see the clan panel."
		+ " It loads the clan's events and competitions from the clan's Google Apps Script.";

	private final ClanFeed client;
	private final WidgetFactory blocks;
	private final MetricIcons icons;
	private final DebugLog devLog;
	private final BingoView bingoView;
	private final PlayerTracker playerInfo;
	private final SavedState saved;
	private String lockedMessage = NOT_MEMBER;
	private final NavBar topBar = new NavBar(this::showPage, () -> refresh(false, true, "button"));
	private final Notice notice = new Notice();
	private final Notice.Line errorLine = notice.addLine();
	private final Notice.Line lastUpdatedLine = notice.addLine();
	private final Notice.Line versionLine = notice.addLine();
	private final JPanel content = new JPanel();
	private final JScrollPane scrollPane;
	private final Timer countdownTimer = new Timer((int) COUNTDOWN_INTERVAL.toMillis(), e -> updateLive());
	private final Timer refreshTimer = new Timer((int) REFRESH_INTERVAL.toMillis(), e -> refresh(true, false, "timer"));

	private ClanInfo data;
	private Instant loadedAt;
	private Instant updatedAt;
	private boolean loading;
	private boolean active;
	private String shownPageId;
	private List<Runnable> liveUpdates = new ArrayList<>();

	@Inject
	ClanPanel(ClanFeed client, WidgetFactory blocks, MetricIcons icons, DebugLog devLog, PlayerTracker playerInfo, SavedState saved)
	{
		super(false);
		this.saved = saved;
		this.client = client;
		this.blocks = blocks;
		this.icons = icons;
		this.devLog = devLog;
		this.bingoView = new BingoView(devLog);
		this.playerInfo = playerInfo;

		setLayout(new BorderLayout(0, 10));
		setBorder(new EmptyBorder(10, 10, 10, 10));
		setBackground(Palette.BACKGROUND);

		JPanel top = new JPanel(new BorderLayout(0, 10));
		top.setBackground(Palette.BACKGROUND);
		top.add(topBar, BorderLayout.NORTH);
		top.add(notice, BorderLayout.CENTER);

		content.setLayout(new DynamicGridLayout(0, 1, 0, Gaps.BLOCK_GAP));
		content.setBackground(Palette.BACKGROUND);

		JPanel contentWrapper = new WidthTrackingPanel();
		contentWrapper.setBackground(Palette.BACKGROUND);
		contentWrapper.add(content, BorderLayout.NORTH);

		scrollPane = new JScrollPane(contentWrapper);
		scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scrollPane.setBorder(null);

		add(top, BorderLayout.NORTH);
		add(scrollPane, BorderLayout.CENTER);
		showMessage(NOT_MEMBER);
	}

	@Override
	public void onActivate()
	{
		active = true;
		if (!client.isAllowed())
		{
			showMessage(lockedMessage);
		}
		else if (data == null)
		{
			client.loadSaved((saved, savedAt) -> SwingUtilities.invokeLater(() -> showSaved(saved, savedAt)));
			refresh(false, false, "first open");
		}
		else if (loadedAt == null || Instant.now().isAfter(loadedAt.plus(REFRESH_INTERVAL)))
		{
			refresh(true, false, "open, data is old");
		}
		else
		{
			updateLive();
		}

		countdownTimer.restart();
		refreshTimer.restart();
	}

	@Override
	public void onDeactivate()
	{
		active = false;
		stopUpdates();
	}

	void accessChanged(boolean member, boolean allowed)
	{
		lockedMessage = member ? NOT_ENABLED : NOT_MEMBER;
		if (allowed)
		{
			devLog.log("panel: clan member, showing the panel");
			if (active)
			{
				onActivate();
			}
			return;
		}

		devLog.log("panel: {}, hiding the panel", member ? "clan data turned off" : "not a clan member");
		data = null;
		loadedAt = null;
		updatedAt = null;
		loading = false;
		stopUpdates();
		topBar.setLoading(false);
		topBar.setPages(new ArrayList<>(), null, Palette.from(null));
		errorLine.clear();
		lastUpdatedLine.clear();
		versionLine.clear();
		showMessage(lockedMessage);
	}

	void stopUpdates()
	{
		countdownTimer.stop();
		refreshTimer.stop();
	}

	private void refresh(boolean quiet, boolean manual, String reason)
	{
		if (!client.isAllowed())
		{
			devLog.log("refresh: {} skipped, not a clan member", reason);
			return;
		}
		if (loading)
		{
			devLog.log("refresh: {} skipped, already loading", reason);
			return;
		}
		if (!client.mayLoad(manual))
		{
			devLog.log("refresh: {} skipped, loaded recently or waiting after a failure", reason);
			Instant elsewhere = client.loadedAt();
			if (elsewhere != null && (loadedAt == null || elsewhere.isAfter(loadedAt)) && client.latest() != null)
			{
				show(client.latest(), elsewhere);
			}
			return;
		}

		devLog.log("refresh: {}{}", reason, quiet ? " (quiet)" : "");
		if (manual)
		{
			icons.retryFailed();
		}
		loading = true;
		if (!quiet)
		{
			topBar.setLoading(true);
		}

		client.fetch(
			data -> SwingUtilities.invokeLater(() -> show(data, client.loadedAt())),
			e ->
			{
				devLog.log("load: failed, {}", e.getMessage(), e);
				SwingUtilities.invokeLater(() ->
				{
					if (!client.isAllowed())
					{
						return;
					}
					loading = false;
					topBar.setLoading(false);
					if (!quiet)
					{
						errorLine.setMessage("Couldn't load the clan panel. Press the refresh button to try again.", ColorScheme.PROGRESS_ERROR_COLOR);
					}
					showLastUpdated();
				});
			});
	}

	private void show(ClanInfo data, Instant at)
	{
		if (!client.isAllowed())
		{
			return;
		}
		loading = false;
		topBar.setLoading(false);
		devLog.log("load: {} pages", data.getPages().size());
		loadedAt = at;
		updatedAt = loadedAt;
		errorLine.clear();
		lastUpdatedLine.clear();
		display(data);
	}

	private void showSaved(ClanInfo data, Instant savedAt)
	{
		if (data == null || this.data != null || !client.isAllowed())
		{
			return;
		}

		devLog.log("load: showing saved copy from {}", savedAt);
		updatedAt = savedAt;
		display(data);
		if (!loading)
		{
			showLastUpdated();
		}
	}

	private void showLastUpdated()
	{
		if (data == null)
		{
			return;
		}

		lastUpdatedLine.setMessage("Last updated " + TimeFormat.time(updatedAt), Palette.from(data.getTheme()).getMuted());
	}

	private void display(ClanInfo data)
	{
		this.data = data;
		if (data.getVersion() > SUPPORTED_VERSION)
		{
			versionLine.setMessage("A newer plugin version is available", Palette.from(data.getTheme()).getMuted());
		}
		else
		{
			versionLine.clear();
		}

		Page previous = topBar.getSelected();
		String previousId = previous == null ? null : previous.getId();
		PlayerSnapshot player = playerInfo.get();
		bingoView.update(data.getBingo(), player);
		data.getPages().stream()
			.filter(page -> page.isShow() && !player.hasRank(page.getRank()))
			.forEach(page -> devLog.log("pages: {} hidden, needs rank {}", page.getId(), page.getRank()));
		List<Page> pages = data.getPages().stream()
			.filter(this::isVisible)
			.collect(Collectors.toList());
		Page selected = pages.stream()
			.filter(page -> Objects.equals(page.getId(), previousId))
			.findFirst()
			.orElse(pages.isEmpty() ? null : pages.get(0));
		topBar.setPages(pages, selected, Palette.from(data.getTheme()));

		if (selected == null)
		{
			showMessage("No pages to show");
		}
		else
		{
			showPage(selected);
		}
	}

	void redraw()
	{
		if (data != null)
		{
			showPage(topBar.getSelected());
			if (lastUpdatedLine.isVisible())
			{
				showLastUpdated();
			}
		}
	}

	void playerChanged()
	{
		if (data != null)
		{
			display(data);
		}
	}

	private void updateLive()
	{
		liveUpdates.forEach(Runnable::run);
	}

	private void showPage(Page page)
	{
		if (page == null)
		{
			return;
		}

		Palette colours = Palette.from(data.getTheme());
		topBar.setShown(page);

		liveUpdates = new ArrayList<>();
		bingoView.clearListeners();
		WidgetContext context = new WidgetContext(data, colours, icons, this, playerInfo.get(), devLog, bingoView, liveUpdates, saved);

		content.removeAll();
		for (WidgetSpec block : page.getBlocks())
		{
			JComponent component = blocks.render(block, context);
			if (component != null)
			{
				collapsible(page, component);
				content.add(component);
			}
		}
		content.revalidate();
		content.repaint();

		if (!Objects.equals(page.getId(), shownPageId))
		{
			shownPageId = page.getId();
			scrollPane.getVerticalScrollBar().setValue(0);
		}
	}

	private void collapsible(Page page, JComponent component)
	{
		if (!(component instanceof Section) || ((Section) component).getHeader() == null)
		{
			return;
		}
		Section section = (Section) component;
		String key = page.getId() + "|" + section.getHeader().getName();
		section.makeCollapsible(saved.contains(SavedState.COLLAPSED, key), Palette.from(data.getTheme()).getMuted(), collapsed ->
		{
			if (collapsed != saved.contains(SavedState.COLLAPSED, key))
			{
				saved.toggle(SavedState.COLLAPSED, key);
			}
		});
	}

	@Override
	public boolean canOpen(String pageId)
	{
		return findPage(pageId) != null;
	}

	@Override
	public void open(String pageId)
	{
		Page page = findPage(pageId);
		if (page != null)
		{
			topBar.select(page);
		}
	}

	private Page findPage(String pageId)
	{
		if (data == null || pageId == null)
		{
			return null;
		}
		return data.getPages().stream()
			.filter(page -> pageId.equals(page.getId()) && isVisible(page))
			.findFirst()
			.orElse(null);
	}

	private boolean isVisible(Page page)
	{
		return page.isShow() && playerInfo.get().hasRank(page.getRank());
	}

	private void showMessage(String message)
	{
		liveUpdates = new ArrayList<>();
		bingoView.clearListeners();
		shownPageId = null;
		topBar.setShown(null);
		content.removeAll();
		content.add(LabelUtil.label(message, Color.WHITE, FontManager.getRunescapeFont(), LabelUtil.CONTENT_WIDTH, false));
		content.revalidate();
		content.repaint();
	}

	private static class WidthTrackingPanel extends JPanel implements Scrollable
	{
		WidthTrackingPanel()
		{
			super(new BorderLayout());
		}

		@Override
		public Dimension getPreferredScrollableViewportSize()
		{
			return getPreferredSize();
		}

		@Override
		public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction)
		{
			return 16;
		}

		@Override
		public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction)
		{
			return visibleRect.height;
		}

		@Override
		public boolean getScrollableTracksViewportWidth()
		{
			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight()
		{
			return false;
		}
	}
}
