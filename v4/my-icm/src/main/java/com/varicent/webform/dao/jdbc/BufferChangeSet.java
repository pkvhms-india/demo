package com.varicent.webform.dao.jdbc;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcOperations;

import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.port.domain.Port;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.FullInsertDefinition;
import com.varicent.common.query.domain.InsertDefinition;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.UpdateDefinition;
import com.varicent.common.query.sql.insert.FullInsertBuilder;
import com.varicent.common.query.sql.insert.InsertBuilder;
import com.varicent.common.query.sql.update.UpdateBuilder;
import com.varicent.common.reference.dao.ReferenceDao;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.schema.TableDefinition;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.GlobalLockException;
import com.varicent.core.exceptions.IllegalValueException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.core.text.Parse;
import com.varicent.security.domain.UserAccount;

class BufferChangeSet implements IChangeSet {
	public static final String _PayeeID = "_PayeeID";
	public static final String _ID = "_ID";
	public static final String _WebFormID = "_WebFormID";
	public static final String _Type = "_Type";
	public static final String _Created = "_Created";
	public static final String EDIT_WEB_FORM_TABLE_PREFIX = "_WFDE_";
	private final JdbcOperations operations;
	private final ConcurrencyDao concurrencyDao;
	private final WebFormCache cache;
	private Map<String, List<Map<String, String>>> insertRows;
	private Map<String, List<EditedRow>> updateRows;
	private Map<String, List<UpdateDefinition>> bufferUpdates;
	private final List<FullInsertDefinition> lockedTerriInserts;
	private int formId;
	private IChangeSet backupChangeSet;
	private BufferMerger bufferMerger;

	public BufferChangeSet(int formId, SchemaDao schemaDao, DataSource ds, ReferenceDao referenceDao,
			ConcurrencyDao concurrencyDao, Map<String, Port> portMap, WebFormCache cache, IChangeSet backupChangeSet) {
		this.operations = Database.getOperations(ds);
		this.formId = formId;
		this.concurrencyDao = concurrencyDao;
		this.cache = cache;
		this.lockedTerriInserts = new ArrayList();
		this.insertRows = new HashMap();
		this.updateRows = new HashMap();
		this.bufferUpdates = new HashMap();
		this.bufferMerger = new BufferMerger(schemaDao, concurrencyDao, cache, portMap, this.operations);
		this.backupChangeSet = backupChangeSet;
	}

	boolean hasDuplicateMultiSelect(String territoryTable, QueryDefinition territoryRowQuery) {
		QueryDefinition actualTableCountQ = this.duplicateMultiSelectCount(territoryTable, territoryTable,
				territoryRowQuery);
		QueryDefinition bufferTableCountQ = this.duplicateMultiSelectCount(territoryTable,
				ChangeSetUtils.getWFBufferTable(territoryTable), territoryRowQuery);
		return this.operations.queryForObject(actualTableCountQ.toSql(), Integer.class) > 0
				|| this.operations.queryForObject(bufferTableCountQ.toSql(), Integer.class) > 0;
	}

	QueryDefinition duplicateMultiSelectCount(String territoryTable, String checkTable,
			QueryDefinition territoryRowQuery) {
		List<ColumnDefinition> cols = this.cache.getTable(territoryTable).getColumns();
		String newRowsAlias = "_newRows";
		QueryDefinition newRows = new QueryDefinition(territoryRowQuery, newRowsAlias);
		Join tableJoin = new Join(checkTable, territoryTable, Join.Type.INNER);

		for (ColumnDefinition colDef : cols) {
			newRows.select(newRowsAlias, colDef.getName());
			tableJoin.newConstraint(territoryTable, colDef.getName(), Constraint.Operator.Equals, newRowsAlias,
					colDef.getName());
		}

		newRows.joinWith(tableJoin);
		QueryDefinition countQ = new QueryDefinition(newRows, "_count");
		countQ.selectCount();
		return countQ;
	}

	boolean insertIntoBufferTable(String table) {
		return this.concurrencyDao.isGlobalLocked()
				|| !this.concurrencyDao.BufferTableEmpty(ChangeSetUtils.getWFBufferTable(table));
	}

	@Override
	public void addSinkChange(String table, Map<String, String> values) throws IllegalValueException {
		if (this.insertIntoBufferTable(table)) {
			if (!this.insertRows.containsKey(table)) {
				this.insertRows.put(table, new ArrayList());
			}

			Map<String, String> stringVals = new HashMap();

			for (String col : values.keySet()) {
				stringVals.put(col, values.get(col));
			}

			this.insertRows.get(table).add(stringVals);
		} else if (this.backupChangeSet != null) {
			this.backupChangeSet.addSinkChange(table, values);
		}

	}

