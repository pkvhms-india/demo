package com.varicent.webform.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.database.schema.TableDefinition;
import com.varicent.webform.domain.ui.Cell;
import com.varicent.webform.domain.ui.CellValue;
import com.varicent.webform.domain.ui.WebFormCellStyle;

public class WebFormSink extends WebFormElement implements MultiValued, Validatable {
	private final TableDefinition table;
	private final CellValue[] inputValues;
	private final ColumnOptions[] columnOptions;
	private final EditableColumn[] editableColumns;
	private final List<InputRule> rules;

	public WebFormSink(int id, int row, int column, WebFormCellStyle style, TableDefinition table) {
		super(id, row, column, style);
		this.table = table;
		int columnCount = this.getColumnCount();
		this.inputValues = new CellValue[columnCount];
		this.editableColumns = new EditableColumn[columnCount];
		this.columnOptions = new ColumnOptions[columnCount];
		int i = 0;

		for (int n = columnCount; i < n; ++i) {
			this.columnOptions[i] = new ColumnOptions(id);
		}

		this.rules = new ArrayList();
	}

	@Override
	public void addRules(Collection<? extends InputRule> c) {
		this.rules.addAll(c);
	}

	public void configureColumns(Collection<ColumnOptions> options) {
		for (ColumnOptions option : options) {
			this.columnOptions[option.getIndex()] = option;
		}

	}

	public void configureEditableColumns(Collection<EditableColumn> columns) {
		int idx = 0;

		for (EditableColumn column : columns) {
			this.editableColumns[idx++] = column;
		}

	}

	@Override
	public Cell getCell(int index) {
		int localColumn = index - this.column;
		Cell cell = new Cell(this.id, 0, localColumn, this.style);
		cell.setOptions(this.getOptions(localColumn));
		List<SelectOption> pickList = this.getPickList(localColumn, cell.getContent());
		cell.setPickList(pickList);
		if (pickList != null) {
			cell.setInputType(Cell.InputType.SELECT);
		} else {
			cell.setInputType(this.isComment(localColumn) ? Cell.InputType.TEXTAREA : Cell.InputType.TEXTBOX);
		}

		return cell;
	}

	@Override
	public int getColumnCount() {
		return this.table.getColumns().size();
	}

	@Override
	public int getLastColumn() {
		return this.column + this.getColumnCount() - 1;
	}

	public ColumnOptions getOptions(int index) {
		return this.columnOptions[index];
	}

	@Override
	public Collection<InputRule> getRules() {
		return Collections.unmodifiableList(this.rules);
	}

	public TableDefinition getTable() {
		return this.table;
	}

	public CellValue getValue(int index) {
		return this.inputValues[index];
	}

	public CellValue[] getValues() {
		return this.inputValues.clone();
	}

	public void setValues(Collection<CellValue> values) {
		Arrays.fill(this.inputValues, (Object) null);

		for (CellValue value : values) {
			this.inputValues[value.getColumn()] = value;
		}

	}

	private List<SelectOption> getPickList(int index, String content) {
		EditableColumn editableColumn = this.editableColumns[index];
		return editableColumn == null ? null : editableColumn.getPickList(content);
	}

	private boolean isComment(int index) {
		EditableColumn editableColumn = this.editableColumns[index];
		return editableColumn == null ? false : editableColumn.isComment();
	}
}
