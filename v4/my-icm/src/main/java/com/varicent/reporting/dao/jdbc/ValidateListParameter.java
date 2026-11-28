package com.varicent.reporting.dao.jdbc;

import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.text.Format;
import com.varicent.core.text.NumericFormat;
import com.varicent.reporting.domain.DataTable;
import com.varicent.reporting.domain.Scope;

public class ValidateListParameter implements IAction {
	private String sourceName;
	private String idColumn;
	private String paramName;
	private String defaultValue;

	public ValidateListParameter(String sourceName, String idColumn, String paramName, String defaultValue) {
		this.sourceName = sourceName;
		this.idColumn = idColumn;
		this.paramName = paramName;
		this.defaultValue = defaultValue;
	}

	@Override
	public void execute(Scope scope) throws ReportOverLimitException {
		boolean contains = false;
		if (scope.hasString(this.paramName)) {
			String paramValue = scope.getString(this.paramName);
			DataTable source = scope.getDataTable(this.sourceName);
			int i = 0;

			for (int n = source.getRows().size(); i < n; ++i) {
				Object obj = source.getObject(i, this.idColumn);
				if (obj != null && Format.asValueString(obj, NumericFormat.DECIMAL_SIGNIFICANT).equals(paramValue)) {
					contains = true;
					break;
				}
			}
		}

		if (!contains && scope.getActionParameterDependency(this.paramName) == null) {
			scope.add(this.paramName, this.defaultValue);
		}

	}
}
