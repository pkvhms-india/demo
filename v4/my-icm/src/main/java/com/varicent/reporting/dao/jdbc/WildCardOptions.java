package com.varicent.reporting.dao.jdbc;

import java.util.List;

import com.varicent.common.query.domain.CustomConstraint;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.core.database.Database;
import com.varicent.core.database.portability.SqlSyntax;

public class WildCardOptions {
	private String sourceTable = "";
	private String sourceColumn;
	private String searchString;
	private int limit;

	public WildCardOptions(String column, String search, int limit) {
		this.sourceColumn = column;
		this.searchString = search.replaceAll("\\[", "[[]").replaceAll("'", "''").replaceAll("%", "[%]")
				.replaceAll("\\*", "%").replaceAll("_", "[_]");
		this.limit = limit;
	}

	public void updateQuery(QueryDefinition query, List<String> columnNames) {
		int foundIdx = -1;
		String colName = null;

		for (int i = 0; i < columnNames.size(); ++i) {
			colName = columnNames.get(i);
			if (colName.equals(this.sourceColumn)) {
				foundIdx = i;
				break;
			}
		}

		if (foundIdx != -1) {
			SelectItem item = (SelectItem) query.getSelect().get(foundIdx);
			this.sourceColumn = item.getColumn();
			this.sourceTable = item.getTable();
			query.clearSelects();
			query.addSelect(item);
			columnNames.clear();
			columnNames.add(colName);
			query.addConstraint(this.getConstraint(true));
		}

		query.selectDistinct();
		query.limitTo(this.limit);
	}

	private CustomConstraint getConstraint(boolean isCaseInsensitive) {
		SqlSyntax syntax = Database.getSyntax();
		String sql;
		if (isCaseInsensitive) {
			sql = String.format("UPPER(%s.%s) LIKE UPPER(N%s)", syntax.quote(this.sourceTable),
					syntax.quote(this.sourceColumn), "'" + this.searchString + "'");
		} else {
			sql = String.format("%s.%s LIKE %s", syntax.quote(this.sourceTable), syntax.quote(this.sourceColumn),
					"'" + this.searchString + "'");
		}

		return new CustomConstraint(sql);
	}
}
