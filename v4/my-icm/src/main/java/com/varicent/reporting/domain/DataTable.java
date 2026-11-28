package com.varicent.reporting.domain;

import java.math.BigDecimal;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.jdbc.support.rowset.SqlRowSetMetaData;
import org.springframework.util.Assert;

import com.varicent.common.time.domain.Frequency;
import com.varicent.common.time.domain.TimePeriod;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.support.DataRow;
import com.varicent.core.text.NumericFormat;
import com.varicent.core.text.Parse;

public class DataTable {
	private final String table;
	private final List<ColumnDefinition> columns;
	private final List<DataRow> rows;

	public DataTable(String table) {
		this(table, new ArrayList());
	}

	public DataTable(String table, List<ColumnDefinition> columns) {
		this.table = table;
		this.columns = columns;
		this.rows = new ArrayList();
	}

	public DataTable(String table, SqlRowSet rowSet) {
		this.table = table;
		this.columns = new ArrayList();
		this.rows = new ArrayList();
		this.addRows(rowSet);
	}

	public void addColumn(String name, int type) {
		this.columns.add(new ColumnDefinition(this.table, name, type, this.columns.size(), false, false));
	}

	public void addRows(SqlRowSet rowSet) {
		if (this.columns.size() == 0) {
			SqlRowSetMetaData metadata = rowSet.getMetaData();
			int i = 1;

			for (int n = metadata.getColumnCount(); i <= n; ++i) {
				if (Database.getSyntax().isSqlServer() && metadata.getColumnType(i) == 12
						&& metadata.getColumnDisplaySize(i) == 10) {
					this.addColumn(metadata.getColumnName(i), 91);
				} else {
					this.addColumn(metadata.getColumnName(i), metadata.getColumnType(i));
				}
			}
		}

		while (rowSet.next()) {
			DataRow row = new DataRow();

			for (ColumnDefinition column : this.columns) {
				Object object = rowSet.getObject(column.getIndex() + 1);
				if (column.isDateTime() && object instanceof String) {
					object = Parse.date((String) object);
				}

				row.add(object, NumericFormat.DECIMAL_SIGNIFICANT);
			}

			this.rows.add(row);
		}

	}

	public void addRow(DataRow row) {
		Assert.state(row.getObjects().size() == this.columns.size());
		this.rows.add(row);
	}

	public DataTable copy() {
		return this.copy(0, this.rows.size());
	}

	public DataTable copy(int start, int end) {
		List<ColumnDefinition> columnsCopy = new ArrayList();

		for (ColumnDefinition column : this.columns) {
			columnsCopy.add(new ColumnDefinition(column.getTable(), column.getName(), column.getType(),
					column.getIndex(), column.isKey(), column.isNullable()));
		}

		DataTable copy = new DataTable(this.table, columnsCopy);

		for (int i = start; i < Math.min(end, this.rows.size()); ++i) {
			DataRow rowCopy = new DataRow();

			for (Object o : this.rows.get(i).getObjects()) {
				rowCopy.add(o, NumericFormat.DECIMAL_SIGNIFICANT);
			}

			copy.addRow(rowCopy);
		}

		return copy;
	}

	public DataTable getTotalTable() {
		int totalCount = this.getRows().size();
		List<ColumnDefinition> columns = new ArrayList();
		ColumnDefinition countColumn = new ColumnDefinition(this.getTableName(), "count", 4, 0, true, false);
		columns.add(countColumn);
		DataTable countTable = new DataTable(this.getTableName(), columns);
		countTable.addRow(new DataRow(new Object[] { totalCount }));
		return countTable;
	}

	public ColumnDefinition getColumn(String name) {
		for (ColumnDefinition column : this.columns) {
			if (column.getName().equals(name)) {
				return column;
			}
		}

		return null;
	}

	public int getColumnIndex(String name) {
		for (ColumnDefinition column : this.columns) {
			if (column.getName().equals(name)) {
				return column.getIndex();
			}
		}

		return -1;
	}

	public List<ColumnDefinition> getColumns() {
		return Collections.unmodifiableList(this.columns);
	}

	public Object getObject(int rowIndex, int colIndex) {
		return this.rows.get(rowIndex).getObject(colIndex);
	}

	public Object getObject(int rowIndex, String colName) {
		int colIndex = this.getColumnIndex(colName);
		return this.getObject(rowIndex, colIndex);
	}

	public DataRow getRow(int index) {
		return this.rows.get(index);
	}

	public List<DataRow> getRows() {
		return Collections.unmodifiableList(this.rows);
	}

	public String getValue(int rowIndex, int colIndex) {
		return this.rows.get(rowIndex).getValue(colIndex);
	}

	public String getValue(int rowIndex, String colName) {
		int colIndex = this.getColumnIndex(colName);
		return this.getValue(rowIndex, colIndex);
	}

	public boolean hasColumn(String name) {
		for (ColumnDefinition column : this.columns) {
			if (column.getName().equals(name)) {
				return true;
			}
		}

		return false;
	}

	public String getTableName() {
		return this.table;
	}

