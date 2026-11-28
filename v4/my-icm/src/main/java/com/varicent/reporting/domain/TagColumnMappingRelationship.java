package com.varicent.reporting.domain;

public class TagColumnMappingRelationship {
	private String tagTypeID;
	private String tagColumnTypeID;
	private String tableName;
	private String columnName;

	public TagColumnMappingRelationship(String tid, String cid, String tname, String cname) {
		this.tagTypeID = tid;
		this.tagColumnTypeID = cid;
		this.tableName = tname;
		this.columnName = cname;
	}

	public String getTagTypeID() {
		return this.tagTypeID;
	}

	public String getColumnTypeID() {
		return this.tagColumnTypeID;
	}

	public String getTableName() {
		return this.tableName;
	}

	public String getColumnName() {
		return this.columnName;
	}
}
