package com.varicent.webform.domain.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CellValue implements Comparable<CellValue> {
	private final int elementId;
	private final int row;
	private final int column;
	private final List<String> values;
	private String hashKey;

	public CellValue(int elementId, int row, int column, List<String> values, String hashKey) {
		this(elementId, row, column);
		this.values.addAll(values);
		this.hashKey = hashKey;
	}

	public CellValue(int elementId, int row, int column, List<String> values) {
		this(elementId, row, column);
		this.values.addAll(values);
	}

	public CellValue(int elementId, int row, int column, String value) {
		this(elementId, row, column);
		this.values.add(value);
	}

	private CellValue(int elementId, int row, int column) {
		this.hashKey = "";
		this.elementId = elementId;
		this.row = row;
		this.column = column;
		this.values = new ArrayList();
	}

	@Override
	public int compareTo(CellValue o) {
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

	public String getHashKey() {
		return this.hashKey;
	}

	public int getColumn() {
		return this.column;
	}

	public int getElementId() {
		return this.elementId;
	}

	public int getRow() {
		return this.row;
	}

	public String getValue() {
		return this.values.get(0);
	}

	public List<String> getValues() {
		return Collections.unmodifiableList(this.values);
	}

	public boolean isEmpty() {
		return this.values.isEmpty() || this.getValue().length() == 0;
	}
}
