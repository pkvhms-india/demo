package com.varicent.webform.dao.jdbc;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import org.springframework.util.Assert;

import com.varicent.common.port.domain.Port;
import com.varicent.common.port.domain.PortColumn;
import com.varicent.common.port.domain.PortSourceResolver;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.ISelectItem;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectAll;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.SelectTableAll;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.query.domain.SqlDataSource;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.schema.Schema;
import com.varicent.core.database.support.PortSourceMapper;
import com.varicent.webform.domain.WebFormFilter;

class SourceTransformer {
	private SourceDefinition source;
	private final WebFormCache cache;
	private final Map<String, Port> portMap;
	private final PortSourceResolver portResolver;
	private final BufferMerger bufferMerger;

	private static Constraint.Operator getSqlOperator(WebFormFilter filter) {
		switch (filter.getOperator()) {
		case EQUALS:
			return Constraint.Operator.Equals;
		case LESS_THAN:
			return Constraint.Operator.LessThan;
		case LESS_THAN_EQUALS:
			return Constraint.Operator.LessThanEquals;
		case GREATER_THAN:
			return Constraint.Operator.GreaterThan;
		case GREATER_THAN_EQUALS:
			return Constraint.Operator.GreaterThanEquals;
		default:
			Assert.state(false);
			return null;
		}
	}

	public SourceTransformer(SchemaDao schemaDao, SourceDefinition source, WebFormCache cache,
			Map<String, Port> portMap, BufferMerger bufferMerger) {
		this.source = source;
		this.cache = cache;
		this.portMap = portMap;
		this.portResolver = new PortSourceResolver(portMap.values());
		this.bufferMerger = bufferMerger;
		this.constrainToWebUser();
	}

	public void applyFilters(List<WebFormFilter> formFilters, List<WebFormFilter> elementFilters,
			Map<Integer, String> values) {
		if (!values.isEmpty()) {
			QueryDefinition query = this.source.getQuery();
			Iterator<WebFormFilter> iter = elementFilters.iterator();

			for (int i = 0; i < formFilters.size(); ++i) {
				if (elementFilters.contains(formFilters.get(i))) {
					WebFormFilter filter = iter.next();
					int filterId = filter.getId();
					if (values.containsKey(filterId)) {
						String value = values.get(filterId);
						if (value != null && value.length() > 0) {
							String sourceTable = this.source.resolveTable(filter.getSourceTable());
							String sourceAlias = this.source.resolveAlias(filter.getSourceTable());
							String sourceColumn = filter.getSourceColumn();
							ColumnDefinition column = null;
							if (sourceTable.startsWith("_Port")) {
								Port port = this.portMap.get(sourceTable);

								for (PortColumn portColumn : port.getColumns()) {
									if (portColumn.getName().equals(sourceColumn)) {
										column = new ColumnDefinition(sourceTable, sourceColumn,
												portColumn.getJavaSqlType(), 0, portColumn.isKey(), false);
										break;
									}
								}
							} else {
								column = this.cache.getTable(sourceTable).getColumn(sourceColumn);
							}

							if (Schema.isValid(value, column.getType(), false)) {
								Object constraintValue = Schema.parse(value, column.getType(), false);
								if (constraintValue != null) {
									this.SelectItemFromSubQuery(query, sourceColumn, sourceAlias);
									query.newConstraint(sourceAlias, sourceColumn, getSqlOperator(filter),
											constraintValue);
								}
							}
						}
					}
				}
			}

		}
	}

	void SelectItemFromSubQuery(QueryDefinition definition, String column, String sourceTableAlias) {
		if (definition.getSource().getName().equals(sourceTableAlias)) {
			if (definition.getSource().getSourceType() != SqlDataSource.Type.TABLE) {
				if (!this.isColumnSelected(definition.getSource().getQuery(), sourceTableAlias, column)) {
					definition.getSource().getQuery().addSelect(new SelectItem(sourceTableAlias, column));
				}

			}
		} else {
			for (Join join : definition.getJoins()) {
				if (join.getSource().getName().equals(sourceTableAlias)) {
					if (join.getSource().getSourceType() == SqlDataSource.Type.TABLE) {
						return;
					}

					if (!this.isColumnSelected(join.getSource().getQuery(), sourceTableAlias, column)) {
						join.getSource().getQuery().addSelect(new SelectItem(sourceTableAlias, column));
					}

					return;
				}
			}

			Assert.state(false);
		}
	}

