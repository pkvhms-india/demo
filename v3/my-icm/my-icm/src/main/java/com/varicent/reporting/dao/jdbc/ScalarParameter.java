package com.varicent.reporting.dao.jdbc;

import java.util.ArrayList;
import java.util.List;

import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.reporting.domain.Scope;

public class ScalarParameter implements IAction {
	public static final String XmlNodeName = "ScalarParameter";
	private final String name;
	private final String source;
	private List<String> variables;

	public ScalarParameter(String name, String source) {
		this.name = name;
		this.source = source;
		this.variables = new ArrayList();
	}

	@Override
	public void execute(Scope scope) throws ReportOverLimitException {
		if (scope.containsSource(this.name)) {
			if ((scope.getType(this.name) != Scope.Type.STRING)
					|| (!scope.isNull(this.name) && !scope.getString(this.name).equals(""))) {
				return;
			}
		}

		if (scope.isNull(this.source)) {
			scope.addNull(this.name, scope.getType(this.source));
		} else {
			Scope.Type type = scope.getType(this.source);
			if (type == Scope.Type.DATE) {
				scope.add(this.name, scope.getDateTime(this.source));
			} else if (type == Scope.Type.DECIMAL) {
				scope.add(this.name, scope.getDecimal(this.source));
			} else if (type == Scope.Type.STRING) {
				scope.add(this.name, scope.getString(this.source));
			}
		}

		this.variables.add(this.source);
		if (scope.getActionParameterDependency(this.source) != null) {
			this.variables.addAll(scope.getActionParameterDependency(this.source));
		}

		scope.AddActionParameterDependency(this.name, this.variables);
	}
}
