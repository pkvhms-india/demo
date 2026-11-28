package com.varicent.workflow.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.stereotype.Repository;

import com.varicent.common.payee.domain.Payee;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.core.database.Database;
import com.varicent.core.database.support.RowMapperUtil;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.dao.WorkflowDao;
import com.varicent.workflow.domain.WorkflowObject;

@Repository("workflowDao")
public class JdbcWorkflowDaoImpl implements WorkflowDao {
	private final RowMapper<WorkflowObject> objectMapper = new RowMapper<WorkflowObject>() {
		@Override
		public WorkflowObject mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new WorkflowObject(rs.getInt("WorkflowObjectID"),
					WorkflowObject.Type.values()[rs.getInt("ObjectType")], rs.getString("ID"), rs.getString("Name"));
		}
	};
	private final JdbcOperations operations;

	@Autowired
	public JdbcWorkflowDaoImpl(DataSource ds) {
		this.operations = Database.getOperations(ds);
	}

	@Override
	public boolean canAdjust(String planId) {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowQuery.getCanAdjustQuery(planId, user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		List<Integer> result = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
		return result.isEmpty() ? false : result.get(0) > 0;
	}

	@Override
	public Set<String> getAuthorizedGroupIds() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowQuery.getAuthorizedGroupQuery(user.getPayeeId());
		query.select("CompPlan", "PayeeGroupID");
		QueryBuilder qb = Database.getQueryBuilder();
		List<String> groupIds = this.operations.query(qb.toSql(query), RowMapperUtil.getStringMapper());
		return new HashSet(groupIds);
	}

	@Override
	public Set<String> getAuthorizedPayeeIds(String planId) {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowQuery.getAuthorizedPayeeQuery(planId, user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		List<String> payeeIds = this.operations.query(qb.toSql(query), RowMapperUtil.getStringMapper());
		payeeIds.add(user.getPayeeId());
		return new HashSet(payeeIds);
	}

	@Override
	public Set<String> getAuthorizedPlanIds() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition planQuery = WorkflowQuery.getAuthorizedPlanQuery(user.getPayeeId());
		QueryDefinition reportQuery = WorkflowQuery.getAuthorizedReportQuery(user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		Set<String> planIds = new HashSet();
		planIds.addAll(this.operations.query(qb.toSql(planQuery), RowMapperUtil.getStringMapper()));
		planIds.addAll(this.operations.query(qb.toSql(reportQuery), RowMapperUtil.getStringMapper()));
		return planIds;
	}

	@Override
	public Set<Payee> getPayeesByGroup(int groupId) {
		QueryDefinition query = WorkflowQuery.getPayeesByGroupQuery(groupId);
		QueryBuilder qb = Database.getQueryBuilder();
		List<Payee> result = this.operations.query(qb.toSql(query), RowMapperUtil.getPayeeMapper());
		return new HashSet(result);
	}

	@Override
	public List<Integer> getGroupsByPayee(String payeeId) {
		QueryDefinition query = WorkflowQuery.getGroupsByPayee(payeeId);
		QueryBuilder qb = Database.getQueryBuilder();
		List<Integer> result = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
		return result;
	}

	@Override
	public WorkflowObject getWorkflowObject(int objectId, WorkflowObject.Type type) {
		QueryDefinition nameQuery = WorkflowQuery.getWorkflowObjectQuery(objectId, type);
		QueryBuilder qb = Database.getQueryBuilder();
		return (WorkflowObject) this.operations.queryForObject(qb.toSql(nameQuery), this.objectMapper);
	}

	@Override
	public Map<Integer, Integer> getWebReportIdWorkflowIdMap() {
		QueryDefinition query = new QueryDefinition("WebReport");
		query.select("WebReport", "WebReportID");
		query.select("WebReport", "WorkflowObjectID");
		QueryBuilder qb = Database.getQueryBuilder();
		HashMap<Integer, Integer> map = new HashMap();
		SqlRowSet result = this.operations.queryForRowSet(qb.toSql(query));

		while (result.next()) {
			Integer webReportId = result.getInt("WebReportID");
			Integer workflowObjectId = result.getInt("WorkflowObjectID");
			map.put(webReportId, workflowObjectId);
		}

		return map;
	}

	@Override
	public Map<Integer, Integer> getWebFormIdWorkflowIdMap() {
		QueryDefinition query = new QueryDefinition("WebForm");
		query.select("WebForm", "WebFormID");
		query.select("WebForm", "WorkflowObjectID");
		QueryBuilder qb = Database.getQueryBuilder();
		HashMap<Integer, Integer> map = new HashMap();
		SqlRowSet result = this.operations.queryForRowSet(qb.toSql(query));

		while (result.next()) {
			Integer webFormId = result.getInt("WebFormID");
			Integer workflowObjectId = result.getInt("WorkflowObjectID");
			map.put(webFormId, workflowObjectId);
		}

		return map;
	}
}
