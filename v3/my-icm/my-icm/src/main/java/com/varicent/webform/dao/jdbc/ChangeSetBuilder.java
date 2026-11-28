package com.varicent.webform.dao.jdbc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.opensaml.xml.util.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.stereotype.Component;

import com.varicent.common.audit.dao.AuditDao;
import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.history.dao.HistoryDao;
import com.varicent.common.port.domain.Port;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.reference.dao.ReferenceDao;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.common.time.dao.TimeDao;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.schema.Schema;
import com.varicent.core.database.schema.TableDefinition;
import com.varicent.core.database.support.RowUtils;
import com.varicent.core.exceptions.CycleException;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.IllegalValueException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.customize.dao.CustomizeDao;
import com.varicent.customize.dao.jdbc.JdbcCustomizeDaoImpl;
import com.varicent.customize.domain.CustomType;
import com.varicent.customize.web.CustomizeValidator;
import com.varicent.webform.domain.ColumnOptions;
import com.varicent.webform.domain.WebFormFilter;
import com.varicent.webform.domain.WebFormSink;
import com.varicent.webform.domain.WebFormSource;
import com.varicent.webform.domain.ui.CellValue;

@Component
class ChangeSetBuilder {
	private final DataSource ds;
	private final JdbcOperations operations;
	private final AuditDao auditDao;
	private final CustomizeDao customizeDao;
	private final HistoryDao historyDao;
	private final TimeDao timeDao;
	private final SchemaDao schemaDao;
	private final ReferenceDao referenceDao;
	private final ConcurrencyDao concurrencyDao;
	private final InputValidator validator;

	@Autowired
	public ChangeSetBuilder(DataSource ds, AuditDao auditDao, HistoryDao historyDao, CustomizeDao customizeDao,
			TimeDao timeDao, SchemaDao schemaDao, ReferenceDao referenceDao, ConcurrencyDao concurrencyDao,
			InputValidator validator) {
		this.ds = ds;
		this.operations = Database.getOperations(ds);
		this.auditDao = auditDao;
		this.customizeDao = customizeDao;
		this.historyDao = historyDao;
		this.timeDao = timeDao;
		this.schemaDao = schemaDao;
		this.referenceDao = referenceDao;
		this.concurrencyDao = concurrencyDao;
		this.validator = validator;
	}

	public IChangeSet getChanges(int formId, String formName, List<WebFormFilter> formFilters,
			Map<Integer, String> filterValues, UserInput input, Map<String, Port> portMap, WebFormCache cache,
			boolean isFormProtected) throws DataSubmitException, DatabaseConcurrencyException, CycleException {
		IChangeSet changes;
		if (isFormProtected) {
			changes = new AdminApprovalChangeSet(this.ds, this.concurrencyDao, cache);
		} else if (this.concurrencyDao.isGlobalLocked()) {
			changes = new BufferChangeSet(formId, this.schemaDao, this.ds, this.referenceDao, this.concurrencyDao,
					portMap, cache, (IChangeSet) null);
		} else {
			IChangeSet actualChangeSet = new ChangeSet(formName, this.ds, this.auditDao, this.historyDao,
					this.customizeDao, this.referenceDao, cache);
			changes = new BufferChangeSet(formId, this.schemaDao, this.ds, this.referenceDao, this.concurrencyDao,
					portMap, cache, actualChangeSet);
		}

		this.addSourceChanges(changes, formId, input, cache);
		this.addSinkChanges(changes, formId, input, cache);
		return changes;
	}

