package com.kermaperseet.model;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;

@Data
public class WidgetSpec
{
	private String type;
	private Map<String, String> settings = new HashMap<>();
	private List<List<String>> rows;

	public String setting(String key, String fallback)
	{
		String value = settings == null ? null : settings.get(key);
		return value == null || value.trim().isEmpty() ? fallback : value.trim();
	}

	public boolean booleanSetting(String key, boolean fallback)
	{
		String value = setting(key, "");
		return "true".equalsIgnoreCase(value) || (!"false".equalsIgnoreCase(value) && fallback);
	}

	public int intSetting(String key, int fallback)
	{
		try
		{
			return Integer.parseInt(setting(key, ""));
		}
		catch (NumberFormatException e)
		{
			return fallback;
		}
	}
}
