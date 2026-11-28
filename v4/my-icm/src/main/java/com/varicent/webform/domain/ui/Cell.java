package com.varicent.webform.domain.ui;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;

import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.text.NumericFormat;
import com.varicent.webform.domain.ColumnOptions;
import com.varicent.webform.domain.Link;

public class Cell {
	private static final Pattern CODE = Pattern.compile("<!-- code -->(\\n|\\r|.)*");
	protected final int elementId;
	protected final int row;
	protected final int column;
	protected final WebFormCellStyle style;
	protected final ColumnOptions options;
	protected String content;
	protected Object original;
	protected boolean code;
	protected boolean number;
	protected boolean escapeContent;
	private boolean date;
	private boolean webResource;
	protected NumericFormat numericFormat;
	protected InputType inputType;
	protected List<SelectOption> pickList;
	private Link webLink;
	protected String keyId;

	public static Cell emptyCell() {
		return new Cell(0, 0, 0, WebFormCellStyle.defaultStyle());
	}

	public static Cell emptyCell(WebFormCellStyle style) {
		return new Cell(0, 0, 0, style);
	}

	public Cell(int elementId, int row, int column, WebFormCellStyle style) {
		this.elementId = elementId;
		this.row = row;
		this.column = column;
		this.style = style;
		this.options = new ColumnOptions(elementId);
		this.escapeContent = true;
		this.keyId = "";
	}

	public int getColumn() {
		return this.column;
	}

	public String getContent() {
		return this.content == null ? "" : this.content;
	}

	public boolean getEscapeContent() {
		return this.escapeContent;
	}

	public boolean isWebResource() {
		return this.webResource;
	}

	public String getContentForExcel() {
		if (this.content == null) {
			return "";
		} else {
			String contentToReturn = this.content;
			if (this.pickList != null && this.pickList.size() != 0) {
				for (SelectOption option : this.pickList) {
					if (option.getValue().equals(this.content)) {
						contentToReturn = option.getName();
						break;
					}
				}
			}

			return contentToReturn.replace("\r", "");
		}
	}

	public int getElementId() {
		return this.elementId;
	}

	public InputType getInputType() {
		return this.inputType;
	}

	public ColumnOptions getOptions() {
		return this.options;
	}

	public List<SelectOption> getPickList() {
		return this.pickList == null ? null : Collections.unmodifiableList(this.pickList);
	}

	public int getRow() {
		return this.row;
	}

	public WebFormCellStyle getStyle() {
		return this.style;
	}

	public NumericFormat getNumericFormat() {
		return this.numericFormat;
	}

	public Object getOriginal() {
		return this.original == null ? "" : this.original;
	}

	public boolean isCode() {
		return this.code;
	}

	public boolean isDate() {
		return this.date;
	}

	public boolean isNumber() {
		return this.number;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public void setEscapeContent(boolean value) {
		this.escapeContent = value;
	}

	public void setInputType(InputType inputType) {
		this.inputType = inputType;
	}

	public void setOptions(ColumnOptions options) {
		this.options.setOptions(options);
	}

	public void setPickList(List<SelectOption> pickList) {
		this.pickList = pickList;
	}

	public void setWebResource(boolean webResource) {
		this.webResource = webResource;
	}

	public void setOriginal(Object original) {
		this.original = original;
		if (original instanceof Number) {
			this.number = true;
		} else if (original instanceof Date) {
			this.date = true;
		} else if (original instanceof String && CODE.matcher(original.toString()).matches()) {
			this.code = true;
		}

	}

	public void setNumericFormat(NumericFormat format) {
		this.numericFormat = format;
	}

	public void setWebLink(Link link) {
		this.webLink = link;
	}

	public Link getWebLink() {
		return this.webLink;
	}

	public String getKeyId() {
		return this.keyId;
	}

	public void setKeyId(String key) {
		this.keyId = key;
	}

	public static enum InputType {
		TEXTBOX, SELECT, ADMIN, TEXTAREA, MULTI_SELECT;
	}
}
