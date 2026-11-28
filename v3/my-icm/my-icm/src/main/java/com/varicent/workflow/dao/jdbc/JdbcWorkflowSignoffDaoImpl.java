package com.varicent.workflow.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.stereotype.Repository;
import org.springframework.util.Assert;

import com.varicent.common.history.dao.HistoryDao;
import com.varicent.common.payee.domain.Payee;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.DeleteDefinition;
import com.varicent.common.query.domain.InsertDefinition;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.UpdateDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.query.sql.delete.DeleteBuilder;
import com.varicent.common.query.sql.insert.InsertBuilder;
import com.varicent.common.query.sql.update.UpdateBuilder;
import com.varicent.core.database.Database;
import com.varicent.core.database.support.RowMapperUtil;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.dao.WorkflowDao;
import com.varicent.workflow.dao.WorkflowSignoffDao;
import com.varicent.workflow.domain.WorkflowObject;
import com.varicent.workflow.domain.WorkflowSignoff;

@Repository("workflowSignoffDao")
public class JdbcWorkflowSignoffDaoImpl implements WorkflowSignoffDao {
	private final JdbcOperations operations;
	private final HistoryDao historyDao;
	private final WorkflowDao workflowDao;
	private final RowMapper<SignoffGroup> groupMapper = new RowMapper<SignoffGroup>() {
		@Override
		public SignoffGroup mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return JdbcWorkflowSignoffDaoImpl.this.new SignoffGroup(
					JdbcWorkflowSignoffDaoImpl.SignoffGroupType.values()[rs.getInt("SignoffType")]);
		}
	};
	private final RowMapper<WorkflowSignoff> signoffMapper = new RowMapper<WorkflowSignoff>() {
		@Override
		public WorkflowSignoff mapRow(ResultSet rs, int rowNumber) throws SQLException {
			int signoffId = rs.getInt("SignoffID");
			int nodeId = rs.getInt("NodeID");
			int endRevision = rs.getInt("End");
			Date endTime = endRevision == 0 ? null
					: JdbcWorkflowSignoffDaoImpl.this.historyDao.getRevisionTimestamp(endRevision);
			WorkflowObject object = JdbcWorkflowSignoffDaoImpl.this.objectMap.get(rs.getInt("WorkflowObjectID"));
			WorkflowSignoff signoff = new WorkflowSignoff(signoffId, nodeId, rs.getString("SignoffName"),
					rs.getTimestamp("Start"), endTime, object);
			signoff.addSignees(JdbcWorkflowSignoffDaoImpl.this.getSigneeGroupNames(signoffId, nodeId));
			return signoff;
		}
	};
	private Map<Integer, WorkflowObject> objectMap;

	@Autowired
	public JdbcWorkflowSignoffDaoImpl(DataSource ds, HistoryDao historyDao, WorkflowDao workflowDao) {
		this.operations = Database.getOperations(ds);
		this.historyDao = historyDao;
		this.workflowDao = workflowDao;
	}

	@Override
	public List<Integer> approve(int signoffId, int nodeId) {
		if (!this.isAssignee(signoffId, nodeId)) {
			return new ArrayList();
		} else {
			this.signoff(signoffId, nodeId);
			if (this.isSignoffComplete(signoffId, nodeId)) {
				this.clearPendingStatus(signoffId, nodeId);
				List<Integer> next = this.advanceSignoff(signoffId, nodeId);
				if (!this.pendingNodesExist(signoffId)) {
					this.completeSignoff(signoffId);
				}

				return next;
			} else {
				return new ArrayList();
			}
		}
	}

	@Override
	public boolean isSignoffComplete(int signoffId) {
		return !this.pendingNodesExist(signoffId);
	}

	private boolean isSignoffComplete(int signoffId, int nodeId) {
		SignoffGroup group = this.getSignoffGroup(signoffId, nodeId);
		QueryBuilder qb = Database.getQueryBuilder();
		QueryDefinition query = WorkflowSignoffQuery.getCompletionBaseQuery(signoffId, nodeId);
		boolean membersExist = this.operations.queryForObject(qb.toSql(query), Integer.class) > 0;
		if (membersExist) {
			boolean complete;
			switch (group.getType()) {
			case ANY:
				query = WorkflowSignoffQuery.getAnyCompleteQuery(signoffId, nodeId);
				complete = this.operations.queryForObject(qb.toSql(query), Integer.class) > 0;
				break;
			case ALL:
				query = WorkflowSignoffQuery.getAllIncompleteQuery(signoffId, nodeId);
				complete = this.operations.queryForObject(qb.toSql(query), Integer.class) == 0;
				break;
			default:
				Assert.state(false);
				complete = false;
			}

			return complete;
		} else {
			List<Integer> parents = this.getParents(signoffId, nodeId);
			boolean parentsSignedoff = true;

			for (int parentId : parents) {
				if (!this.isSignoffComplete(signoffId, parentId)) {
					parentsSignedoff = false;
					break;
				}
			}

			return parentsSignedoff;
		}
	}

	public List<Integer> advanceSignoff(int signoffId, int nodeId) {
		this.clearPendingStatus(signoffId, nodeId);
		InsertBuilder ib = Database.getInsertBuilder();
		List<Integer> next = this.GetPendingDescendants(signoffId, nodeId);

		for (int pendingNode : next) {
			InsertDefinition insert = new InsertDefinition("WorkflowSignoffPending");
			insert.addValue(signoffId);
			insert.addValue(pendingNode);
			this.operations.update(ib.toSql(insert));
		}

		if (!this.pendingNodesExist(signoffId)) {
			this.completeSignoff(signoffId);
		}

		return next;
	}

	private List<Integer> GetPendingDescendants(int signoffId, int nodeId) {
		List<Integer> children = this.getChildren(signoffId, nodeId);
		List<Integer> pendingNodes = new ArrayList();

		for (int childId : children) {
			if (this.isSignoffComplete(signoffId, childId)) {
				pendingNodes.addAll(this.GetPendingDescendants(signoffId, childId));
			} else {
				List<Integer> parents = this.getParents(signoffId, childId);
				boolean pending = true;

				for (int parentId : parents) {
					if (!this.isSignoffComplete(signoffId, parentId)) {
						pending = false;
						break;
					}
				}

				if (pending) {
					pendingNodes.add(childId);
				}
			}
		}

		return pendingNodes;
	}

	@Override
	public List<Payee> getAssignedMembers(int signoffId, int nodeId) {
		QueryDefinition query = WorkflowSignoffQuery.getAssignedMembersQuery(signoffId);
		query.newConstraint("WorkflowSignoffPending", "NodeID", Constraint.Operator.Equals, nodeId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), RowMapperUtil.getPayeeMapper());
	}

	@Override
	public List<WorkflowSignoff> getAssignedSignoffs() {
		this.loadObjectIDs();
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowSignoffQuery.getAssignedSignoffsQuery(user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), this.signoffMapper);
	}

	@Override
	public List<WorkflowSignoff> getSignoffLog() {
		this.loadObjectIDs();
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowSignoffQuery.getSignoffLogQuery(user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), this.signoffMapper);
	}

	@Override
	public WorkflowSignoff getSignoffNode(int signoffId, int nodeId) {
		this.loadObjectIDs();
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowSignoffQuery.getSignoffNodeQuery(signoffId, nodeId, user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		return (WorkflowSignoff) this.operations.queryForObject(qb.toSql(query), this.signoffMapper);
	}

	private void loadObjectIDs() {
		this.objectMap = new HashMap();
		QueryDefinition compPlans = new QueryDefinition("WorkflowSignoff");
		Join compPlanJoin = new Join("CompPlan", Join.Type.INNER);
		compPlanJoin.newConstraint("WorkflowSignoff", "WorkflowObjectID", Constraint.Operator.Equals, "CompPlan",
				"WorkflowObjectID");
		compPlans.joinWith(compPlanJoin);
		compPlans.select("CompPlan", "WorkflowObjectID");
		compPlans.select("CompPlan", "CompPlanID", "ID");
		compPlans.select(Literal.newLiteral(1), "ObjectType");
		compPlans.select("CompPlan", "Name");
		QueryDefinition reports = new QueryDefinition("WorkflowSignoff");
		Join reportsJoin = new Join("TailoredReport", Join.Type.INNER);
		reportsJoin.newConstraint("WorkflowSignoff", "WorkflowObjectID", Constraint.Operator.Equals, "TailoredReport",
				"WorkflowObjectID");
		reports.joinWith(reportsJoin);
		reports.select("TailoredReport", "WorkflowObjectID");
		reports.select("TailoredReport", "ID", "ID");
		reports.select(Literal.newLiteral(2), "ObjectType");
		reports.select("TailoredReport", "Name");
		QueryDefinition documents = new QueryDefinition("WorkflowSignoff");
		Join documentsJoin = new Join("Document", Join.Type.INNER);
		documentsJoin.newConstraint("WorkflowSignoff", "WorkflowObjectID", Constraint.Operator.Equals, "Document",
				"WorkflowObjectID");
		documents.joinWith(documentsJoin);
		documents.select("Document", "WorkflowObjectID");
		documents.select("Document", "DocumentID", "ID", SelectItem.Type.STRING);
		documents.select(Literal.newLiteral(3), "ObjectType");
		documents.select("Document", "Name");
		QueryDefinition webForms = new QueryDefinition("WorkflowSignoff");
		Join webFormsJoin = new Join("WebForm", Join.Type.INNER);
		webFormsJoin.newConstraint("WorkflowSignoff", "WorkflowObjectID", Constraint.Operator.Equals, "WebForm",
				"WorkflowObjectID");
		webForms.joinWith(webFormsJoin);
		webForms.select("WebForm", "WorkflowObjectID");
		webForms.select("WebForm", "WebFormID", "ID", SelectItem.Type.STRING);
		webForms.select(Literal.newLiteral(4), "ObjectType");
		webForms.select("WebForm", "Name");
		QueryDefinition webReports = new QueryDefinition("WorkflowSignoff");
		Join webReportsJoin = new Join("WebReport", Join.Type.INNER);
		webReportsJoin.newConstraint("WorkflowSignoff", "WorkflowObjectID", Constraint.Operator.Equals, "WebReport",
				"WorkflowObjectID");
		webReports.joinWith(webReportsJoin);
		webReports.select("WebReport", "WorkflowObjectID");
		webReports.select("WebReport", "WebReportID", "ID", SelectItem.Type.STRING);
		webReports.select(Literal.newLiteral(5), "ObjectType");
		webReports.select("WebReport", "Name");
		compPlans.union(reports);
		reports.union(documents);
		documents.union(webForms);
		webForms.union(webReports);
		QueryBuilder qb = Database.getQueryBuilder();
		SqlRowSet rowSet = this.operations.queryForRowSet(qb.toSql(compPlans));

		while (rowSet.next()) {
			WorkflowObject obj = new WorkflowObject(rowSet.getInt("WorkflowObjectID"),
					WorkflowObject.Type.values()[rowSet.getInt("ObjectType")], rowSet.getString("ID"),
					rowSet.getString("Name"));
			if (!this.objectMap.containsKey(obj.getObjectId())) {
				this.objectMap.put(obj.getObjectId(), obj);
			}
		}

	}

	private void clearPendingStatus(int signoffId, int nodeId) {
		DeleteDefinition delete = new DeleteDefinition("WorkflowSignoffPending");
		delete.newConstraint("WorkflowSignoffPending", "SignoffID", Constraint.Operator.Equals, signoffId);
		delete.newConstraint("WorkflowSignoffPending", "NodeID", Constraint.Operator.Equals, nodeId);
		DeleteBuilder db = Database.getDeleteBuilder();
		this.operations.update(db.toSql(delete));
	}

	private void completeSignoff(int signoffId) {
		int revision = this.historyDao.getNewRevision();
		UpdateDefinition update = new UpdateDefinition("WorkflowSignoff");
		update.set("End", revision);
		update.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, signoffId);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}

	private List<Integer> getChildren(int signoffId, int nodeId) {
		QueryDefinition query = WorkflowSignoffQuery.getChildIdQuery(signoffId, nodeId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
	}

	private List<Integer> getParents(int signoffId, int nodeId) {
		QueryDefinition query = WorkflowSignoffQuery.getParentIdQuery(signoffId, nodeId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
	}

	private List<String> getSigneeGroupNames(int signoffId, int nodeId) {
		QueryDefinition query = WorkflowSignoffQuery.getSigneeGroupNameQuery(signoffId, nodeId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), RowMapperUtil.getStringMapper());
	}

	private SignoffGroup getSignoffGroup(int signoffId, int nodeId) {
		QueryDefinition query = WorkflowSignoffQuery.getSignoffGroupQuery(signoffId, nodeId);
		QueryBuilder qb = Database.getQueryBuilder();
		return (SignoffGroup) this.operations.queryForObject(qb.toSql(query), this.groupMapper);
	}

	private boolean isAssignee(int signoffId, int nodeId) {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowSignoffQuery.getAssignedMemberCountQuery(signoffId, nodeId, user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) > 0;
	}

	private boolean pendingNodesExist(int signoffId) {
		QueryDefinition query = WorkflowSignoffQuery.getPendingNodeCountQuery(signoffId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) > 0;
	}

	private void signoff(int signoffId, int nodeId) {
		UserAccount user = UserAccount.getCurrent();
		UpdateDefinition update = new UpdateDefinition("WorkflowSignoffMember");
		update.setSystemDateTime("SignoffDate");
		update.set("SignoffType", JdbcWorkflowSignoffDaoImpl.SignoffType.SELF.ordinal());
		update.newConstraint("WorkflowSignoffMember", "SignoffID", Constraint.Operator.Equals, signoffId);
		update.newConstraint("WorkflowSignoffMember", "NodeID", Constraint.Operator.Equals, nodeId);
		update.newConstraint("WorkflowSignoffMember", "Member", Constraint.Operator.Equals, user.getPayeeId());
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}

	private class SignoffGroup {
		private SignoffGroupType type;

		public SignoffGroup(SignoffGroupType type) {
			this.type = type;
		}

		public SignoffGroupType getType() {
			return this.type;
		}
	}

	private static enum SignoffGroupType {
		ANY, ALL;
	}

	private static enum SignoffType {
		NONE, SELF, FORCED;
	}
}
