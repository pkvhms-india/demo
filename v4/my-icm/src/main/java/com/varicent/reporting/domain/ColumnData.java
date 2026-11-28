package com.varicent.reporting.domain;

public class ColumnData {
	private String name;
	private String displayName;
	private String link;
	private String linkTarget;
	private String cellValue;
	private String styleName;
	private String picklistDisplayValue;

	public String getName() {
		return this.name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDisplayName() {
		return this.displayName;
	}

	public void setDisplayName(String displayName) {
		this.displayName = displayName;
	}

	public String getLink() {
		return this.link;
	}

	public void setLink(String link) {
		this.link = link;
	}

	public String getLinkTarget() {
		return this.linkTarget;
	}

	public void setLinkTarget(String linkTarget) {
		this.linkTarget = linkTarget;
	}

	public String getValue() {
		return this.cellValue;
	}

	public void setValue(String cellValue) {
		this.cellValue = cellValue;
	}

	public String getFormat() {
		return this.styleName;
	}

	public void setFormat(String styleName) {
		this.styleName = styleName;
	}

	public void setPicklistDisplayValue(String value) {
		this.picklistDisplayValue = value;
	}

	public String getPicklistDisplayValue() {
		return this.picklistDisplayValue;
	}
}