	boolean updateToBufferTable(String table, Map<String, Object> keyCols) {
		if (this.concurrencyDao.isGlobalLocked()) {
			return true;
		} else {
			QueryDefinition qd = new QueryDefinition(ChangeSetUtils.getWFBufferTable(table));
			qd.selectCount();
			String bufferTable = ChangeSetUtils.getWFBufferTable(table);

			for (Map.Entry<String, Object> entry : keyCols.entrySet()) {
				qd.newConstraint(bufferTable, entry.getKey(), Constraint.Operator.Equals, entry.getValue());
			}

			return this.operations.queryForObject(qd.toSql(), Integer.class) > 0;
		}
	}

	@Override
	public void addSourceChange(String table, Map<String, String> changedCols, List<Object> dataRow)
			throws IllegalValueException {
		TableDefinition tableDef = this.cache.getTable(table);
		List<ColumnDefinition> colDefs = tableDef.getColumns();
		Map<String, Object> keyCols = ChangeSetUtils.getKeyCols(colDefs, dataRow);
		Map<String, Object> unchangedCol = ChangeSetUtils.getUnchangedCols(colDefs, changedCols, dataRow);
		if (this.updateToBufferTable(table, keyCols)) {
			if (!this.updateRows.containsKey(table)) {
				this.updateRows.put(table, new ArrayList());
				this.bufferUpdates.put(table, new ArrayList());
			}

			this.updateRows.get(table).add(new EditedRow(changedCols, unchangedCol));
			UpdateDefinition update = this.generateUpdateDef(table, changedCols, keyCols);
			this.bufferUpdates.get(table).add(update);
		} else if (this.backupChangeSet != null) {
			this.backupChangeSet.addSourceChange(table, changedCols, dataRow);
		}

	}

	UpdateDefinition generateUpdateDef(String table, Map<String, String> changedCols, Map<String, Object> keyCols)
			throws IllegalValueException {
		String bufferTable = ChangeSetUtils.getWFBufferTable(table);
		UpdateDefinition update = new UpdateDefinition(bufferTable);
		update.set("_PayeeID", UserAccount.getCurrent().getPayeeId());
		update.set("_WebFormID", this.formId);
		update.setSystemDateTime("_Created");

		for (String col : changedCols.keySet()) {
			update.set(this.cache.getTable(table).getColumn(col), changedCols.get(col));
		}

		for (Map.Entry<String, Object> entry : keyCols.entrySet()) {
			Object val = entry.getValue();
			if (val == null) {
				update.newNullConstraint(bufferTable, entry.getKey(), true);
			} else {
				update.newConstraint(bufferTable, entry.getKey(), Constraint.Operator.Equals, val);
			}
		}

		return update;
	}

