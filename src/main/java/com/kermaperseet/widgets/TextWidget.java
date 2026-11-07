package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.components.Fonts;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.Pill;
import com.kermaperseet.components.Palette;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.JComponent;
import javax.swing.JPanel;
import net.runelite.client.ui.FontManager;

class TextWidget implements WidgetRenderer
{
	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		String text = block.setting("text", null);
		if (text == null)
		{
			return null;
		}

		String style = block.setting("style", "").toLowerCase();
		boolean signoff = style.contains("signoff");
		boolean muted = signoff || style.contains("muted");
		boolean italic = signoff || style.contains("italic");
		boolean centred = signoff || !"left".equalsIgnoreCase(block.setting("align", "center"));

		Font font = signoff ? FontManager.getRunescapeSmallFont()
			: style.contains("bold") ? FontManager.getRunescapeBoldFont()
			: Fonts.body();
		if (italic)
		{
			font = font.deriveFont(font.getStyle() | Font.ITALIC);
		}

		Palette colours = context.getColours();
		Color colour = muted ? colours.getMuted() : colours.getValue();
		if (style.contains("pill"))
		{
			JPanel row = new JPanel(new FlowLayout(centred ? FlowLayout.CENTER : FlowLayout.LEFT, 0, 0));
			row.setOpaque(false);
			row.add(new Pill(text, colour, context.mutedGlyph(block.setting("icon", null), Pill.ICON_SIZE)));
			return row;
		}
		return LabelUtil.label(text, colour, font, LabelUtil.CONTENT_WIDTH, centred);
	}
}
