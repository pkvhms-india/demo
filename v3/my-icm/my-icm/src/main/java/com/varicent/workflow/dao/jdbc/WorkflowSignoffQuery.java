package com.varicent.workflow.dao.jdbc;

import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.security.domain.UserAccount;

public class WorkflowSignoffQuery {
	public static QueryDefinition getAllIncompleteQuery(int signoffId, int nodeId) {
		QueryDefinition query = getCompletionBaseQuery(signoffId, nodeId);
		query.newNullConstraint("WorkflowSignoffMember", "SignoffDate", true);
		return query;
	}

	public static QueryDefinition getAnyCompleteQuery(int signoffId, int nodeId) {
		QueryDefinition query = getCompletionBaseQuery(signoffId, nodeId);
		query.newNullConstraint("WorkflowSignoffMember", "SignoffDate", false);
		return query;
	}

	public static QueryDefinition getAssignedMemberCountQuery(int signoffId, int nodeId, String payeeId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoffPending");
		query.selectCount();
		Join memberJoin = new Join("WorkflowSignoffMember", Join.Type.INNER);
		memberJoin.newConstraint("WorkflowSignoffPending", "SignoffID", Constraint.Operator.Equals,
				"WorkflowSignoffMember", "SignoffID");
		memberJoin.newConstraint("WorkflowSignoffPending", "NodeID", Constraint.Operator.Equals,
				"WorkflowSignoffMember", "NodeID");
		query.joinWith(memberJoin);
		Join payeeJoin = new Join("Payee_", Join.Type.INNER);
		payeeJoin.newConstraint("WorkflowSignoffMember", "Member", Constraint.Operator.Equals, "Payee_", "PayeeID_");
		query.joinWith(payeeJoin);
		query.newConstraint("WorkflowSignoffPending", "SignoffID", Constraint.Operator.Equals, signoffId);
		query.newConstraint("WorkflowSignoffPending", "NodeID", Constraint.Operator.Equals, nodeId);
		query.newConstraint("Payee_", "PayeeID_", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getAssignedMembersQuery(int signoffId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoffPending");
		query.selectDistinct();
		query.select("Payee_", "PayeeID_");
		query.select("Payee_", "Name_");
		query.select("Payee_", "Email_");
		Join memberJoin = new Join("WorkflowSignoffMember", Join.Type.INNER);
		memberJoin.newConstraint("WorkflowSignoffPending", "SignoffID", Constraint.Operator.Equals,
				"WorkflowSignoffMember", "SignoffID");
		memberJoin.newConstraint("WorkflowSignoffPending", "NodeID", Constraint.Operator.Equals,
				"WorkflowSignoffMember", "NodeID");
		query.joinWith(memberJoin);
		Join payeeJoin = new Join("Payee_", Join.Type.INNER);
		payeeJoin.newConstraint("WorkflowSignoffMember", "Member", Constraint.Operator.Equals, "Payee_", "PayeeID_");
		query.joinWith(payeeJoin);
		query.newConstraint("WorkflowSignoffPending", "SignoffID", Constraint.Operator.Equals, signoffId);
		return query;
	}

	public static QueryDefinition getAssignedSignoffsQuery(String payeeId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoff");
		query.selectDistinct();
		query.select("WorkflowSignoff", "SignoffID");
		query.select("WorkflowSignoff", "SignoffName");
		query.select("WorkflowSignoff", "WorkflowObjectID");
		query.select("WorkflowObject", "ObjectType");
		query.select("WorkflowSignoff", "Start");
		query.select("WorkflowSignoff", "End");
		query.select("WorkflowSignoffMember", "NodeID");
		Join objectJoin = new Join("WorkflowObject", Join.Type.INNER);
		objectJoin.newConstraint("WorkflowSignoff", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject",
				"ID");
		query.joinWith(objectJoin);
		Join memberJoin = new Join("WorkflowSignoffMember", Join.Type.INNER);
		memberJoin.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, "WorkflowSignoffMember",
				"SignoffID");
		query.joinWith(memberJoin);
		Join pendingJoin = new Join("WorkflowSignoffPending", Join.Type.INNER);
		pendingJoin.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, "WorkflowSignoffPending",
				"SignoffID");
		query.joinWith(pendingJoin);
		query.newNullConstraint("WorkflowSignoff", "Start", false);
		query.newNullConstraint("WorkflowSignoff", "End", true);
		query.newNullConstraint("WorkflowSignoffMember", "SignoffDate", true);
		query.newConstraint("WorkflowSignoffMember", "NodeID", Constraint.Operator.Equals, "WorkflowSignoffPending",
				"NodeID");
		query.newConstraint("WorkflowSignoffMember", "Member", Constraint.Operator.Equals, payeeId);
		query.orderBy("WorkflowSignoff", "Start");
		return query;
	}

