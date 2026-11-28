package com.varicent.reporting.dao.jdbc;

import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.support.rowset.SqlRowSet;

import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.query.domain.ISelectItem;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectCustom;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.support.DataStoreSourceMapper;
import com.varicent.core.database.support.PortSourceMapper;
import com.varicent.core.exceptions.InvalidWebReportException;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.customize.dao.CustomizeDao;
import com.varicent.reporting.dao.Expander.DataGridExpander;
import com.varicent.reporting.domain.DataTable;
import com.varicent.reporting.domain.ReportingConfigProperties;
import com.varicent.reporting.domain.Scope;
import com.varicent.reporting.web.ReportingCommand;

public class InputRowDataEntry extends BaseQuerySource implements ILazyLoadedAction {
	public static final String XmlNodeName = "QuerySourceFetch";
	private final JdbcOperations operations;
	private String name;
	private final List<String> variables;
	private final SchemaDao schemaDao;
	private final ConcurrencyDao concurrencyDao;
	private final CustomizeDao customizeDao;
	private boolean hideAllRows;
	private boolean mergeWithBPMPending;
	private ReportingCommand command;

	public InputRowDataEntry(CustomizeDao customizeDao, SchemaDao schemaDao, ConcurrencyDao concurrencyDao,
			DataSource ds, String name, List<String> variables, SourceDefinition source, List<String> columnNames,
			ReportingCommand command) {
		this.operations = Database.getOperations(ds);
		this.name = name;
		this.variables = variables;
		this.source = source;
		this.columnNames = columnNames;
		this.command = command;
		this.schemaDao = schemaDao;
		this.concurrencyDao = concurrencyDao;
		this.customizeDao = customizeDao;
		this.hideAllRows = false;
	}

	public void OverwriteName(String name) {
		this.name = name;
	}

	@Override
	public void execute(Scope scope) {
		scope.AddActionParameterDependency(this.name, this.variables);
		scope.add(this.name, this);
	}

