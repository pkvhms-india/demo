package com.varicent.webform.dao.jdbc;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.jdbc.core.JdbcOperations;

import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.port.domain.Port;
import com.varicent.common.port.domain.PortSourceResolver;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.ISelectItem;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.OrClause;
import com.varicent.common.query.domain.OrderItem;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectAll;
import com.varicent.common.query.domain.SelectCustom;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.SelectTableAll;
import com.varicent.common.query.domain.SqlDataSource;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.schema.TableDefinition;

public class BufferMerger {
	private final ConcurrencyDao concurrencyDao;
	private final WebFormCache cache;
	private final PortSourceResolver portResolver;
	private final JdbcOperations operations;
	private final MergeNameResolver mergeNameResolver;
	private Map<String, Boolean> bufferTableMap;
	private Map<String, Boolean> editableTableMap;
	private Map<String, Boolean> bufferTableExistMap;
	private Map<String, Boolean> emptyBufferTableMap;

	public BufferMerger(SchemaDao schemaDao, ConcurrencyDao concurrencyDao, WebFormCache cache,
			Map<String, Port> portMap, JdbcOperations operations) {
		this.cache = cache;
		this.portResolver = new PortSourceResolver(portMap.values());
		this.operations = operations;
		this.mergeNameResolver = new MergeNameResolver(cache, this.portResolver);
		this.concurrencyDao = concurrencyDao;
		this.bufferTableMap = new HashMap();
		this.editableTableMap = new HashMap();
		this.bufferTableExistMap = new HashMap();
		this.emptyBufferTableMap = new HashMap();
	}

	boolean tableEditableFromWebForm(String table) {
		QueryDefinition wfSourceQD = new QueryDefinition("WebFormEditableColumn");
		wfSourceQD.selectCount();
		wfSourceQD.addConstraint(
				Constraint.newConstraint("WebFormEditableColumn", "Table", Constraint.Operator.Equals, table));
		if (this.operations.queryForObject(wfSourceQD.toSql(), Integer.class) > 0) {
			return true;
		} else {
			QueryDefinition wfSinkQD = new QueryDefinition("WebFormSink");
			wfSinkQD.selectCount();
			wfSinkQD.addConstraint(
					Constraint.newConstraint("WebFormSink", "TableName", Constraint.Operator.Equals, table));
			return this.operations.queryForObject(wfSinkQD.toSql(), Integer.class) > 0;
		}
	}

	public void mergeWithBufferUpdate(QueryDefinition sourceQuery) {
		if (sourceQuery.getUnion() != null) {
			this.mergeWithBufferUpdate(sourceQuery.getUnion());
		}

		for (Join join : sourceQuery.getJoins()) {
			if (join.getSource().getSourceType() == SqlDataSource.Type.QUERY) {
				this.mergeWithBufferUpdate(join.getSource().getQuery());
			} else {
				String joinTable = join.getSource().getTable();
				if (!this.bufferTableMap.containsKey(joinTable)) {
					this.bufferTableMap.put(joinTable, this.needToMergeWithBuffer(joinTable));
				}

				if (this.bufferTableMap.get(joinTable)) {
					QueryDefinition innerSource = new QueryDefinition(joinTable);
					innerSource.selectAll();
					join.setSource(new SqlDataSource(innerSource, join.getSource().getName()));
					this.mergeWithTable(innerSource, this.cache);
				}
			}
		}

		if (sourceQuery.getSource() != null) {
			if (sourceQuery.getSource().getSourceType() == SqlDataSource.Type.QUERY) {
				this.mergeWithBufferUpdate(sourceQuery.getSource().getQuery());
			} else {
				String sourceName = sourceQuery.getSource().getName();
				String sourceTable = sourceQuery.getSource().getTable();
				if (!this.bufferTableMap.containsKey(sourceTable)) {
					this.bufferTableMap.put(sourceTable, this.needToMergeWithBuffer(sourceTable));
				}

				if (this.bufferTableMap.get(sourceTable)) {
					QueryDefinition innerSource = new QueryDefinition(sourceTable);
					innerSource.selectAll();
					sourceQuery.setSource(new SqlDataSource(innerSource, sourceName));
					this.mergeWithTable(innerSource, this.cache);
				}
			}

		}
	}

