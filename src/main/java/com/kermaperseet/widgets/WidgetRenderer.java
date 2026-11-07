package com.kermaperseet.widgets;

import com.kermaperseet.model.WidgetSpec;
import javax.swing.JComponent;

interface WidgetRenderer
{
	JComponent render(WidgetSpec block, WidgetContext context);
}
