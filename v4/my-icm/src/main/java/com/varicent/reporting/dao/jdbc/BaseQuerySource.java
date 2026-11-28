package com.varicent.reporting.dao.jdbc;

import java.util.List;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.support.rowset.SqlRowSet;

import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.ISelectItem;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.core.database.Database;
import com.varicent.core.database.portability.SqlSyntax;
import com.varicent.core.text.UniqueSuffixNamer;
import com.varicent.reporting.domain.SortColumn;

public class BaseQuerySource {
	protected boolean paginated;
	protected int startLine;
	protected int pageSize;
	protected boolean isTotalOp;
	protected List<SortColumn> columnToSortBy;
	protected SourceDefinition source;
	protected List<String> columnNames;
	public static final String ROW_NUMBER = "row";

	public boolean getIsTotalOp() {
		return this.isTotalOp;
	}

	public void setIsTotalOp(boolean isTotalOp) {
		this.isTotalOp = isTotalOp;
	}

	public void setPaging(boolean paginated, int start, int size, List<SortColumn> columnToSortBy) {
		this.pageSize = size;
		this.paginated = paginated;
		this.startLine = start;
		this.columnToSortBy = columnToSortBy;
	}

	public void disablePaging() {
		this.paginated = false;
	}

	private String getOrderBy(List<SortColumn> sortColumns) {
		SqlSyntax syntax = Database.getSyntax();
		StringBuilder sb = new StringBuilder();
		if (sortColumns == null) {
			return "";
		} else {
			for (SortColumn sc : sortColumns) {
				String curname = sc.getColumnName();
				int idx = Math.max(this.columnNames.indexOf(curname),
						Math.max(this.columnNames.indexOf("_" + curname), this.columnNames.indexOf(curname + "_")));
				if (idx >= 0) {
					ISelectItem cur = this.source.getQuery().getSelect().get(idx);
					if (cur instanceof SelectItem) {
						String desc = sc.getSortDescending() ? " DESC" : " ASC";
						SelectItem selectItem = (SelectItem) cur;
						sb.append(syntax.quote(selectItem.getTable()) + "." + syntax.quote(selectItem.getColumn())
								+ desc + ",");
					}
				}
			}

			if (sb.length() > 0) {
				sb.deleteCharAt(sb.length() - 1);
			}

			return sb.toString();
		}
	}

	protected SqlRowSet runPageableQuery(QueryBuilder qb, QueryDefinition query, JdbcOperations operations) {
		this.generateUniqueColumnNames(query);
		QueryDefinition inner = new QueryDefinition(query);
		String orderby = this.getOrderBy(this.columnToSortBy);
		if (orderby.length() > 0) {
			inner.selectCustom(String.format("ROW_NUMBER() OVER ( ORDER BY %s)", orderby), "row");
		} else {
			inner.selectCustom("ROW_NUMBER() OVER (Order by (Select 0))", "row");
		}

		QueryDefinition outer = new QueryDefinition(inner, "inner");
		outer.newConstraint("inner", "row", Constraint.Operator.GreaterThanEquals, this.startLine);
		outer.newConstraint("inner", "row", Constraint.Operator.LessThan, this.startLine + this.pageSize);
		SqlRowSet rowSet = operations.queryForRowSet(qb.toSql(outer));
		return rowSet;
	}

	private void generateUniqueColumnNames(QueryDefinition query) {
		UniqueSuffixNamer namer = new UniqueSuffixNamer();

		for (ISelectItem item : query.getSelect()) {
			if (item instanceof SelectItem) {
				SelectItem select = (SelectItem) item;
				if (!select.hasAlias()) {
					String newName = namer.newUniqueName(select.getColumn());
					if (newName != select.getColumn()) {
						select.setAlias(newName);
					}
				}
			}
		}

	}
}