	@Override
	public void forceExecute(Scope scope) throws ReportOverLimitException {
		this.mergeWithBPMPending = scope.getString("Pending Workflow Status") == null ? false
				: scope.getString("Pending Workflow Status").equals(String.valueOf(true));
		scope.addSourceTableMap(this.name, this.source.getMainSource());
		QueryBuilder qb = Database.getQueryBuilder();
		QueryDefinition query = this.source.getQuery();
		DataGridExpander.replaceLocalVariables(query.getRestriction(), scope);
		query = DataStoreSourceMapper.mapQuery(query, scope.getDataStoreMap());
		query = PortSourceMapper.mapQuery(query, scope.getPorts(), scope.getPortResolver());
		if (!scope.sourceKeyColumnsKnown(this.source.getMainSource())) {
			scope.setSourceKeyColumns(this.source.getMainSource(),
					this.schemaDao.getKeyColumns(this.source.getMainSource()));
		}

		String mainSource = this.source.getMainSource();
		query.getSource().getQuery().addSelect(QuerySourceFetch.generateHashQuery(mainSource, this.schemaDao,
				this.customizeDao.isEffectiveDated(mainSource)));
		query.addSelect(new SelectCustom("_HashAlias", "_HashAlias"));
		if (!scope.hasBufferTablesIsKnown()) {
			List<String> buffers = QuerySourceFetch.getGlobalActionBufferRecords(this.operations);
			buffers.addAll(QuerySourceFetch.getPendingWorkflowBufferRecords(this.operations));
			scope.setBufferTables(buffers);
		}

		if (this.mergeWithBPMPending) {
			int bpmFormID = Integer.parseInt(scope.getString("Workflow Form ID"));
			BPMPendingTableMerger merger = new BPMPendingTableMerger(this.schemaDao, this.concurrencyDao,
					scope.getPorts(), bpmFormID, this.operations, scope.getBufferTables());
			if (merger.needToMergeWithBuffer(this.source.getMainSource())) {
				query.getSource().getQuery().addSelect(new SelectItem(this.source.getMainSource(), "_IsPending"));
				query.addSelect(new SelectItem(this.source.getMainSource(), "_IsPending"));
				merger.mergeWithBufferUpdate(query);
				scope.addBufferMerger(this.name, merger);
			} else {
				this.mergeWithBPMPending = false;
			}
		} else if (scope.getHasBufferTables()) {
			ReportBufferMerger merger = new ReportBufferMerger(this.schemaDao, this.concurrencyDao, scope.getPorts(),
					this.operations, scope.getBufferTables());
			merger.mergeWithBufferUpdate(query);
			scope.addBufferMerger(this.name, merger);
		}

		SqlRowSet rowSet;
		try {
			if (this.paginated && !scope.isIgnorePagination()) {
				rowSet = this.runPageableQuery(qb, query, this.operations);
			} else if (this.hideAllRows) {
				QueryDefinition limited = new QueryDefinition(query);
				limited.limitTo(1);
				rowSet = this.operations.queryForRowSet(qb.toSql(limited));
			} else if (ReportingConfigProperties.limitEnabled()) {
				QueryDefinition wrapperQuery = null;
				if (this.isTotalOp) {
					wrapperQuery = new QueryDefinition(query);
					wrapperQuery.clearSelects();
					wrapperQuery.selectCount();
				} else {
					wrapperQuery = new QueryDefinition(query);
					wrapperQuery.limitTo(ReportingConfigProperties.getRowLimit() - scope.getTotalReportRowCount() + 1);
				}

				rowSet = this.operations.queryForRowSet(qb.toSql(wrapperQuery));
			} else {
				rowSet = this.operations.queryForRowSet(qb.toSql(query));
			}
		} catch (DataAccessException ex) {
			throw new InvalidWebReportException(ex);
		}

		DataTable oldTable = new DataTable(this.name, rowSet);
		List<String> dbColumnNames = new ArrayList();
		List<ColumnDefinition> newColumns = new ArrayList();
		int i = 0;

		for (int n = oldTable.getColumns().size(); i < n; ++i) {
			ColumnDefinition column = oldTable.getColumns().get(i);
			if (column.getName().equals("_IsPending") && this.mergeWithBPMPending) {
				newColumns.add(new ColumnDefinition(column.getTable(), "_IsPending", column.getType(),
						column.getIndex(), false, false));
			} else if (column.getName().equals("_HashAlias")) {
				newColumns.add(new ColumnDefinition(column.getTable(), "_HashAlias", column.getType(),
						column.getIndex(), false, false));
			} else {
				String columnName = column.getName();
				if (i < this.columnNames.size()) {
					columnName = this.columnNames.get(i);
				}

				newColumns.add(new ColumnDefinition(column.getTable(), columnName, column.getType(), column.getIndex(),
						column.isKey(), column.isNullable()));
				dbColumnNames.add(column.getName());
				scope.insertTableColumnAliasMap(column.getTable(), column.getName(), columnName);
				scope.insertMainTableColumnAliasMap(column.getTable(), column.getName(), columnName);
			}
		}

		scope.addAllTableColumnType(this.name, this.source.getMainSource(), dbColumnNames, this.customizeDao);
		DataTable newTable = new DataTable(this.name, newColumns);
		int ki = 0;

		for (int n = oldTable.getRows().size(); ki < n; ++ki) {
			newTable.addRow(oldTable.getRow(ki));
		}

		if (this.referencesPayeeTable(newTable, query)) {
			this.command.setUsesPayeeTable(newTable.getTableName());
		}

		scope.add(this.name, newTable);
		if (ReportingConfigProperties.limitEnabled()) {
			scope.setSourceRowCount(this.name, oldTable.getRows().size());
			if (scope.getTotalReportRowCount() > ReportingConfigProperties.getRowLimit()) {
				QueryDefinition count = new QueryDefinition(query, "count");
				count.selectCount();
				scope.setSourceRowCount(this.name,
						(Integer) this.operations.queryForObject(qb.toSql(count), Integer.class));
				throw new ReportOverLimitException(scope);
			}
		}

	}

	public void setHideAllRows(boolean value) {
		this.hideAllRows = value;
	}

	private boolean referencesPayeeTable(DataTable table, QueryDefinition query) {
		for (ISelectItem element : query.getSelect()) {
			ISelectItem select = element;
			if (select instanceof SelectItem) {
				SelectItem item = (SelectItem) select;
				String tableName = item.getTable();
				if (tableName.startsWith("_Port")) {
					String portID = item.getTable().substring("_Port".length());
					if (this.command.referencesPayeeTable(portID)) {
						return true;
					}
				} else if (tableName.equals("Payee_") && item.getColumn().equals("PayeeID_")) {
					return true;
				}
			}
		}

		return false;
	}
}
