package com.varicent.webform.domain.ui;

public class CellSpan {
	private final int row;
	private final int columnStart;
	private final int columnEnd;

	public CellSpan(int row, int columnStart, int columnEnd) {
		this.row = row;
		this.columnStart = columnStart;
		this.columnEnd = columnEnd;
	}

	public int getColumnEnd() {
		return this.columnEnd;
	}

	public int getColumnStart() {
		return this.columnStart;
	}

	public int getLength() {
		return this.columnEnd - this.columnStart + 1;
	}

	public int getRow() {
		return this.row;
	}
}
