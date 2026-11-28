package com.varicent.webform.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;

import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.DataField;
import com.varicent.common.query.domain.FullInsertDefinition;
import com.varicent.common.query.domain.InsertDefinition;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.UpdateDefinition;
import com.varicent.common.query.domain.UpdateSourceItem;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.query.sql.insert.InsertBuilder;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.schema.Schema;
import com.varicent.core.database.schema.TableDefinition;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.GlobalLockException;
import com.varicent.core.exceptions.IllegalValueException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.customize.domain.EditOperation;
import com.varicent.security.domain.UserAccount;

class AdminApprovalChangeSet implements IChangeSet {
	private static final List<String> METADATA_COLUMNS = Arrays.asList("_PayeeID_", "_Created_", "_Operation_");
	private final JdbcOperations operations;
	private final ConcurrencyDao concurrencyDao;
	private final WebFormCache cache;
	private final List<InsertDefinition> valueInserts;
	private final List<FullInsertDefinition> queryInserts;
	private final List<UpdateDefinition> updates;
	private final Map<UpdateDefinition, List<Object>> rowsByUpdate;

	public AdminApprovalChangeSet(DataSource ds, ConcurrencyDao concurrencyDao, WebFormCache cache) {
		this.operations = Database.getOperations(ds);
		this.concurrencyDao = concurrencyDao;
		this.cache = cache;
		this.valueInserts = new ArrayList();
		this.queryInserts = new ArrayList();
		this.updates = new ArrayList();
		this.rowsByUpdate = new HashMap();
	}

	public void addTerritoryInsert(String territoryTable, QueryDefinition territoryRowQuery)
			throws DataSubmitException {
		this.queryInserts.add(new FullInsertDefinition(territoryTable, territoryRowQuery));
	}

	@Override
	public void addSinkChange(String table, Map<String, String> insertValues) throws IllegalValueException {
		InsertDefinition insert = new InsertDefinition(table);
		List<ColumnDefinition> columns = this.cache.getTable(table).getColumns();
		int i = 0;

		for (int n = columns.size(); i < n; ++i) {
			ColumnDefinition column = columns.get(i);
			if (!column.getName().equals("EffStart_") && !column.getName().equals("EffEnd_")) {
				insert.addValue(column, insertValues.get(column.getName()));
			}
		}

		this.valueInserts.add(insert);
	}

	@Override
	public void addSourceChange(String table, Map<String, String> changedCols, List<Object> dataRow)
			throws IllegalValueException {
		TableDefinition tableDef = this.cache.getTable(table);
		UpdateDefinition update = ChangeSetUtils.generateUpdateDef(tableDef, changedCols,
				ChangeSetUtils.getUnchangedCols(tableDef.getColumns(), changedCols, dataRow));
		this.updates.add(update);
		this.rowsByUpdate.put(update, dataRow);
	}

	@Override
	public void commit() throws DataSubmitException, GlobalLockException {
		if (this.concurrencyDao.isGlobalLocked()) {
			throw new GlobalLockException();
		} else {
			List<InsertDefinition> changes = new ArrayList();
			Set<DataField> authorizedFields = this.getAuthorizedFields();

			for (InsertDefinition insert : this.valueInserts) {
				changes.add(this.getChange(insert, authorizedFields));
			}

			for (UpdateDefinition update : this.updates) {
				changes.add(this.getChange(update, authorizedFields));
			}

			InsertBuilder ib = Database.getInsertBuilder();

			try {
				for (InsertDefinition change : changes) {
					this.operations.update(ib.toSql(change));
				}
			} catch (DataIntegrityViolationException e) {
				ChangeSetUtils.handleDataIntegrityException(e);
			}

		}
	}

	private Set<DataField> getAuthorizedFields() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = new QueryDefinition("WebDataEditColumn");
		query.selectAll();
		query.newConstraint("WebDataEditColumn", "PayeeID", Constraint.Operator.Equals, user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		List<DataField> result = this.operations.query(qb.toSql(query), new RowMapper<DataField>() {
			@Override
			public DataField mapRow(ResultSet rs, int rowNumber) throws SQLException {
				return new DataField(rs.getString("TableName"), rs.getString("ColumnName"));
			}
		});
		return new HashSet(result);
	}

	private InsertDefinition getChange(InsertDefinition insert, Set<DataField> authorizedFields)
			throws DataSubmitException {
		String table = insert.getTable();
		boolean authorized = false;

		for (DataField field : authorizedFields) {
			if (field.getTable().equals(table)) {
				authorized = true;
				break;
			}
		}

		if (!authorized) {
			throw new DataSubmitException(
					new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_RESTRICTED_TABLE, new Object[] { table }));
		} else {
			InsertDefinition change = this.getChangeBase(insert.getTable(), EditOperation.INSERT);
			List<Literal> values = insert.getValues();
			int i = 0;

			for (int n = values.size(); i < n; ++i) {
				change.addValue(values.get(i));
			}

			return change;
		}
	}

	private InsertDefinition getChange(UpdateDefinition update, Set<DataField> authorizedFields)
			throws DataSubmitException {
		InsertDefinition change = this.getChangeBase(update.getTable(), EditOperation.UPDATE);
		List<ColumnDefinition> columns = this.cache.getTable(update.getTable()).getColumns();
		List<Object> row = this.rowsByUpdate.get(update);
		HashMap<String, Literal> changes = new HashMap();

		for (int i = 0; i < update.getFields().size(); ++i) {
			changes.put(update.getFields().get(i).getColumn(), update.getSources().get(i).getLiteral());
		}

		for (ColumnDefinition column : columns) {
			DataField field = null;
			UpdateSourceItem source = null;

			for (int i = 0; i < update.getFields().size(); ++i) {
				if (update.getFields().get(i).getColumn().equals(column.getName())) {
					field = update.getFields().get(i);
					source = update.getSources().get(i);
					break;
				}
			}

			if (field != null) {
				if (!authorizedFields.contains(field)) {
					throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_RESTRICTED_FIELD,
							new Object[] { field.getTable(), field.getColumn() }));
				}

				change.addValue(source.getLiteral());
			} else {
				Object value = row.get(column.getIndex());
				if (value == null) {
					change.addNullValue();
				} else {
					change.addValue(Schema.toLiteralType(column.getType(), value), value);
				}
			}
		}

		return change;
	}

	private InsertDefinition getChangeBase(String table, EditOperation operation) {
		InsertDefinition change = new InsertDefinition(this.getChangeTable(table), this.getChangeColumns(table));
		change.addValue(UserAccount.getCurrent().getPayeeId());
		change.addSystemDateTime();
		change.addValue(operation.ordinal());
		return change;
	}

	private List<String> getChangeColumns(String table) {
		List<String> columns = new ArrayList(METADATA_COLUMNS);

		for (ColumnDefinition sourceColumn : this.cache.getTable(table).getColumns()) {
			if (!sourceColumn.getName().equals("EffStart_") && !sourceColumn.getName().equals("EffEnd_")) {
				columns.add(sourceColumn.getName());
			}
		}

		return columns;
	}

	private String getChangeTable(String table) {
		return "_WDE_" + table;
	}
}
