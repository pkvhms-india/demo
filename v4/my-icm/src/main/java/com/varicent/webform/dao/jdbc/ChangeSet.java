package com.varicent.webform.dao.jdbc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcOperations;

import com.varicent.common.audit.dao.AuditDao;
import com.varicent.common.history.dao.HistoryDao;
import com.varicent.common.query.domain.FullInsertDefinition;
import com.varicent.common.query.domain.InsertDefinition;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.UpdateDefinition;
import com.varicent.common.query.sql.insert.FullInsertBuilder;
import com.varicent.common.query.sql.insert.InsertBuilder;
import com.varicent.common.query.sql.update.UpdateBuilder;
import com.varicent.common.reference.dao.ReferenceDao;
import com.varicent.common.reference.domain.Reference;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.schema.TableDefinition;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.GlobalLockException;
import com.varicent.core.exceptions.IllegalValueException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.customize.dao.CustomizeDao;
import com.varicent.customize.domain.CustomType;
import com.varicent.security.domain.UserAccount;

class ChangeSet implements IChangeSet {
	private final JdbcOperations operations;
	private final AuditDao auditDao;
	private final CustomizeDao customizeDao;
	private final HistoryDao historyDao;
	private final ReferenceDao referenceDao;
	private final List<InsertDefinition> valueInserts;
	private final List<FullInsertDefinition> queryInserts;
	private final List<UpdateDefinition> updates;
	private final WebFormCache cache;
	private final String webformName;

	public ChangeSet(String webformName, DataSource ds, AuditDao auditDao, HistoryDao historyDao,
			CustomizeDao customizeDao, ReferenceDao referenceDao, WebFormCache cache) {
		this.webformName = webformName;
		this.operations = Database.getOperations(ds);
		this.auditDao = auditDao;
		this.customizeDao = customizeDao;
		this.historyDao = historyDao;
		this.referenceDao = referenceDao;
		this.valueInserts = new ArrayList();
		this.queryInserts = new ArrayList();
		this.updates = new ArrayList();
		this.cache = cache;
	}

	public void addTerritoryInsert(String territoryTable, QueryDefinition territoryRowQuery)
			throws DataSubmitException {
		this.queryInserts.add(new FullInsertDefinition(territoryTable, territoryRowQuery));
	}

	@Override
	public void addSinkChange(String table, Map<String, String> insertValues) throws IllegalValueException {
		TableDefinition tableDefinition = this.cache.getTable(table);
		String tableName = tableDefinition.getName();
		List<ColumnDefinition> columns = tableDefinition.getColumns();
		List<String> columnNames = new ArrayList();

		for (ColumnDefinition cd : columns) {
			columnNames.add(cd.getName());
		}

		InsertDefinition insert = new InsertDefinition(table, columnNames);
		int i = 0;

		for (int n = columns.size(); i < n; ++i) {
			ColumnDefinition column = columns.get(i);
			String columnName = column.getName();
			boolean capitalizeStringKeyColumns = true;
			if (ColumnDefinition.getColumnCustomType(column, this.operations) == CustomType.LIST) {
				Reference reference = this.referenceDao.getReference(tableName, columnName);
				String referencedTableType = this.customizeDao.getCustomTableType(reference.getReferencedTable());
				capitalizeStringKeyColumns = referencedTableType != null && !referencedTableType.startsWith("Plcm");
			}

			insert.addValue(column, insertValues.get(columnName), capitalizeStringKeyColumns);
		}

		this.valueInserts.add(insert);
	}

	@Override
	public void addSourceChange(String table, Map<String, String> changedCols, List<Object> row)
			throws IllegalValueException {
		TableDefinition tableDef = this.cache.getTable(table);
		this.updates.add(ChangeSetUtils.generateUpdateDef(tableDef, changedCols,
				ChangeSetUtils.getUnchangedCols(tableDef.getColumns(), changedCols, row)));
	}

	@Override
	public void commit() throws DataSubmitException, GlobalLockException {
		FullInsertBuilder fib = Database.getFullInsertBuilder();
		InsertBuilder ib = Database.getInsertBuilder();
		UpdateBuilder ub = Database.getUpdateBuilder();

		try {
			this.historyDao.beginRevision();

			for (InsertDefinition insert : this.valueInserts) {
				if (this.operations.update(ib.toSql(insert)) == 0) {
					throw new DataSubmitException(
							new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
				}

				this.historyDao.assignRevision();
				this.auditDao.logRevision(new Message(Messages.Key.MODULE_WEBFORMS, new Object[0]),
						new Message(Messages.Key.EVENT_WEBFORM_INSERT_SUBMIT, new Object[0]),
						new Message(Messages.Key.EVENT_WEBFORM_INSERT_SUBMIT_MESSAGE, new Object[] { this.webformName,
								insert.getValueString(), UserAccount.getCurrent().GetFormattedUserName() }));
			}

			for (FullInsertDefinition insert : this.queryInserts) {
				if (this.operations.update(fib.toSql(insert)) == 0) {
					throw new DataSubmitException(
							new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
				}

				this.historyDao.assignRevision();
				this.auditDao.logRevision(new Message(Messages.Key.MODULE_WEBFORMS, new Object[0]),
						new Message(Messages.Key.EVENT_WEBFORM_INSERT_SUBMIT, new Object[0]),
						new Message(Messages.Key.EVENT_WEBFORM_INSERT_SUBMIT_MESSAGE, new Object[] { this.webformName,
								"*", UserAccount.getCurrent().GetFormattedUserName() }));
			}

			for (UpdateDefinition update : this.updates) {
				if (this.operations.update(ub.toSql(update)) == 0) {
					throw new DataSubmitException(
							new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
				}

				this.historyDao.assignRevision();
				this.auditDao.logRevision(new Message(Messages.Key.MODULE_WEBFORMS, new Object[0]),
						new Message(Messages.Key.EVENT_WEBFORM_UPDATE_SUBMIT, new Object[0]),
						new Message(Messages.Key.EVENT_WEBFORM_UPDATE_SUBMIT_MESSAGE, new Object[] { this.webformName,
								update.getValueString(), UserAccount.getCurrent().GetFormattedUserName() }));
			}
		} catch (DataIntegrityViolationException e) {
			ChangeSetUtils.handleDataIntegrityException(e);
		} finally {
			this.historyDao.endRevision();
		}

	}
}
