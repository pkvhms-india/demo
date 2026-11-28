package com.varicent.workflow.dao.jdbc;

import java.util.List;

import com.varicent.common.query.domain.AndClause;
import com.varicent.common.query.domain.Clause;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.OrClause;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.SubQueryConstraint;
import com.varicent.messages.domain.Message;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.domain.WorkflowInquiry;
import com.varicent.workflow.domain.WorkflowObject;

public class WorkflowInquiryQuery {
	public static QueryDefinition getActiveHandlersQuery(int inquiryId) {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeAssignment");
		query.selectDistinct();
		query.select("Payee_", "PayeeID_");
		query.select("Payee_", "Name_");
		query.select("Payee_", "Email_");
		Join memberJoin = new Join("WorkflowGroupMember", Join.Type.INNER);
		memberJoin.newConstraint("WorkflowDisputeAssignment", "WorkflowGroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(memberJoin);
		Join payeeJoin = new Join("Payee_", Join.Type.INNER);
		payeeJoin.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, "Payee_", "PayeeID_");
		query.joinWith(payeeJoin);
		query.newConstraint("WorkflowDisputeAssignment", "DisputeID", Constraint.Operator.Equals, inquiryId);
		return query;
	}

	public static QueryDefinition getActiveInquiriesQuery() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = getInquiriesQuery();
		Join assignmentJoin = new Join("WorkflowDisputeAssignment", Join.Type.INNER);
		assignmentJoin.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals,
				"WorkflowDisputeAssignment", "DisputeID");
		query.joinWith(assignmentJoin);
		Join groupMemberJoin = new Join("WorkflowGroupMember", Join.Type.INNER);
		groupMemberJoin.newConstraint("WorkflowDisputeAssignment", "WorkflowGroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(groupMemberJoin);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, user.getPayeeId());
		query.select("WorkflowDispute", "WorkflowObjectID");
		query.select("WorkflowObject", "ObjectType");
		query.select("WorkflowDispute", "DisputeID", "ID", SelectItem.Type.STRING);
		query.select("WorkflowDispute", "Creator");
		query.select("WorkflowDispute", "Created");
		query.select("WorkflowDispute", "Updated", "Time");
		query.select(Literal.newNullLiteral(), "StartTime");
		query.select("WorkflowDispute", "Status");
		query.select("WorkflowDispute", "LastAction", "Category");
		query.select("WorkflowDispute", "Assignee");
		query.select("WorkflowDispute", "Updater", "From");
		query.select(Literal.newLiteral("Summary"), "Summary");
		return query;
	}

	public static QueryDefinition getActiveInquiryMessageAssignedQuery() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = getInquiriesQuery(WorkflowInquiry.Status.OPEN);
		QueryDefinition subQuery = new QueryDefinition("WorkflowDisputeComment");
		subQuery.selectMax("WorkflowDisputeComment", "Created", "LastCommentDate");
		subQuery.newConstraint("WorkflowDisputeComment", "DisputeID", Constraint.Operator.Equals, "WorkflowDispute",
				"DisputeID");
		query.selectCustom("(" + subQuery.toSql() + ")", "LastCommentDate");
		query.select("WorkflowDispute", "Updated", "Time");
		query.select(Literal.newNullLiteral(), "StartTime");
		query.select("WorkflowDispute", "LastAction", "Category");
		query.select("WorkflowDispute", "DisputeID", "ID", SelectItem.Type.STRING);
		query.select("WorkflowDispute", "Updater", "From");
		query.select("Payee_", "Name_", "Summary");
		query.selectDistinct();
		Join disputeJoin = new Join("WorkflowDisputeAssignment", Join.Type.INNER);
		disputeJoin.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals,
				"WorkflowDisputeAssignment", "DisputeID");
		query.joinWith(disputeJoin);
		Join groupMemberJoin = new Join("WorkflowGroupMember", Join.Type.INNER);
		groupMemberJoin.newConstraint("WorkflowDisputeAssignment", "WorkflowGroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(groupMemberJoin);
		Join payeeJoin = new Join("Payee_", Join.Type.LEFT);
		payeeJoin.newConstraint("WorkflowDispute", "Updater", Constraint.Operator.Equals, "Payee_", "PayeeID_");
		query.joinWith(payeeJoin);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, user.getPayeeId());
		Join assignmentJoin = new Join("WorkflowAssignment", Join.Type.INNER);
		assignmentJoin.newConstraint("WorkflowDispute", "WorkflowObjectID", Constraint.Operator.Equals,
				"WorkflowAssignment", "WorkflowObjectID");
		query.joinWith(assignmentJoin);
		Join treeNodeJoin = new Join("WorkflowGroupTreeNode", Join.Type.INNER);
		treeNodeJoin.newConstraint("WorkflowAssignment", "InquiryTreeID", Constraint.Operator.Equals,
				"WorkflowGroupTreeNode", "TreeID");
		treeNodeJoin.newConstraint("WorkflowDisputeAssignment", "WorkflowGroupID", Constraint.Operator.Equals,
				"WorkflowGroupTreeNode", "GroupID");
		query.joinWith(treeNodeJoin);
		Clause clause = new OrClause();
		clause.newConstraint("WorkflowDispute", "Assignee", Constraint.Operator.Equals, user.getPayeeId());
		clause.newNullConstraint("WorkflowDispute", "Assignee", true);
		query.addConstraint(clause);
		return query;
	}

	public static QueryDefinition getInquiryLogQueryForInquiriesPage() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = getInquiryLogQuery(user.getPayeeId());
		Join assignmentJoin = new Join("WorkflowDisputeAssignment", "_DA", Join.Type.LEFT);
		assignmentJoin.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, "_DA", "DisputeID");
		query.joinWith(assignmentJoin);
		Join groupMemberJoin = new Join("WorkflowGroupMember", Join.Type.LEFT);
		groupMemberJoin.newConstraint("WorkflowDisputeAssignment", "WorkflowGroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(groupMemberJoin);
		query.getSelect().clear();
		query.getOrder().clear();
		QueryDefinition subQuery1 = new QueryDefinition("WorkflowDisputeComment");
		subQuery1.selectMax("WorkflowDisputeComment", "Created", "LastCommentDate");
		subQuery1.newConstraint("WorkflowDisputeComment", "DisputeID", Constraint.Operator.Equals, "WorkflowDispute",
				"DisputeID");
		query.selectCustom("(" + subQuery1.toSql() + ")", "LastCommentDate");
		query.select("WorkflowDispute", "WorkflowObjectID");
		query.select("WorkflowObject", "ObjectType");
		query.select("WorkflowDispute", "DisputeID", "ID", SelectItem.Type.STRING);
		query.select("WorkflowDispute", "Creator");
		query.select("WorkflowDispute", "Created");
		query.select("WorkflowDispute", "Updated", "Time");
		query.select(Literal.newNullLiteral(), "StartTime");
		query.select("WorkflowDispute", "Status");
		query.select("WorkflowDispute", "LastAction", "Category");
		query.select("WorkflowDispute", "Assignee");
		query.select("WorkflowDispute", "Updater", "From");
		query.select(Literal.newLiteral("Summary"), "Summary");
		query.select("WorkflowGroupMember", "PayeeID");
		query.newConstraint("WorkflowDispute", "Creator", Constraint.Operator.NotEquals, user.getPayeeId());
		OrClause orClause = new OrClause();
		orClause.newNullConstraint("WorkflowGroupMember", "PayeeID", true);
		QueryDefinition subQuery = new QueryDefinition("WorkflowGroupMember");
		subQuery.select("WorkflowGroupMember", "GroupID");
		subQuery.addConstraint(Constraint.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals,
				user.getPayeeId()));
		orClause.addConstraint(
				new SubQueryConstraint("WorkflowGroupMember", "GroupID", SubQueryConstraint.Operator.NotIn, subQuery));
		query.addConstraint(orClause);
		return query;
	}

	public static QueryDefinition getInquiryCommentsMessageQueryForAssignee() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = getInquiryCommentsMessageQuery();
		query.newConstraint("Disp", "Assignee", Constraint.Operator.Equals, user.getPayeeId());
		return query;
	}

	public static QueryDefinition getInquiryCommentsMessageQuery() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition maxDatedCommentquery = new QueryDefinition("WorkflowDisputeComment", "Comment");
		maxDatedCommentquery.selectMax("Comment", "Created", "CR");
		maxDatedCommentquery.select("Comment", "DisputeID", "DID");
		maxDatedCommentquery.groupBy("Comment", "DisputeID");
		Join maxDJoin = new Join(maxDatedCommentquery, "MaxDQuery", Join.Type.INNER);
		AndClause clause1 = new AndClause();
		clause1.newConstraint("LastComm", "DisputeID", Constraint.Operator.Equals, "MaxDQuery", "DID");
		clause1.newConstraint("LastComm", "Created", Constraint.Operator.Equals, "MaxDQuery", "CR");
		maxDJoin.addConstraint(clause1);
		QueryDefinition lastCommentsquery = new QueryDefinition("WorkflowDisputeComment", "LastComm");
		lastCommentsquery.select("LastComm", "DisputeID");
		lastCommentsquery.select("LastComm", "Created");
		lastCommentsquery.select("LastComm", "Author");
		lastCommentsquery.joinWith(maxDJoin);
		OrClause clause2 = new OrClause();
		clause2.newConstraint("LastComm", "Author", Constraint.Operator.NotEquals, user.getPayeeId());
		clause2.newNullConstraint("LastComm", "Author", true);
		lastCommentsquery.addConstraint(clause2);
		Join commentsJoin = new Join(lastCommentsquery, "LastCommentsJoin", Join.Type.INNER);
		commentsJoin.newConstraint("Disp", "DisputeID", Constraint.Operator.Equals, "LastCommentsJoin", "DisputeID");
		QueryDefinition query = new QueryDefinition(getInquiriesQuery(WorkflowInquiry.Status.OPEN), "Disp");
		QueryDefinition subQuery = new QueryDefinition("WorkflowDisputeComment");
		subQuery.selectMax("WorkflowDisputeComment", "Created", "LastCommentDate");
		subQuery.newConstraint("WorkflowDisputeComment", "DisputeID", Constraint.Operator.Equals, "Disp", "DisputeID");
		query.selectCustom("(" + subQuery.toSql() + ")", "LastCommentDate");
		query.select("LastCommentsJoin", "Created", "Time");
		query.select(Literal.newNullLiteral(), "StartTime");
		query.select(Literal.newLiteral(Message.Category.INQUIRY_COMMENTED.ordinal()), "Category");
		query.select("Disp", "DisputeID", "ID", SelectItem.Type.STRING);
		query.select("LastCommentsJoin", "Author", "From");
		query.select("Payee_", "Name_", "Summary");
		query.joinWith(commentsJoin);
		Join payeeJoin = new Join("Payee_", Join.Type.LEFT);
		payeeJoin.newConstraint("LastCommentsJoin", "Author", Constraint.Operator.Equals, "Payee_", "PayeeID_");
		query.joinWith(payeeJoin);
		return query;
	}

	public static QueryDefinition getInquiryNeedsCommentMessageNotificationQuery(String Id) {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = getInquiriesQuery(WorkflowInquiry.Status.OPEN);
		query.select("WorkflowDispute", "DisputeID", "ID", SelectItem.Type.STRING);
		query.selectDistinct();
		query.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, Id);
		Clause orClause = new OrClause();
		orClause.newConstraint("WorkflowDispute", "Assignee", Constraint.Operator.Equals, user.getPayeeId());
		orClause.newConstraint("WorkflowDispute", "Creator", Constraint.Operator.Equals, user.getPayeeId());
		query.addConstraint(orClause);
		return query;
	}

	public static QueryDefinition getLastCommentQuery(String Id) {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeComment");
		query.select("WorkflowDisputeComment", "Author", "Author");
		if (Id != null) {
			query.newConstraint("WorkflowDisputeComment", "DisputeID", Constraint.Operator.Equals, Id);
		}

		query.orderBy("WorkflowDisputeComment", "Created", true);
		query.limitTo(1);
		return query;
	}

	public static QueryDefinition getAttachmentsQuery(int inquiryId) {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeAttachment");
		query.select("WorkflowDisputeAttachment", "Name");
		query.newConstraint("WorkflowDisputeAttachment", "DisputeID", Constraint.Operator.Equals, inquiryId);
		return query;
	}

	public static QueryDefinition getAttachmentStreamQuery(int inquiryId, String name) {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeAttachment");
		query.select("WorkflowDisputeAttachment", "File");
		query.newConstraint("WorkflowDisputeAttachment", "DisputeID", Constraint.Operator.Equals, inquiryId);
		query.newConstraint("WorkflowDisputeAttachment", "Name", Constraint.Operator.Equals, name);
		return query;
	}

	public static QueryDefinition getCategoryQuery() {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeCategory");
		query.selectAll();
		query.orderBy("WorkflowDisputeCategory", "Name_");
		return query;
	}

	public static QueryDefinition getCommentIdQuery() {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeComment");
		query.selectMax("WorkflowDisputeComment", "CommentID", "NextCommentID");
		return query;
	}

	public static QueryDefinition getCommentQuery(int inquiryId) {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeComment");
		query.selectAll();
		query.newConstraint("WorkflowDisputeComment", "DisputeID", Constraint.Operator.Equals, inquiryId);
		query.orderBy("WorkflowDisputeComment", "Created");
		return query;
	}

	public static QueryDefinition getAssignedInquiryTreeQuery(String objectId) {
		QueryDefinition query = new QueryDefinition("WorkflowAssignment");
		query.selectCount();
		Join innerJoin = new Join("WorkflowDispute", Join.Type.INNER);
		AndClause clause = new AndClause();
		clause.addConstraint(Constraint.newConstraint("WorkflowDispute", "WorkflowObjectID", Constraint.Operator.Equals,
				"WorkflowAssignment", "WorkflowObjectID"));
		innerJoin.addClause(clause);
		query.joinWith(innerJoin);
		query.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, objectId);
		query.newNullConstraint("WorkflowAssignment", "InquiryTreeID", false);
		return query;
	}

	public static QueryDefinition getEnabledQuery(String objectId, WorkflowObject.Type objectType) {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeCutoff");
		query.selectCount();
		query.newConstraint("WorkflowDisputeCutoff", "ObjectType", Constraint.Operator.Equals, objectType.ordinal());
		query.newConstraint("WorkflowDisputeCutoff", "ObjectID", Constraint.Operator.Equals, objectId);
		return query;
	}

	public static QueryDefinition getInquiriesQuery(String payeeId) {
		QueryDefinition query = getInquiriesQuery();
		query.newConstraint("WorkflowDispute", "Creator", Constraint.Operator.Equals, payeeId);
		addLatestInquiryCommentDate("ReturnComment", "ReturnDate", "Returned.", query);
		selectWorkflowInquiry(query);
		return query;
	}

	public static QueryDefinition getAllInquiriesMessageQueryForInquiriesPage() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = getInquiriesQuery();
		query.select("WorkflowDispute", "Updated", "Time");
		query.select(Literal.newNullLiteral(), "StartTime");
		query.select("WorkflowDispute", "LastAction", "Category");
		query.select("WorkflowDispute", "DisputeID", "ID", SelectItem.Type.STRING);
		query.select("WorkflowDispute", "Creator", "From");
		query.select("Payee_", "Name_", "Summary");
		Join payeeJoin = new Join("Payee_", Join.Type.INNER);
		payeeJoin.newConstraint("WorkflowDispute", "Creator", Constraint.Operator.Equals, "Payee_", "PayeeID_");
		query.joinWith(payeeJoin);
		query.newConstraint("WorkflowDispute", "Creator", Constraint.Operator.Equals, user.getPayeeId());
		return query;
	}

	public static QueryDefinition getAllInquiriesMessageQuery() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = getInquiriesQuery();
		query.select("WorkflowDispute", "Updated", "Time");
		query.select(Literal.newNullLiteral(), "StartTime");
		query.select("WorkflowDispute", "LastAction", "Category");
		query.select("WorkflowDispute", "DisputeID", "ID", SelectItem.Type.STRING);
		query.select("WorkflowDispute", "Updater", "From");
		query.select("Payee_", "Name_", "Summary");
		Join payeeJoin = new Join("Payee_", Join.Type.LEFT);
		payeeJoin.newConstraint("WorkflowDispute", "Updater", Constraint.Operator.Equals, "Payee_", "PayeeID_");
		query.joinWith(payeeJoin);
		AndClause clause = new AndClause();
		clause.newConstraint("WorkflowDispute", "Creator", Constraint.Operator.Equals, user.getPayeeId());
		OrClause clauseUpdOr = new OrClause();
		clauseUpdOr.newNullConstraint("WorkflowDispute", "Updater", true);
		clauseUpdOr.newConstraint("WorkflowDispute", "Creator", Constraint.Operator.NotEquals, "WorkflowDispute",
				"Updater");
		clause.addConstraint(clauseUpdOr);
		if (user.getLastLogin() != null) {
			OrClause clause1 = new OrClause();
			clause1.newConstraint("WorkflowDispute", "LastAction", Constraint.Operator.NotEquals,
					Message.Category.INQUIRY_CLOSED.ordinal());
			AndClause clause2 = new AndClause();
			clause2.newConstraint("WorkflowDispute", "LastAction", Constraint.Operator.Equals,
					Message.Category.INQUIRY_CLOSED.ordinal());
			clause2.newConstraint("WorkflowDispute", "Updated", Constraint.Operator.GreaterThan,
					user.getLastLogin().toString());
			clause1.addConstraint(clause2);
			clause.addConstraint(clause1);
		}

		query.addConstraint(clause);
		return query;
	}

	public static QueryDefinition getInquiryCommentsMessageQueryForSubmitter() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = getInquiryCommentsMessageQuery();
		query.newConstraint("Disp", "Creator", Constraint.Operator.Equals, user.getPayeeId());
		return query;
	}

	public static QueryDefinition getInquiryIdQuery() {
		QueryDefinition query = new QueryDefinition("WorkflowDispute");
		query.selectMax("WorkflowDispute", "DisputeID", "NextDisputeID");
		return query;
	}

	public static QueryDefinition getInquiryLogIdsQuery(String payeeId) {
		QueryDefinition query = WorkflowQuery.getAuthorizedPayeeBaseQueryInquiry(payeeId);
		query.selectDistinct();
		query.select("WorkflowDispute", "DisputeID");
		query.select("WorkflowDispute", "Status");
		query.select("WorkflowDispute", "Updated");
		Join join = new Join("WorkflowDispute", Join.Type.INNER);
		join.newConstraint("DescendantMember", "PayeeID", Constraint.Operator.Equals, "WorkflowDispute", "Creator");
		join.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowDispute",
				"WorkflowObjectID");
		query.joinWith(join);
		query.orderBy("WorkflowDispute", "Status");
		query.orderBy("WorkflowDispute", "Updated", true);
		return query;
	}

	public static QueryDefinition getInquiryLogIdsIncludingDeletedCreator(String payeeId) {
		QueryDefinition query = WorkflowQuery.getAuthorizedPayeeBaseQueryInquiry(payeeId);
		query.selectDistinct();
		query.select("WorkflowDispute", "DisputeID");
		query.select("WorkflowDispute", "Status");
		query.select("WorkflowDispute", "Updated");
		Join join = new Join("WorkflowDisputeAssignment", Join.Type.LEFT);
		Clause orClause = new OrClause();
		QueryDefinition subQuery = new QueryDefinition("WorkflowDescendant");
		subQuery.select("WorkflowDescendant", "NodeID");
		subQuery.addConstraint(Constraint.newConstraint("WorkflowDescendant", "DescendantID",
				Constraint.Operator.Equals, "CurrentGroup", "ID"));
		orClause.addConstraint(new SubQueryConstraint("WorkflowDisputeAssignment", "WorkflowGroupID",
				SubQueryConstraint.Operator.In, subQuery));
		orClause.addConstraint(orClause.newNullClause("WorkflowDisputeAssignment", "WorkflowGroupID", true));
		orClause.addConstraint(Constraint.newConstraint("WorkflowDisputeAssignment", "WorkflowGroupID",
				Constraint.Operator.Equals, "CurrentGroup", "ID"));
		join.addClause(orClause);
		query.joinWith(join);
		Join join2 = new Join("WorkflowDispute", Join.Type.INNER);
		join2.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowDispute",
				"WorkflowObjectID");
		query.joinWith(join2);
		query.orderBy("WorkflowDispute", "Status");
		query.orderBy("WorkflowDispute", "Updated", true);
		return query;
	}

	public static QueryDefinition getInquiryLogQuery(String payeeId) {
		QueryDefinition query = getInquiryLogIdsIncludingDeletedCreator(payeeId);
		query.select("WorkflowDispute", "WorkflowObjectID");
		query.select("WorkflowObject", "ObjectType");
		query.select("WorkflowDispute", "Creator");
		query.select("WorkflowDispute", "Created");
		query.select("WorkflowDispute", "Updated");
		query.select("WorkflowDispute", "Status");
		query.select("WorkflowDispute", "CategoryID");
		query.select("WorkflowDispute", "Assignee");
		query.select("WorkflowDispute", "Updater");
		query.select("WorkflowDisputeAssignment", "WorkflowGroupID");
		query.select("CurrentMember", "GroupID");
		Join join = new Join("WorkflowObject", Join.Type.INNER);
		join.newConstraint("WorkflowDispute", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject", "ID");
		query.joinWith(join);
		Clause statusClause = new OrClause();
		statusClause.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
				WorkflowInquiry.Status.OPEN.ordinal());
		statusClause.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
				WorkflowInquiry.Status.FIXED.ordinal());
		statusClause.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
				WorkflowInquiry.Status.INVALID.ordinal());
		statusClause.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
				WorkflowInquiry.Status.CLOSED.ordinal());
		query.addConstraint(statusClause);
		QueryDefinition subQuery1 = new QueryDefinition("WorkflowDisputeComment");
		subQuery1.selectMax("WorkflowDisputeComment", "Created", "LastCommentDate");
		subQuery1.newConstraint("WorkflowDisputeComment", "DisputeID", Constraint.Operator.Equals, "WorkflowDispute",
				"DisputeID");
		query.selectCustom("(" + subQuery1.toSql() + ")", "LastCommentDate");
		return query;
	}

	public static void addLatestInquiryCommentDate(String tableAlias, String columnAlias, String comment,
			QueryDefinition query) {
		query.select(tableAlias, "Created", columnAlias);
		QueryDefinition subquery = new QueryDefinition("WorkflowDisputeComment");
		subquery.selectMax("WorkflowDisputeComment", "Created", "Created");
		subquery.select("WorkflowDisputeComment", "DisputeID");
		subquery.newConstraint("WorkflowDisputeComment", "CommentText", Constraint.Operator.Equals, comment);
		subquery.groupBy("DisputeID");
		Join join = new Join(subquery, tableAlias, Join.Type.LEFT);
		join.newConstraint(tableAlias, "DisputeID", Constraint.Operator.Equals, "WorkflowDispute", "DisputeID");
		query.joinWith(join);
	}

	public static QueryDefinition getInquiryQuery(int inquiryId) {
		QueryDefinition query = new QueryDefinition("WorkflowDispute");
		query.select("WorkflowDispute", "DisputeID");
		query.select("WorkflowDispute", "WorkflowObjectID");
		query.select("WorkflowObject", "ObjectType");
		query.select("WorkflowDispute", "Creator");
		query.select("WorkflowDispute", "Created");
		query.select("WorkflowDispute", "Updated");
		query.select("WorkflowDispute", "Status");
		query.select("WorkflowDispute", "CategoryID");
		query.select("WorkflowDispute", "Assignee");
		query.select("WorkflowDispute", "Updater");
		Join join = new Join("WorkflowObject", Join.Type.INNER);
		join.newConstraint("WorkflowDispute", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject", "ID");
		query.joinWith(join);
		query.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, inquiryId);
		QueryDefinition subQuery = new QueryDefinition("WorkflowDisputeComment");
		subQuery.selectMax("WorkflowDisputeComment", "Created", "LastCommentDate");
		subQuery.newConstraint("WorkflowDisputeComment", "DisputeID", Constraint.Operator.Equals, "WorkflowDispute",
				"DisputeID");
		query.selectCustom("(" + subQuery.toSql() + ")", "LastCommentDate");
		return query;
	}

	public static QueryDefinition getIsActiveHandlerQuery(int inquiryId, String payeeId) {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeAssignment");
		query.selectCount();
		Join join = new Join("WorkflowGroupMember", Join.Type.INNER);
		join.newConstraint("WorkflowDisputeAssignment", "WorkflowGroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(join);
		query.newConstraint("WorkflowDisputeAssignment", "DisputeID", Constraint.Operator.Equals, inquiryId);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getActiveHandlersQuery(String payeeId) {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeAssignment");
		query.select("WorkflowDisputeAssignment", "DisputeID");
		Join join = new Join("WorkflowGroupMember", Join.Type.INNER);
		join.newConstraint("WorkflowDisputeAssignment", "WorkflowGroupID", Constraint.Operator.Equals,
				"WorkflowGroupMember", "GroupID");
		query.joinWith(join);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getNextGroupIdFromInquiryQuery(int inquiryId, String payeeId) {
		QueryDefinition query = getNextGroupIdBaseQuery();
		Join inquiryJoin = new Join("WorkflowDispute", Join.Type.INNER);
		inquiryJoin.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals,
				"WorkflowDispute", "WorkflowObjectID");
		query.joinWith(inquiryJoin);
		query.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, inquiryId);
		Join assignmentJoin = new Join("WorkflowDisputeAssignment", Join.Type.INNER);
		assignmentJoin.newConstraint("CurrentNode", "GroupID", Constraint.Operator.Equals, "WorkflowDisputeAssignment",
				"WorkflowGroupID");
		assignmentJoin.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals,
				"WorkflowDisputeAssignment", "DisputeID");
		query.joinWith(assignmentJoin);
		Join groupMemberJoin = new Join("WorkflowGroupMember", Join.Type.INNER);
		groupMemberJoin.newConstraint("CurrentNode", "GroupID", Constraint.Operator.Equals, "WorkflowGroupMember",
				"GroupID");
		query.joinWith(groupMemberJoin);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		return query;
	}

	public static QueryDefinition getNextGroupIdFromObjectQuery(int workflowObjectId, String payeeId) {
		QueryDefinition query = getNextGroupIdBaseQuery();
		Join groupMemberJoin = new Join("WorkflowGroupMember", Join.Type.INNER);
		groupMemberJoin.newConstraint("CurrentNode", "GroupID", Constraint.Operator.Equals, "WorkflowGroupMember",
				"GroupID");
		query.joinWith(groupMemberJoin);
		query.newConstraint("WorkflowGroupMember", "PayeeID", Constraint.Operator.Equals, payeeId);
		query.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals, workflowObjectId);
		return query;
	}

	public static QueryDefinition getNextGroupIdQuery(int workflowObjectId, List<Integer> groupIds) {
		QueryDefinition query = getNextGroupIdBaseQuery();
		if (groupIds != null && groupIds.size() > 0) {
			Clause clause = new OrClause();

			for (Integer groupId : groupIds) {
				clause.newConstraint("CurrentNode", "GroupID", Constraint.Operator.Equals, groupId);
			}

			query.addConstraint(clause);
		}

		query.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals, workflowObjectId);
		return query;
	}

	private static QueryDefinition getNextGroupIdBaseQuery() {
		QueryDefinition query = new QueryDefinition("WorkflowGroupTreeEdge");
		query.selectDistinct();
		query.select("DescendantNode", "GroupID");
		Join assignmentJoin = new Join("WorkflowAssignment", Join.Type.INNER);
		assignmentJoin.newConstraint("WorkflowGroupTreeEdge", "TreeID", Constraint.Operator.Equals,
				"WorkflowAssignment", "InquiryTreeID");
		query.joinWith(assignmentJoin);
		query.crossJoin("WorkflowGroupTreeNode", "CurrentNode");
		query.crossJoin("WorkflowGroupTreeNode", "DescendantNode");
		query.newConstraint("WorkflowGroupTreeEdge", "TreeID", Constraint.Operator.Equals, "CurrentNode", "TreeID");
		query.newConstraint("WorkflowGroupTreeEdge", "TreeID", Constraint.Operator.Equals, "DescendantNode", "TreeID");
		query.newConstraint("WorkflowGroupTreeEdge", "Start", Constraint.Operator.Equals, "CurrentNode", "NodeID");
		query.newConstraint("WorkflowGroupTreeEdge", "End", Constraint.Operator.Equals, "DescendantNode", "NodeID");
		query.newConstraint("CurrentNode", "GroupID", Constraint.Operator.NotEquals, "DescendantNode", "GroupID");
		return query;
	}

	private static QueryDefinition getInquiriesQuery(WorkflowInquiry.Status status) {
		QueryDefinition query = new QueryDefinition("WorkflowDispute");
		Join join = new Join("WorkflowObject", Join.Type.INNER);
		join.newConstraint("WorkflowDispute", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject", "ID");
		query.joinWith(join);
		if (status == WorkflowInquiry.Status.CLOSED) {
			OrClause or = new OrClause();
			or.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
					WorkflowInquiry.Status.CLOSED.ordinal());
			or.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
					WorkflowInquiry.Status.FIXED.ordinal());
			or.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
					WorkflowInquiry.Status.INVALID.ordinal());
			query.addConstraint(or);
		} else if (status != null) {
			query.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals, status.ordinal());
		}

		return query;
	}

	private static QueryDefinition getInquiriesQuery() {
		QueryDefinition query = new QueryDefinition("WorkflowDispute");
		Join join = new Join("WorkflowObject", Join.Type.INNER);
		join.newConstraint("WorkflowDispute", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject", "ID");
		query.joinWith(join);
		OrClause clause = new OrClause();
		clause.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
				WorkflowInquiry.Status.OPEN.ordinal());
		clause.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
				WorkflowInquiry.Status.INVALID.ordinal());
		clause.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
				WorkflowInquiry.Status.FIXED.ordinal());
		clause.newConstraint("WorkflowDispute", "Status", Constraint.Operator.Equals,
				WorkflowInquiry.Status.CLOSED.ordinal());
		query.addConstraint(clause);
		QueryDefinition subQuery = new QueryDefinition("WorkflowDisputeComment");
		subQuery.selectMax("WorkflowDisputeComment", "Created", "LastCommentDate");
		subQuery.newConstraint("WorkflowDisputeComment", "DisputeID", Constraint.Operator.Equals, "WorkflowDispute",
				"DisputeID");
		query.selectCustom("(" + subQuery.toSql() + ")", "LastCommentDate");
		return query;
	}

	private static void selectWorkflowInquiry(QueryDefinition query) {
		query.select("WorkflowDispute", "WorkflowObjectID");
		query.select("WorkflowDispute", "DisputeID");
		query.select("WorkflowDispute", "Creator");
		query.select("WorkflowDispute", "Created");
		query.select("WorkflowDispute", "Updated");
		query.select("WorkflowDispute", "Status");
		query.select("WorkflowDispute", "CategoryID");
		query.select("WorkflowDispute", "Assignee");
		query.select("WorkflowDispute", "Updater");
	}

	private WorkflowInquiryQuery() {
	}
}
