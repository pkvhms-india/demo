package com.varicent.workflow.dao.jdbc;

import org.springframework.util.Assert;

import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.DataField;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.payeeledger.domain.TailoredReport;
import com.varicent.workflow.domain.WorkflowObject;

public class WorkflowQuery {
	public static QueryDefinition getAuthorizedGroupQuery(String payeeId) {
		QueryDefinition query = new QueryDefinition("CompPlan");
		Join assignmentJoin = new Join("WorkflowAssignment", Join.Type.INNER);
		assignmentJoin.newConstraint("CompPlan", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowAssignment",
				"WorkflowObjectID");
		query.joinWith(assignmentJoin);
		Join groupNodeJoin = new Join("WorkflowGroupTreeNode", Join.Type.INNER);
		groupNodeJoin.newConstraint("WorkflowAssignment", "AccessTreeID", Constraint.Operator.Equals,
				"WorkflowGroupTreeNode", "TreeID");
		query.joinWith(groupNodeJoin);
		Join groupMemberJoin = new Join("WorkflowGroupMember", Join.Type.INNER);
		groupMemberJoin.newConstraint("WorkflowGroupTreeNode", "GroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(groupMemberJoin);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getAuthorizedPayeeBaseQuery(String payeeId) {
		QueryDefinition query = new QueryDefinition("WorkflowDescendant");
		query.crossJoin("WorkflowGroupTreeNode", "CurrentNode");
		query.crossJoin("WorkflowGroupTreeNode", "DescendantNode");
		query.crossJoin("WorkflowGroup", "CurrentGroup");
		query.crossJoin("WorkflowGroup", "DescendantGroup");
		query.crossJoin("WorkflowGroupMember", "CurrentMember");
		Join descendantJoin = new Join("WorkflowGroupMember", "DescendantMember", Join.Type.LEFT);
		descendantJoin.newConstraint("DescendantMember", "GroupID", Constraint.Operator.Equals, "DescendantGroup",
				"ID");
		query.joinWith(descendantJoin);
		Join join = new Join("WorkflowAssignment", Join.Type.INNER);
		join.newConstraint("WorkflowDescendant", "TreeID", Constraint.Operator.Equals, "WorkflowAssignment",
				"AccessTreeID");
		query.joinWith(join);
		query.newConstraint("WorkflowDescendant", "TreeID", Constraint.Operator.Equals, "CurrentNode", "TreeID");
		query.newConstraint("WorkflowDescendant", "TreeID", Constraint.Operator.Equals, "DescendantNode", "TreeID");
		query.newConstraint("WorkflowDescendant", "NodeID", Constraint.Operator.Equals, "CurrentNode", "NodeID");
		query.newConstraint("WorkflowDescendant", "DescendantID", Constraint.Operator.Equals, "DescendantNode",
				"NodeID");
		query.newConstraint("CurrentNode", "GroupID", Constraint.Operator.Equals, "CurrentGroup", "ID");
		query.newConstraint("DescendantNode", "GroupID", Constraint.Operator.Equals, "DescendantGroup", "ID");
		query.newConstraint("CurrentMember", "GroupID", Constraint.Operator.Equals, "CurrentGroup", "ID");
		query.newConstraint("DescendantMember", "GroupID", Constraint.Operator.Equals, "DescendantGroup", "ID");
		query.newConstraint("CurrentMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getAuthorizedPayeeBaseQueryInquiry(String payeeId) {
		QueryDefinition query = new QueryDefinition("WorkflowDescendant");
		query.crossJoin("WorkflowGroupTreeNode", "CurrentNode");
		query.crossJoin("WorkflowGroupTreeNode", "DescendantNode");
		query.crossJoin("WorkflowGroup", "CurrentGroup");
		query.crossJoin("WorkflowGroup", "DescendantGroup");
		query.crossJoin("WorkflowGroupMember", "CurrentMember");
		query.crossJoin("WorkflowGroupMember", "DescendantMember");
		Join join = new Join("WorkflowAssignment", Join.Type.INNER);
		join.newConstraint("WorkflowDescendant", "TreeID", Constraint.Operator.Equals, "WorkflowAssignment",
				"InquiryTreeID");
		query.joinWith(join);
		query.newConstraint("WorkflowDescendant", "TreeID", Constraint.Operator.Equals, "CurrentNode", "TreeID");
		query.newConstraint("WorkflowDescendant", "TreeID", Constraint.Operator.Equals, "DescendantNode", "TreeID");
		query.newConstraint("WorkflowDescendant", "NodeID", Constraint.Operator.Equals, "DescendantNode", "NodeID");
		query.newConstraint("WorkflowDescendant", "DescendantID", Constraint.Operator.Equals, "CurrentNode", "NodeID");
		query.newConstraint("CurrentNode", "GroupID", Constraint.Operator.Equals, "CurrentGroup", "ID");
		query.newConstraint("DescendantNode", "GroupID", Constraint.Operator.Equals, "DescendantGroup", "ID");
		query.newConstraint("CurrentMember", "GroupID", Constraint.Operator.Equals, "CurrentGroup", "ID");
		query.newConstraint("DescendantMember", "GroupID", Constraint.Operator.Equals, "DescendantGroup", "ID");
		query.newConstraint("CurrentMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getAuthorizedPayeeFullQuery(String planId, String payeeId) {
		QueryDefinition query = getAuthorizedPayeeQuery(planId, payeeId);
		query.select("Payee_", "Name_");
		Join join = new Join("Payee_", Join.Type.INNER);
		join.newConstraint("DescendantMember", "PayeeID", Constraint.Operator.Equals, "Payee_", "PayeeID_");
		query.joinWith(join);
		query.orderBy("Payee_", "Name_");
		return query;
	}

	public static QueryDefinition getAuthorizedPayeeQuery(String planId, String payeeId) {
		String idTable;
		String idColumn;
		if (TailoredReport.isReport(planId)) {
			idTable = "TailoredReport";
			idColumn = "ID";
		} else {
			idTable = "CompPlan";
			idColumn = "CompPlanID";
		}

		QueryDefinition query = getAuthorizedPayeeBaseQuery(payeeId);
		query.select("DescendantMember", "PayeeID");
		Join join = new Join(idTable, Join.Type.INNER);
		join.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals, idTable,
				"WorkflowObjectID");
		query.joinWith(join);
		query.newConstraint(idTable, idColumn, Constraint.Operator.Equals, planId);
		return query;
	}

	public static QueryDefinition getAuthorizedPlanQuery(String payeeId) {
		QueryDefinition query = new QueryDefinition("CompPlan");
		query.select("CompPlan", "CompPlanID");
		Join objectJoin = new Join("WorkflowObject", Join.Type.INNER);
		objectJoin.newConstraint("CompPlan", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject", "ID");
		query.joinWith(objectJoin);
		Join assignmentJoin = new Join("WorkflowAssignment", Join.Type.INNER);
		assignmentJoin.newConstraint("WorkflowObject", "ID", Constraint.Operator.Equals, "WorkflowAssignment",
				"WorkflowObjectID");
		query.joinWith(assignmentJoin);
		Join groupNodeJoin = new Join("WorkflowGroupTreeNode", Join.Type.INNER);
		groupNodeJoin.newConstraint("WorkflowAssignment", "AccessTreeID", Constraint.Operator.Equals,
				"WorkflowGroupTreeNode", "TreeID");
		query.joinWith(groupNodeJoin);
		Join groupMemberJoin = new Join("WorkflowGroupMember", Join.Type.INNER);
		groupMemberJoin.newConstraint("WorkflowGroupTreeNode", "GroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(groupMemberJoin);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getAuthorizedReportQuery(String payeeId) {
		QueryDefinition query = new QueryDefinition("TailoredReport");
		query.select("TailoredReport", "ID");
		Join objectJoin = new Join("WorkflowObject", Join.Type.INNER);
		objectJoin.newConstraint("TailoredReport", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject",
				"ID");
		query.joinWith(objectJoin);
		Join assignmentJoin = new Join("WorkflowAssignment", Join.Type.INNER);
		assignmentJoin.newConstraint("WorkflowObject", "ID", Constraint.Operator.Equals, "WorkflowAssignment",
				"WorkflowObjectID");
		query.joinWith(assignmentJoin);
		Join groupNodeJoin = new Join("WorkflowGroupTreeNode", Join.Type.INNER);
		groupNodeJoin.newConstraint("WorkflowAssignment", "AccessTreeID", Constraint.Operator.Equals,
				"WorkflowGroupTreeNode", "TreeID");
		query.joinWith(groupNodeJoin);
		Join groupMemberJoin = new Join("WorkflowGroupMember", Join.Type.INNER);
		groupMemberJoin.newConstraint("WorkflowGroupTreeNode", "GroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(groupMemberJoin);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getCanAdjustQuery(String planId, String payeeId) {
		QueryDefinition query = new QueryDefinition("WorkflowGroupTreeNode");
		query.select("WorkflowGroupTreeNode", "CanAdjust");
		Join assignmentJoin = new Join("WorkflowAssignment", Join.Type.INNER);
		assignmentJoin.newConstraint("WorkflowGroupTreeNode", "TreeID", Constraint.Operator.Equals,
				"WorkflowAssignment", "AccessTreeID");
		query.joinWith(assignmentJoin);
		Join planJoin = new Join("CompPlan", Join.Type.INNER);
		planJoin.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals, "CompPlan",
				"WorkflowObjectID");
		query.joinWith(planJoin);
		Join groupMemberJoin = new Join("WorkflowGroupMember", Join.Type.INNER);
		groupMemberJoin.newConstraint("WorkflowGroupTreeNode", "GroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(groupMemberJoin);
		query.newConstraint("CompPlan", "CompPlanID", Constraint.Operator.Equals, planId);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getPayeesByGroupQuery(int groupId) {
		QueryDefinition query = new QueryDefinition("WorkflowGroupMember");
		query.select("Payee_", "PayeeID_");
		query.select("Payee_", "Name_");
		query.select("Payee_", "Email_");
		Join join = new Join("Payee_", Join.Type.INNER);
		join.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, "Payee_", "PayeeID_");
		query.joinWith(join);
		query.newConstraint("WorkflowGroupMember", "GroupID", Constraint.Operator.Equals, groupId);
		return query;
	}

	public static QueryDefinition getGroupsByPayee(String payeeId) {
		QueryDefinition query = new QueryDefinition("WorkflowGroupMember");
		query.select("WorkflowGroupMember", "GroupID");
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getViewableObjectsQuery(String payeeId, WorkflowObject.Type type) {
		DataField field = getWorkflowObjectField(type);
		String table = field.getTable();
		String column = field.getColumn();
		QueryDefinition query = new QueryDefinition(table);
		query.selectDistinct();
		query.select(table, column);
		Join objectJoin = new Join("WorkflowObject", Join.Type.INNER);
		objectJoin.newConstraint(table, "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject", "ID");
		query.joinWith(objectJoin);
		Join assignmentJoin = new Join("WorkflowAssignment", Join.Type.INNER);
		assignmentJoin.newConstraint("WorkflowObject", "ID", Constraint.Operator.Equals, "WorkflowAssignment",
				"WorkflowObjectID");
		query.joinWith(assignmentJoin);
		Join groupNodeJoin = new Join("WorkflowGroupTreeNode", Join.Type.INNER);
		groupNodeJoin.newConstraint("WorkflowAssignment", "AccessTreeID", Constraint.Operator.Equals,
				"WorkflowGroupTreeNode", "TreeID");
		query.joinWith(groupNodeJoin);
		Join groupMemberJoin = new Join("WorkflowGroupMember", Join.Type.INNER);
		groupMemberJoin.newConstraint("WorkflowGroupTreeNode", "GroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(groupMemberJoin);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static DataField getWorkflowObjectField(WorkflowObject.Type type) {
		switch (type) {
		case COMP_PLAN:
			return new DataField("CompPlan", "CompPlanID");
		case TAILORED_REPORT:
			return new DataField("TailoredReport", "ID");
		case DOCUMENT:
			return new DataField("Document", "DocumentID");
		case WEB_FORM:
			return new DataField("WebForm", "WebFormID");
		case WEB_REPORT:
			return new DataField("WebReport", "WebReportID");
		case TAB:
			return new DataField("WebTab", "ID");
		case DRAW_ASSIGNMENT:
			return new DataField("DrawAssignmentWebSettings", "BlockID");
		case DRAW_REPORT:
			return new DataField("DrawReportWebSettings", "BlockID");
		case PULSE_PLAN:
			return new DataField("Pulse", "ID");
		default:
			Assert.state(false);
			return null;
		}
	}

	public static QueryDefinition getWorkflowObjectIdQuery(String id, WorkflowObject.Type type) {
		DataField field = getWorkflowObjectField(type);
		String table = field.getTable();
		String column = field.getColumn();
		QueryDefinition query = new QueryDefinition(table);
		query.select(table, "WorkflowObjectID");
		query.newConstraint(table, column, Constraint.Operator.Equals, id);
		return query;
	}

	public static QueryDefinition getWorkflowObjectQuery(int objectId, WorkflowObject.Type type) {
		DataField field = getWorkflowObjectField(type);
		String table = field.getTable();
		String column = field.getColumn();
		QueryDefinition query = new QueryDefinition(table);
		query.select(table, "WorkflowObjectID");
		query.select(Literal.newLiteral(type.ordinal()), "ObjectType");
		query.select(table, column, "ID");
		query.select(table, "Name");
		query.newConstraint(table, "WorkflowObjectID", Constraint.Operator.Equals, objectId);
		return query;
	}

	public static QueryDefinition getAuthorizedPayeeIdToWebReport(int reportId, String payeeId) {
		QueryDefinition query = getAuthorizedPayeeBaseQuery(payeeId);
		query.selectDistinct();
		query.select("DescendantMember", "PayeeID");
		Join reportJoin = new Join("WebReport", Join.Type.INNER);
		reportJoin.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals, "WebReport",
				"WorkflowObjectID");
		query.joinWith(reportJoin);
		query.newConstraint("WebReport", "WebReportID", Constraint.Operator.Equals, reportId);
		return query;
	}

	private WorkflowQuery() {
	}
}
