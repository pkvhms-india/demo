package com.varicent.webform.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import com.varicent.webform.domain.ui.CellSpan;

class SpanMap {
	private final Map<Integer, Map<Integer, CellSpan>> spansByRow = new HashMap();

	public SpanMap(Collection<? extends CellSpan> spans) {
		for (CellSpan span : spans) {
			int row = span.getRow();
			int col = span.getColumnStart();
			if (!this.spansByRow.containsKey(row)) {
				this.spansByRow.put(row, new HashMap());
			}

			this.spansByRow.get(row).put(col, span);
		}

	}

	public CellSpan get(int row, int col) {
		return this.spansByRow.containsKey(row) ? (CellSpan) this.spansByRow.get(row).get(col) : null;
	}
}