	public static QueryDefinition getAssignedSignoffMessageQuery() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = new QueryDefinition("WorkflowSignoff");
		query.selectDistinct();
		query.select(Literal.newNullLiteral(), "LastCommentDate");
		query.select("WorkflowSignoff", "Start", "Time");
		query.selectMax("WorkflowSignoffMembers", "SignoffDate", "StartTime");
		query.select(Literal.newLiteral(2), "Category");
		query.select("WorkflowSignoff", "SignoffID", "ID", SelectItem.Type.STRING);
		query.select(Literal.newNullLiteral(), "From");
		query.select("WorkflowSignoff", "SignoffName", "Summary");
		Join workflowSignoffMembers = new Join("WorkflowSignoffMember", "WorkflowSignoffMembers", Join.Type.INNER);
		workflowSignoffMembers.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals,
				"WorkflowSignoffMembers", "SignoffID");
		query.joinWith(workflowSignoffMembers);
		query.groupBy("WorkflowSignoffMembers", "SignoffID");
		query.groupBy("WorkflowSignoff", "SignoffID");
		query.groupBy("WorkflowSignoff", "SignoffName");
		query.groupBy("WorkflowSignoff", "Start");
		Join objectJoin = new Join("WorkflowObject", Join.Type.INNER);
		objectJoin.newConstraint("WorkflowSignoff", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject",
				"ID");
		query.joinWith(objectJoin);
		Join memberJoin = new Join("WorkflowSignoffMember", Join.Type.INNER);
		memberJoin.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, "WorkflowSignoffMember",
				"SignoffID");
		query.joinWith(memberJoin);
		Join pendingJoin = new Join("WorkflowSignoffPending", Join.Type.INNER);
		pendingJoin.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, "WorkflowSignoffPending",
				"SignoffID");
		query.joinWith(pendingJoin);
		query.newNullConstraint("WorkflowSignoff", "Start", false);
		query.newNullConstraint("WorkflowSignoff", "End", true);
		query.newNullConstraint("WorkflowSignoffMember", "SignoffDate", true);
		query.newConstraint("WorkflowSignoffMember", "NodeID", Constraint.Operator.Equals, "WorkflowSignoffPending",
				"NodeID");
		query.newConstraint("WorkflowSignoffMember", "Member", Constraint.Operator.Equals, user.getPayeeId());
		return query;
	}

	public static QueryDefinition getChildIdQuery(int signoffId, int nodeId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoff");
		query.select("WorkflowGroupTreeEdge", "End");
		Join signoffJoin = new Join("WorkflowGroupTreeEdge", Join.Type.INNER);
		signoffJoin.newConstraint("WorkflowSignoff", "TreeID", Constraint.Operator.Equals, "WorkflowGroupTreeEdge",
				"TreeID");
		query.joinWith(signoffJoin);
		query.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, signoffId);
		query.newConstraint("WorkflowGroupTreeEdge", "Start", Constraint.Operator.Equals, nodeId);
		return query;
	}

	public static QueryDefinition getParentIdQuery(int signoffId, int nodeId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoff");
		query.select("WorkflowGroupTreeEdge", "Start");
		Join signoffJoin = new Join("WorkflowGroupTreeEdge", Join.Type.INNER);
		signoffJoin.newConstraint("WorkflowSignoff", "TreeID", Constraint.Operator.Equals, "WorkflowGroupTreeEdge",
				"TreeID");
		query.joinWith(signoffJoin);
		query.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, signoffId);
		query.newConstraint("WorkflowGroupTreeEdge", "End", Constraint.Operator.Equals, nodeId);
		return query;
	}

	public static QueryDefinition getPendingNodeCountQuery(int signoffId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoffPending");
		query.selectCount();
		query.newConstraint("WorkflowSignoffPending", "SignoffID", Constraint.Operator.Equals, signoffId);
		return query;
	}

	public static QueryDefinition getSigneeGroupNameQuery(int signoffId, int nodeId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoffPending");
		query.selectDistinct();
		query.select("WorkflowGroup", "Name");
		Join signoffJoin = new Join("WorkflowSignoff", Join.Type.INNER);
		signoffJoin.newConstraint("WorkflowSignoffPending", "SignoffID", Constraint.Operator.Equals, "WorkflowSignoff",
				"SignoffID");
		query.joinWith(signoffJoin);
		Join nodeJoin = new Join("WorkflowGroupTreeNode", Join.Type.INNER);
		nodeJoin.newConstraint("WorkflowSignoff", "TreeID", Constraint.Operator.Equals, "WorkflowGroupTreeNode",
				"TreeID");
		query.joinWith(nodeJoin);
		Join edgeJoin = new Join("WorkflowGroupTreeEdge", Join.Type.INNER);
		edgeJoin.newConstraint("WorkflowSignoff", "TreeID", Constraint.Operator.Equals, "WorkflowGroupTreeEdge",
				"TreeID");
		query.joinWith(edgeJoin);
		Join groupJoin = new Join("WorkflowGroup", Join.Type.INNER);
		groupJoin.newConstraint("WorkflowGroupTreeNode", "GroupID", Constraint.Operator.Equals, "WorkflowGroup", "ID");
		query.joinWith(groupJoin);
		query.newConstraint("WorkflowGroupTreeNode", "NodeID", Constraint.Operator.Equals, "WorkflowGroupTreeEdge",
				"Start");
		query.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, signoffId);
		query.newConstraint("WorkflowGroupTreeEdge", "End", Constraint.Operator.Equals, nodeId);
		return query;
	}

	public static QueryDefinition getSignoffGroupQuery(int signoffId, int nodeId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoff");
		query.select("WorkflowGroupTreeNode", "SignoffType");
		Join nodeJoin = new Join("WorkflowGroupTreeNode", Join.Type.INNER);
		nodeJoin.newConstraint("WorkflowSignoff", "TreeID", Constraint.Operator.Equals, "WorkflowGroupTreeNode",
				"TreeID");
		query.joinWith(nodeJoin);
		query.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, signoffId);
		query.newConstraint("WorkflowGroupTreeNode", "NodeID", Constraint.Operator.Equals, nodeId);
		return query;
	}

	public static QueryDefinition getSignoffLogQuery(String payeeId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoff");
		query.select("WorkflowSignoff", "SignoffID");
		query.select("WorkflowSignoff", "SignoffName");
		query.select("WorkflowSignoff", "WorkflowObjectID");
		query.select("WorkflowObject", "ObjectType");
		query.select("WorkflowSignoff", "Start");
		query.select("WorkflowSignoff", "End");
		query.select("WorkflowSignoffMember", "NodeID");
		Join objectJoin = new Join("WorkflowObject", Join.Type.INNER);
		objectJoin.newConstraint("WorkflowSignoff", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject",
				"ID");
		query.joinWith(objectJoin);
		Join memberJoin = new Join("WorkflowSignoffMember", Join.Type.INNER);
		memberJoin.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, "WorkflowSignoffMember",
				"SignoffID");
		query.joinWith(memberJoin);
		query.newNullConstraint("WorkflowSignoff", "End", false);
		query.newConstraint("WorkflowSignoffMember", "Member", Constraint.Operator.Equals, payeeId);
		query.orderBy("WorkflowSignoff", "End", true);
		return query;
	}

	public static QueryDefinition getSignoffNodeQuery(int signoffId, int nodeId, String payeeId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoff");
		query.select("WorkflowSignoff", "SignoffID");
		query.select("WorkflowSignoff", "SignoffName");
		query.select("WorkflowSignoff", "WorkflowObjectID");
		query.select("WorkflowObject", "ObjectType");
		query.select("WorkflowSignoff", "Start");
		query.select("WorkflowSignoff", "End");
		query.select("WorkflowSignoffMember", "NodeID");
		Join objectJoin = new Join("WorkflowObject", Join.Type.INNER);
		objectJoin.newConstraint("WorkflowSignoff", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject",
				"ID");
		query.joinWith(objectJoin);
		Join memberJoin = new Join("WorkflowSignoffMember", Join.Type.INNER);
		memberJoin.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, "WorkflowSignoffMember",
				"SignoffID");
		query.joinWith(memberJoin);
		query.newConstraint("WorkflowSignoff", "SignoffID", Constraint.Operator.Equals, signoffId);
		query.newConstraint("WorkflowSignoffMember", "NodeID", Constraint.Operator.Equals, nodeId);
		query.newConstraint("WorkflowSignoffMember", "Member", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getCompletionBaseQuery(int signoffId, int nodeId) {
		QueryDefinition query = new QueryDefinition("WorkflowSignoffMember");
		query.selectCount();
		query.newConstraint("WorkflowSignoffMember", "SignoffID", Constraint.Operator.Equals, signoffId);
		query.newConstraint("WorkflowSignoffMember", "NodeID", Constraint.Operator.Equals, nodeId);
		return query;
	}

	private WorkflowSignoffQuery() {
	}
}
