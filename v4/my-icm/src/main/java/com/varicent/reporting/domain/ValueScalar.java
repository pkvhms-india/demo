package com.varicent.reporting.domain;

public class ValueScalar {
	private final String name;
	private final String table;
	private final String valueColumn;
	private final String type;
	private final ScalarConstraint[] constraints;

	public ValueScalar(String name, String table, String valueColumn, String type, ScalarConstraint[] constraints) {
		this.name = name;
		this.table = table;
		this.valueColumn = valueColumn;
		this.type = type;
		this.constraints = constraints;
	}

	public String getName() {
		return this.name;
	}

	public String getTable() {
		return this.table;
	}

	public String getValueColumn() {
		return this.valueColumn;
	}

	public String getType() {
		return this.type;
	}

	public ScalarConstraint[] getConstraints() {
		return this.constraints;
	}
}
