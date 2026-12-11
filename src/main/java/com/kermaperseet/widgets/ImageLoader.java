package com.kermaperseet.widgets;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.util.ImageUtil;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.BufferedSource;

@Slf4j
@Singleton
public class ImageLoader
{
	private static final String ALLOWED_HOST = "raw.githubusercontent.com";
	private static final int MAX_BYTES = 256 * 1024;
	private static final int MAX_SIDE = 512;
	private static final int MAX_CACHED = 200;

	private final OkHttpClient okHttpClient;
	private final Set<String> failed = new HashSet<>();
	private final Map<String, BufferedImage> images = bounded();
	private final Map<String, ImageIcon> icons = bounded();
	private final Map<String, List<Waiter>> pending = new HashMap<>();

	@Inject
	ImageLoader(OkHttpClient okHttpClient)
	{
		this.okHttpClient = okHttpClient;
	}

	public JLabel icon(String url, int size)
	{
		return icon(url, size, null);
	}

	/**
	 * Loads the image at url into a label. If it can't be loaded, the label
	 * shows fallback instead, or stays empty when fallback is null.
	 */
	public JLabel icon(String url, int size, Icon fallback)
	{
		JLabel label = emptyLabel(size);
		load(url, image -> label.setIcon(icon(url, image, size)), () ->
		{
			if (fallback != null)
			{
				label.setIcon(fallback);
			}
		});
		return label;
	}

	boolean hasFailed(String url)
	{
		return failed.contains(url);
	}

	/** Lets images that failed to load be tried again. */
	public void retryFailed()
	{
		failed.clear();
	}

	public void clear()
	{
		images.clear();
		icons.clear();
		failed.clear();
		pending.clear();
	}

	static <V> Map<String, V> bounded()
	{
		return new LinkedHashMap<>(16, 0.75f, true)
		{
			@Override
			protected boolean removeEldestEntry(Map.Entry<String, V> eldest)
			{
				return size() > MAX_CACHED;
			}
		};
	}

	static boolean isAllowed(String url)
	{
		HttpUrl httpUrl = url == null ? null : HttpUrl.parse(url);
		return httpUrl != null && httpUrl.isHttps() && ALLOWED_HOST.equals(httpUrl.host());
	}

	static JLabel emptyLabel(int size)
	{
		JLabel label = new JLabel();
		Dimension dimension = new Dimension(size, size);
		label.setPreferredSize(dimension);
		label.setMinimumSize(dimension);
		label.setMaximumSize(dimension);
		return label;
	}

	private ImageIcon icon(String url, BufferedImage image, int size)
	{
		return icons.computeIfAbsent(url + "@" + size, k -> scaled(image, size));
	}

	static BufferedImage trimmed(BufferedImage image)
	{
		int minX = image.getWidth();
		int minY = image.getHeight();
		int maxX = -1;
		int maxY = -1;
		for (int y = 0; y < image.getHeight(); y++)
		{
			for (int x = 0; x < image.getWidth(); x++)
			{
				if ((image.getRGB(x, y) >>> 24) != 0)
				{
					minX = Math.min(minX, x);
					minY = Math.min(minY, y);
					maxX = Math.max(maxX, x);
					maxY = Math.max(maxY, y);
				}
			}
		}
		return maxX < 0 ? image : image.getSubimage(minX, minY, maxX - minX + 1, maxY - minY + 1);
	}

	static ImageIcon scaled(BufferedImage image, int size)
	{
		return new ImageIcon(ImageUtil.resizeCanvas(ImageUtil.resizeImage(image, size, size, true), size, size));
	}

	private void load(String url, Consumer<BufferedImage> onLoad, Runnable onFail)
	{
		BufferedImage cached = url == null ? null : images.get(url);
		if (cached != null)
		{
			onLoad.accept(cached);
			return;
		}

		List<Waiter> waiting = url == null ? null : pending.get(url);
		if (waiting != null)
		{
			waiting.add(new Waiter(onLoad, onFail));
			return;
		}

		if (url == null || failed.contains(url))
		{
			onFail.run();
			return;
		}
		if (!isAllowed(url))
		{
			log.debug("Image skipped, not an allowed address: {}", url);
			failed.add(url);
			onFail.run();
			return;
		}
		HttpUrl httpUrl = HttpUrl.get(url);

		waiting = new ArrayList<>();
		waiting.add(new Waiter(onLoad, onFail));
		pending.put(url, waiting);

		okHttpClient.newCall(new Request.Builder().url(httpUrl).build()).enqueue(new Callback()
		{
			@Override
			public void onFailure(Call call, IOException e)
			{
				log.debug("Failed to load image {}", url, e);
				SwingUtilities.invokeLater(() ->
				{
					List<Waiter> callbacks = pending.remove(url);
					failed.add(url);
					if (callbacks != null)
					{
						callbacks.forEach(waiter -> waiter.onFail.run());
					}
				});
			}

			@Override
			public void onResponse(Call call, Response response)
			{
				BufferedImage image = null;
				try (ResponseBody body = response.body())
				{
					if (response.isSuccessful() && body != null)
					{
						image = read(body, url);
					}
				}
				catch (IOException e)
				{
					log.debug("Failed to read image {}", url, e);
				}

				if (image == null)
				{
					log.debug("No image at {} ({})", url, response.code());
				}

				BufferedImage loaded = image;
				SwingUtilities.invokeLater(() ->
				{
					List<Waiter> callbacks = pending.remove(url);
					if (callbacks == null)
					{
						return;
					}
					if (loaded != null)
					{
						images.put(url, loaded);
						callbacks.forEach(waiter -> waiter.onLoad.accept(loaded));
					}
					else
					{
						failed.add(url);
						callbacks.forEach(waiter -> waiter.onFail.run());
					}
				});
			}
		});
	}

	private static BufferedImage read(ResponseBody body, String url) throws IOException
	{
		BufferedSource source = body.source();
		if (body.contentLength() > MAX_BYTES || source.request(MAX_BYTES + 1L))
		{
			log.debug("Image skipped, over {} bytes: {}", MAX_BYTES, url);
			return null;
		}
		byte[] bytes = source.buffer().readByteArray();

		synchronized (ImageIO.class)
		{
			// avoid ImageIO disk cache
			try (ImageInputStream input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes)))
			{
				Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
				if (!readers.hasNext())
				{
					return null;
				}

				ImageReader reader = readers.next();
				try
				{
					reader.setInput(input, true, true);
					int width = reader.getWidth(0);
					int height = reader.getHeight(0);
					if (width > MAX_SIDE || height > MAX_SIDE)
					{
						log.debug("Image skipped, {}x{} is over {} px a side: {}", width, height, MAX_SIDE, url);
						return null;
					}
					return reader.read(0);
				}
				finally
				{
					reader.dispose();
				}
			}
		}
	}

	private static class Waiter
	{
		final Consumer<BufferedImage> onLoad;
		final Runnable onFail;

		Waiter(Consumer<BufferedImage> onLoad, Runnable onFail)
		{
			this.onLoad = onLoad;
			this.onFail = onFail;
		}
	}
}
