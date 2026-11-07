package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.components.SectionHeader;
import com.kermaperseet.components.Palette;
import javax.swing.JComponent;

class HeadingWidget implements WidgetRenderer
{
	private static final float[] SIZES = {16f, 20f, 24f};

	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		String text = block.setting("text", null);
		if (text == null)
		{
			return null;
		}

		Palette colours = context.getColours();
		return SectionHeader.pageTitle(text, colours.resolve(block.setting("colour", null), colours.getAccent()), size(block));
	}

	static float size(WidgetSpec block)
	{
		return SIZES[Math.max(1, Math.min(3, block.intSetting("size", 2))) - 1];
	}
}
