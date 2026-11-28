package com.varicent.webform.domain;

import com.varicent.webform.domain.ui.Cell;
import com.varicent.webform.domain.ui.WebFormCellStyle;

public class WebFormText extends WebFormElement implements SingleValued {
	private final String text;
	private final Link link;

	public WebFormText(int id, int row, int column, WebFormCellStyle style, String text, Link link) {
		super(id, row, column, style);
		this.text = text;
		this.link = link;
	}

	@Override
	public Cell getCell() {
		Cell cell = new Cell(this.id, 0, this.column, this.style);
		cell.setContent(this.text);
		cell.setEscapeContent(false);
		cell.setWebLink(this.link);
		cell.setOriginal(this.text);
		return cell;
	}
}
