package com.varicent.workflow.dao.jdbc;

import java.io.IOException;
import java.io.OutputStream;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.PreparedStatementCreatorFactory;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.SqlParameter;
import org.springframework.jdbc.core.support.AbstractLobStreamingResultSetExtractor;
import org.springframework.jdbc.core.support.SqlLobValue;
import org.springframework.jdbc.support.lob.LobHandler;
import org.springframework.stereotype.Repository;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.multipart.MultipartFile;

import com.varicent.common.payee.dao.PayeeDao;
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
import com.varicent.core.database.portability.SqlSyntax;
import com.varicent.core.database.support.RowMapperUtil;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.core.text.Format;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.dao.WorkflowDao;
import com.varicent.workflow.dao.WorkflowInquiryDao;
import com.varicent.workflow.domain.InquiryCategory;
import com.varicent.workflow.domain.InquiryComment;
import com.varicent.workflow.domain.InquiryContext;
import com.varicent.workflow.domain.WorkflowInquiry;
import com.varicent.workflow.domain.WorkflowInquiryCollection;
import com.varicent.workflow.domain.WorkflowObject;

@Repository("workflowInquiryDao")
public class JdbcWorkflowInquiryDaoImpl implements WorkflowInquiryDao {
	private final RowMapper<InquiryCategory> categoryMapper = new RowMapper<InquiryCategory>() {
		@Override
		public InquiryCategory mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new InquiryCategory(rs.getInt("CategoryID"), rs.getString("Name_"));
		}
	};
	private final RowMapper<InquiryComment> commentMapper = new RowMapper<InquiryComment>() {
		@Override
		public InquiryComment mapRow(ResultSet rs, int rowNumber) throws SQLException {
			String author = rs.getString("Author");
			String comment = rs.getString("CommentText");
			return new InquiryComment(rs.getInt("CommentID"), rs.getInt("DisputeID"),
					author == null ? null : new Payee(rs.getString("PayeeID_"), rs.getString("Name_")),
					rs.getTimestamp("Created"), Database.getSyntax().isEmptyString(comment) ? "" : comment);
		}
	};
	private final RowMapper<WorkflowInquiry> inquiryMapper = new RowMapper<WorkflowInquiry>() {
		@Override
		public WorkflowInquiry mapRow(ResultSet rs, int rowNumber) throws SQLException {
			WorkflowObject object = new WorkflowObject(rs.getInt("WorkflowObjectID"),
					WorkflowObject.Type.values()[rs.getInt("ObjectType")], rs.getString("ObjectID"),
					rs.getString("ObjectName"));
			Payee creatorPayee = new Payee(rs.getString("CreatorPayeeID"), rs.getString("CreatorName"),
					rs.getString("CreatorEmail"));
			Date dateUpdated = null;
			Timestamp var10;
			if (rs.getTimestamp("LastCommentDate") == null) {
				var10 = rs.getTimestamp("Updated");
			} else if (rs.getTimestamp("LastCommentDate").after(rs.getTimestamp("Updated"))) {
				var10 = rs.getTimestamp("LastCommentDate");
			} else {
				var10 = rs.getTimestamp("Updated");
			}

			WorkflowInquiry inquiry = new WorkflowInquiry(rs.getInt("DisputeID"), creatorPayee,
					rs.getTimestamp("Created"), var10, WorkflowInquiry.Status.values()[rs.getInt("Status")],
					rs.getInt("CategoryID"), object);
			String assigneeId = rs.getString("Assignee");
			if (assigneeId != null) {
				Payee assigneePayee = new Payee(rs.getString("AssigneePayeeID"), rs.getString("AssigneeName"),
						rs.getString("AssigneeEmail"));
				if (assigneePayee.getId() != null) {
					inquiry.setAssignee(assigneePayee);
				}
			}

			String updaterId = rs.getString("Updater");
			if (updaterId != null) {
				Payee updaterPayee = new Payee(rs.getString("Updater"), rs.getString("UpdaterName"),
						rs.getString("UpdaterEmail"));
				inquiry.setUpdater(updaterPayee);
			}

			return inquiry;
		}
	};
	private final RowMapper<WorkflowInquiry> inquiryMapperWithReturn = new RowMapper<WorkflowInquiry>() {
		@Override
		public WorkflowInquiry mapRow(ResultSet rs, int rowNumber) throws SQLException {
			WorkflowInquiry inquiry = JdbcWorkflowInquiryDaoImpl.this.inquiryMapper.mapRow(rs, rowNumber);
			inquiry.setReturnDate(rs.getTimestamp("ReturnDate"));
			return inquiry;
		}
	};
	private final RowMapper<WorkflowInquiry> inquiryMapperWithEscalateResubmit = new RowMapper<WorkflowInquiry>() {
		@Override
		public WorkflowInquiry mapRow(ResultSet rs, int rowNumber) throws SQLException {
			WorkflowInquiry inquiry = JdbcWorkflowInquiryDaoImpl.this.inquiryMapper.mapRow(rs, rowNumber);
			inquiry.setDisputeAssignedToGroupID(rs.getInt("WorkflowGroupID"));
			inquiry.setPayeeGroupID(rs.getInt("GroupID"));
			return inquiry;
		}
	};
	private final JdbcOperations operations;
	private final LobHandler lobHandler;
	private final WorkflowDao workflowDao;

	@Autowired
	public JdbcWorkflowInquiryDaoImpl(DataSource ds, LobHandler lobHandler, PayeeDao payeeDao,
			WorkflowDao workflowDao) {
		this.operations = Database.getOperations(ds);
		this.lobHandler = lobHandler;
		this.workflowDao = workflowDao;
	}

	private void JoinWorkflowObjectAndPayees(QueryDefinition query) {
		QueryDefinition objectQuery = this.objectIDQuery();
		Join objectIDJoin = new Join(objectQuery, "objectQuery", Join.Type.INNER);
		objectIDJoin.newConstraint("WorkflowDispute", "WorkflowObjectID", Constraint.Operator.Equals, "objectQuery",
				"WorkflowObjectID");
		Join creatorJoin = new Join("Payee_", "CreatorPayee", Join.Type.LEFT);
		creatorJoin.newConstraint("WorkflowDispute", "Creator", Constraint.Operator.Equals, "CreatorPayee", "PayeeID_");
		Join assigneeJoin = new Join("Payee_", "AssigneePayee", Join.Type.LEFT);
		assigneeJoin.newConstraint("WorkflowDispute", "Assignee", Constraint.Operator.Equals, "AssigneePayee",
				"PayeeID_");
		Join updaterJoin = new Join("Payee_", "UpdaterPayee", Join.Type.LEFT);
		updaterJoin.newConstraint("WorkflowDispute", "Updater", Constraint.Operator.Equals, "UpdaterPayee", "PayeeID_");
		query.joinWith(objectIDJoin);
		query.joinWith(creatorJoin);
		query.joinWith(assigneeJoin);
		query.joinWith(updaterJoin);
		query.select("objectQuery", "ObjectType");
		query.select("objectQuery", "ID", "ObjectID");
		query.select("objectQuery", "Name", "ObjectName");
		query.select("CreatorPayee", "PayeeID_", "CreatorPayeeID");
		query.select("CreatorPayee", "Name_", "CreatorName");
		query.select("CreatorPayee", "Email_", "CreatorEmail");
		query.select("AssigneePayee", "PayeeID_", "AssigneePayeeID");
		query.select("AssigneePayee", "Name_", "AssigneeName");
		query.select("AssigneePayee", "Email_", "AssigneeEmail");
		query.select("UpdaterPayee", "PayeeID_", "UpdaterPayeeID");
		query.select("UpdaterPayee", "Name_", "UpdaterName");
		query.select("UpdaterPayee", "Email_", "UpdaterEmail");
	}

	private QueryDefinition objectIDQuery() {
		QueryDefinition compPlans = new QueryDefinition("CompPlan");
		compPlans.select("CompPlan", "WorkflowObjectID");
		compPlans.select("CompPlan", "CompPlanID", "ID");
		compPlans.select(Literal.newLiteral(1), "ObjectType");
		compPlans.select("CompPlan", "Name");
		QueryDefinition reports = new QueryDefinition("TailoredReport");
		reports.select("TailoredReport", "WorkflowObjectID");
		reports.select("TailoredReport", "ID", "ID");
		reports.select(Literal.newLiteral(2), "ObjectType");
		reports.select("TailoredReport", "Name");
		QueryDefinition webReports = new QueryDefinition("WebReport");
		webReports.select("WebReport", "WorkflowObjectID");
		webReports.select("WebReport", "WebReportID", "ID", SelectItem.Type.STRING);
		webReports.select(Literal.newLiteral(5), "ObjectType");
		webReports.select("WebReport", "Name");
		compPlans.union(reports);
		reports.union(webReports);
		return compPlans;
	}

	@Override
	public void attach(WorkflowInquiry inquiry, MultipartFile attachment) {
		SqlSyntax syntax = Database.getSyntax();
		StringBuilder sb = new StringBuilder();
		sb.append("INSERT INTO ");
		sb.append(syntax.quote("WorkflowDisputeAttachment"));
		sb.append(" (");
		sb.append(syntax.quote("DisputeID"));
		sb.append(",");
		sb.append(syntax.quote("Name"));
		sb.append(",");
		sb.append(syntax.quote("File"));
		sb.append(") VALUES (?,?,?)");

		Object[] params;
		try {
			params = new Object[] { inquiry.getId(), attachment.getOriginalFilename(),
					new SqlLobValue(attachment.getBytes()) };
		} catch (IOException e) {
			throw new RuntimeException(e);
		}

		PreparedStatementCreatorFactory psc = new PreparedStatementCreatorFactory(sb.toString());
		psc.addParameter(new SqlParameter(syntax.quote("DisputeID"), 4));
		psc.addParameter(new SqlParameter(syntax.quote("Name"), 12));
		psc.addParameter(new SqlParameter(syntax.quote("File"), 2004));
		this.operations.update(psc.newPreparedStatementCreator(params));
	}

	@Override
	public InquiryComment comment(WorkflowInquiry inquiry, String comment) {
		UserAccount user = UserAccount.getCurrent();
		Date created = new Date();
		InsertDefinition insert = new InsertDefinition("WorkflowDisputeComment",
				new String[] { "DisputeID", "Created", "Author", "CommentText" });
		insert.addValue(inquiry.getId());
		insert.addSystemDateTime();
		insert.addValue(user.getPayeeId());
		insert.addValue(Format.lengthSecureString(comment, 1000));
		InsertBuilder ib = Database.getInsertBuilder();
		this.operations.update(ib.toSql(insert));
		QueryBuilder qb = Database.getQueryBuilder();
		int id = (Integer) this.operations.queryForObject(qb.toSql(WorkflowInquiryQuery.getCommentIdQuery()),
				Integer.class);
		return new InquiryComment(id, inquiry.getId(), user.getPayee(), created,
				Format.lengthSecureString(comment, 1000));
	}

	@Override
	public boolean enabled(String objectId, WorkflowObject.Type objectType) {
		QueryDefinition query = WorkflowInquiryQuery.getEnabledQuery(objectId, objectType);
		Join objectJoin = null;
		Join workflowAssignmentJoin = new Join("WorkflowAssignment", Join.Type.INNER);
		switch (objectType) {
		case COMP_PLAN:
			objectJoin = new Join("CompPlan", Join.Type.INNER);
			objectJoin.newConstraint("CompPlan", "CompPlanID", Constraint.Operator.Equals, "WorkflowDisputeCutoff",
					"ObjectID");
			workflowAssignmentJoin.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals,
					"CompPlan", "WorkflowObjectID");
			break;
		case TAILORED_REPORT:
			objectJoin = new Join("TailoredReport", Join.Type.INNER);
			objectJoin.newConstraint("TailoredReport", "ID", Constraint.Operator.Equals, "WorkflowDisputeCutoff",
					"ObjectID");
			workflowAssignmentJoin.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals,
					"TailoredReport", "WorkflowObjectID");
			break;
		case WEB_REPORT:
			objectJoin = new Join("WebReport", Join.Type.INNER);
			objectJoin.newConstraint("WebReport", "WebReportID", Constraint.Operator.Equals, "WorkflowDisputeCutoff",
					"ObjectID");
			workflowAssignmentJoin.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals,
					"WebReport", "WorkflowObjectID");
		}

		query.joinWith(objectJoin);
		query.joinWith(workflowAssignmentJoin);
		query.newConstraint("WorkflowDisputeCutoff", "WorkflowTreeID", Constraint.Operator.Equals, "WorkflowAssignment",
				"InquiryTreeID");
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) == 0;
	}

	@Override
	public void escalate(WorkflowInquiry inquiry) {
		int inquiryId = inquiry.getId();
		int workflowObjectId = inquiry.getObject().getObjectId();
		List<Integer> groups = this.getNextActiveGroups(inquiryId, workflowObjectId);
		this.deactivate(inquiryId);
		this.activate(inquiryId, groups);
		this.updateLastAction(inquiryId, UserAccount.getCurrent().getPayeeId(),
				WorkflowInquiry.Action.INQUIRY_ESCALATED);
	}

	@Override
	public List<Payee> getActiveHandlers(int inquiryId) {
		QueryDefinition query = WorkflowInquiryQuery.getActiveHandlersQuery(inquiryId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), RowMapperUtil.getPayeeMapper());
	}

	@Override
	public List<Payee> getInquiryEmailAlertReceivers(WorkflowInquiry inquiry, WorkflowInquiry.Action action) {
		List<Payee> workflowGroupReceivers = this.getActiveHandlers(inquiry.getId());
		Payee submitter = inquiry.getCreator();
		Payee assignee = null;
		Payee updater = null;
		if (inquiry.getAssignee() != null) {
			assignee = inquiry.getAssignee();
		}

		if (inquiry.getUpdater() != null) {
			updater = inquiry.getUpdater();
		}

		String loggedInUserId = UserAccount.getCurrent().getPayeeId();
		List<Payee> alertReceivers = new ArrayList();
		switch (action) {
		case INQUIRY_OPEN:
			alertReceivers.addAll(workflowGroupReceivers);
			break;
		case INQUIRY_RETURNED:
			alertReceivers.add(submitter);
			break;
		case INQUIRY_ESCALATED:
			alertReceivers.addAll(workflowGroupReceivers);
			alertReceivers.add(submitter);
			break;
		case INQUIRY_RESUBMITTED:
			if (assignee != null) {
				alertReceivers.add(assignee);
			} else {
				alertReceivers.addAll(workflowGroupReceivers);
			}
			break;
		case INQUIRY_COMMENTED:
			if (!submitter.getId().equals(loggedInUserId)) {
				alertReceivers.add(submitter);
			}

			if (assignee != null && !assignee.getId().equals(loggedInUserId)) {
				alertReceivers.add(assignee);
			}
			break;
		case INQUIRY_CLOSED:
			if (updater != submitter) {
				alertReceivers.add(submitter);
			}
			break;
		default:
			alertReceivers.addAll(workflowGroupReceivers);
		}

		return alertReceivers;
	}

	@Override
	public int getAssociatedInquiryTree(String inquiryId) {
		QueryDefinition query = WorkflowInquiryQuery.getAssignedInquiryTreeQuery(inquiryId);
		QueryBuilder qb = Database.getQueryBuilder();
		return (Integer) this.operations.queryForObject(qb.toSql(query), Integer.class);
	}

	@Override
	public List<String> getAttachments(int inquiryId) {
		QueryDefinition query = WorkflowInquiryQuery.getAttachmentsQuery(inquiryId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), RowMapperUtil.getStringMapper());
	}

	@Override
	public Map<Integer, InquiryCategory> getCategories() {
		QueryDefinition query = WorkflowInquiryQuery.getCategoryQuery();
		QueryBuilder qb = Database.getQueryBuilder();
		Map<Integer, InquiryCategory> categories = new LinkedHashMap();

		for (InquiryCategory category : this.operations.query(qb.toSql(query), this.categoryMapper)) {
			categories.put(category.getId(), category);
		}

		return categories;
	}

	@Override
	public List<InquiryComment> getComments(int inquiryId) {
		QueryDefinition query = WorkflowInquiryQuery.getCommentQuery(inquiryId);
		Join payeeJoin = new Join("Payee_", Join.Type.LEFT);
		payeeJoin.newConstraint("WorkflowDisputeComment", "Author", Constraint.Operator.Equals, "Payee_", "PayeeID_");
		query.joinWith(payeeJoin);
		query.select("Payee_", "PayeeID_");
		query.select("Payee_", "Name_");
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), this.commentMapper);
	}

	@Override
	public WorkflowInquiry getInquiry(int id) {
		QueryDefinition query = WorkflowInquiryQuery.getInquiryQuery(id);
		this.JoinWorkflowObjectAndPayees(query);
		QueryBuilder qb = Database.getQueryBuilder();
		List<WorkflowInquiry> result = this.operations.query(qb.toSql(query), this.inquiryMapper);
		return result.isEmpty() ? null : (WorkflowInquiry) result.get(0);
	}

	@Override
	public WorkflowInquiryCollection getOpenAndClosedInquiries() {
		WorkflowInquiryCollection inquiries = new WorkflowInquiryCollection();
		this.populateCreatedInquiries(inquiries);
		this.populateAssignedInquiriesAndLog(inquiries);
		return inquiries;
	}

	private void populateCreatedInquiries(WorkflowInquiryCollection inquiries) {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowInquiryQuery.getInquiriesQuery(user.getPayeeId());
		this.JoinWorkflowObjectAndPayees(query);
		QueryDefinition query1 = new QueryDefinition(query, "_VisibleInquiries");
		query1.selectAll();
		query1.selectCustom(
				"CASE WHEN [_VisibleInquiries].[LastCommentDate] > [_VisibleInquiries].[Updated] OR [_VisibleInquiries].[Updated] IS NULL THEN [_VisibleInquiries].[LastCommentDate] ELSE [_VisibleInquiries].[Updated] END",
				"SortingTime");
		query1.orderBy("Status", false);
		query1.orderBy("SortingTime", true);
		query1.orderBy("DisputeID", false);
		QueryBuilder qb = Database.getQueryBuilder();
		inquiries.addCreatedInquiries(this.operations.query(qb.toSql(query1), this.inquiryMapperWithReturn));
	}

	private void populateAssignedInquiriesAndLog(WorkflowInquiryCollection result) {
		UserAccount user = UserAccount.getCurrent();
		Iterable<WorkflowInquiry> inquiries = this.GetVisibleInquiries(user);
		Date lastLogin = user.getLastLogin();
		Collection<Integer> logInquiryAdded = new HashSet();
		Collection<Integer> activeHandlers = this.GetActiveHandlers();
		Collection<Integer> handlers = this.GetHandlers();

		for (WorkflowInquiry inq : inquiries) {
			InquiryContext context = new InquiryContext(inq, handlers.contains(inq.getId()),
					activeHandlers.contains(inq.getId()));
			if (inq.getDisputeAssignedToGroupID() == inq.getPayeeGroupID()
					&& (inq.getAssignee() != null && inq.getAssignee().getId().equals(user.getPayeeId())
							|| context.isAssigned() && !context.isCreator() && context.isActiveHandler())) {
				if (inq.getAssignee() != null && inq.getAssignee().getId().equals(user.getPayeeId())) {
					if (this.isInquiryNew(inq, lastLogin)) {
						inq.setIsNew(true);
					}

					result.addAssignedInquiry(inq);
				} else if (context.isAssigned() && !context.isCreator() && context.isActiveHandler()) {
					if (this.isInquiryNew(inq, lastLogin)) {
						inq.setIsNew(true);
					}

					if (inq.getAssignee() == null) {
						result.addUnassignedInquiries(inq);
					} else {
						result.addAssignedInquiry(inq);
					}
				}
			} else if (logInquiryAdded.add(inq.getId())) {
				result.addLogInquiry(inq);
			}
		}

	}

	private boolean isInquiryNew(WorkflowInquiry inq, Date lastLogin) {
		Date inqCreated = inq.getCreated();
		return lastLogin == null || inqCreated.after(lastLogin)
				|| inq.getUpdated() != null && inq.getUpdated().after(lastLogin);
	}

	Collection<Integer> GetActiveHandlers() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowInquiryQuery.getActiveHandlersQuery(user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		List<Integer> result = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
		return new HashSet(result);
	}

	Collection<Integer> GetHandlers() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowInquiryQuery.getInquiryLogIdsIncludingDeletedCreator(user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		List<Integer> result = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
		return new HashSet(result);
	}

	Iterable<WorkflowInquiry> GetVisibleInquiries(UserAccount user) {
		QueryDefinition query = WorkflowInquiryQuery.getInquiryLogQuery(user.getPayeeId());
		query.getSelect().clear();
		query.getOrder().clear();
		QueryDefinition subQuery1 = new QueryDefinition("WorkflowDisputeComment");
		subQuery1.selectMax("WorkflowDisputeComment", "Created", "LastCommentDate");
		subQuery1.newConstraint("WorkflowDisputeComment", "DisputeID", Constraint.Operator.Equals, "WorkflowDispute",
				"DisputeID");
		query.selectCustom("(" + subQuery1.toSql() + ")", "LastCommentDate");
		query.select("WorkflowDispute", "DisputeID");
		query.select("WorkflowDispute", "WorkflowObjectID");
		query.select("WorkflowDispute", "Creator");
		query.select("WorkflowDispute", "Created");
		query.select("WorkflowDispute", "Updated");
		query.select("WorkflowDispute", "Status");
		query.select("WorkflowDispute", "CategoryID");
		query.select("WorkflowDispute", "Assignee");
		query.select("WorkflowDispute", "Updater");
		query.select("WorkflowDisputeAssignment", "WorkflowGroupID");
		query.select("CurrentMember", "GroupID");
		this.JoinWorkflowObjectAndPayees(query);
		QueryDefinition query1 = new QueryDefinition(query, "_VisibleInquiries");
		query1.selectAll();
		query1.selectCustom(
				"CASE WHEN [_VisibleInquiries].[LastCommentDate] > [_VisibleInquiries].[Updated] OR [_VisibleInquiries].[Updated] IS NULL THEN [_VisibleInquiries].[LastCommentDate] ELSE [_VisibleInquiries].[Updated] END",
				"SortingTime");
		query1.orderBy("Status", false);
		query1.orderBy("SortingTime", true);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query1), this.inquiryMapperWithEscalateResubmit);
	}

	@Override
	public WorkflowInquiry inquire(String objectId, WorkflowObject.Type objectType, int category) throws Exception {
		QueryBuilder qb = Database.getQueryBuilder();
		QueryDefinition workflowObjectIdQuery = WorkflowQuery.getWorkflowObjectIdQuery(objectId, objectType);
		int workflowObjectId = (Integer) this.operations.queryForObject(qb.toSql(workflowObjectIdQuery), Integer.class);
		UserAccount user = UserAccount.getCurrent();
		Date created = new Date();
		InsertDefinition insert = new InsertDefinition("WorkflowDispute", new String[] { "Creator", "Created",
				"Updated", "Status", "CategoryID", "WorkflowObjectID", "LastAction", "Updater" });
		insert.addValue(user.getPayeeId());
		insert.addSystemDateTime();
		insert.addSystemDateTime();
		insert.addValue(WorkflowInquiry.Status.OPEN.ordinal());
		if (category > 0) {
			insert.addValue(category);
		} else {
			insert.addNullValue();
		}

		insert.addValue(workflowObjectId);
		insert.addValue(WorkflowInquiry.Action.toActionCode(WorkflowInquiry.Action.INQUIRY_OPEN));
		insert.addValue(user.getPayeeId());
		InsertBuilder ib = Database.getInsertBuilder();

		try {
			this.operations.update(ib.toSql(insert));
		} catch (Exception ex) {
			QueryDefinition query = WorkflowInquiryQuery.getCategoryQuery();
			query.newConstraint("WorkflowDisputeCategory", "CategoryID", Constraint.Operator.Equals, category);
			QueryBuilder myqb = Database.getQueryBuilder();
			List<InquiryCategory> categoryList = this.operations.query(myqb.toSql(query), this.categoryMapper);
			if (categoryList != null && categoryList.isEmpty()) {
				throw new DatabaseConcurrencyException(
						new Message(Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
			}

			throw ex;
		}

		QueryDefinition idQuery = WorkflowInquiryQuery.getInquiryIdQuery();
		int id = (Integer) this.operations.queryForObject(qb.toSql(idQuery), Integer.class);
		this.activate(id, this.getNextActiveGroupsByObject(workflowObjectId));
		return new WorkflowInquiry(id, user.getPayee(), created, created, WorkflowInquiry.Status.OPEN, category,
				this.workflowDao.getWorkflowObject(workflowObjectId, objectType));
	}

	@Override
	public boolean isActiveHandler(int inquiryId) {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowInquiryQuery.getIsActiveHandlerQuery(inquiryId, user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) > 0;
	}

	@Override
	public boolean isHandler(int inquiryId) {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition query = WorkflowInquiryQuery.getInquiryLogIdsIncludingDeletedCreator(user.getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		List<Integer> result = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
		return result.contains(inquiryId);
	}

	@Override
	public void reactivate(WorkflowInquiry inquiry) {
		String objectId = inquiry.getObject().getId();
		WorkflowObject.Type objectType = inquiry.getObject().getType();
		QueryBuilder qb = Database.getQueryBuilder();
		QueryDefinition workflowObjectIdQuery = WorkflowQuery.getWorkflowObjectIdQuery(objectId, objectType);
		int workflowObjectId = (Integer) this.operations.queryForObject(qb.toSql(workflowObjectIdQuery), Integer.class);
		List<Integer> activationGroups = null;
		if (this.resubmitToReturner(inquiry.getId())) {
			activationGroups = this.fetchReturnGroup(inquiry.getId());
		} else {
			this.updateAssignee(inquiry.getId(), (String) null);
		}

		if (activationGroups == null || activationGroups.isEmpty()) {
			activationGroups = this.getNextActiveGroupsByObject(workflowObjectId);
		}

		this.clearReturnGroup(inquiry.getId());
		this.activate(inquiry.getId(), activationGroups);
	}

	@Override
	public void reject(WorkflowInquiry inquiry) {
		if (inquiry.getCreator().getId() != null) {
			this.saveReturnGroup(inquiry.getId());
		}

		this.deactivate(inquiry.getId());
		this.updateLastAction(inquiry.getId(), UserAccount.getCurrent().getPayeeId(),
				WorkflowInquiry.Action.INQUIRY_RETURNED);
	}

	@Override
	public void close(WorkflowInquiry inquiry) {
		this.clearReturnGroup(inquiry.getId());
		this.markInquiryClosed(inquiry.getId());
	}

	void markInquiryClosed(int inquiryId) {
		InsertDefinition insert = new InsertDefinition("ClosedWorkflowDispute", new String[] { "DisputeID", "Closed" });
		insert.addValue(inquiryId);
		insert.addSystemDateTime();
		InsertBuilder ib = Database.getInsertBuilder();
		this.operations.update(ib.toSql(insert));
	}

	@Override
	public void streamAttachment(int inquiryId, String name, final OutputStream outStream) {
		QueryDefinition query = WorkflowInquiryQuery.getAttachmentStreamQuery(inquiryId, name);
		QueryBuilder qb = Database.getQueryBuilder();
		ResultSetExtractor<?> resultSetExtractor = new AbstractLobStreamingResultSetExtractor<Object>() {
			@Override
			public void streamData(ResultSet rs) throws SQLException, IOException {
				FileCopyUtils.copy(JdbcWorkflowInquiryDaoImpl.this.lobHandler.getBlobAsBinaryStream(rs, 1), outStream);
			}
		};
		this.operations.query(qb.toSql(query), resultSetExtractor);
	}

	@Override
	public void updateAssignee(int inquiryId, String payeeId) {
		UpdateDefinition update = new UpdateDefinition("WorkflowDispute");
		if (payeeId == null) {
			update.setNull("Assignee");
			update.setNull("Assigned");
		} else {
			update.set("Assignee", payeeId);
			update.setSystemDateTime("Assigned");
		}

		update.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, inquiryId);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}

	@Override
	public void resubmit(WorkflowInquiry inquiry, String updaterId) {
		int inquiryId = inquiry.getId();
		this.updateReopenStatus(inquiryId, updaterId);
		this.reactivate(inquiry);
		this.clearFromClosedTable(inquiryId);
	}

	void clearFromClosedTable(int inquiryId) {
		DeleteDefinition delete = new DeleteDefinition("ClosedWorkflowDispute");
		delete.newConstraint("ClosedWorkflowDispute", "DisputeID", Constraint.Operator.Equals, inquiryId);
		DeleteBuilder db = Database.getDeleteBuilder();
		this.operations.update(db.toSql(delete));
	}

	void updateReopenStatus(int inquiryId, String updaterId) {
		UpdateDefinition update = new UpdateDefinition("WorkflowDispute");
		update.set("Status", WorkflowInquiry.Status.OPEN.ordinal());
		update.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, inquiryId);
		update.set("LastAction", WorkflowInquiry.Action.toActionCode(WorkflowInquiry.Action.INQUIRY_RESUBMITTED));
		update.setSystemDateTime("Updated");
		update.set("Updater", updaterId);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}

	@Override
	public void updateStatus(int inquiryId, WorkflowInquiry.Status status) {
		UpdateDefinition update = new UpdateDefinition("WorkflowDispute");
		update.set("Status", status.ordinal());
		update.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, inquiryId);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}

	@Override
	public void updateLastAction(int inquiryId, String updaterId, WorkflowInquiry.Action action) {
		UpdateDefinition update = new UpdateDefinition("WorkflowDispute");
		update.set("LastAction", WorkflowInquiry.Action.toActionCode(action));
		update.set("Updater", updaterId);
		update.setSystemDateTime("Updated");
		update.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, inquiryId);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}

	@Override
	public void updatePreviousAction(String inquiryId) {
		QueryDefinition lastAuthorQuery = WorkflowInquiryQuery.getLastCommentQuery(inquiryId);
		QueryBuilder qb = Database.getQueryBuilder();
		int lastCommentAuthor = (Integer) this.operations.queryForObject(qb.toSql(lastAuthorQuery), Integer.class);
		UpdateDefinition update = new UpdateDefinition("WorkflowDispute");
		update.set("PreviousAction", "WorkflowDispute", "LastAction");
		update.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, inquiryId);
		if (UserAccount.getCurrent().getPayeeId().equals(lastCommentAuthor)) {
			update.newConstraint("WorkflowDispute", "LastAction", Constraint.Operator.NotEquals,
					WorkflowInquiry.Action.toActionCode(WorkflowInquiry.Action.INQUIRY_COMMENTED));
		}

		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}

	private void activate(int inquiryId, List<Integer> groups) {
		for (int groupId : groups) {
			InsertDefinition insert = new InsertDefinition("WorkflowDisputeAssignment",
					new String[] { "DisputeID", "WorkflowGroupID" });
			insert.addValue(inquiryId);
			insert.addValue(groupId);
			InsertBuilder ib = Database.getInsertBuilder();
			this.operations.update(ib.toSql(insert));
		}

	}

	private void deactivate(int inquiryId) {
		DeleteDefinition delete = new DeleteDefinition("WorkflowDisputeAssignment");
		delete.newConstraint("WorkflowDisputeAssignment", "DisputeID", Constraint.Operator.Equals, inquiryId);
		DeleteBuilder db = Database.getDeleteBuilder();
		this.operations.update(db.toSql(delete));
	}

	private boolean resubmitToReturner(int inquiryId) {
		QueryDefinition query = new QueryDefinition("WorkflowDispute");
		query.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, inquiryId);
		Join objectJoin = new Join("WorkflowObject", Join.Type.INNER);
		objectJoin.newConstraint("WorkflowDispute", "WorkflowObjectID", Constraint.Operator.Equals, "WorkflowObject",
				"ID");
		query.joinWith(objectJoin);
		query.select("WorkflowObject", "ResubmitToReturner");
		QueryBuilder qb = Database.getQueryBuilder();
		List<Integer> workflowGroups = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
		return workflowGroups.get(0) > 0;
	}

	private void saveReturnGroup(int inquiryId) {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeAssignment");
		query.select("WorkflowDisputeAssignment", "WorkflowGroupID");
		query.newConstraint("WorkflowDisputeAssignment", "DisputeID", Constraint.Operator.Equals, inquiryId);
		QueryBuilder qb = Database.getQueryBuilder();

		for (Integer groupID : this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper())) {
			InsertDefinition insert = new InsertDefinition("WorkflowDisputeReturnGroup",
					new String[] { "DisputeID", "WorkflowGroupID" });
			insert.addValue(inquiryId);
			insert.addValue(groupID);
			InsertBuilder ib = Database.getInsertBuilder();
			this.operations.update(ib.toSql(insert));
		}

	}

	private List<Integer> fetchReturnGroup(int inquiryId) {
		QueryDefinition query = new QueryDefinition("WorkflowDisputeReturnGroup");
		query.select("WorkflowDisputeReturnGroup", "WorkflowGroupID");
		query.newConstraint("WorkflowDisputeReturnGroup", "DisputeID", Constraint.Operator.Equals, inquiryId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
	}

	private void clearReturnGroup(int inquiryId) {
		DeleteDefinition delete = new DeleteDefinition("WorkflowDisputeReturnGroup");
		delete.newConstraint("WorkflowDisputeReturnGroup", "DisputeID", Constraint.Operator.Equals, inquiryId);
		DeleteBuilder db = Database.getDeleteBuilder();
		this.operations.update(db.toSql(delete));
	}

	private List<Integer> getNextActiveGroups(int inquiryId, int workflowObjectId) {
		QueryDefinition query = WorkflowInquiryQuery.getNextGroupIdFromInquiryQuery(inquiryId,
				UserAccount.getCurrent().getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		List<Integer> groups = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
		return this.getNonEmptyGroups(workflowObjectId, groups);
	}

	private List<Integer> getNextActiveGroupsByObject(int workflowObjectId) {
		QueryDefinition query = WorkflowInquiryQuery.getNextGroupIdFromObjectQuery(workflowObjectId,
				UserAccount.getCurrent().getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		List<Integer> groups = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
		return this.getNonEmptyGroups(workflowObjectId, groups);
	}

	private List<Integer> getNonEmptyGroups(int workflowObjectId, List<Integer> groupIds) {
		Set<Integer> finalResult = new HashSet();
		LinkedList<Integer> memberless = new LinkedList();

		for (Integer g : groupIds) {
			if (this.hasMembers(g)) {
				finalResult.add(g);
			} else {
				memberless.add(g);
			}
		}

		if (memberless.size() > 0) {
			QueryDefinition query = WorkflowInquiryQuery.getNextGroupIdQuery(workflowObjectId, groupIds);
			QueryBuilder qb = Database.getQueryBuilder();
			List<Integer> nextGroups = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
			finalResult.addAll(this.getNonEmptyGroups(workflowObjectId, nextGroups));
		}

		return new LinkedList(finalResult);
	}

	private boolean hasMembers(int groupId) {
		QueryDefinition query = WorkflowQuery.getPayeesByGroupQuery(groupId);
		QueryBuilder qb = Database.getQueryBuilder();
		List<Payee> result = this.operations.query(qb.toSql(query), RowMapperUtil.getPayeeMapper());
		return !result.isEmpty();
	}

	@Override
	public void markInquiryAsUpdated(int inquiryId) {
		UpdateDefinition update = new UpdateDefinition("WorkflowDispute");
		update.setSystemDateTime("Updated");
		update.newConstraint("WorkflowDispute", "DisputeID", Constraint.Operator.Equals, inquiryId);
		UpdateBuilder ub = Database.getUpdateBuilder();
		this.operations.update(ub.toSql(update));
	}
}
