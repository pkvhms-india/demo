package com.varicent.reporting.dao.jdbc;

import java.util.List;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.support.rowset.SqlRowSet;

import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.core.database.Database;
import com.varicent.core.exceptions.InvalidWebReportException;
import com.varicent.reporting.domain.DataTable;
import com.varicent.reporting.domain.Scope;

public class QueryFetch implements IAction {
	public static final String XmlNodeName = "QueryFetch";
	private final JdbcOperations operations;
	private final String name;
	private final QueryDefinition query;
	private final SchemaDao schemaDao;
	private final ConcurrencyDao concurrencyDao;

	@Autowired
	public QueryFetch(DataSource ds, String name, QueryDefinition query, SchemaDao schemaDao,
			ConcurrencyDao concurrencyDao) {
		this.operations = Database.getOperations(ds);
		this.name = name;
		this.query = query;
		this.schemaDao = schemaDao;
		this.concurrencyDao = concurrencyDao;
	}

	@Override
	public void execute(Scope scope) {
		QueryBuilder qb = Database.getQueryBuilder();
		if (!scope.hasBufferTablesIsKnown()) {
			List<String> buffers = QuerySourceFetch.getGlobalActionBufferRecords(this.operations);
			buffers.addAll(QuerySourceFetch.getPendingWorkflowBufferRecords(this.operations));
			scope.setBufferTables(buffers);
		}

		ReportBufferMerger merger = new ReportBufferMerger(this.schemaDao, this.concurrencyDao, scope.getPorts(),
				this.operations, scope.getBufferTables());
		merger.mergeWithBufferUpdate(this.query);

		try {
			SqlRowSet rowSet = this.operations.queryForRowSet(qb.toSql(this.query));
			scope.add(this.name, new DataTable(this.name, rowSet));
		} catch (DataAccessException ex) {
			throw new InvalidWebReportException(ex);
		}
	}

	public String getName() {
		return this.name;
	}
}
