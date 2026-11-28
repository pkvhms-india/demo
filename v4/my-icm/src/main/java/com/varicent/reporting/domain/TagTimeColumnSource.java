package com.varicent.reporting.domain;

public class TagTimeColumnSource extends TagColumnSource {
	private TagStructureTimeMappingColumnType columnType;

	public TagTimeColumnSource(CompPlanInfo.TagColumn tagColumn, String tableName, String columnName,
			TagStructureTimeMappingColumnType columnType) {
		super(tableName, columnName, tagColumn);
		this.setColumnType(columnType);
	}

	public TagStructureTimeMappingColumnType getColumnType() {
		return this.columnType;
	}

	public void setColumnType(TagStructureTimeMappingColumnType columnType) {
		this.columnType = columnType;
	}
}
