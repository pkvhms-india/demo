package com.varicent.reporting.dao.jdbc;

public class RowFormInsert {
	String columnName;
	String dataGrid;
	Object newValue;
	String table;
	boolean edited;

	public RowFormInsert(String dataGrid, String name, String table, Object val, boolean isEdited) {
		this.dataGrid = dataGrid;
		this.columnName = name;
		this.newValue = val;
		this.table = table;
		this.edited = isEdited;
	}

	public String getColumn() {
		return this.columnName;
	}

	public Object getValue() {
		return this.newValue;
	}

	public void setValue(Object val) {
		this.newValue = val;
	}

	public String getTable() {
		return this.table;
	}

	public String getDataGrid() {
		return this.dataGrid;
	}

	public boolean isEdited() {
		return this.edited;
	}
}