	private void addSinkChanges(IChangeSet changes, int formID, UserInput input, WebFormCache cache)
			throws DataSubmitException {
		for (WebFormSink sink : input.getSinks()) {
			Collection<UserInput.Row> rows = input.getSinkRows(sink.getId());
			TableDefinition table = sink.getTable();
			String tableName = table.getName();
			List<ColumnDefinition> columns = table.getColumns();

			for (UserInput.Row row : rows) {
				sink.setValues(row.getValues());
				Map<String, String> insertValues = new HashMap();

				try {
					int i = 0;

					for (int n = columns.size(); i < n; ++i) {
						ColumnDefinition column = columns.get(i);
						ColumnOptions options = sink.getOptions(i);
						CellValue cellValue = sink.getValue(i);
						if (options.isRequired() && (cellValue == null || cellValue.isEmpty())) {
							throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_REQUIRED_FIELD,
									new Object[] { tableName, column.getDisplayName() }));
						}

						if (cellValue == null) {
							insertValues.put(column.getName(), "");
						} else {
							String value = cellValue.getValue();
							insertValues.put(column.getName(), value);
						}
					}

					this.validator.validate(sink, row);
					if (this.timeDao.isLockedRow(tableName, this.getDataRow(table, sink.getValues()), this.schemaDao)) {
						throw new DataSubmitException(
								new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_LOCKED_PERIOD, new Object[0]));
					}

					changes.addSinkChange(tableName, insertValues);
				} catch (IllegalValueException e) {
					CustomType type = JdbcCustomizeDaoImpl.getColumnCustomType(e.getTable(), e.getColumn(),
							this.operations);
					Message message = CustomizeValidator.getErrorMessage(type, false, e.getValue(), e.getColumnAlias(),
							e.getTable());
					throw new DataSubmitException(message);
				}
			}
		}

	}

	private void addSourceChanges(IChangeSet changes, int formID, UserInput input, WebFormCache cache)
			throws DataSubmitException, DatabaseConcurrencyException, CycleException {
		Map<String, List<ChangedRow>> allChangedRowsMap = new HashMap();

		for (WebFormSource source : input.getSources()) {
			Collection<UserInput.Row> rows = input.getSourceRows(source.getId());
			int old_rows_size = rows.size();
			if (!rows.isEmpty()) {
				SqlRowSet data = source.getData();
				String tableName = source.getMainSource();
				TableDefinition table = new TableDefinition(tableName, this.schemaDao.getColumns(tableName));
				List<ColumnDefinition> tableColumns = table.getColumns();
				Map<String, ChangedRow> hashKeyMap = new HashMap();

				for (UserInput.Row row : rows) {
					Map<String, String> changedCols = new HashMap();

					for (CellValue value : row.getValues()) {
						ColumnOptions options = source.getOptions(value.getColumn());
						String editedColumnName = data.getMetaData().getColumnName(value.getColumn() + 1);
						ColumnDefinition editedColumn = cache.getTable(tableName).getColumn(editedColumnName);
						if (options.isRequired() && value.isEmpty()) {
							throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_REQUIRED_FIELD,
									new Object[] { "*", editedColumn.getDisplayName() }));
						}

						changedCols.put(editedColumn.getName(), value.getValue());
					}

					this.validator.validate(source, row);
					if (rows.size() > 0) {
						hashKeyMap.put(row.getValues().get(0).getHashKey(), new ChangedRow(changedCols));
					}
				}

				if (!data.first()) {
					throw new DatabaseConcurrencyException(
							new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
				}

				do {
					String hashKey = this.getHashKey(data);
					if (hashKeyMap.containsKey(hashKey)) {
						String bufferTable = ChangeSetUtils.getWFBufferTable(tableName);
						List<Object> dataRow = this.getDataRow(bufferTable, tableColumns, data);
						if (dataRow == null) {
							dataRow = this.getDataRow(tableName, tableColumns, data);
						}

						if (dataRow == null) {
							throw new DatabaseConcurrencyException(
									new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
						}

						hashKeyMap.get(hashKey).setDataRow(dataRow);
					}
				} while (data.next());

				if (!allChangedRowsMap.containsKey(tableName)) {
					allChangedRowsMap.put(tableName, new ArrayList());
				}

				for (ChangedRow row : hashKeyMap.values()) {
					allChangedRowsMap.get(tableName).add(row);
				}

				if (old_rows_size != rows.size()) {
					throw new DatabaseConcurrencyException(
							new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
				}
			}
		}

		for (String tableName : allChangedRowsMap.keySet()) {
			if (this.validator.createsCycle(tableName, allChangedRowsMap.get(tableName),
					this.concurrencyDao.isGlobalLocked())) {
				throw new CycleException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CYCLE_CREATED, new Object[0]));
			}

			for (ChangedRow row : allChangedRowsMap.get(tableName)) {
				List<Object> dataRow = row.getDataRow();
				if (dataRow == null) {
					throw new DatabaseConcurrencyException(
							new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
				}

				if (this.timeDao.isLockedRow(tableName, dataRow, this.schemaDao)) {
					throw new DataSubmitException(
							new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_LOCKED_ROW, new Object[0]));
				}

				try {
					changes.addSourceChange(tableName, row.getChangedColumns(), dataRow);
				} catch (IllegalValueException e) {
					CustomType type = JdbcCustomizeDaoImpl.getColumnCustomType(e.getTable(), e.getColumn(),
							this.operations);
					Message message = CustomizeValidator.getErrorMessage(type, false, e.getValue(), e.getColumnAlias(),
							e.getTable());
					throw new DataSubmitException(message);
				}
			}
		}

	}

	List<Object> getRows(SqlRowSet data, List<ColumnDefinition> tableColumns) {
		List<Object> dataRow = new ArrayList();

		for (ColumnDefinition column : tableColumns) {
			String columnName = column.getName();
			if (column.isKey()) {
				dataRow.add(data.getObject("_" + columnName));
			} else {
				dataRow.add(data.getObject(columnName));
			}
		}

		return dataRow;
	}

	String getHashKey(SqlRowSet data) {
		return Base64.encodeBytes((byte[]) data.getObject("_HashAlias"));
	}

	private List<Object> getDataRow(String table, List<ColumnDefinition> columns, SqlRowSet data) {
		QueryDefinition query = new QueryDefinition(table);

		for (ColumnDefinition column : columns) {
			String columnName = column.getName();
			query.select(table, columnName);
			if (column.isKey()) {
				query.newConstraint(table, columnName, Constraint.Operator.Equals, data.getObject("_" + columnName));
			}
		}

		QueryBuilder qb = Database.getQueryBuilder();
		SqlRowSet resultData = this.operations.queryForRowSet(qb.toSql(query));
		return resultData.next() ? RowUtils.getRow(resultData) : null;
	}

	private List<Object> getDataRow(TableDefinition table, CellValue[] values) {
		List<ColumnDefinition> columns = table.getColumns();
		List<Object> row = new ArrayList();
		int i = 0;

		for (int n = columns.size(); i < n; ++i) {
			ColumnDefinition column = columns.get(i);
			CellValue cellValue = values[i];
			row.add(Schema.parse(cellValue == null ? "" : cellValue.getValue(), column.getType(), false));
		}

		return row;
	}
}
