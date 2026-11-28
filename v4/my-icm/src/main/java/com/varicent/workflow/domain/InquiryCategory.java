package com.varicent.workflow.domain;

public class InquiryCategory {
	private final int id;
	private final String name;

	public InquiryCategory(int id, String name) {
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
