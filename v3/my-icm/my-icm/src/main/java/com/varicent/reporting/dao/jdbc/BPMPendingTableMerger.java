package com.varicent.reporting.dao.jdbc;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcOperations;

import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.port.domain.Port;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.ISelectItem;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.OrClause;
import com.varicent.common.query.domain.OrderItem;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectAll;
import com.varicent.common.query.domain.SelectCustom;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.SelectTableAll;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.schema.TableDefinition;

public class BPMPendingTableMerger extends BaseBufferMerger {
	public static final String TABLE_PREFIX = "_BPMPending_";
	public static final String IS_PENDING_COLUMN = "_IsPending";
	private final int bpmFormID;

	public BPMPendingTableMerger(SchemaDao schemaDao, ConcurrencyDao concurrencyDao, Map<String, Port> portMap,
			int bpmFormID, JdbcOperations operations, List<String> bufferTables) {
		super(schemaDao, concurrencyDao, portMap, operations, bufferTables);
		this.bpmFormID = bpmFormID;
	}

	@Override
	public String getBufferTable(String table) {
		return "_BPMPending_" + table;
	}

	@Override
	public boolean isBufferTable(String table) {
		return table.startsWith("_BPMPending_");
	}

	@Override
	public String getPrefix() {
		return "_BPMPending_";
	}

	@Override
	public QueryDefinition initializeQd(String bufferTable) {
		QueryDefinition qd = new QueryDefinition(bufferTable);
		qd.select(bufferTable, "_ID");
		qd.select(bufferTable, "_FormID");
		qd.select(bufferTable, "_Type");
		qd.select(bufferTable, "_TimeStamp");
		return qd;
	}

	@Override
	protected QueryDefinition baseBufferTableQuery(String table) {
		String bufferTable = this.getBufferTable(table);
		QueryDefinition ijqd = new QueryDefinition(bufferTable);
		String joinAlias = "_ja";
		String joinAlias2 = "_ja2";
		String idAlias = "_created_alias";
		Join selfJoin = new Join(bufferTable, joinAlias, Join.Type.LEFT);
		TableDefinition tableDef = this.schemaDao.getTable(table);
		QueryDefinition qd = this.initializeQd(bufferTable);

		for (ColumnDefinition colDef : tableDef.getColumns()) {
			if (colDef.isKey()) {
				ijqd.select(bufferTable, colDef.getName());
				ijqd.groupBy(colDef.getName());
			}
		}

		ijqd.select(bufferTable, "_Type");
		ijqd.groupBy("_Type");
		ijqd.selectMax(bufferTable, "_ID", idAlias);
		ijqd.groupBy("_FormID");
		ijqd.having(bufferTable, "_FormID", Constraint.Operator.Equals, this.bpmFormID);
		Join selfInnerJoin = new Join(ijqd, joinAlias2, Join.Type.INNER);

		for (ColumnDefinition colDef : tableDef.getColumns()) {
			String colName = colDef.getName();
			qd.select(bufferTable, colName);
			if (colDef.isKey()) {
				selfJoin.newConstraint(bufferTable, colName, Constraint.Operator.Equals, joinAlias, colName);
				selfInnerJoin.newConstraint(bufferTable, colName, Constraint.Operator.Equals, joinAlias2, colName);
			}
		}

		selfJoin.newConstraint(bufferTable, "_Type", Constraint.Operator.NotEquals, joinAlias, "_Type");
		selfInnerJoin.newConstraint(bufferTable, "_Type", Constraint.Operator.Equals, joinAlias2, "_Type");
		selfInnerJoin.newConstraint(bufferTable, "_ID", Constraint.Operator.Equals, joinAlias2, idAlias);
		qd.joinWith(selfJoin);
		qd.joinWith(selfInnerJoin);
		OrClause or = new OrClause();
		or.newNullConstraint(joinAlias, "_ID", true);
		or.newConstraint(joinAlias, "_Type", Constraint.Operator.Equals, BaseBufferMerger.Action.Insert.getValue());
		qd.addConstraint(or);
		return qd;
	}

	@Override
	protected void mergeWithTable(QueryDefinition query) {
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
		TableDefinition resolvedTableDef = this.schemaDao.getTable(table);
		QueryDefinition bufferTableWODup = this.baseBufferTableQuery(table);
		bufferTableWODup.newConstraint(bufferTable, "_FormID", Constraint.Operator.Equals, this.bpmFormID);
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

		insertUnion.select(Literal.newLiteral(1), "_IsPending");
		insertUnion.newConstraint(bufferTable, "_FormID", Constraint.Operator.Equals, this.bpmFormID);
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

		String isPendingSelect = "CASE WHEN [" + bufferTable + "].[" + firstKeyColumnName
				+ "] IS NULL THEN 0 ELSE 1 END";
		query.selectCustom(isPendingSelect, "_IsPending");
	}

	public static final class Columns {
		public static final String FormID = "_FormID";
		public static final String TimeStamp = "_TimeStamp";
		public static final String Type = "_Type";
		public static final String AwaitingFlush = "_AwaitingFlush";
	}
}
