package com.varicent.reporting.domain;

public class LinkParam {
	private String name;
	private String type;
	private String value;

	public LinkParam(String name, String type, String value) {
		this.name = name;
		this.type = type;
		this.value = value;
	}

	public String getName() {
		return this.name;
	}

	public String getValue() {
		return this.value;
	}

	public String getType() {
		return this.type;
	}
}
