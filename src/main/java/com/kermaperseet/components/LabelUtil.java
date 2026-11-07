package com.kermaperseet.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.util.Collections;
import java.util.Locale;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

public final class LabelUtil
{
	public static final int CONTENT_WIDTH = PluginPanel.PANEL_WIDTH - 20;
	public static final int NAME_LINES = 2;
	private static final int MAX_MEASURED = 2000;

	private LabelUtil()
	{
	}

	public static JLabel plain(String text, Color colour, Font font)
	{
		return plain(text, colour, font, SwingConstants.LEADING);
	}

	public static JLabel plain(String text, Color colour, Font font, int alignment)
	{
		JLabel label = new JLabel();
		noHtml(label);
		label.setForeground(colour);
		label.setFont(font);
		label.setHorizontalAlignment(alignment);
		label.setText(text == null ? "" : text);
		return label;
	}

	public static void noHtml(JLabel label)
	{
		label.putClientProperty("html.disable", Boolean.TRUE);
	}

	public static void tooltip(JComponent component, String text)
	{
		component.setToolTipText(tooltipText(text));
	}

	public static String tooltipText(String text)
	{
		return text == null || text.trim().isEmpty() ? null : "<html>" + escape(text) + "</html>";
	}

	public static JLabel label(String text, Color colour, Font font, int width, boolean centred)
	{
		JLabel label = new JLabel();
		label.setForeground(colour);
		label.setFont(font);
		label.setHorizontalAlignment(centred ? SwingConstants.CENTER : SwingConstants.LEFT);
		setText(label, text, width, centred);
		return label;
	}

	public static JLabel clamped(String fullText, Color colour, Font font, int width, boolean centred, int maxLines)
	{
		String text = fullText.length() > MAX_MEASURED ? fullText.substring(0, MAX_MEASURED) : fullText;
		JLabel label = label(String.join("\n", Collections.nCopies(maxLines, "X")), colour, font, width, centred);
		int maxHeight = label.getPreferredSize().height;
		setText(label, text, width, centred);
		if (label.getPreferredSize().height <= maxHeight)
		{
			return label;
		}

		int low = 0;
		int high = text.length();
		while (low < high)
		{
			int mid = (low + high + 1) / 2;
			setText(label, shortened(text, mid), width, centred);
			if (label.getPreferredSize().height <= maxHeight)
			{
				low = mid;
			}
			else
			{
				high = mid - 1;
			}
		}
		setText(label, shortened(text, low), width, centred);
		tooltip(label, text);
		return label;
	}

	public static String number(long value)
	{
		return String.format(Locale.ENGLISH, "%,d", value);
	}

	public static String decimal(double value)
	{
		String text = String.format(Locale.ENGLISH, "%,.1f", value);
		return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
	}

	public static String compact(long value)
	{
		if (Math.abs(value) >= 1_000_000)
		{
			return decimal(value / 1_000_000.0) + "M";
		}
		return Math.abs(value) >= 1_000 ? decimal(value / 1_000.0) + "k" : number(value);
	}

	public static String fraction(long amount, long needed, String unit)
	{
		return withUnit(bareAmount(amount, unit) + " / " + bareAmount(needed, unit), unit);
	}

	public static String amount(long amount, String unit)
	{
		return withUnit(bareAmount(amount, unit), unit);
	}

	public static String score(double value, String type)
	{
		if ("skill".equalsIgnoreCase(type))
		{
			return number(Math.round(value)) + " xp";
		}
		if ("boss".equalsIgnoreCase(type))
		{
			return number(Math.round(value)) + (Math.round(value) == 1 ? " kill" : " kills");
		}
		return isHours(type) ? decimal(value) + " " + type.toUpperCase() : number(Math.round(value));
	}

	public static String gain(double value, String type)
	{
		return isHours(type) ? decimal(value) : number(Math.round(value));
	}

	public static String brief(double value, String type)
	{
		return isHours(type) ? decimal(value) : compact(Math.round(value));
	}

	public static String unit(double value, String type)
	{
		if ("skill".equalsIgnoreCase(type))
		{
			return " xp";
		}
		if ("boss".equalsIgnoreCase(type))
		{
			return Math.round(value) == 1 ? " kill" : " kills";
		}
		return isHours(type) ? " " + type.toUpperCase() : "";
	}

	public static boolean isHours(String type)
	{
		return "ehp".equalsIgnoreCase(type) || "ehb".equalsIgnoreCase(type);
	}

	public static String ordinal(int number)
	{
		int lastTwo = number % 100;
		int last = number % 10;
		String suffix = lastTwo >= 11 && lastTwo <= 13 ? "th" : last == 1 ? "st" : last == 2 ? "nd" : last == 3 ? "rd" : "th";
		return number + suffix;
	}

	private static String bareAmount(long amount, String unit)
	{
		return "xp".equalsIgnoreCase(unit) ? compact(amount) : number(amount);
	}

	private static String withUnit(String text, String unit)
	{
		return unit == null || unit.trim().isEmpty() ? text : text + " " + unit.trim();
	}

	private static String shortened(String text, int length)
	{
		return text.substring(0, length).trim() + "...";
	}

	public static void styleTime(JLabel label, boolean endingSoon, Palette colours)
	{
		label.setForeground(endingSoon ? Palette.ENDING_SOON : colours.getMuted());
		label.setFont(endingSoon ? Fonts.smallBold() : FontManager.getRunescapeSmallFont());
	}

	public static void setText(JLabel label, String text, int width, boolean centred)
	{
		label.setText(html(text, centred));
		View view = (View) label.getClientProperty(BasicHTML.propertyKey);
		view.setSize(width, 0);
		Insets insets = label.getInsets();
		label.setPreferredSize(new Dimension(
			width + insets.left + insets.right,
			(int) Math.ceil(view.getPreferredSpan(View.Y_AXIS)) + insets.top + insets.bottom));
	}

	private static String escape(String text)
	{
		return text
			.replace("&", "&amp;")
			.replace("<", "&lt;")
			.replace(">", "&gt;")
			.replace("\r\n", "\n")
			.replace("\n", "<br>");
	}

	private static String html(String text, boolean centred)
	{
		String body = escape(text);
		if (centred)
		{
			body = "<div style='text-align:center'>" + body + "</div>";
		}
		return "<html>" + body + "</html>";
	}
}
