package com.varicent.webform.dao.jdbc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.support.rowset.SqlRowSetMetaData;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.reference.dao.ReferenceDao;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.schema.TableDefinition;
import com.varicent.core.database.support.DataRow;
import com.varicent.core.database.support.RowMapperUtil;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.core.text.Parse;
import com.varicent.core.util.CycleChecker;
import com.varicent.core.util.Validation;
import com.varicent.customize.dao.CustomizeDao;
import com.varicent.customize.domain.CustomType;
import com.varicent.customize.service.CustomizeManager;
import com.varicent.reporting.domain.DataTable;
import com.varicent.webform.domain.InputRule;
import com.varicent.webform.domain.Validatable;
import com.varicent.webform.domain.WebFormSink;
import com.varicent.webform.domain.WebFormSource;
import com.varicent.webform.domain.ui.CellValue;

@Component
class InputValidator {
	private final JdbcOperations operations;
	private final CustomizeDao customizeDao;
	private final CustomizeManager customizeManager;
	private final ReferenceDao referenceDao;
	private final SchemaDao schemaDao;

	@Autowired
	public InputValidator(DataSource ds, CustomizeDao customizeDao, CustomizeManager customizeManager,
			ReferenceDao referenceDao, SchemaDao schemaDao) {
		this.operations = Database.getOperations(ds);
		this.customizeDao = customizeDao;
		this.customizeManager = customizeManager;
		this.referenceDao = referenceDao;
		this.schemaDao = schemaDao;
	}

	public void validate(WebFormSource source, UserInput.Row row) throws DataSubmitException {
		List<CellValue> values = row.getValues();
		int rowSize = values.size();
		InputValidatorData[] userInputData = new InputValidatorData[rowSize];
		SqlRowSetMetaData metadata = source.getData().getMetaData();

		for (int i = 0; i < rowSize; ++i) {
			CellValue cellValue = values.get(i);
			int columnIndex = values.get(i).getColumn() + 1;
			userInputData[i] = new InputValidatorData(source.getMainSource(), metadata.getColumnName(columnIndex),
					metadata.getColumnType(columnIndex), cellValue);
		}

		this.validate(source, userInputData);
	}

	public void validate(WebFormSink sink, UserInput.Row row) throws DataSubmitException {
		List<CellValue> cellValues = row.getValues();
		int rowSize = cellValues.size();
		InputValidatorData[] userInputData = new InputValidatorData[rowSize];
		TableDefinition table = sink.getTable();

		for (int i = 0; i < rowSize; ++i) {
			CellValue cellValue = cellValues.get(i);
			ColumnDefinition column = table.getColumn(cellValue.getColumn());
			userInputData[i] = new InputValidatorData(table.getName(), column.getName(), column.getType(), cellValue);
		}

		this.validate(sink, userInputData);
	}

	public boolean createsCycle(String tableName, Collection<ChangedRow> changedRows, boolean isGlobalLocked) {
		Map<Object, Map<String, String>> changedRowsMap = new HashMap();
		List<ColumnDefinition> columns = ColumnDefinition.getReordered(this.schemaDao.getColumns(tableName));
		DataTable dataTable = new DataTable(tableName, columns);
		ListIterator<ChangedRow> it = (new ArrayList(changedRows)).listIterator(changedRows.size());

		while (it.hasPrevious()) {
			ChangedRow row = it.previous();
			Map<String, String> previousMapping = changedRowsMap.put(row.getDataRow().get(0), row.getChangedColumns());
			if (previousMapping == null) {
				dataTable.addRow(this.getDataRow(columns, row));
			}
		}

		CycleChecker checker = new CycleChecker(this.operations, this.customizeDao, this.referenceDao);
		String bufferTable = isGlobalLocked ? ChangeSetUtils.getWFBufferTable(tableName) : null;
		return checker.createsCycle(dataTable, bufferTable, tableName, columns, changedRowsMap);
	}

	private DataRow getDataRow(List<ColumnDefinition> columns, ChangedRow row) {
		DataRow dataRow = new DataRow();
		List<Object> unmodifiedRow = row.getDataRow();
		Map<String, String> changedColumns = row.getChangedColumns();
		int i = 0;

		for (ColumnDefinition column : columns) {
			if (changedColumns.containsKey(column.getName())) {
				dataRow.add(changedColumns.get(column.getName()));
			} else {
				dataRow.add(unmodifiedRow.get(i));
			}

			++i;
		}

		return dataRow;
	}

	private Object getFieldValue(WebFormSink sink, String columnName, CellValue cellValue) {
		ColumnDefinition column = sink.getTable().getColumn(columnName);
		CellValue fieldValue = sink.getValue(column.getIndex());
		return fieldValue == null ? null : this.parse(fieldValue.getValue(), column.getType());
	}

	private Object getFieldValue(WebFormSink sink, InputRule rule, CellValue cellValue) {
		String rhsColumnName = rule.getValue().split("\\.")[1];
		return this.getFieldValue(sink, rhsColumnName, cellValue);
	}

