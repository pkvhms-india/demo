package com.varicent.reporting.domain;

import java.util.HashMap;

public class TagMappedSchema {
	private String tableName;
	private Integer tagID;
	private HashMap<CompPlanInfo.TagColumn, TagColumnSource> taggedColumns;

	public TagMappedSchema(Integer tagID, String tableName,
			HashMap<CompPlanInfo.TagColumn, TagColumnSource> taggedColumns) {
		this.tableName = tableName;
		this.tagID = tagID;
		this.taggedColumns = taggedColumns;
	}

	public String getTableName() {
		return this.tableName;
	}

	public Integer getTagID() {
		return this.tagID;
	}

	public HashMap<CompPlanInfo.TagColumn, TagColumnSource> getTaggedColumns() {
		return this.taggedColumns;
	}
}