	boolean needToMergeWithBuffer(String sourceName) {
		String table = sourceName.startsWith("_Port") ? this.portResolver.getSource(sourceName) : sourceName;
		if (table == null) {
			return false;
		} else {
			String bufferTable = ChangeSetUtils.getWFBufferTable(table);
			if (!table.startsWith("_WFDE_")) {
				if (!this.editableTableMap.containsKey(table)) {
					this.editableTableMap.put(table, this.tableEditableFromWebForm(table));
				}

				if (!this.bufferTableExistMap.containsKey(bufferTable)) {
					this.bufferTableExistMap.put(bufferTable,
							Database.tableExists((String) null, bufferTable, this.operations));
				}

				if (this.bufferTableExistMap.get(bufferTable) || this.editableTableMap.get(table)) {
					if (!this.emptyBufferTableMap.containsKey(bufferTable)) {
						this.emptyBufferTableMap.put(bufferTable, !this.concurrencyDao.BufferTableEmpty(bufferTable));
					}

					return this.emptyBufferTableMap.get(bufferTable);
				}
			}

			return false;
		}
	}

	QueryDefinition baseBufferTableQuery(String table) {
		String bufferTable = ChangeSetUtils.getWFBufferTable(table);
		QueryDefinition qd = new QueryDefinition(bufferTable);
		String joinAlias = "_ja";
		Join selfJoin = new Join(bufferTable, joinAlias, Join.Type.LEFT);
		TableDefinition tableDef = this.cache.getTable(table);
		qd.select(bufferTable, "_ID");
		qd.select(bufferTable, "_PayeeID");
		qd.select(bufferTable, "_WebFormID");
		qd.select(bufferTable, "_Type");
		qd.select(bufferTable, "_Created");

		for (ColumnDefinition colDef : tableDef.getColumns()) {
			String colName = colDef.getName();
			qd.select(bufferTable, colName);
			if (colDef.isKey()) {
				selfJoin.newConstraint(bufferTable, colName, Constraint.Operator.Equals, joinAlias, colName);
			}
		}

		selfJoin.newConstraint(bufferTable, "_Type", Constraint.Operator.NotEquals, joinAlias, "_Type");
		qd.joinWith(selfJoin);
		OrClause or = new OrClause();
		or.newNullConstraint(joinAlias, "_ID", true);
		or.newConstraint(joinAlias, "_Type", Constraint.Operator.Equals, BufferChangeSet.Action.Insert.getValue());
		qd.addConstraint(or);
		return qd;
	}

