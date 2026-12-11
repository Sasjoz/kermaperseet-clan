package com.kermaperseet.widgets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import java.awt.image.BufferedImage;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JLabel;
import okhttp3.OkHttpClient;
import org.junit.Test;

public class MetricIconsTest
{
	@Test
	public void normalizeKeepsPlainNames()
	{
		assertEquals("zalcano", MetricIcons.normalize("zalcano"));
		assertEquals("corporeal_beast", MetricIcons.normalize("corporeal_beast"));
	}

	@Test
	public void normalizeFixesTypedNames()
	{
		assertEquals("zalcano", MetricIcons.normalize(" Zalcano "));
		assertEquals("corporeal_beast", MetricIcons.normalize("Corporeal Beast"));
		assertEquals("vetion", MetricIcons.normalize("Vet'ion"));
		assertEquals("tztok_jad", MetricIcons.normalize("TzTok-Jad"));
	}

	@Test
	public void normalizeBlankIsNull()
	{
		assertNull(MetricIcons.normalize(null));
		assertNull(MetricIcons.normalize("   "));
	}

	@Test
	public void missingImageShowsFallback()
	{
		ImageLoader loader = new ImageLoader(new OkHttpClient());
		Icon fallback = new ImageIcon(new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB));

		assertSame(fallback, loader.icon(null, 20, fallback).getIcon());
		assertSame(fallback, loader.icon("http://example.com/a.png", 20, fallback).getIcon());
		// a second request for a known-bad address falls back too
		assertSame(fallback, loader.icon("http://example.com/a.png", 20, fallback).getIcon());
	}

	@Test
	public void noFallbackLeavesLabelEmpty()
	{
		ImageLoader loader = new ImageLoader(new OkHttpClient());
		JLabel label = loader.icon(null, 20);
		assertNull(label.getIcon());
	}
}
