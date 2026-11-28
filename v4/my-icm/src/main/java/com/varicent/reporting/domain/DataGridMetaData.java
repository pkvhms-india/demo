package com.varicent.reporting.domain;

import java.util.ArrayList;
import java.util.List;

public class DataGridMetaData {
	String name;
	int totalRows;
	List<DataGridColumn> columns;
	List<String> editPrefixes = new ArrayList();
	String inputRowLocation;
	Boolean hasInputRow = false;
	int defaultPageSize = 100;
	boolean inquiryCopyEnabled = false;
	boolean isEditable = false;

	public DataGridMetaData(String name, int totalRows, List<DataGridColumn> columns) {
		this.name = name;
		this.totalRows = totalRows;
		this.columns = columns;
	}

	public int getDefaultPageSize() {
		return this.defaultPageSize;
	}

	public void setDefaultPageSize(int defaultPageSize) {
		this.defaultPageSize = defaultPageSize;
	}

	public Boolean getHasInputRow() {
		return this.hasInputRow;
	}

	public void setHasInputRow(Boolean hasInputRow) {
		this.hasInputRow = hasInputRow;
	}

	public String getInputRowLocation() {
		return this.inputRowLocation;
	}

	public void setInputRowLocation(String inputRowLocation) {
		this.inputRowLocation = inputRowLocation;
	}

	public void setInquiryCopyEnabled(boolean inquiryCopyEnabled) {
		this.inquiryCopyEnabled = inquiryCopyEnabled;
	}

	public List<String> getEditPrefixes() {
		return this.editPrefixes;
	}

	public String getName() {
		return this.name;
	}

	public int getRowCount() {
		return this.totalRows;
	}

	public List<DataGridColumn> getColumns() {
		return this.columns;
	}

	public boolean getInquiryCopyEnabled() {
		return this.inquiryCopyEnabled;
	}

	public boolean getIsEditable() {
		return this.isEditable;
	}

	public void setIsEditable(boolean isEditable) {
		this.isEditable = isEditable;
	}
}
