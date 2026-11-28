package com.varicent.reporting.domain;

public class ScopeConstraint extends ScalarConstraint {
	private final String scopeValue;

	public ScopeConstraint(String name, String column, String scopeValue) {
		super(name, column);
		this.scopeValue = scopeValue;
	}

	public String getScopeValue() {
		return this.scopeValue;
	}
}
