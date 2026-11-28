package com.varicent.reporting.domain;

import java.util.Date;

public class PulseSetting {
	private String SettingID;
	private String TimeID;
	private String CalendarLevel;
	private String HierarchyTable;
	private Date CalendarStartDate;
	private Date CalendarEndDate;

	public PulseSetting(String settingID, String timeID, String calendarLevel, Date startDate, Date endDate) {
		this.SettingID = settingID;
		this.TimeID = timeID;
		this.CalendarStartDate = startDate;
		this.CalendarEndDate = endDate;
		this.CalendarLevel = calendarLevel;
	}

	public String getSettingID() {
		return this.SettingID;
	}

	public String getTimeID() {
		return this.TimeID;
	}

	public String getCalendarLevel() {
		return this.CalendarLevel;
	}

	public String getHierarchyTable() {
		return this.HierarchyTable;
	}

	public Date getCalendarStartDate() {
		return this.CalendarStartDate;
	}

	public Date getCalendarEndDate() {
		return this.CalendarEndDate;
	}
}
