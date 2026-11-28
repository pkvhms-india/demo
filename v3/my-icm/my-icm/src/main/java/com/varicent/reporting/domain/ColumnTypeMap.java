package com.varicent.reporting.domain;

import java.util.HashMap;
import java.util.Map;

import com.varicent.customize.domain.CustomType;

public class ColumnTypeMap {
	private String tableName;
	private Map<String, CustomType> columnTypeMap = new HashMap();

	public ColumnTypeMap(String tableName) {
		this.tableName = tableName;
	}

	public void addColumnType(String columnName, CustomType ct) {
		this.columnTypeMap.put(columnName, ct);
	}

	public CustomType getColumnType(String columnName) {
		return !this.columnTypeMap.containsKey(columnName) ? null : (CustomType) this.columnTypeMap.get(columnName);
	}
}
