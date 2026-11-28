package com.varicent.reporting.dao.jdbc;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import com.varicent.core.database.support.DataRow;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.math.expressions.ExpressionEvaluator;
import com.varicent.core.util.Converter;
import com.varicent.reporting.domain.DataTable;
import com.varicent.reporting.domain.Scope;

public class ComputeColumn extends BaseQuerySource implements ILazyLoadedAction {
	public static final String XmlNodeName = "ComputeColumn";
	private final String name;
	private final String newColumn;
	private final String sourceName;
	private final ExpressionEvaluator expr;
	private final List<String> variables;

	public ComputeColumn(String name, String newColumn, String sourceName, ExpressionEvaluator expr,
			List<String> variables) {
		this.name = name;
		this.newColumn = newColumn;
		this.sourceName = sourceName;
		this.expr = expr;
		this.variables = variables;
	}

	@Override
	public void execute(Scope scope) {
		scope.AddActionParameterDependency(this.name, this.variables);
		scope.AddActionParameterDependency(this.name, scope.getActionParameterDependency(this.sourceName));
		scope.add(this.name, this);
	}

	@Override
	public void forceExecute(Scope scope) throws ReportOverLimitException {
		DataTable table = scope.getDataTable(this.sourceName, false, this.paginated, this.startLine, this.pageSize,
				this.columnToSortBy, this.isTotalOp).copy();
		this.createComputeColumnTable(scope, table);
	}

	private void createComputeColumnTable(Scope scope, DataTable table) throws ReportOverLimitException {
		table.addColumn(this.newColumn, 3);

		for (DataRow row : table.getRows()) {
			this.expr.reset();
			int i = 0;

			for (int n = this.variables.size(); i < n; ++i) {
				String variable = this.variables.get(i);
				boolean isFromScalar = true;
				int prefixEndIndex = variable.indexOf(".");
				if (prefixEndIndex > 0) {
					isFromScalar = !variable.substring(0, prefixEndIndex).equalsIgnoreCase(this.sourceName);
					variable = variable.substring(prefixEndIndex + 1);
				}

				if (!isFromScalar && table.hasColumn(variable)) {
					if (row.getObject(table.getColumnIndex(variable)) == null) {
						this.expr.setValue(i, (BigDecimal) null);
					} else if (row.getObject(table.getColumnIndex(variable)) instanceof Date) {
						BigDecimal milliInDay = new BigDecimal(86400000);
						BigDecimal val = Converter
								.ConvertToBigDecimal(((Date) row.getObject(table.getColumnIndex(variable))).getTime());
						val = val.divide(milliInDay, 6);
						this.expr.setValue(i, val);
					} else {
						this.expr.setValue(i,
								Converter.ConvertToBigDecimal(row.getObject(table.getColumnIndex(variable))));
					}
				} else if (scope.isNull(variable)) {
					this.expr.setValue(i, new BigDecimal(0));
				} else {
					this.expr.setValue(i, scope.getDecimal(variable));
				}
			}

			row.add(this.expr.evaluate());
		}

		scope.add(this.name, table);
	}
}
