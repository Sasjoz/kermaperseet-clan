package com.kermaperseet.widgets;

public interface PageOpener
{
	boolean canOpen(String pageId);

	void open(String pageId);
}
