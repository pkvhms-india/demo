package com.varicent.reporting.dao.jdbc;

import com.varicent.common.query.domain.Literal;
import com.varicent.reporting.domain.Scope;

public class StaticScalarFill implements IAction, IConcertMetricAction {
	public static final String XmlNodeName = "StaticScalarFill";
	private final String name;
	private final Literal value;

	public StaticScalarFill(String name, Literal value) {
		this.name = name;
		this.value = value;
	}

	@Override
	public void execute(Scope scope) {
		scope.add(this.name, this.value);
	}

	@Override
	public boolean execute(Scope scope, String sourceName) {
		this.execute(scope);
		return this.name.equals(sourceName);
	}
}
