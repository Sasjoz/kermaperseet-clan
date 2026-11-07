package com.kermaperseet.components;

import java.awt.GridBagLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;

public class Centred extends JPanel
{
	public Centred(JComponent component)
	{
		super(new GridBagLayout());
		setOpaque(false);
		add(component);
	}
}