	void processBufferInserts() throws DataSubmitException, IllegalValueException {
		for (String table : this.insertRows.keySet()) {
			for (Map<String, String> row : this.insertRows.get(table)) {
				this.RowExistsInBufferOrActualTable(this.cache.getTable(table), row);
				InsertBuilder ib = Database.getInsertBuilder();
				InsertDefinition insert = this.getSinkInsert(this.cache.getTable(table), row);
				if (this.operations.update(ib.toSql(insert)) == 0) {
					throw new DataSubmitException(
							new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
				}
			}
		}

		for (FullInsertDefinition terri : this.lockedTerriInserts) {
			FullInsertBuilder fib = Database.getFullInsertBuilder();
			if (this.operations.update(fib.toSql(terri)) == 0) {
				throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
			}
		}

	}

	void RowExistsInBufferOrActualTable(TableDefinition tableDef, Map<String, String> row) throws DataSubmitException {
		String table = tableDef.getName();
		QueryDefinition bufferqd = new QueryDefinition(ChangeSetUtils.getWFBufferTable(table));
		bufferqd.selectCount();
		QueryDefinition qd = new QueryDefinition(table);
		qd.selectCount();

		for (ColumnDefinition colDef : tableDef.getColumns()) {
			String obj = row.get(colDef.getName());
			String colName = colDef.getName();
			if (colDef.isKey()) {
				if (obj == null) {
					bufferqd.newConstraint(ChangeSetUtils.getWFBufferTable(table), colName, Constraint.Operator.Equals,
							"");
					qd.newConstraint(table, colName, Constraint.Operator.Equals, "");
				} else {
					String upperCaseKeyColValue = obj.toUpperCase();
					bufferqd.newConstraint(ChangeSetUtils.getWFBufferTable(table), colName, Constraint.Operator.Equals,
							upperCaseKeyColValue);
					qd.newConstraint(table, colName, Constraint.Operator.Equals, upperCaseKeyColValue);
				}
			}
		}

		if (this.operations.queryForObject(bufferqd.toSql(), Integer.class) > 0
				|| this.operations.queryForObject(qd.toSql(), Integer.class) > 0) {
			throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_INTEGRITY, new Object[0]));
		}
	}

	void processBufferUpdates() throws DataSubmitException, IllegalValueException {
		UpdateBuilder ub = Database.getUpdateBuilder();
		InsertBuilder ib = Database.getInsertBuilder();

		for (String table : this.updateRows.keySet()) {
			List<EditedRow> rows = this.updateRows.get(table);

			for (int i = 0; i < rows.size(); ++i) {
				UpdateDefinition ud = this.bufferUpdates.get(table).get(i);
				if (this.operations.update(ub.toSql(ud)) == 0) {
					EditedRow row = rows.get(i);
					InsertDefinition insert = this.getSourceInsert(this.cache.getTable(table), row);
					if (this.operations.update(ib.toSql(insert)) == 0) {
						throw new DataSubmitException(
								new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
					}
				}
			}
		}

	}

	InsertDefinition getSourceInsert(TableDefinition table, EditedRow row) throws IllegalValueException {
		InsertDefinition lockedInsert = this.getBaseInsertDef(table, BufferChangeSet.Action.Update);

		for (ColumnDefinition colDef : this.cache.getTable(table.getName()).getColumns()) {
			String col = colDef.getName();
			if (row.changedCols.containsKey(col)) {
				lockedInsert.addValue(colDef, row.getChanged(col));
			} else {
				this.addInsertVal(lockedInsert, colDef, row.getUnchanged(col));
			}
		}

		return lockedInsert;
	}

	void addInsertVal(InsertDefinition insert, ColumnDefinition colDef, Object obj) throws IllegalValueException {
		if (obj == null) {
			if (colDef.isNullable()) {
				insert.addNullValue();
			} else {
				insert.addValue(colDef, "");
			}
		} else if (colDef.isDateTime()) {
			if (obj instanceof Date) {
				insert.addValue((Date) obj);
			} else if (obj instanceof java.sql.Date) {
				insert.addValue((java.sql.Date) obj);
			} else if (obj instanceof Timestamp) {
				insert.addValue((Timestamp) obj);
			} else if (Parse.date(obj.toString()) != null) {
				insert.addValue(Parse.date(obj.toString()));
			} else {
				insert.addValue(colDef, obj.toString());
			}
		} else if (colDef.isNumeric() && obj instanceof BigDecimal) {
			insert.addValue((BigDecimal) obj);
		} else {
			insert.addValue(colDef, obj.toString());
		}

	}

	InsertDefinition getBaseInsertDef(TableDefinition table, Action action) {
		List<String> columnNames = new ArrayList();
		columnNames.add("_PayeeID");
		columnNames.add("_WebFormID");
		columnNames.add("_Type");
		columnNames.add("_Created");

		for (ColumnDefinition cd : table.getColumns()) {
			columnNames.add(cd.getName());
		}

		InsertDefinition insert = new InsertDefinition(ChangeSetUtils.getWFBufferTable(table.getName()), columnNames);
		insert.addValue(UserAccount.getCurrent().getPayeeId());
		insert.addValue(this.formId);
		insert.addValue(action.getValue());
		insert.addSystemDateTime();
		return insert;
	}

	InsertDefinition getSinkInsert(TableDefinition table, Map<String, String> row) throws IllegalValueException {
		InsertDefinition insert = this.getBaseInsertDef(table, BufferChangeSet.Action.Insert);

		for (ColumnDefinition colDef : table.getColumns()) {
			this.addInsertVal(insert, colDef, row.get(colDef.getName()));
		}

		return insert;
	}

	@Override
	public void commit() throws DataSubmitException, GlobalLockException {
		try {
			this.processBufferInserts();
			this.processBufferUpdates();
			if (this.backupChangeSet != null) {
				this.backupChangeSet.commit();
			}
		} catch (DataIntegrityViolationException e) {
			ChangeSetUtils.handleDataIntegrityException(e);
		} catch (IllegalValueException e) {
			throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_INVALID,
					new Object[] { e.getValue(), e.getColumnAlias(), e.getTable() }));
		}

	}

	static enum Action {
		Insert(0), Update(1);

		private int value;

		private Action(int value) {
			this.value = value;
		}

		public int getValue() {
			return this.value;
		}
	}

	class EditedRow {
		public Map<String, String> changedCols;
		public Map<String, Object> unchangedCols;

		public EditedRow(Map<String, String> changedCols, Map<String, Object> unchangedCols) {
			this.changedCols = changedCols;
			this.unchangedCols = unchangedCols;
		}

		public Object getUnchanged(String colName) {
			return this.unchangedCols.get(colName);
		}

		public String getChanged(String col) {
			return this.changedCols.get(col);
		}
	}
}