	private Object getFieldValue(WebFormSource source, String table, String column, CellValue cellValue) {
		SourceDefinition definition = source.getDefinition();
		QueryDefinition sourceQuery = definition.getQuery();
		QueryDefinition query = new QueryDefinition(sourceQuery.getSource());
		query.select(table, column);
		query.joinWith(sourceQuery.getJoins());
		query.setRestriction(sourceQuery.getRestriction());
		query.addOrderItems(sourceQuery.getOrder());
		if (sourceQuery.hasUnion()) {
			query.union(sourceQuery.getUnion());
		}

		QueryBuilder qb = Database.getQueryBuilder();
		List<Object> result = this.operations.query(qb.toSql(query), RowMapperUtil.getObjectMapper());
		Object value = result.get(cellValue.getRow());
		return value instanceof Integer ? new BigDecimal((Integer) value) : value;
	}

	private Object getFieldValue(WebFormSource source, InputRule rule, CellValue cellValue) {
		SourceDefinition definition = source.getDefinition();
		String[] path = rule.getValue().split("\\.");
		String table = definition.resolveAlias(path[0]);
		String column = path[1];
		return this.getFieldValue(source, table, column, cellValue);
	}

	private <T extends Comparable<? super T>> boolean isValid(InputRule rule, T inputValue, T ruleValue) {
		InputRule.Operator op = rule.getOperator();
		if (op == InputRule.Operator.IS_NULL) {
			return inputValue == null;
		} else if (op == InputRule.Operator.IS_NOT_NULL) {
			return inputValue != null;
		} else {
			int comparison = inputValue.compareTo(ruleValue);
			switch (rule.getOperator()) {
			case LESS_THAN:
				return comparison < 0;
			case LESS_THAN_EQUALS:
				return comparison <= 0;
			case EQUALS:
				return comparison == 0;
			case NOT_EQUALS:
				return comparison != 0;
			case GREATER_THAN:
				return comparison > 0;
			case GREATER_THAN_EQUALS:
				return comparison >= 0;
			default:
				Assert.state(false);
				return false;
			}
		}
	}

	private boolean isNullValid(InputRule rule, Object ruleValue) {
		InputRule.Operator op = rule.getOperator();
		if (op == InputRule.Operator.IS_NULL) {
			return true;
		} else if (op == InputRule.Operator.NOT_EQUALS) {
			return ruleValue != null;
		} else if (op == InputRule.Operator.EQUALS) {
			return ruleValue == null;
		} else {
			return false;
		}
	}

	private Object parse(String value, int dataType) {
		return this.parse(value, dataType, true);
	}

	private Object parse(String value, int dataType, boolean isInvariantLocale) {
		switch (dataType) {
		case -1:
		case 12:
			return value;
		case 2:
		case 3:
		case 4:
			return Parse.parseDecimal(value, isInvariantLocale);
		case 91:
		case 93:
			return Parse.date(value);
		default:
			Assert.state(false);
			return null;
		}
	}

	private boolean validate(InputRule rule, Object inputValue, Object ruleValue) {
		if (inputValue instanceof String) {
			return rule.hasRHS() ? this.isValid(rule, (String) inputValue, (String) ruleValue)
					: this.isValid(rule, (String) inputValue, (String) null);
		} else if (inputValue instanceof BigDecimal) {
			return rule.hasRHS() ? this.isValid(rule, (BigDecimal) inputValue, (BigDecimal) ruleValue)
					: this.isValid(rule, (BigDecimal) inputValue, (BigDecimal) null);
		} else if (inputValue instanceof Date) {
			return rule.hasRHS() ? this.isValid(rule, (Date) inputValue, (Date) ruleValue)
					: this.isValid(rule, (Date) inputValue, (Date) null);
		} else if (inputValue == null) {
			return rule.hasRHS() ? this.isNullValid(rule, ruleValue) : this.isNullValid(rule, (Object) null);
		} else {
			return false;
		}
	}

