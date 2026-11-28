package com.varicent.workflow.domain;

public class DefaultInquiryCategory {
	private final int id;
	private final String key;

	public DefaultInquiryCategory(int id, String key) {
		this.id = id;
		this.key = key;
	}

	public int getId() {
		return this.id;
	}

	public String getKey() {
		return this.key;
	}
}
