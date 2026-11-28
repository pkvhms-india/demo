package com.varicent.reporting.domain;

public class PicklistDisplayOptions {
	private String description;
	private Boolean hideKey;
	private Boolean sortByID;
	private SortOrder order;
	private Boolean hideDescription;

	public PicklistDisplayOptions(String des, Boolean hide, Boolean sort, int order, Boolean hideDescription) {
		this.description = des;
		this.hideKey = hide;
		this.sortByID = sort;
		this.order = PicklistDisplayOptions.SortOrder.values()[order];
		this.hideDescription = hideDescription;
	}

	public String getDescription() {
		return this.description;
	}

	public SortOrder getOrder() {
		return this.order;
	}

	public Boolean getSortByID() {
		return this.sortByID;
	}

	public Boolean getHideKey() {
		return this.hideKey;
	}

	public Boolean getHideDescription() {
		return this.hideDescription;
	}

	public static enum SortOrder {
		Ascending, Descending;
	}
}