	private void validate(Validatable element, InputValidatorData[] userInputs) throws DataSubmitException {
		for (InputValidatorData userInput : userInputs) {
			this.validateType(element, userInput);

			for (InputRule rule : element.getRules()) {
				String rhsColumn = "";
				String rhsTable = "";
				if (rule.getValue().contains(".")) {
					rhsTable = rule.getValue().split("\\.")[0];
					rhsColumn = rule.getValue().split("\\.")[1];
				}

				String lhsTable = rule.getTable();
				String lhsColumn = rule.getColumn();
				if (lhsTable.equals(userInput.table) || rhsTable.equals(userInput.table)) {
					if (!lhsColumn.equals(userInput.column)) {
						if (rhsColumn.equals(userInput.column)) {
							Object inputValue = null;
							Object ruleValue = this.parse(userInput.cellValue.getValue(), userInput.type);
							if (element instanceof WebFormSource) {
								inputValue = this.getFieldValue((WebFormSource) element, rule.getTable(),
										rule.getColumn(), userInput.cellValue);
							} else if (element instanceof WebFormSink) {
								inputValue = this.getFieldValue((WebFormSink) element, rule.getColumn(),
										userInput.cellValue);
							}

							if (inputValue == null) {
								throw new DataSubmitException(
										new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_INVALID_RULE,
												new Object[] { userInput.cellValue.getValue(), rhsColumn, rhsTable }));
							}

							if (!this.validate(rule, inputValue, ruleValue)) {
								throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_INVALID,
										new Object[] { userInput.cellValue.getValue(), rhsColumn, rhsTable }));
							}
						}
					} else {
						Object inputValue = this.parse(userInput.cellValue.getValue(), userInput.type, false);
						Object ruleValue = null;
						switch (rule.getType()) {
						case FIELD:
							if (!(element instanceof WebFormSource) && !(element instanceof WebFormSink)) {
								Assert.state(false);
								ruleValue = null;
							} else {
								InputValidatorData ruleInput = this.getRuleRightColumnInput(rule, userInputs);
								if (ruleInput != null) {
									ruleValue = this.parse(ruleInput.cellValue.getValue(), ruleInput.type);
								} else if (element instanceof WebFormSource) {
									ruleValue = this.getFieldValue((WebFormSource) element, rule, userInput.cellValue);
								} else if (element instanceof WebFormSink) {
									ruleValue = this.getFieldValue((WebFormSink) element, rule, userInput.cellValue);
								}
							}
							break;
						case STRING:
						case NUMERIC:
						case DATE:
							ruleValue = this.parse(rule.getValue(), rule.getType().toSqlType());
							break;
						default:
							Assert.state(false);
							ruleValue = null;
						}

						if (ruleValue == null) {
							throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_INVALID_RULE,
									new Object[] { rule.getValue(), rule.getColumn(), rule.getTable() }));
						}

						if (!this.validate(rule, inputValue, ruleValue)) {
							throw new DataSubmitException(
									new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_INVALID, new Object[] {
											userInput.cellValue.getValue(), userInput.column, rule.getTable() }));
						}
					}
				}
			}
		}

	}

	private void validateType(Validatable element, InputValidatorData input) throws DataSubmitException {
		CustomType type = this.customizeDao.getColumnType(input.table, input.column);
		String value = input.cellValue.getValue();
		if (type != null) {
			if (!Validation.isValid(type, value)) {
				Message msg;
				switch (type) {
				case EMAIL:
					msg = new Message(Messages.Key.CUSTOMIZE_ERROR_VALUE_EMAIL, new Object[] { input.column });
					break;
				case TEXT:
					msg = new Message(Messages.Key.CUSTOMIZE_ERROR_VALUE_TEXT, new Object[] { input.column });
					break;
				case URL:
					msg = new Message(Messages.Key.CUSTOMIZE_ERROR_VALUE_URL, new Object[] { input.column });
					break;
				case COMMENT:
					msg = new Message(Messages.Key.CUSTOMIZE_ERROR_VALUE_COMMENT, new Object[] { input.column });
					break;
				case NUMERIC:
					msg = new Message(Messages.Key.CUSTOMIZE_ERROR_VALUE_NUMERIC, new Object[] { input.column });
					break;
				default:
					msg = new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_INVALID,
							new Object[] { value, input.column, input.table });
				}

				throw new DataSubmitException(msg);
			}

			if (type.equals(CustomType.DATE)) {
				Date date = Parse.date(value);
				if (!value.isEmpty() && date == null) {
					throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_INVALID,
							new Object[] { value, input.column, input.table }));
				}

				if (!this.customizeManager.isDateValidForTable(input.column, date, input.table)) {
					throw new DataSubmitException(
							new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_DATE_LOCKED_NOT_IN_CALENDAR,
									new Object[] { value, input.column, input.table }));
				}
			}
		}

	}

	private InputValidatorData getRuleRightColumnInput(InputRule rule, InputValidatorData[] inputs) {
		String ruleValue = rule.getValue();
		String ruleRightTable = "";
		String ruleRightColumn = "";
		if (rule.getType() == InputRule.Type.FIELD) {
			String[] splitted = ruleValue.split("\\.");
			ruleRightTable = splitted[0];
			ruleRightColumn = splitted[1];
		}

		for (InputValidatorData input : inputs) {
			if (rule.getElementId() == input.cellValue.getElementId() && ruleRightColumn.equalsIgnoreCase(input.column)
					&& ruleRightTable.equalsIgnoreCase(input.table)) {
				return input;
			}
		}

		return null;
	}

	class InputValidatorData {
		private String table;
		private String column;
		private int type;
		private CellValue cellValue;

		InputValidatorData(String table, String column, int type, CellValue cellValue) {
			this.table = table;
			this.column = column;
			this.type = type;
			this.cellValue = cellValue;
		}
	}
}
