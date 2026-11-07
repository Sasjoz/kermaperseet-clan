package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.components.Card;
import com.kermaperseet.components.Fonts;
import com.kermaperseet.components.IconCaption;
import com.kermaperseet.components.LabelUtil;
import com.kermaperseet.components.Section;
import com.kermaperseet.components.Gaps;
import com.kermaperseet.components.Palette;
import java.awt.BorderLayout;
import javax.swing.JComponent;

class StatWidget implements WidgetRenderer
{
	private static final float VALUE_SIZE = 24f;
	private static final int INNER_WIDTH = LabelUtil.CONTENT_WIDTH - 2 * Gaps.PADDING;

	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		String value = block.setting("value", null);
		if (value == null)
		{
			return null;
		}

		Palette colours = context.getColours();
		Card card = new Card(new BorderLayout());
		card.add(new IconCaption(
			block.setting("label", null),
			null,
			value,
			colours.getValue(),
			Fonts.boldName().deriveFont(VALUE_SIZE),
			INNER_WIDTH,
			colours), BorderLayout.CENTER);
		return Section.titled(block.setting("title", null), card, colours);
	}
}