	public boolean isColumnSelected(QueryDefinition query, String table, String column) {
		for (ISelectItem iSelectItem : query.getSelect()) {
			if (iSelectItem instanceof SelectItem) {
				SelectItem selectItem = (SelectItem) iSelectItem;
				if (selectItem.getTable().equalsIgnoreCase(table) && selectItem.getColumn().equalsIgnoreCase(column)) {
					return true;
				}
			} else if (iSelectItem instanceof SelectTableAll) {
				SelectTableAll selectTableAllItem = (SelectTableAll) iSelectItem;
				if (selectTableAllItem.getTable().equals(query.getSource().getName())) {
					return true;
				}
			} else if (iSelectItem instanceof SelectAll) {
				return true;
			}
		}

		return false;
	}

	public void remapQuery() {
		this.source.setQuery(PortSourceMapper.mapQuery(this.source.getQuery(), this.portMap, this.portResolver));
	}

	public void orderByKeyColumns() {
		String table = this.source.getMainSource();
		QueryDefinition query = this.source.getQuery();
		List<String> columns = new LinkedList();
		if (table.equals("CurrentDate")) {
			columns.add("Date");
		} else if (table.startsWith("_Port")) {
			Port port = this.portMap.get(table);

			for (PortColumn column : port.getColumns()) {
				if (column.isKey()) {
					columns.add(column.getName());
				}
			}
		} else {
			for (ColumnDefinition column : this.cache.getTable(table).getKeyColumns()) {
				columns.add(column.getName());
			}
		}

		QueryDefinition mainSourceQuery = query.getSource().getSourceType().equals(SqlDataSource.Type.TABLE) ? query
				: query.getSource().getQuery();
		List<ISelectItem> selectItems = mainSourceQuery.getSelect();

		for (String column : columns) {
			if (this.hasColumn(selectItems, table, column)) {
				query.orderBy(table, column);
			}
		}

	}

	boolean hasColumn(List<ISelectItem> selects, String table, String column) {
		for (ISelectItem item : selects) {
			if (item instanceof SelectItem) {
				SelectItem selectItem = (SelectItem) item;
				if (selectItem.getTable().equals(table) && selectItem.getColumn().equals(column)) {
					return true;
				}
			} else {
				if (item instanceof SelectAll) {
					return true;
				}

				if (item instanceof SelectTableAll) {
					SelectTableAll selectTable = (SelectTableAll) item;
					if (selectTable.getTable().equals(table)) {
						return true;
					}
				}
			}
		}

		return false;
	}

	void selectKeyColumns(List<String> keyColumns, String table, QueryDefinition query) {
		if (query.getSource().isQuery()) {
			this.selectKeyColumns(keyColumns, table, query.getSource().getQuery());
		}

		for (String key : keyColumns) {
			boolean hasColumn = false;

			for (ISelectItem item : query.getSelect()) {
				if (item instanceof SelectItem) {
					SelectItem selectItem = (SelectItem) item;
					if (selectItem.getTable().equals(table) && selectItem.getColumn().equals(key)) {
						hasColumn = true;
						break;
					}
				} else if (item instanceof SelectTableAll) {
					SelectTableAll selectTableAllItem = (SelectTableAll) item;
					if (selectTableAllItem.getTable().equals(query.getSource().getName())) {
						hasColumn = true;
						break;
					}
				} else if (item instanceof SelectAll) {
					hasColumn = true;
					break;
				}
			}

			if (!hasColumn) {
				query.select(table, key);
			}
		}

	}

	public void selectKeyColumns() {
		String table = this.source.getMainSource();
		QueryDefinition query = this.source.getQuery();
		List<String> keyColumns = new LinkedList();
		if (table.startsWith("_Port")) {
			Port port = this.portMap.get(table);

			for (PortColumn column : port.getColumns()) {
				if (column.isKey()) {
					keyColumns.add(column.getName());
				}
			}
		} else {
			for (ColumnDefinition column : this.cache.getTable(table).getKeyColumns()) {
				keyColumns.add(column.getName());
			}
		}

		if (query.getSource().isQuery()) {
			this.selectKeyColumns(keyColumns, table, query.getSource().getQuery());
		}

		for (String key : keyColumns) {
			query.select(table, key, "_" + key);
		}

	}

	private void constrainToWebUser() {
		this.source.constrainToWebUser();
	}

	public void mergeWithWFBuffer() {
		this.bufferMerger.mergeWithBufferUpdate(this.source.getQuery());
	}
}
