package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.components.Card;
import com.kermaperseet.components.Fonts;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.Palette;
import java.awt.BorderLayout;
import javax.swing.JComponent;

class MessageWidget implements WidgetRenderer
{
	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		String text = block.setting("text", null);
		if (text == null)
		{
			return null;
		}

		Palette colours = context.getColours();
		int width = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;

		Card card = new Card(new BorderLayout());
		card.add(LabelUtil.label(text, colours.getValue(), Fonts.body(), width, false), BorderLayout.CENTER);
		return Section.titled(block.setting("title", null), card, colours);
	}
}
