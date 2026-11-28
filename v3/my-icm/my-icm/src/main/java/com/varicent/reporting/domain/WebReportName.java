package com.varicent.reporting.domain;

public class WebReportName {
	private final int id;
	private final String name;

	public WebReportName(int id, String name) {
		this.id = id;
		this.name = name;
	}

	public int getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	@Override
	public String toString() {
		return this.name;
	}
}
