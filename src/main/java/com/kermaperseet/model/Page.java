package com.kermaperseet.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class Page
{
	private String id;
	private String title;
	private boolean show = true;
	private String rank;
	private List<WidgetSpec> blocks = new ArrayList<>();
}
