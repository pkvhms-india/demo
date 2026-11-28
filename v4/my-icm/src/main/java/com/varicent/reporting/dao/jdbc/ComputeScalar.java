package com.varicent.reporting.dao.jdbc;

import java.math.BigDecimal;

import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.math.expressions.ExpressionEvaluator;
import com.varicent.reporting.domain.Scope;

public class ComputeScalar implements IAction, IConcertMetricAction {
	public static final String XmlNodeName = "ComputeScalar";
	private final String name;
	private final ExpressionEvaluator expr;

	public ComputeScalar(String name, ExpressionEvaluator expr) {
		this.name = name;
		this.expr = expr;
	}

	public String getName() {
		return this.name;
	}

	@Override
	public void execute(Scope scope) throws ReportOverLimitException {
		boolean hasParam = false;
		int i = 0;

		for (int n = this.expr.getVariables().size(); i < n; ++i) {
			String variable = this.expr.getVariables().get(i);
			BigDecimal value = new BigDecimal(0);
			if (!scope.isNull(variable)) {
				value = scope.getDecimal(variable);
			}

			if (scope.isValFromScalarParameter(variable)) {
				hasParam = true;
			}

			this.expr.setValue(i, value);
		}

		BigDecimal result = this.expr.evaluate();
		scope.add(this.name, result, hasParam);
	}

	@Override
	public boolean execute(Scope scope, String sourceName) throws ReportOverLimitException {
		this.execute(scope);
		return sourceName.equals(this.name);
	}
}
