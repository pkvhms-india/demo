package com.varicent.reporting.dao.jdbc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.util.Assert;

import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.query.domain.ISelectItem;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectCustom;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.SelectLiteral;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.core.context.VaricentContext;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.support.DataStoreSourceMapper;
import com.varicent.core.database.support.PortSourceMapper;
import com.varicent.core.exceptions.InvalidWebReportException;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.customize.dao.CustomizeDao;
import com.varicent.reporting.domain.DataTable;
import com.varicent.reporting.domain.ReportingConfigProperties;
import com.varicent.reporting.domain.Scope;
import com.varicent.reporting.web.ReportingCommand;

public class QuerySourceFetch extends BaseQuerySource implements ILazyLoadedAction {
	public static final String XmlNodeName = "QuerySourceFetch";
	public static final String HashAlias = "_HashAlias";
	private final JdbcOperations operations;
	private String name;
	private final List<String> variables;
	private final SchemaDao schemaDao;
	private final ConcurrencyDao concurrencyDao;
	private final CustomizeDao customizeDao;
	private boolean enablePendingWorkflow;
	private ReportingCommand command;

	public QuerySourceFetch(CustomizeDao customizeDao, DataSource ds, String name, List<String> variables,
			SourceDefinition source, List<String> columnNames, ReportingCommand command, SchemaDao schemaDao,
			ConcurrencyDao concurrencyDao) {
		this.operations = Database.getOperations(ds);
		this.name = name;
		this.variables = variables;
		this.source = source;
		this.columnNames = columnNames;
		this.command = command;
		this.customizeDao = customizeDao;
		this.schemaDao = schemaDao;
		this.concurrencyDao = concurrencyDao;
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
		this.enablePendingWorkflow = scope.getString("Pending Workflow Status") == null ? false
				: scope.getString("Pending Workflow Status").equals(String.valueOf(true));
		scope.addSourceTableMap(this.name, this.source.getMainSource());
		Map<Integer, String> indexToTableMap = new HashMap();
		List<ISelectItem> selects = this.source.getQuery().getSelect();
		int i = 0;

		for (ISelectItem select : selects) {
			if (select instanceof SelectItem) {
				indexToTableMap.put(i, ((SelectItem) select).getTable());
			}

			++i;
		}

		List<Join> scalarJoins = new ArrayList();
		this.populateScalarJoins(scope, scalarJoins);

		for (int joinIdx = scalarJoins.size() - 1; joinIdx >= 0; --joinIdx) {
			this.source.getQuery().getJoins().add(0, scalarJoins.get(joinIdx));
		}

		QueryBuilder qb = Database.getQueryBuilder();
		SqlRowSet rowSet = null;
		QueryDefinition query = this.source.getQuery();
		query = DataStoreSourceMapper.mapQuery(query, scope.getDataStoreMap());
		query = PortSourceMapper.mapQuery(query, scope.getPorts(), scope.getPortResolver());
		boolean isDataStore = DataStoreSourceMapper.isDataStore(this.source.getMainSource());
		boolean isCalc = this.source.getMainSource().startsWith("_Result");
		boolean isPort = this.source.getMainSource().startsWith("_Port");
		boolean fromAudit = this.source.getMainSource().equals("Audit_");
		boolean isWildCardQuery = this.command.getWildCardOptions() != null;
		if (isWildCardQuery) {
			this.command.getWildCardOptions().updateQuery(query, this.columnNames);
		}

		boolean hasHashAlias = !isDataStore && !isCalc && !isPort && !fromAudit && !isWildCardQuery;
		if (hasHashAlias) {
			if (!scope.sourceKeyColumnsKnown(this.source.getMainSource())) {
				scope.setSourceKeyColumns(this.source.getMainSource(),
						this.schemaDao.getKeyColumns(this.source.getMainSource()));
			}

			String mainSource = this.source.getMainSource();
			query.getSource().getQuery()
					.addSelect(generateHashQuery(mainSource, this.schemaDao, this.isEffectiveDated(mainSource)));
			query.addSelect(new SelectCustom("_HashAlias", "_HashAlias"));
		}

		if (!scope.hasBufferTablesIsKnown()) {
			List<String> buffers = getGlobalActionBufferRecords(this.operations);
			buffers.addAll(getPendingWorkflowBufferRecords(this.operations));
			scope.setBufferTables(buffers);
		}

		if (this.enablePendingWorkflow) {
			int bpmFormID = Integer.parseInt(scope.getString("Workflow Form ID"));
			query.addSelect(new SelectItem(this.source.getMainSource(), "_IsPending"));
			BPMPendingTableMerger merger = new BPMPendingTableMerger(this.schemaDao, this.concurrencyDao,
					scope.getPorts(), bpmFormID, this.operations, scope.getBufferTables());
			merger.mergeWithBufferUpdate(query);
			if (merger.needToMergeWithBuffer(this.source.getMainSource())) {
				query.getSource().getQuery().addSelect(new SelectItem(this.source.getMainSource(), "_IsPending"));
			} else {
				query.getSource().getQuery().addSelect(new SelectLiteral(Literal.newLiteral(0), "_IsPending"));
			}

			scope.addBufferMerger(this.name, merger);
		} else if (scope.getHasBufferTables()) {
			ReportBufferMerger merger = new ReportBufferMerger(this.schemaDao, this.concurrencyDao, scope.getPorts(),
					this.operations, scope.getBufferTables());
			merger.mergeWithBufferUpdate(query);
			scope.addBufferMerger(this.name, merger);
		}

		try {
			if (this.paginated && !scope.isIgnorePagination()) {
				rowSet = this.runPageableQuery(qb, query, this.operations);
			} else if (this.isTotalOp || ReportingConfigProperties.limitEnabled() && !isWildCardQuery) {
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
		} catch (DeadlockLoserDataAccessException ex) {
			throw ex;
		} catch (DataAccessException ex) {
			throw new InvalidWebReportException(ex);
		}

		DataTable oldTable = new DataTable(this.name, rowSet);
		List<String> dbColumnNames = new ArrayList();
		List<ColumnDefinition> newColumns = new ArrayList();
		int n = 0;
		i = 0;

		for (int var41 = oldTable.getColumns().size(); i < var41; ++i) {
			ColumnDefinition column = oldTable.getColumns().get(i);
			if (column.getName().equals("_IsPending") && this.enablePendingWorkflow) {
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
				if (indexToTableMap.containsKey(i) && indexToTableMap.get(i).equals(this.source.getMainSource())) {
					scope.insertMainTableColumnAliasMap(column.getTable(), column.getName(), columnName);
				}
			}
		}

		scope.addAllTableColumnType(this.name, this.source.getMainSource(), dbColumnNames, this.customizeDao);
		DataTable newTable = new DataTable(this.name, newColumns);
		i = 0;

		for (int var42 = oldTable.getRows().size(); i < var42; ++i) {
			newTable.addRow(oldTable.getRow(i));
		}

		if (this.referencesPayeeTable(newTable, query)) {
			this.command.setUsesPayeeTable(newTable.getTableName());
		}

		scope.add(this.name, newTable);
		if (ReportingConfigProperties.limitEnabled()) {
			scope.setSourceRowCount(this.name, oldTable.getRows().size());
			if (scope.getTotalReportRowCount() > ReportingConfigProperties.getRowLimit()) {
				QueryDefinition aliasedQuery = new QueryDefinition(query);
				int index = 0;

				for (ISelectItem select : aliasedQuery.getSelect()) {
					if (select instanceof SelectItem) {
						((SelectItem) select).setAlias("_col" + index++);
					}
				}

				QueryDefinition count = new QueryDefinition(aliasedQuery, "count");
				count.selectCount();
				scope.setSourceRowCount(this.name,
						(Integer) this.operations.queryForObject(qb.toSql(count), Integer.class));
				throw new ReportOverLimitException(scope);
			}
		}

	}

	private void populateScalarJoins(Scope scope, List<Join> scalarJoins) throws ReportOverLimitException {
		for (String variable : this.variables) {
			String alias = this.stripSourceJoin(variable);
			Object value = scope.getObject(variable);
			Literal variableLiteral = null;
			if (scope.isNullDate(variable)) {
				variableLiteral = new Literal(Literal.Type.DATETIME, (Object) null);
			} else if (scope.isNull(variable)) {
				Literal.Type type = scope.getLiteralType(variable);
				if (type == Literal.Type.STRING) {
					variableLiteral = new Literal(Literal.Type.STRING, "");
				} else {
					variableLiteral = new Literal(type, (Object) null);
				}
			} else {
				variableLiteral = new Literal(this.getLiteralType(scope.getType(variable)), value);
			}

			QueryDefinition variableQuery = new QueryDefinition();
			if (variableLiteral.getType() == Literal.Type.STRING) {
				String s = variableLiteral.getValue().toString();
				int length = s.length() > 100 ? 1000 : 100;
				String sqlServer = null;
				if (VaricentContext.isModelUnicode()) {
					sqlServer = "CAST(N'" + s.replaceAll("'", "''") + "' AS NVARCHAR(" + length + "))";
				} else {
					sqlServer = "CAST('" + s.replaceAll("'", "''") + "' AS VARCHAR(" + length + "))";
				}

				SelectCustom item = new SelectCustom(sqlServer, variable);
				variableQuery.addSelect(item);
			} else {
				variableQuery.select(variableLiteral, variable);
			}

			Join variableCrossjoin = new Join(variableQuery, alias, Join.Type.CROSS);
			scalarJoins.add(variableCrossjoin);
		}

	}

	public static List<String> getGlobalActionBufferRecords(JdbcOperations ops) {
		List<String> someList = new ArrayList();
		someList.addAll(Database.getTableNamesLike("_WRDE_", ops));
		Iterator<String> iter = someList.iterator();

		while (iter.hasNext()) {
			int count = Database.rowCountOfTable(iter.next(), ops);
			if (count > 0) {
				return someList;
			}
		}

		return new ArrayList();
	}

	public static List<String> getPendingWorkflowBufferRecords(JdbcOperations ops) {
		List<String> someList = new ArrayList();
		someList.addAll(Database.getTableNamesLike("_BPMPending_", ops));
		Iterator<String> iter = someList.iterator();

		while (iter.hasNext()) {
			int count = Database.rowCountOfTable(iter.next(), ops);
			if (count > 0) {
				return someList;
			}
		}

		return new ArrayList();
	}

	public static ISelectItem generateHashQuery(String table, SchemaDao schemaDao, boolean isEffectiveDated) {
		return generateHashQuery(table, schemaDao.getKeyColumns(table), isEffectiveDated);
	}

	public static ISelectItem generateHashQuery(String table, List<ColumnDefinition> keyCols,
			boolean isEffectiveDated) {
		String keyString = "";

		for (ColumnDefinition key : keyCols) {
			if (!key.getName().equals("EffStart_") || isEffectiveDated) {
				String toAdd = "'" + key.getName() + "' +";
				if (key.getName().equals("Date")) {
					toAdd = toAdd + "CONVERT(varchar(10), [" + table + "].[" + key.getName() + "],20)";
				} else {
					toAdd = toAdd + "CONVERT(varchar(" + Integer.toString(1000) + "), [" + table + "].[" + key.getName()
							+ "])";
				}

				if (keyString.equals("")) {
					keyString = toAdd;
				} else {
					keyString = keyString + "+" + toAdd;
				}
			}
		}

		SelectCustom hashSelect = new SelectCustom("HashBytes('SHA1', " + keyString + ")", "_HashAlias");
		return hashSelect;
	}

	private boolean isEffectiveDated(String table) {
		return this.customizeDao.isEffectiveDated(table);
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

	private Literal.Type getLiteralType(Scope.Type type) {
		switch (type) {
		case STRING:
			return Literal.Type.STRING;
		case DECIMAL:
			return Literal.Type.DECIMAL;
		case DATE:
			return Literal.Type.DATE;
		default:
			Assert.state(false);
			return Literal.Type.NULL;
		}
	}

	private String stripSourceJoin(String variable) {
		int i = 0;

		for (int n = this.source.getQuery().getJoins().size(); i < n; ++i) {
			Join join = this.source.getQuery().getJoins().get(i);
			String joinAlias = join.getSource().getName();
			String tableName = this.source.getQuery().getTableName(joinAlias);
			if (tableName.replace("_Local_", "").equals(variable) || joinAlias.equals(tableName)) {
				this.source.getQuery().getJoins().remove(i);
				return joinAlias;
			}
		}

		return "";
	}
}
