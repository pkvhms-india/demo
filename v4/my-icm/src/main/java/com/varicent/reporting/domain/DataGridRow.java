package com.varicent.reporting.domain;

import java.util.ArrayList;
import java.util.List;

public class DataGridRow {
	List<ColumnData> columnData = new ArrayList();
	private String guid;
	private String pending;

	public String getPending() {
		return this.pending;
	}

	public void setPending(String pending) {
		this.pending = pending;
	}

	public String getGuid() {
		return this.guid;
	}

	public void setGuid(String guid) {
		this.guid = guid;
	}

	public List<ColumnData> getColumnData() {
		return this.columnData;
	}

	public void setColumnData(List<ColumnData> columnData) {
		this.columnData = columnData;
	}
}
