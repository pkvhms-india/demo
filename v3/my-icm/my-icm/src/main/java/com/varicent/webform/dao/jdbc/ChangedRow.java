package com.varicent.webform.dao.jdbc;

import java.util.List;
import java.util.Map;

class ChangedRow {
	private List<Object> dataRow;
	private final Map<String, String> changedColumns;

	ChangedRow(Map<String, String> changedColumns) {
		this.changedColumns = changedColumns;
	}

	public void setDataRow(List<Object> dataRow) {
		this.dataRow = dataRow;
	}

	public List<Object> getDataRow() {
		return this.dataRow;
	}

	public Map<String, String> getChangedColumns() {
		return this.changedColumns;
	}
}
