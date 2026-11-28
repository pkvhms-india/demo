package com.varicent.reporting.dao.jdbc;

public class DataFieldEdit {
	String encodedHashByte;
	String newRawValue;
	String column;
	String dataGrid;
	String table;
	int dataGridId;

	public DataFieldEdit(String dataGrid, String hash, String table, String column, String val, int gridId) {
		this.encodedHashByte = hash;
		this.newRawValue = val;
		this.column = column;
		this.dataGrid = dataGrid;
		this.table = table;
		this.dataGridId = gridId;
	}

	public int getGridId() {
		return this.dataGridId;
	}

	public String getEncodedHashByte() {
		return this.encodedHashByte;
	}

	public String getNewValue() {
		return this.newRawValue;
	}

	public String getColumn() {
		return this.column;
	}

	public String getDataGrid() {
		return this.dataGrid;
	}

	public String getTable() {
		return this.table;
	}
}
