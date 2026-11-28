package com.varicent.reporting.dao.jdbc;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.opensaml.xml.util.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.stereotype.Component;

import com.varicent.common.reference.dao.ReferenceDao;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.support.DataRow;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.core.text.Parse;
import com.varicent.core.util.CycleChecker;
import com.varicent.core.util.Validation;
import com.varicent.customize.dao.CustomizeDao;
import com.varicent.customize.domain.CustomType;
import com.varicent.customize.service.CustomizeManager;
import com.varicent.customize.web.CustomizeValidator;
import com.varicent.reporting.domain.DataTable;

@Component
class ReportInputValidator {
	private final CustomizeDao customizeDao;
	private final CustomizeManager customizeManager;
	private final ReferenceDao referenceDao;

	@Autowired
	public ReportInputValidator(CustomizeDao customizeDao, CustomizeManager customizeManager,
			ReferenceDao referenceDao) {
		this.customizeDao = customizeDao;
		this.customizeManager = customizeManager;
		this.referenceDao = referenceDao;
	}

	public void validateEdits(List<DataFieldEdit> dataEdits) throws DataSubmitException {
		for (DataFieldEdit dataEdit : dataEdits) {
			this.validateType(dataEdit.getTable(), dataEdit.getColumn(), dataEdit.getNewValue());
		}

	}

	public void validateInserts(List<RowFormInsert> rowInputs) throws DataSubmitException {
		for (RowFormInsert userInput : rowInputs) {
			this.validateType(userInput.getTable(), userInput.getColumn(), userInput.getValue().toString());
		}

	}

	private void validateType(String table, String column, String value) throws DataSubmitException {
		CustomType type = this.customizeDao.getColumnType(table, column);
		if (type != null) {
			if (!Validation.isValid(type, value)) {
				Message message = CustomizeValidator.getErrorMessage(type, false, value, column, table);
				throw new DataSubmitException(message);
			}

			if (type.equals(CustomType.DATE)) {
				if (value.isEmpty()) {
					return;
				}

				Date date = Parse.date(value);
				if (!this.customizeManager.isDateValidForTable(column, date, table)) {
					throw new DataSubmitException(
							new Message(false, Messages.Key.WEBFORMS_ERROR_SUBMIT_DATE_LOCKED_NOT_IN_CALENDAR,
									new Object[] { value, column, table }));
				}
			}
		}

	}

	public boolean createsCycle(String tableName, List<ColumnDefinition> rawColumns, boolean isGlobalLocked,
			DataTable baseTable, Map<String, List<DataFieldEdit>> hashToEditsMap, JdbcOperations operations) {
		Map<Object, Map<String, String>> changedRowsMap = new HashMap();
		List<ColumnDefinition> columns = ColumnDefinition.getReordered(rawColumns);
		DataTable primarySource = new DataTable(tableName, columns);
		int size = baseTable.getColumns().size();

		for (DataRow row : baseTable.getRows()) {
			String hashString = Base64.encodeBytes((byte[]) row.getObject(size - 1));
			if (hashToEditsMap.containsKey(hashString)) {
				for (DataFieldEdit columnEdit : hashToEditsMap.get(hashString)) {
					Object keyColVal = row.getValue(0);
					if (!changedRowsMap.containsKey(keyColVal)) {
						changedRowsMap.put(keyColVal, new HashMap());
					}

					changedRowsMap.get(keyColVal).put(columnEdit.getColumn(), columnEdit.getNewValue());
				}

				primarySource.addRow(
						this.getDataRow(columns, row, this.getSupersedingEdits(hashToEditsMap.get(hashString))));
			}
		}

		CycleChecker checker = new CycleChecker(operations, this.customizeDao, this.referenceDao);
		String bufferTable = isGlobalLocked ? "_WRDE_" + tableName : null;
		return checker.createsCycle(primarySource, bufferTable, tableName, columns, changedRowsMap);
	}

	private DataRow getDataRow(List<ColumnDefinition> columns, DataRow baseRow, List<DataFieldEdit> columnEdits) {
		DataRow dataRow = new DataRow();
		int i = 0;

		for (ColumnDefinition column : columns) {
			DataFieldEdit columnEdit = this.getEdit(columnEdits, column.getName());
			if (columnEdit != null) {
				dataRow.add(columnEdit.getNewValue());
			} else {
				dataRow.add(baseRow.getObject(i));
			}

			++i;
		}

		return dataRow;
	}

	private List<DataFieldEdit> getSupersedingEdits(List<DataFieldEdit> columnEdits) {
		List<DataFieldEdit> supersedingEdits = new ArrayList();
		int acceptedGridId = Integer.MAX_VALUE;

		for (DataFieldEdit columnEdit : columnEdits) {
			if (columnEdit.getGridId() < acceptedGridId) {
				acceptedGridId = columnEdit.getGridId();
			}
		}

		for (DataFieldEdit columnEdit : columnEdits) {
			if (columnEdit.getGridId() == acceptedGridId) {
				supersedingEdits.add(columnEdit);
			}
		}

		return supersedingEdits;
	}

	private DataFieldEdit getEdit(List<DataFieldEdit> edits, String columnName) {
		for (DataFieldEdit edit : edits) {
			if (edit.getColumn().equals(columnName)) {
				return edit;
			}
		}

		return null;
	}
}
