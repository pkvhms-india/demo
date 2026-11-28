package com.varicent.webform.domain;

import com.varicent.webform.domain.ui.Cell;
import com.varicent.webform.domain.ui.ResourceCell;
import com.varicent.webform.domain.ui.WebFormCellStyle;

public class WebFormResource extends WebFormElement implements SingleValued {
	private final String name;
	private final String location;
	private final ResourceType type;

	public WebFormResource(int id, int row, int column, WebFormCellStyle style, String name, String location,
			ResourceType type) {
		super(id, row, column, style);
		this.name = name;
		this.location = location;
		this.type = type;
	}

	@Override
	public Cell getCell() {
		ResourceCell cell = new ResourceCell(this.id, 0, this.column, this.style, this.type);
		cell.setName(this.name);
		cell.setLocation(this.location);
		cell.setWebResource(true);
		return cell;
	}
}
