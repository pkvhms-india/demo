package com.varicent.reporting.domain;

import java.util.List;

import com.varicent.common.ui.domain.CellStyle;
import com.varicent.common.ui.domain.SelectOption;

public class DataGridColumn {
	private String name;
	private String displayName;
	private String type;
	private Boolean editable;
	private List<SelectOption> picklistOptions;
	private Boolean isComputedColumn;
	private String textAlignment;
	private boolean useRowTextAlignment;
	private boolean visibleOnInit = true;
	private CellStyle.VerticalAlignment verticalAlignment;
	private Boolean hideKey;
	private Boolean hideDescription;

	public DataGridColumn() {
		this.verticalAlignment = CellStyle.VerticalAlignment.MIDDLE;
		this.hideKey = false;
		this.hideDescription = false;
	}

	public CellStyle.VerticalAlignment getVerticalAlignment() {
		return this.verticalAlignment;
	}

	public void setVerticalAlignment(CellStyle.VerticalAlignment verticalAlignment) {
		this.verticalAlignment = verticalAlignment;
	}

	public boolean getVisibleOnInit() {
		return this.visibleOnInit;
	}

	public void setVisibleOnInit(boolean visibleOnInit) {
		this.visibleOnInit = visibleOnInit;
	}

	public String getDisplayName() {
		return this.displayName;
	}

	public void setDisplayName(String displayName) {
		this.displayName = displayName;
	}

	public String getTextAlignment() {
		return this.textAlignment;
	}

	public void setTextAlignment(String textAlignment) {
		this.textAlignment = textAlignment;
	}

	public boolean getUseRowTextAlignment() {
		return this.useRowTextAlignment;
	}

	public void setUseRowTextAlignment(boolean useRowTextAlignment) {
		this.useRowTextAlignment = useRowTextAlignment;
	}

	public List<SelectOption> getPicklistOptions() {
		return this.picklistOptions;
	}

	public void setPicklistOptions(List<SelectOption> options) {
		this.picklistOptions = options;
	}

	public String getName() {
		return this.name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getType() {
		return this.type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public Boolean getEditable() {
		return this.editable;
	}

	public void setEditable(Boolean editable) {
		this.editable = editable;
	}

	public void setIsComputed(Boolean isComputed) {
		this.isComputedColumn = isComputed;
	}

	public Boolean getIsComputedColumn() {
		return this.isComputedColumn;
	}

	public Boolean getHideKey() {
		return this.hideKey;
	}

	public void setHideKey(Boolean hideKey) {
		this.hideKey = hideKey;
	}

	public Boolean getHideDescription() {
		return this.hideDescription;
	}

	public void setHideDescription(Boolean hideDescription) {
		this.hideDescription = hideDescription;
	}
}