	public void sort(List<SortColumn> sortColumns, Map<String, List<TimePeriod>> calendars) {
		if (sortColumns.size() >= 1) {
			List<ColumnDefinition> columnsToSort = new ArrayList();
			Map<String, Frequency> timeMap = new HashMap();
			Map<String, Boolean> sortOrderMap = new HashMap();

			for (SortColumn column : sortColumns) {
				for (ColumnDefinition c : this.columns) {
					if (column.getColumnName().equals(c.getName())) {
						columnsToSort.add(c);
					}
				}

				if (column.getFrequency() != null && !column.getFrequency().getLevelId().isEmpty()
						&& !column.getFrequency().getTimeId().isEmpty()) {
					timeMap.put(column.getColumnName(), column.getFrequency());
				}

				sortOrderMap.put(column.getColumnName(), column.getSortDescending());
			}

			DataTableSorter sorter = new DataTableSorter(columnsToSort, timeMap, calendars, sortOrderMap);
			Collections.sort(this.rows, sorter);
		}
	}

	public void sort(List<String> columns, boolean sortDescending) {
		List<SortColumn> sortColumns = new ArrayList();

		for (String column : columns) {
			sortColumns.add(new SortColumn(column, sortDescending, (Frequency) null));
		}

		this.sort(sortColumns, (Map) null);
	}

	@Override
	public String toString() {
		String header = "Table: " + this.table + ", Columns: " + this.columns.size() + ", Rows: " + this.rows.size();
		String body = "";

		for (int i = 0; i < this.rows.size(); ++i) {
			for (int j = 0; j < this.columns.size(); ++j) {
				body = body + this.getValue(i, j);
				if (j < this.columns.size() - 1) {
					body = body + ", ";
				}
			}

			body = body + "<br>";
		}

		body = header + "<br><br>" + body + "<br><br><br>";
		return body;
	}

	private class DataTableSorter implements Comparator<DataRow> {
		private final Map<String, Boolean> sortOrders;
		private final List<ColumnDefinition> sortColumns;
		private final Map<String, Frequency> timeMap;
		private final Map<String, List<TimePeriod>> calendars;

		public DataTableSorter(List<ColumnDefinition> sortColumns, Map<String, Frequency> timeMap,
				Map<String, List<TimePeriod>> calendars, Map<String, Boolean> sortOrders) {
			this.sortOrders = sortOrders;
			this.sortColumns = sortColumns;
			this.timeMap = timeMap;
			this.calendars = calendars;
		}

		@Override
		public int compare(DataRow x, DataRow y) {
			int diff = 0;

			for (ColumnDefinition c : this.sortColumns) {
				Object xVal = x.getObject(c.getIndex());
				Object yVal = y.getObject(c.getIndex());
				if (xVal != null || yVal != null) {
					if (xVal == null) {
						diff = -1;
					} else if (yVal == null) {
						diff = 1;
					} else if (this.timeMap.containsKey(c.getName())) {
						diff = this.compareTime((String) xVal, (String) yVal, this.timeMap.get(c.getName()),
								this.calendars);
					} else {
						diff = this.compareValue(xVal, yVal, c.getType());
					}

					if (diff != 0) {
						return !(Boolean) this.sortOrders.get(c.getName()) ? diff : diff * -1;
					}
				}
			}

			return diff;
		}

		private int compareTime(String x, String y, Frequency freq, Map<String, List<TimePeriod>> calendars) {
			List<TimePeriod> calendar = calendars.get(freq.getTimeId());
			TimePeriod xPeriod = this.getPeriod(x, freq.getLevelId(), calendar);
			TimePeriod yPeriod = this.getPeriod(y, freq.getLevelId(), calendar);
			if (xPeriod == null && yPeriod == null) {
				return 0;
			} else if (xPeriod == null) {
				return -1;
			} else {
				return yPeriod == null ? 1 : xPeriod.getEnding().compareTo(yPeriod.getEnding());
			}
		}

		private int compareValue(Object x, Object y, int sqlType) {
			Assert.isTrue(x.getClass().equals(y.getClass()));
			switch (sqlType) {
			case 2:
			case 3:
				return ((BigDecimal) x).compareTo((BigDecimal) y);
			case 4:
				return this.compareInts(x, y);
			case 12:
				return Collator.getInstance().compare((String) x, (String) y);
			case 91:
			case 93:
				return ((Date) x).compareTo((Date) y);
			default:
				Assert.state(false);
				return 0;
			}
		}

		private int compareInts(Object x, Object y) {
			try {
				Integer xInt = Integer.parseInt(x.toString());
				Integer yInt = Integer.parseInt(y.toString());
				return xInt.compareTo(yInt);
			} catch (NumberFormatException var6) {
				String xString = x.toString();
				String yString = y.toString();
				return xString.compareTo(yString);
			}
		}

		private TimePeriod getPeriod(String name, String level, List<TimePeriod> calendar) {
			for (TimePeriod period : calendar) {
				if (name.equals(period.getName()) && level.equals(period.getLevel())) {
					return period;
				}
			}

			return null;
		}
	}
}
