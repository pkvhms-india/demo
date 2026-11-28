package com.varicent.reporting.domain;

public class TagColumnSource {
	private CompPlanInfo.TagColumn tagColumn;
	private String tableName;
	private String columnName;

	public TagColumnSource(String tableName, String columnName, CompPlanInfo.TagColumn tagColumn) {
		this.tagColumn = tagColumn;
		this.tableName = tableName;
		this.columnName = columnName;
	}

	public void setTagColumn(CompPlanInfo.TagColumn tagColumn) {
		this.tagColumn = tagColumn;
	}

	public CompPlanInfo.TagColumn getTagColumn() {
		return this.tagColumn;
	}

	public String getTableName() {
		return this.tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public String getColumnName() {
		return this.columnName;
	}

	public void setColumnName(String columnName) {
		this.columnName = columnName;
	}

	public String getAlias() {
		return this.tagColumn.name();
	}
}
