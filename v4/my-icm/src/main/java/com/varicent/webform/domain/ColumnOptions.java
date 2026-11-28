package com.varicent.webform.domain;

public class ColumnOptions {
	private static final ColumnOptions DEFAULT_OPTIONS = new ColumnOptions(-1);
	private static final int DEFAULT_WIDTH = 8;
	private final int elementId;
	private int index;
	private int width;
	private boolean required;

	public ColumnOptions(int elementId) {
		this.elementId = elementId;
		this.width = 8;
	}

	public ColumnOptions(int elementId, int index) {
		this(elementId);
		this.index = index;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		} else if (!(o instanceof ColumnOptions)) {
			return false;
		} else {
			ColumnOptions options = (ColumnOptions) o;
			if (this.width != options.width) {
				return false;
			} else {
				return this.required == options.required;
			}
		}
	}

	public int getElementId() {
		return this.elementId;
	}

	public int getIndex() {
		return this.index;
	}

	public int getWidth() {
		return this.width;
	}

	@Override
	public int hashCode() {
		int result = 17;
		result = 37 * result + this.width;
		result = 37 * result + (this.required ? 0 : 1);
		return result;
	}

	public boolean isDefault() {
		return this.equals(DEFAULT_OPTIONS);
	}

	public boolean isRequired() {
		return this.required;
	}

	public void setOptions(ColumnOptions options) {
		this.width = options.width;
		this.required = options.required;
	}

	public void setRequired(boolean required) {
		this.required = required;
	}

	public void setWidth(int width) {
		this.width = width;
	}
}
