package com.varicent.reporting.dao.jdbc;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcOperations;

import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.port.domain.Port;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.schema.dao.SchemaDao;

public class ReportBufferMerger extends BaseBufferMerger {
	public static final String TABLE_PREFIX = "_WRDE_";

	public ReportBufferMerger(SchemaDao schemaDao, ConcurrencyDao concurrencyDao, Map<String, Port> portMap,
			JdbcOperations operations, List<String> bufferTables) {
		super(schemaDao, concurrencyDao, portMap, operations, bufferTables);
	}

	@Override
	public String getBufferTable(String table) {
		return "_WRDE_" + table;
	}

	@Override
	public boolean isBufferTable(String table) {
		return table.startsWith("_WRDE_");
	}

	@Override
	public String getPrefix() {
		return "_WRDE_";
	}

	@Override
	public QueryDefinition initializeQd(String bufferTable) {
		QueryDefinition qd = new QueryDefinition(bufferTable);
		qd.select(bufferTable, "_ID");
		qd.select(bufferTable, "_PayeeID");
		qd.select(bufferTable, "_WebReportID");
		qd.select(bufferTable, "_Type");
		qd.select(bufferTable, "_Created");
		return qd;
	}
}
