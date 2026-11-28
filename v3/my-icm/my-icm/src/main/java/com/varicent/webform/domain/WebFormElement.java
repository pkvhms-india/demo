package com.varicent.webform.domain;

import com.varicent.webform.domain.ui.WebFormCellStyle;

public abstract class WebFormElement implements Comparable<WebFormElement> {
	protected final int id;
	protected final int row;
	protected final int column;
	protected WebFormCellStyle style;

	public WebFormElement(int id, int row, int column, WebFormCellStyle style) {
		this.id = id;
		this.row = row;
		this.column = column;
		this.style = style;
	}

	@Override
	public int compareTo(WebFormElement o) {
		if (this.row < o.row) {
			return -1;
		} else if (this.row == o.row && this.column < o.column) {
			return -1;
		} else if (this.row == o.row && this.column > o.column) {
			return 1;
		} else {
			return this.row > o.row ? 1 : 0;
		}
	}

	public int getColumn() {
		return this.column;
	}

	public int getId() {
		return this.id;
	}

	public int getLastColumn() {
		return this.column;
	}

	public int getRow() {
		return this.row;
	}

	public WebFormCellStyle getStyle() {
		return this.style;
	}

	public void setStyle(WebFormCellStyle style) {
		this.style = style;
	}
}
