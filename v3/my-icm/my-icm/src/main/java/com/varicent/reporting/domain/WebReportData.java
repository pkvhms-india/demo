package com.varicent.reporting.domain;

public class WebReportData {
	private final String xml;

	public static WebReportData empty() {
		return null;
	}

	public WebReportData(String xml) {
		this.xml = xml;
	}

	public String getXml() {
		return this.xml;
	}
}
