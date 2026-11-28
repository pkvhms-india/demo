package com.varicent.reporting.domain;

public class WebReportTableEdit {
	private String datagrid;
	private String table;
	private String column;
	private int editId;
	private int reportId;
	private boolean allowRowEdit;

	public WebReportTableEdit(int reportId, int editId, String datagrid, String table, String column,
			boolean allowRowEdit) {
		this.datagrid = datagrid;
		this.editId = editId;
		this.column = column;
		this.table = table;
		this.reportId = reportId;
		this.allowRowEdit = allowRowEdit;
	}

	public String getDataGrid() {
		return this.datagrid;
	}

	public String getTable() {
		return this.table;
	}

	public String getColumn() {
		return this.column;
	}

	public int getEditId() {
		return this.editId;
	}

	public int getReportId() {
		return this.reportId;
	}

	public boolean getAllowRowEdit() {
		return this.allowRowEdit;
	}
}
