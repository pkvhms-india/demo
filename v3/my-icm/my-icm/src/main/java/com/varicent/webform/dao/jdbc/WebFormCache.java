package com.varicent.webform.dao.jdbc;

import java.util.HashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.jdbc.core.JdbcOperations;

import com.varicent.common.port.dao.PortDao;
import com.varicent.common.port.dao.jdbc.JdbcPortDaoImpl;
import com.varicent.common.port.domain.Port;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.TableDefinition;
import com.varicent.core.database.support.PortSourceMapper;

public class WebFormCache {
	private final DataSource ds;
	private final SchemaDao schemaDao;
	private final PortDao portDao;
	private final Map<String, TableDefinition> tableCache;
	private final Map<String, QueryDefinition> queryCache;
	private Map<String, Port> portCache;

	public WebFormCache(DataSource ds, SchemaDao schemaDao) {
		this.ds = ds;
		this.portDao = new JdbcPortDaoImpl(ds);
		this.schemaDao = schemaDao;
		this.tableCache = new HashMap();
		this.queryCache = new HashMap();
		this.portCache = null;
	}

	public String getCalculationName(String outputTable) {
		int calcID = Integer.parseInt(outputTable.substring("_Result".length()));
		QueryDefinition query = new QueryDefinition("Calculation");
		query.select("Calculation", "Name");
		query.newConstraint("Calculation", "CalculationID", Constraint.Operator.Equals, calcID);
		QueryBuilder qb = Database.getQueryBuilder();
		JdbcOperations operations = Database.getOperations(this.ds);
		return (String) operations.queryForObject(qb.toSql(query), String.class);
	}

	public TableDefinition getTable(String name) {
		name = this.GetSourceTableName(name);
		if (this.tableCache.containsKey(name)) {
			return this.tableCache.get(name);
		} else {
			TableDefinition table = this.schemaDao.getTable(name);
			this.tableCache.put(name, table);
			return table;
		}
	}

	private String GetSourceTableName(String name) {
		if (!PortSourceMapper.isPort(name)) {
			return name;
		} else {
			if (this.portCache == null) {
				this.portCache = this.portDao.getPortMap();
			}

			return PortSourceMapper.getPort(name, this.portCache).getSourceTable();
		}
	}
}
