package com.varicent.reporting.dao.jdbc;

import java.math.BigDecimal;
import java.util.Date;

import org.springframework.util.Assert;

import com.varicent.common.query.domain.Literal;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.reporting.domain.Scope;

public class ParameterFill implements IAction {
	public static final String XmlNodeName = "ParameterFill";
	private final String name;
	private final Literal value;

	public ParameterFill(String name, Literal value) {
		this.name = name;
		this.value = value;
	}

	@Override
	public void execute(Scope scope) throws ReportOverLimitException {
		if (!scope.containsSource(this.name)) {
			switch (this.value.getType()) {
			case DECIMAL:
				scope.add(this.name, (BigDecimal) this.value.getValue());
				break;
			case STRING:
				scope.add(this.name, (String) this.value.getValue());
				break;
			case DATE:
				scope.add(this.name, (Date) this.value.getValue());
				break;
			default:
				Assert.state(false);
			}

		}
	}
}