	void mergeWithTable(QueryDefinition query, WebFormCache cache) {
		String table = query.getSource().getTable();
		String tableAlias = query.getSource().getName();
		if (query.getSelect().size() == 1 && (query.getSelect().get(0) instanceof SelectTableAll
				|| query.getSelect().get(0) instanceof SelectAll)) {
			query.getSelect().clear();

			for (String colName : this.mergeNameResolver.getTableCols(table)) {
				query.select(tableAlias, colName);
			}
		}

		String bufferTable = this.mergeNameResolver.getSourceBufferTable(table);
		TableDefinition resolvedTableDef = cache.getTable(table);
		QueryDefinition bufferTableWODup = this.baseBufferTableQuery(table);
		Join updateJoin = new Join(bufferTableWODup, bufferTable, Join.Type.LEFT);
		query.joinWith(updateJoin);
		QueryDefinition insertUnion = new QueryDefinition(bufferTableWODup, bufferTable);
		Join insertJoin = new Join(table, Join.Type.LEFT);
		insertUnion.joinWith(insertJoin);

		for (ISelectItem iSelectItem : query.getSelect()) {
			SelectItem selectItem = (SelectItem) iSelectItem;
			String unresolvedColName = selectItem.getColumn();
			insertUnion.select(bufferTable, this.mergeNameResolver.getTableCol(tableAlias, unresolvedColName),
					unresolvedColName);
		}

		query.union(insertUnion);
		List<OrderItem> orderBys = query.getOrder();

		for (OrderItem orderBy : orderBys) {
			insertUnion.orderBy(orderBy.getColumn(), orderBy.getDirection().equals(OrderItem.Direction.DESCENDING));
		}

		orderBys.clear();
		String firstKeyColumnName = resolvedTableDef.getKeyColumns().get(0).getName();
		insertUnion.newNullConstraint(table, firstKeyColumnName, true);

		for (ColumnDefinition resolvedColumn : resolvedTableDef.getColumns()) {
			String resolvedColName = resolvedColumn.getName();
			if (resolvedColumn.isKey()) {
				updateJoin.addConstraint(Constraint.newConstraint(tableAlias,
						this.mergeNameResolver.reverseLookup(table, resolvedColName), Constraint.Operator.Equals,
						bufferTable, resolvedColumn.getName()));
				insertJoin.addConstraint(
						Constraint.newConstraint(table, this.mergeNameResolver.reverseLookup(table, resolvedColName),
								Constraint.Operator.Equals, bufferTable, resolvedColumn.getName()));
			} else {
				String caseSelect = "CASE WHEN [" + bufferTable + "].[" + firstKeyColumnName + "] IS NULL THEN ["
						+ tableAlias + "].[" + resolvedColName + "] ELSE [" + bufferTable + "].[" + resolvedColName
						+ "] END";
				this.ReplaceSelect(query, tableAlias, resolvedColName, new SelectCustom(caseSelect, resolvedColName));
			}
		}

	}

	void ReplaceSelect(QueryDefinition qd, String table, String column, ISelectItem newSelect) {
		List<ISelectItem> selects = qd.getSelect();

		for (int i = 0; i < selects.size(); ++i) {
			if (selects.get(i) instanceof SelectItem) {
				SelectItem selectItem = (SelectItem) selects.get(i);
				if (selectItem.getTable().equals(table) && selectItem.getColumn().equals(column)) {
					selects.set(i, newSelect);
					break;
				}
			}
		}

	}

	class MergeNameResolver {
		private final WebFormCache cache;
		private final PortSourceResolver portResolver;

		public MergeNameResolver(WebFormCache cache, PortSourceResolver portResolver) {
			this.cache = cache;
			this.portResolver = portResolver;
		}

		public String getActualTable(String alias) {
			return alias.startsWith("_Port") ? this.portResolver.getSource(alias) : alias;
		}

		public String reverseLookup(String unresolvedTable, String resolvedColumn) {
			if (!unresolvedTable.startsWith("_Port")) {
				return resolvedColumn;
			} else {
				Map<String, String> portCols = this.portResolver.getSourceColumnMap(unresolvedTable);

				for (String key : portCols.keySet()) {
					if (portCols.get(key).equals(resolvedColumn)) {
						return key;
					}
				}

				return null;
			}
		}

		public String getSourceBufferTable(String table) {
			return "_WFDE_" + this.getActualTable(table);
		}

		public Set<String> getTableCols(String table) {
			if (table.startsWith("_Port")) {
				return this.portResolver.getSourceColumnMap(table).keySet();
			} else {
				Set<String> colNames = new HashSet();

				for (ColumnDefinition col : this.cache.getTable(table).getColumns()) {
					colNames.add(col.getName());
				}

				return colNames;
			}
		}

		public String getTableCol(String table, String col) {
			return table.startsWith("_Port") ? this.portResolver.getSourceColumn(table, col) : col;
		}
	}
}
