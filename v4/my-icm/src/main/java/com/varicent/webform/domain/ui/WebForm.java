package com.varicent.webform.domain.ui;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class WebForm {
	private final Cell[][] grid;
	private final CellSpan[][] spans;
	private final boolean dataIncomplete;
	private final boolean filterFirst;
	private String javaScriptText;
	private String formTitle;
	private Map<Integer, WebFormCellStyle> styleMap;
	private Map<WebFormCellStyle, Integer> uniqueStyleMap;
	private Map<Integer, Integer> styleIdMap;

	public WebForm(boolean filterFirst) {
		this.grid = new Cell[0][0];
		this.spans = new CellSpan[0][0];
		this.dataIncomplete = false;
		this.filterFirst = filterFirst;
	}

	public WebForm(Cell[][] grid, CellSpan[][] spans, boolean dataIncomplete, String text, String title,
			Collection<WebFormCellStyle> styles) {
		this.grid = grid;
		this.spans = spans;
		this.dataIncomplete = dataIncomplete;
		this.filterFirst = false;
		this.javaScriptText = text;
		this.formTitle = title;
		this.styleMap = new HashMap();

		for (WebFormCellStyle style : styles) {
			this.styleMap.put(style.getId(), style);
		}

		this.styleMap.put(0, WebFormCellStyle.defaultStyle());
		this.uniqueStyleMap = new HashMap();
		this.styleIdMap = new HashMap();

		for (WebFormCellStyle style : this.styleMap.values()) {
			if (!this.uniqueStyleMap.containsKey(style)) {
				this.uniqueStyleMap.put(style, style.getId());
				this.styleIdMap.put(style.getId(), style.getId());
			} else {
				this.styleIdMap.put(style.getId(), this.uniqueStyleMap.get(style));
			}
		}

	}

	public Cell[][] getGrid() {
		return this.grid;
	}

	public CellSpan[][] getSpans() {
		return this.spans;
	}

	public boolean isDataIncomplete() {
		return this.dataIncomplete;
	}

	public boolean getFilterFirst() {
		return this.filterFirst;
	}

	public String getJavaScriptText() {
		return this.javaScriptText;
	}

	public String getFormTitle() {
		return this.formTitle;
	}

	public boolean hasTitle() {
		return this.formTitle != null;
	}

	public Map<Integer, WebFormCellStyle> getStyleMap() {
		return this.styleMap;
	}

	public Map<WebFormCellStyle, Integer> getUniqueStyleMap() {
		return this.uniqueStyleMap;
	}

	public Map<Integer, Integer> getStyleIdMap() {
		return this.styleIdMap;
	}
}
