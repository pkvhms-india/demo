package com.varicent.webform.domain.ui;

import com.varicent.webform.domain.ResourceType;

public class ResourceCell extends Cell {
	private String name;
	private String location;
	private ResourceType type;

	public ResourceCell(int elementId, int row, int column, WebFormCellStyle style, ResourceType type) {
		super(elementId, row, column, style);
		this.type = type;
	}

	public String getLocation() {
		return this.location;
	}

	public String getName() {
		return this.name;
	}

	public boolean isImage() {
		return this.type == ResourceType.IMAGE;
	}

	public boolean isLink() {
		return this.type == ResourceType.LINK;
	}

	public void setLocation(String location) {
		this.location = location;
	}

	public void setName(String name) {
		this.name = name;
	}
}
