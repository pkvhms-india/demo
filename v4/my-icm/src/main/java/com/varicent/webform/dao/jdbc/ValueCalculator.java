package com.varicent.webform.dao.jdbc;

import java.math.BigDecimal;

import javax.sql.DataSource;

import org.springframework.jdbc.core.JdbcOperations;

import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectAggregate;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.core.database.Database;

class ValueCalculator {
	private final JdbcOperations operations;
	private final SourceDefinition source;

	public ValueCalculator(DataSource ds, SourceDefinition source, Operation op) {
		this.operations = Database.getOperations(ds);
		this.source = op.apply(source);
	}

	public BigDecimal calculate() {
		QueryBuilder qb = Database.getQueryBuilder();
		return (BigDecimal) this.operations.queryForObject(qb.toSql(this.source.getQuery()), BigDecimal.class);
	}

	public static enum Operation {
		SUM, AVG, COUNT, MAX, MIN;

		public SourceDefinition apply(SourceDefinition source) {
			QueryDefinition query = source.getQuery();
			SelectItem item = (SelectItem) query.getSelect().get(0);
			SelectAggregate newItem = new SelectAggregate(SelectAggregate.Type.values()[this.ordinal()],
					item.getTable(), item.getColumn(), item.getAlias());
			query.getSelect().set(0, newItem);
			return source;
		}
	}
}
