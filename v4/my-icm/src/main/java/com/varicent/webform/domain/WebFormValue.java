package com.varicent.webform.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.varicent.core.text.Format;
import com.varicent.core.text.NumericFormat;
import com.varicent.webform.domain.ui.Cell;
import com.varicent.webform.domain.ui.WebFormCellStyle;

public class WebFormValue extends WebFormElement implements SingleValued {
	private final BigDecimal value;
	private final NumericFormat format;
	private final List<WebFormFilter> filters;

	public WebFormValue(int id, int row, int column, WebFormCellStyle style, BigDecimal value, NumericFormat format,
			List<WebFormFilter> filters) {
		super(id, row, column, style);
		this.value = value;
		this.format = format;
		this.filters = new ArrayList(filters);
	}

	@Override
	public Cell getCell() {
		Cell cell = new Cell(this.id, 0, this.column, this.style);
		cell.setContent(Format.asValueString(this.value, this.format));
		cell.setOriginal(this.value);
		cell.setNumericFormat(this.format);
		return cell;
	}

	public List<WebFormFilter> getFilters() {
		return this.filters;
	}

	public Link getLink() {
		return null;
	}
}
