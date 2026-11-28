package com.varicent.reporting.domain;

import java.util.List;

public class TagColumnMappingData {
	private String tableName;
	private String columnName;
	private String columnType;
	private List<Object> columnData;

	public TagColumnMappingData(String tname, String cname, String ctype, List<Object> data) {
		this.tableName = tname;
		this.columnName = cname;
		this.columnType = ctype;
		this.columnData = data;
	}

	public String getTableName() {
		return this.tableName;
	}

	public String getColumnName() {
		return this.columnName;
	}

	public String getColumnType() {
		return this.columnType;
	}

	public List<Object> getColumnData() {
		return this.columnData;
	}
}
