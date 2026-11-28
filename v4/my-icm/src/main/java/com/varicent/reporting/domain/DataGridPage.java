package com.varicent.reporting.domain;

import java.util.ArrayList;
import java.util.List;

public class DataGridPage {
	private String gridName;
	private String errorMessage;
	private List<DataGridRow> rows = new ArrayList();

	public DataGridPage() {
	}

	public DataGridPage(String errorMessage) {
		this.errorMessage = errorMessage;
	}

	public String getGridName() {
		return this.gridName;
	}

	public void setGridName(String gridName) {
		this.gridName = gridName;
	}

	public List<DataGridRow> getRows() {
		return this.rows;
	}

	public void setRows(List<DataGridRow> rows) {
		this.rows = rows;
	}

	public String getErrorMessage() {
		return this.errorMessage;
	}

	public void setErrorMessgae(String errorMessage) {
		this.errorMessage = errorMessage;
	}
}
