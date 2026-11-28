package com.varicent.reporting.domain;

import com.varicent.common.time.domain.Frequency;

public class SortColumn {
	private final String column;
	private final boolean sortDescending;
	private final Frequency freq;

	public SortColumn(String column, boolean sortDescending, Frequency freq) {
		this.column = column;
		this.sortDescending = sortDescending;
		this.freq = freq;
	}

	public String getColumnName() {
		return this.column;
	}

	public boolean getSortDescending() {
		return this.sortDescending;
	}

	public Frequency getFrequency() {
		return this.freq;
	}
}
