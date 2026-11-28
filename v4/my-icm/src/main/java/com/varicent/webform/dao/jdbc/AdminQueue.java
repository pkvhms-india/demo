package com.varicent.webform.dao.jdbc;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

import com.varicent.common.audit.dao.AuditDao;
import com.varicent.common.history.dao.HistoryDao;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.DeleteDefinition;
import com.varicent.common.query.domain.InsertDefinition;
import com.varicent.common.query.domain.UpdateDefinition;
import com.varicent.common.query.sql.delete.DeleteBuilder;
import com.varicent.common.query.sql.insert.InsertBuilder;
import com.varicent.common.query.sql.update.UpdateBuilder;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.schema.Schema;
import com.varicent.core.database.schema.TableDefinition;
import com.varicent.core.database.support.RowUtils;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.webform.domain.WebFormAdmin;
import com.varicent.webform.domain.ui.CellValue;

@Component
public class AdminQueue {
	private final JdbcOperations operations;
	private final AuditDao auditDao;

	@Autowired
	public AdminQueue(DataSource ds, AuditDao auditDao) {
		this.operations = Database.getOperations(ds);
		this.auditDao = auditDao;
	}

	public void process(int formId, UserInput input, WebFormCache cache, HistoryDao historyDao)
			throws DataSubmitException {
		Collection<WebFormAdmin> admins = input.getAdmins();
		InsertBuilder ib = Database.getInsertBuilder();
		UpdateBuilder ub = Database.getUpdateBuilder();

		try {
			historyDao.beginRevision();

			for (WebFormAdmin admin : admins) {
				Collection<UserInput.Row> rows = input.getAdminRows(admin.getId());
				String targetTable = admin.getTable().getName();
				String editTable = WebFormAdmin.getEditTable(targetTable);
				SqlRowSet data = admin.getData();

				for (UserInput.Row row : rows) {
					CellValue cellValue = row.getValues().get(0);
					WebFormAdmin.Action action = WebFormAdmin.Action.valueOf(cellValue.getValue());
					if (!data.absolute(row.getIndex() + 1)) {
						throw new DataSubmitException(
								new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
					}

					switch (action) {
					case APPROVE:
						WebFormAdmin.Operation op = WebFormAdmin.Operation.values()[data.getInt("_Operation_")];
						switch (op) {
						case UPDATE:
							UpdateDefinition update = this.getUpdate(data, targetTable, cache);
							if (this.operations.update(ub.toSql(update)) == 0) {
								throw new DataSubmitException(
										new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
							}

							historyDao.assignRevision();
							this.auditDao.logRevision(new Message(Messages.Key.MODULE_WEBFORMS, new Object[0]),
									new Message(Messages.Key.EVENT_ADMIN_APPROVE, new Object[0]),
									new Message(Messages.Key.EVENT_ADMIN_APPROVE_MESSAGE, new Object[] {
											data.getString("_PayeeID_"), update.getTable(), update.getValueString() }));
							this.clearRow(data, editTable);
							continue;
						case INSERT:
							InsertDefinition insert = this.getInsert(data, targetTable, cache);

							try {
								if (this.operations.update(ib.toSql(insert)) == 0 && this.operations
										.update(ub.toSql(this.getUpdate(data, targetTable, cache))) == 0) {
									throw new DataSubmitException(
											new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
								}
							} catch (DataIntegrityViolationException e) {
								ChangeSetUtils.handleDataIntegrityException(e);
							}

							historyDao.assignRevision();
							this.auditDao.logRevision(new Message(Messages.Key.MODULE_WEBFORMS, new Object[0]),
									new Message(Messages.Key.EVENT_ADMIN_APPROVE, new Object[0]),
									new Message(Messages.Key.EVENT_ADMIN_APPROVE_MESSAGE, new Object[] {
											data.getString("_PayeeID_"), insert.getTable(), insert.getValueString() }));
							this.clearRow(data, editTable);
							continue;
						default:
							Assert.state(false);
							continue;
						}
					case REJECT:
						List<String> values = RowUtils.getFormattedRow(data);
						values = values.subList(4, values.size());
						String payee = data.getString("_PayeeID_");
						this.auditDao
								.log(new Message(Messages.Key.MODULE_WEBFORMS, new Object[0]),
										new Message(Messages.Key.EVENT_ADMIN_REJECT, new Object[0]),
										new Message(Messages.Key.EVENT_ADMIN_REJECT_MESSAGE, new Object[] { payee,
												targetTable, StringUtils.collectionToCommaDelimitedString(values) }),
										payee);
						this.clearRow(data, editTable);
					}
				}
			}
		} finally {
			historyDao.endRevision();
		}

	}

	private void clearRow(SqlRowSet data, String editTable) {
		int editId = data.getInt("_EditID_");
		DeleteDefinition delete = new DeleteDefinition(editTable);
		delete.newConstraint(editTable, "_EditID_", Constraint.Operator.Equals, editId);
		DeleteBuilder db = Database.getDeleteBuilder();
		this.operations.update(db.toSql(delete));
	}

	private InsertDefinition getInsert(SqlRowSet data, String targetTable, WebFormCache cache) {
		TableDefinition table = cache.getTable(targetTable);
		List<ColumnDefinition> columns = table.getColumns();
		List<String> columnNames = new ArrayList();

		for (ColumnDefinition cd : columns) {
			columnNames.add(cd.getName());
		}

		InsertDefinition insert = new InsertDefinition(targetTable, columnNames);
		int i = 0;

		for (int n = columns.size(); i < n; ++i) {
			ColumnDefinition column = table.getColumn(i);
			Object value = data.getObject(5 + i);
			insert.addValue(Schema.toLiteralType(column.getType(), value), value);
		}

		return insert;
	}

	private UpdateDefinition getUpdate(SqlRowSet data, String targetTable, WebFormCache cache) {
		TableDefinition table = cache.getTable(targetTable);
		UpdateDefinition update = new UpdateDefinition(targetTable);
		int i = 0;

		for (int n = table.getColumns().size(); i < n; ++i) {
			ColumnDefinition column = table.getColumn(i);
			Object value = data.getObject(5 + i);
			update.set(column.getName(), Schema.toLiteralType(column.getType(), value), value);
			if (column.isKey()) {
				update.newConstraint(targetTable, column.getName(), Constraint.Operator.Equals, value);
			}
		}

		return update;
	}
}
