package com.kermaperseet.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class Competition
{
	private static final String WOM_PAGE = "https://wiseoldman.net/competitions/";

	private String type;
	private String name;
	private String metric;
	private long womId;
	private String startsAt;
	private String endsAt;
	private String colour;
	private List<Standing> standings = new ArrayList<>();
	private String standingsAt;

	public String womPage()
	{
		return WOM_PAGE + womId;
	}
}
