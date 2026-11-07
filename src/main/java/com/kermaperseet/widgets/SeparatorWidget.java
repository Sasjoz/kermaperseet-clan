package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import com.kermaperseet.components.Divider;
import javax.swing.Box;
import javax.swing.JComponent;

class SeparatorWidget implements WidgetRenderer
{
	@Override
	public JComponent render(WidgetSpec block, WidgetContext context)
	{
		if (block.setting("style", "line").equalsIgnoreCase("space"))
		{
			return (JComponent) Box.createVerticalStrut(0);
		}
		return new Divider(context.getColours().getMuted());
	}
}
