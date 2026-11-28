package com.varicent.reporting.domain;

import com.varicent.common.query.domain.Literal;

public class LiteralConstraint extends ScalarConstraint {
	private final Literal literal;

	public LiteralConstraint(String name, String column, Literal literal) {
		super(name, column);
		this.literal = literal;
	}

	public Literal getLiteral() {
		return this.literal;
	}
}
