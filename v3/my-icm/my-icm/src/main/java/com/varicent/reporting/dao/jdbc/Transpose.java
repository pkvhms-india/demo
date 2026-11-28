package com.varicent.reporting.dao.jdbc;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.support.DataRow;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.text.Format;
import com.varicent.reporting.domain.DataTable;
import com.varicent.reporting.domain.Scope;

public class Transpose extends BaseQuerySource implements ILazyLoadedAction {
	public static final String XmlNodeName = "Transpose";
	private final String name;
	private final String source;
	private final List<String> newColumns;
	private final List<String> primaryKeyColumns;
	private final String transposeColumn;
	private final String newColumnName;
	private final List<String> columnAliases;

	public Transpose(String name, String source, List<String> newColumns, List<String> primaryKeyColumns,
			String transposeColumn, String newColumnName, List<String> columnAliases) {
		this.name = name;
		this.source = source;
		this.newColumns = newColumns;
		this.primaryKeyColumns = primaryKeyColumns;
		this.transposeColumn = transposeColumn;
		this.newColumnName = newColumnName;
		this.columnAliases = columnAliases;
	}

	@Override
	public void execute(Scope scope) {
		List<String> params = new ArrayList();
		params.addAll(scope.getActionParameterDependency(this.source));
		scope.AddActionParameterDependency(this.name, params);
		scope.add(this.name, this);
	}

	@Override
	public void forceExecute(Scope scope) throws ReportOverLimitException {
		boolean total = this.isTotalOp;
		boolean paged = this.paginated;
		if (this.pageSize > 1 && this.paginated) {
			paged = false;
		}

		if (this.isTotalOp) {
			total = false;
			paged = false;
		}

		DataTable table = scope.getDataTable(this.source, paged, this.startLine, this.pageSize, total);
		DataTable pivotTable = this.createPivotTable(scope, table);
		if (!this.isTotalOp) {
			scope.add(this.name, pivotTable);
		} else {
			scope.add(this.name, pivotTable.getTotalTable());
		}

	}

	private DataTable createPivotTable(Scope scope, DataTable table) {
		List<String> valueColumns = new ArrayList();
		List<ColumnDefinition> columns = new ArrayList();

		for (ColumnDefinition column : table.getColumns()) {
			if (!column.getName().equals(this.transposeColumn) && !column.getName().equals("_HashAlias")) {
				if (!this.primaryKeyColumns.contains(column.getName())) {
					valueColumns.add(column.getName());
				} else {
					columns.add(new ColumnDefinition(this.name, column.getName(), column.getType(), columns.size(),
							true, false));
				}
			}
		}

		if (this.newColumnName.length() > 0 && valueColumns.size() > 1) {
			columns.add(new ColumnDefinition(this.name, this.newColumnName, 12, columns.size(), false, true));
		}

		for (String columnName : this.columnAliases) {
			columns.add(new ColumnDefinition(this.name, columnName, 3, columns.size(), false, true));
		}

		HashMap<String, String> aliasToRealName = new HashMap();

		for (int i = 0; i < this.columnAliases.size(); ++i) {
			aliasToRealName.put(this.columnAliases.get(i), this.newColumns.get(i));
		}

		DataTable newTable = new DataTable(this.name, columns);
		HashMap<String, Object[]> addedKeys = new LinkedHashMap();

		for (int i = 0; i < table.getRows().size(); ++i) {
			DataRow row = table.getRow(i);
			String id = this.getKeyValues(row, table);

			for (String oldValueColumn : valueColumns) {
				id = id + oldValueColumn;
				Object[] newRowVals;
				if (addedKeys.containsKey(id)) {
					newRowVals = addedKeys.get(id);
				} else {
					newRowVals = new Object[newTable.getColumns().size()];

					for (String key : this.primaryKeyColumns) {
						int newKeyIndex = newTable.getColumnIndex(key);
						newRowVals[newKeyIndex] = row.getObject(table.getColumnIndex(key));
					}

					if (valueColumns.size() > 1) {
						newRowVals[newTable.getColumnIndex(this.newColumnName)] = oldValueColumn;
					}

					addedKeys.put(id, newRowVals);
				}

				String transposeColumnValue = row.getValue(table.getColumnIndex(this.transposeColumn));
				boolean isDate = table.getColumn(this.transposeColumn).isDateTime();

				for (ColumnDefinition column : newTable.getColumns()) {
					String unaliasedName;
					if (aliasToRealName.containsKey(column.getName())) {
						unaliasedName = aliasToRealName.get(column.getName());
					} else {
						unaliasedName = column.getName();
					}

					if (isDate) {
						unaliasedName = this.formatDateTimeString(unaliasedName);
					}

					if (unaliasedName.equals(transposeColumnValue)) {
						newRowVals[column.getIndex()] = row.getObject(table.getColumnIndex(oldValueColumn));
					}
				}
			}
		}

		Object[] valuesArr = addedKeys.values().toArray();
		int upperBound = valuesArr.length;
		int lowerBound = 0;
		if (this.paginated) {
			upperBound = Math.min(this.startLine + this.pageSize - 1, valuesArr.length);
			lowerBound = this.startLine - 1;
		}

		for (int i = lowerBound; i < upperBound; ++i) {
			DataRow row = new DataRow();
			row.add(valuesArr[i]);
			newTable.addRow(row);
		}

		return newTable;
	}

	private String formatDateTimeString(String input) {
		DateFormat before = new SimpleDateFormat("MM/dd/yyyy hh:mm:ss");

		try {
			Date date = before.parse(input);
			input = Format.asShortDate(date);
		} catch (Exception var4) {
		}

		return input;
	}

	private String getKeyValues(DataRow row, DataTable table) {
		String id = "";

		for (String key : this.primaryKeyColumns) {
			id = id + row.getObject(table.getColumnIndex(key)).toString() + ",";
		}

		return id;
	}
}
