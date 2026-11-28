package com.varicent.webform.domain;

import java.util.Date;

import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.jdbc.support.rowset.SqlRowSet;

import com.varicent.core.database.schema.TableDefinition;
import com.varicent.core.i18n.Messages;
import com.varicent.core.text.Format;
import com.varicent.core.text.NumericFormat;
import com.varicent.webform.domain.ui.Cell;
import com.varicent.webform.domain.ui.WebFormCellStyle;

public class WebFormAdmin extends WebFormElement implements MultiValued, Expandable {
	public static final int WDE_COLUMN_COUNT = 4;
	private static final String WDE_TABLE_PREFIX = "_WDE_";
	private static final int WDE_TIMESTAMP_INDEX = 2;
	private static final int WDE_OPERATION_INDEX = 3;
	private final Messages messages;
	private final TableDefinition table;
	private SqlRowSet data;
	private boolean ready;
	private boolean atRowMax;

	public static String getEditTable(String targetTable) {
		return "_WDE_" + targetTable;
	}

	public WebFormAdmin(int id, int row, int column, WebFormCellStyle style, TableDefinition table, Messages messages) {
		super(id, row, column, style);
		this.table = table;
		this.messages = messages;
	}

	@Override
	public Cell getCell(int index) {
		if (!this.hasRow()) {
			return Cell.emptyCell();
		} else {
			int localRow = this.data.getRow() - 1;
			int localColumn = index - this.column;
			Cell cell = new Cell(this.id, localRow, localColumn, this.style);
			cell.setContent(this.getValue(localColumn));
			cell.setOriginal(this.getOriginalValue(localColumn));
			if (this.isEditable(localColumn)) {
				cell.setInputType(Cell.InputType.ADMIN);
			}

			return cell;
		}
	}

	@Override
	public int getColumnCount() {
		return 4 + this.table.getColumns().size() + 1;
	}

	public SqlRowSet getData() {
		return this.data;
	}

	@Override
	public int getLastColumn() {
		return this.column + this.getColumnCount() - 1;
	}

	public TableDefinition getTable() {
		return this.table;
	}

	public boolean hasRow() {
		return this.ready;
	}

	@Override
	public boolean isAtRowMax() {
		return this.atRowMax;
	}

	@Override
	public boolean isLastRow() {
		return this.data == null ? true : this.atRowMax || this.data.isLast();
	}

	@Override
	public void nextRow() {
		if (this.data == null) {
			throw new IllegalStateException();
		} else {
			this.ready = this.data.next();
			if (this.data.getRow() > 1000) {
				this.atRowMax = true;
			}

		}
	}

	public void reset() {
		if (this.data == null) {
			throw new IllegalStateException();
		} else {
			this.ready = this.data.first();
			this.atRowMax = false;
		}
	}

	public void setData(SqlRowSet data) {
		this.data = data;
		this.ready = data != null && data.next();
		this.atRowMax = false;
	}

	private String getValue(int index) {
		if (this.data == null) {
			throw new IllegalStateException();
		} else if (this.isEditable(index)) {
			return "";
		} else {
			Object value = this.data.getObject(index + 1);
			switch (index) {
			case 2:
				return Format.asShortDateTime((Date) value);
			case 3:
				Operation operatValue = WebFormAdmin.Operation.values()[((Number) value).intValue()];
				if (operatValue == WebFormAdmin.Operation.INSERT) {
					return this.messages.getMessage(Messages.Key.WEBFORMS_INSERT, LocaleContextHolder.getLocale());
				} else if (operatValue == WebFormAdmin.Operation.UPDATE) {
					return this.messages.getMessage(Messages.Key.WEBFORMS_UPDATE, LocaleContextHolder.getLocale());
				}
			default:
				return Format.asValueString(value, NumericFormat.DECIMAL_SIGNIFICANT);
			}
		}
	}

	private Object getOriginalValue(int index) {
		if (this.data == null) {
			throw new IllegalStateException();
		} else if (this.isEditable(index)) {
			return "";
		} else {
			Object value = this.data.getObject(index + 1);
			switch (index) {
			case 2:
				return value;
			case 3:
				return WebFormAdmin.Operation.values()[((Number) value).intValue()];
			default:
				return value;
			}
		}
	}

	private boolean isEditable(int index) {
		return index == this.getColumnCount() - 1;
	}

	public static enum Action {
		KEEP, APPROVE, REJECT;
	}

	public static enum Operation {
		UPDATE, INSERT;
	}
}
