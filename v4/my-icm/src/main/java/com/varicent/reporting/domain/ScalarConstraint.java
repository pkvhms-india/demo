package com.varicent.reporting.domain;

public abstract class ScalarConstraint {
	private final String type;
	private final String column;

	public ScalarConstraint(String type, String column) {
		this.type = type;
		this.column = column;
	}

	public String getType() {
		return this.type;
	}

	public String getColumn() {
		return this.column;
	}
}
