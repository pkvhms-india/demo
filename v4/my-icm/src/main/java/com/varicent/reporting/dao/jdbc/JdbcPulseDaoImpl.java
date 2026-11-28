package com.varicent.reporting.dao.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.stereotype.Repository;

import com.varicent.api.ReportSummary;
import com.varicent.api.UserProfile;
import com.varicent.common.query.domain.AndClause;
import com.varicent.common.query.domain.Clause;
import com.varicent.common.query.domain.CommonTableExpression;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.DeleteDefinition;
import com.varicent.common.query.domain.IConstraint;
import com.varicent.common.query.domain.ISelectItem;
import com.varicent.common.query.domain.InsertDefinition;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.OrClause;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectAggregate;
import com.varicent.common.query.domain.SelectCustom;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.SelectTableAll;
import com.varicent.common.query.domain.SqlDataSource;
import com.varicent.common.query.domain.SubQueryConstraint;
import com.varicent.common.query.domain.TopLevelQueryDefinition;
import com.varicent.common.query.domain.UpdateDefinition;
import com.varicent.common.query.domain.Variable;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.query.sql.delete.DeleteBuilder;
import com.varicent.common.query.sql.insert.InsertBuilder;
import com.varicent.common.query.sql.update.UpdateBuilder;
import com.varicent.core.database.Database;
import com.varicent.core.database.support.DataRow;
import com.varicent.core.database.support.RowMapperUtil;
import com.varicent.reporting.dao.PulseDao;
import com.varicent.reporting.domain.CompPlan;
import com.varicent.reporting.domain.CompPlanInfo;
import com.varicent.reporting.domain.CompPlanResponse;
import com.varicent.reporting.domain.DataTable;
import com.varicent.reporting.domain.JSONTable;
import com.varicent.reporting.domain.PulseReportQueryConfiguration;
import com.varicent.reporting.domain.PulseSetting;
import com.varicent.reporting.domain.TagColumnSource;
import com.varicent.reporting.domain.TagMappedSchema;
import com.varicent.reporting.domain.TagStructureTimeMappingColumnType;
import com.varicent.reporting.domain.TagTimeColumnSource;
import com.varicent.reporting.domain.exceptions.APIResourceNotFoundException;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.dao.jdbc.WorkflowQuery;
import com.varicent.workflow.domain.WorkflowObject;

@Repository("pulseDao")
public class JdbcPulseDaoImpl implements PulseDao {
	private static Logger logger = LoggerFactory.getLogger(JdbcPulseDaoImpl.class);
	private final DataSource ds;
	private final JdbcOperations operations;
	private final String InnerQueryAlias = "InnerQuery";
	private final String PayeeNameAlias = "Name";
	private final String ChildTempTable = "tblChild";
	private final String ValueSumAlias = "valueSum";
	private final String TransactionTableAlias = "transactionTableAlias";
	private final String CreditedTransactionTableAlias = "creditedTransactionTableAlias";
	private final RowMapper<UserProfile> apiUserProfileMapper = new RowMapper<UserProfile>() {
		@Override
		public UserProfile mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new UserProfile(rs.getString("PayeeID_"), rs.getString("Name_"), rs.getString("Email_"),
					rs.getString("ImageUrl"));
		}
	};

	@Autowired
	public JdbcPulseDaoImpl(DataSource ds) {
		this.ds = ds;
		this.operations = Database.getOperations(ds);
	}

	@Override
	public void deletePictureUrl() {
		DeleteDefinition db = new DeleteDefinition("PayeeImageUrl");
		String payeeid = UserAccount.getCurrent().getPayeeId();
		db.newConstraint("PayeeImageUrl", "PayeeID", Constraint.Operator.Equals, payeeid);
		DeleteBuilder builder = Database.getDeleteBuilder();
		this.operations.execute(builder.toSql(db));
	}

	@Override
	public CompPlanResponse getAllAvailableReportsForPlan(int planid) {
		String tagStructureMappingTableName = "TagStructureMapping";
		String taggedTableName = "Tagged";
		QueryBuilder qb = Database.getQueryBuilder();
		QueryDefinition partialQuery = new QueryDefinition(tagStructureMappingTableName);
		partialQuery.select(tagStructureMappingTableName, "TaggedID");
		partialQuery
				.addConstraint(Constraint.newConstraint(taggedTableName, "PlanID", Constraint.Operator.Equals, planid));
		partialQuery.addConstraint(Constraint.newNullConstraint(tagStructureMappingTableName, "TaggedToColumn", true));
		Join join = new Join("Tagged", Join.Type.INNER);
		join.addConstraint(Constraint.newConstraint(tagStructureMappingTableName, "TaggedID",
				Constraint.Operator.Equals, "Tagged", "ID"));
		partialQuery.joinWith(join);
		QueryDefinition FullQuery = new QueryDefinition(taggedTableName);
		FullQuery.select(taggedTableName, "Tag");
		FullQuery.addConstraint(
				new SubQueryConstraint(taggedTableName, "ID", SubQueryConstraint.Operator.NotIn, partialQuery));
		FullQuery.newConstraint(taggedTableName, "PlanID", Constraint.Operator.Equals, planid);
		List<String> validTagIDList = this.operations.queryForList(qb.toSql(FullQuery), String.class);
		List<CompPlanInfo.TagType> validTagList = new ArrayList();

		for (String s : validTagIDList) {
			validTagList.add(CompPlanInfo.TagType.values()[Integer.parseInt(s)]);
		}

		List<String> reports = new ArrayList();

		for (CompPlanInfo.CompPlanReportType report : CompPlanInfo.CompPlanReportType.values()) {
			if (validTagList.containsAll(CompPlanInfo.getTagsForReport(report))) {
				reports.add(report.name());
			}
		}

		CompPlanResponse compPlanResponse = new CompPlanResponse();
		compPlanResponse.addData("reports", reports);
		return compPlanResponse;
	}

	@Override
	public CompPlanResponse getCalendarForPlan(int planid) {
		String compPlanManagerSettingsTableName = "PulseSettings";
		String timeTableName = JdbcPulseDaoImpl.Time.TableName;
		String timeLevelTableName = "TimeLevel";
		QueryDefinition query = new QueryDefinition(compPlanManagerSettingsTableName);
		query.select(compPlanManagerSettingsTableName, "CalendarID");
		query.select(compPlanManagerSettingsTableName, "CalendarStartDate");
		query.select(compPlanManagerSettingsTableName, "CalendarEndDate");
		query.addConstraint(Constraint.newConstraint(compPlanManagerSettingsTableName, "CompPlanID",
				Constraint.Operator.Equals, planid));
		QueryBuilder qb = Database.getQueryBuilder();
		SqlRowSet rowSet = this.operations.queryForRowSet(query.toSql());
		if (!rowSet.next()) {
			return new CompPlanResponse();
		} else {
			String timeid = rowSet.getString("CalendarID");
			Date start = rowSet.getDate("CalendarStartDate");
			Date end = rowSet.getDate("CalendarEndDate");
			if (timeid == null) {
				return new CompPlanResponse();
			} else {
				query = new QueryDefinition(timeTableName);
				query.select(timeTableName, "Level_");
				query.select(timeTableName, "Name_");
				query.newConstraint(timeTableName, JdbcPulseDaoImpl.Time.Columns.TimeID, Constraint.Operator.Equals,
						timeid);
				if (start != null) {
					query.newConstraint(timeTableName, JdbcPulseDaoImpl.Time.Columns.Starting,
							Constraint.Operator.GreaterThanEquals, start);
				}

				query.select(timeTableName, JdbcPulseDaoImpl.Time.Columns.Starting);
				if (end != null) {
					query.newConstraint(timeTableName, JdbcPulseDaoImpl.Time.Columns.Ending,
							Constraint.Operator.LessThanEquals, end);
				}

				query.select(timeTableName, JdbcPulseDaoImpl.Time.Columns.Ending);
				query.orderBy(JdbcPulseDaoImpl.Time.Columns.Starting);
				SqlRowSet result = this.operations.queryForRowSet(qb.toSql(query));
				Set<String> levelSet = new HashSet();

				while (result.next()) {
					levelSet.add(result.getString("Level_"));
				}

				result.beforeFirst();
				JSONTable calendarData = new JSONTable(timeid, result);
				CompPlanResponse compPlanResponse = new CompPlanResponse();
				compPlanResponse.addData("calendar", calendarData);
				QueryDefinition timeLevelQuery = new QueryDefinition(timeLevelTableName);
				timeLevelQuery.select(timeLevelTableName, "Order");
				timeLevelQuery.select(timeLevelTableName, "Level");
				Clause andClause = new AndClause();
				Clause orClause = new OrClause();

				for (String level : levelSet) {
					orClause.addConstraint(
							Constraint.newConstraint(timeLevelTableName, "Level", Constraint.Operator.Equals, level));
				}

				andClause.addConstraint(
						Constraint.newConstraint(timeLevelTableName, "TimeID", Constraint.Operator.Equals, timeid));
				andClause.addConstraint(orClause);
				timeLevelQuery.addConstraint(andClause);
				SqlRowSet result1 = this.operations.queryForRowSet(qb.toSql(timeLevelQuery));
				JSONTable timeLevelData = new JSONTable(timeLevelTableName, result1);
				compPlanResponse.addData("timelevel", timeLevelData);
				return compPlanResponse;
			}
		}
	}

	@Override
	public CompPlanResponse getCompPlanReport(int planid, String reportName) {
		PulseSetting currentPlanSettings = this.getCompPlan(planid).getSettings();
		CompPlanResponse compPlanResponse = new CompPlanResponse();
		List<JSONTable> categories = new ArrayList();
		CompPlanInfo.CompPlanReportType report = CompPlanInfo.getReportByName(reportName);
		if (report == null) {
			throw new APIResourceNotFoundException("Unable to find the specified report name.");
		} else {
			List<CompPlanInfo.TagType> expectedTags = CompPlanInfo.getTagsForReport(report);
			HashMap<CompPlanInfo.TagType, TagMappedSchema> tagsMap = this.populateTagSchemaMap(planid, expectedTags);
			this.addTagDataToResponseForReport(report, currentPlanSettings, tagsMap, categories);
			compPlanResponse.addData("categories", categories);
			if (report == CompPlanInfo.CompPlanReportType.SalesManagerOverview
					|| report == CompPlanInfo.CompPlanReportType.PerformanceReport) {
				compPlanResponse.addData("payees", this.getPayeeUserProfiles());
			}

			return compPlanResponse;
		}
	}

	private List<Map<String, Object>> getPayeeUserProfiles() {
		QueryDefinition query = this.getUserProfilesBaseQuery();
		query.select(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.PayeeID, "PayeeID");
		query.select(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.Name, "Name");
		query.select(JdbcPulseDaoImpl.PayeeImageUrlTable.TableName,
				JdbcPulseDaoImpl.PayeeImageUrlTable.Columns.ImageUrl, "ImageUrl");
		List<Map<String, Object>> payees = this.operations.queryForList(query.toSql());
		return payees;
	}

	private HashMap<CompPlanInfo.TagType, TagMappedSchema> populateTagSchemaMap(int planid,
			List<CompPlanInfo.TagType> expectedTags) {
		String taggedTableName = "Tagged";
		String tagStructureMappingTableName = "TagStructureMapping";
		String tagStructureTimeMappingTableName = "TagStructureTimeMapping";
		HashMap<CompPlanInfo.TagType, TagMappedSchema> tagsMap = new HashMap();
		QueryDefinition query = new QueryDefinition(tagStructureMappingTableName);
		query.select(taggedTableName, "Tag");
		query.select(tagStructureMappingTableName, "TagColumn");
		query.select(tagStructureMappingTableName, "TaggedToColumn");
		query.select(taggedTableName, "TaggedTo");
		query.select(tagStructureTimeMappingTableName, "TimeColumnType");
		query.addConstraint(Constraint.newConstraint("Tagged", "PlanID", Constraint.Operator.Equals, planid));
		Clause tagConstraint = new OrClause();

		for (CompPlanInfo.TagType t : expectedTags) {
			tagConstraint.addConstraint(
					Constraint.newConstraint(taggedTableName, "Tag", Constraint.Operator.Equals, t.ordinal()));
		}

		query.addConstraint(tagConstraint);
		Join join = new Join("Tagged", Join.Type.LEFT);
		join.addConstraint(Constraint.newConstraint(tagStructureMappingTableName, "TaggedID",
				Constraint.Operator.Equals, "Tagged", "ID"));
		query.joinWith(join);
		query.orderBy("Tag");
		query.orderBy("TagColumn");
		Join timeMappingJoin = new Join(tagStructureTimeMappingTableName, Join.Type.LEFT);
		timeMappingJoin.newConstraint(tagStructureMappingTableName, "TaggedID", Constraint.Operator.Equals,
				tagStructureTimeMappingTableName, "TaggedID");
		timeMappingJoin.newConstraint(tagStructureMappingTableName, "TagColumn", Constraint.Operator.Equals,
				tagStructureTimeMappingTableName, "TagColumn");
		query.joinWith(timeMappingJoin);
		QueryBuilder qb = Database.getQueryBuilder();
		SqlRowSet result = this.operations.queryForRowSet(qb.toSql(query));
		DataTable tags = new DataTable("tags", result);
		Set<Integer> tagsReturned = new HashSet();

		for (DataRow dr : tags.getRows()) {
			tagsReturned.add((Integer) dr.getObject(0));
		}

		for (CompPlanInfo.TagType tag : expectedTags) {
			if (!tagsReturned.contains(new Integer(tag.ordinal()))) {
				return tagsMap;
			}
		}

		int tagID = -1;
		if (tags.getRows().size() > 0) {
			tagID = (Integer) tags.getRow(0).getObject(0);
			String tableName = (String) tags.getRow(0).getObject(3);
			HashMap taggedColumns = new HashMap();

			for (DataRow dr : tags.getRows()) {
				int curTagID = (Integer) dr.getObject(0);
				if (tagID != curTagID) {
					tagsMap.put(CompPlanInfo.TagType.values()[tagID],
							new TagMappedSchema(tagID, tableName, taggedColumns));
					tableName = (String) dr.getObject(3);
					taggedColumns = new HashMap();
					tagID = curTagID;
				}

				String colName = (String) dr.getObject(2);
				CompPlanInfo.TagColumn tagColumn = CompPlanInfo.TagColumn.values()[(Integer) dr.getObject(1)];
				Object timeColumnTypeValue = dr.getObject(4);
				TagColumnSource taggedColumn;
				if (timeColumnTypeValue == null) {
					taggedColumn = new TagColumnSource(tableName, colName, tagColumn);
				} else {
					taggedColumn = new TagTimeColumnSource(tagColumn, tableName, colName,
							TagStructureTimeMappingColumnType.values()[(Integer) timeColumnTypeValue]);
				}

				taggedColumns.put(tagColumn, taggedColumn);
			}

			tagsMap.put(CompPlanInfo.TagType.values()[tagID], new TagMappedSchema(tagID, tableName, taggedColumns));
			return tagsMap;
		} else {
			return tagsMap;
		}
	}

	private CompPlan getCompPlan(int planid) {
		QueryDefinition query = new QueryDefinition(JdbcPulseDaoImpl.PulseTable.TableName);
		query.select(JdbcPulseDaoImpl.PulseTable.TableName, JdbcPulseDaoImpl.PulseTable.Columns.ID);
		query.select(JdbcPulseDaoImpl.PulseTable.TableName, JdbcPulseDaoImpl.PulseTable.Columns.Name);
		query.select(JdbcPulseDaoImpl.PulseSettingsTable.TableName, JdbcPulseDaoImpl.PulseSettingsTable.Columns.ID,
				"SettingID");
		query.select(JdbcPulseDaoImpl.PulseSettingsTable.TableName,
				JdbcPulseDaoImpl.PulseSettingsTable.Columns.CalendarID);
		query.select(JdbcPulseDaoImpl.PulseSettingsTable.TableName,
				JdbcPulseDaoImpl.PulseSettingsTable.Columns.CalendarLevel);
		query.select(JdbcPulseDaoImpl.PulseSettingsTable.TableName,
				JdbcPulseDaoImpl.PulseSettingsTable.Columns.CalendarStartDate);
		query.select(JdbcPulseDaoImpl.PulseSettingsTable.TableName,
				JdbcPulseDaoImpl.PulseSettingsTable.Columns.CalendarEndDate);
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition viewablePlansQuery = WorkflowQuery.getViewableObjectsQuery(user.getPayeeId(),
				WorkflowObject.Type.PULSE_PLAN);
		String viewablePlansQueryAlias = "viewablePlansQuery";
		Join viewablePlansJoin = new Join(viewablePlansQuery, "viewablePlansQuery", Join.Type.INNER);
		viewablePlansJoin.newConstraint(JdbcPulseDaoImpl.PulseTable.TableName, JdbcPulseDaoImpl.PulseTable.Columns.ID,
				Constraint.Operator.Equals, "viewablePlansQuery", JdbcPulseDaoImpl.PulseTable.Columns.ID);
		query.joinWith(viewablePlansJoin);
		Join pulseSettingJoin = new Join(JdbcPulseDaoImpl.PulseSettingsTable.TableName, Join.Type.INNER);
		pulseSettingJoin.newConstraint(JdbcPulseDaoImpl.PulseTable.TableName, JdbcPulseDaoImpl.PulseTable.Columns.ID,
				Constraint.Operator.Equals, JdbcPulseDaoImpl.PulseSettingsTable.TableName,
				JdbcPulseDaoImpl.PulseSettingsTable.Columns.CompPlanID);
		query.joinWith(pulseSettingJoin);
		query.newConstraint(JdbcPulseDaoImpl.PulseTable.TableName, JdbcPulseDaoImpl.PulseTable.Columns.ID,
				Constraint.Operator.Equals, planid);
		QueryBuilder qb = Database.getQueryBuilder();
		List<CompPlan> planList = this.operations.query(qb.toSql(query), PulseMapper.getPulseMapper());
		return planList.get(0);
	}

	@Override
	public CompPlanResponse getViewablePlans() {
		CompPlanResponse compPlanResponse = new CompPlanResponse();
		QueryDefinition query = new QueryDefinition(JdbcPulseDaoImpl.PulseTable.TableName);
		query.select(JdbcPulseDaoImpl.PulseTable.TableName, JdbcPulseDaoImpl.PulseTable.Columns.ID);
		query.select(JdbcPulseDaoImpl.PulseTable.TableName, JdbcPulseDaoImpl.PulseTable.Columns.Name);
		query.select(JdbcPulseDaoImpl.PulseSettingsTable.TableName, JdbcPulseDaoImpl.PulseSettingsTable.Columns.ID,
				"SettingID");
		query.select(JdbcPulseDaoImpl.PulseSettingsTable.TableName,
				JdbcPulseDaoImpl.PulseSettingsTable.Columns.CalendarID);
		query.select(JdbcPulseDaoImpl.PulseSettingsTable.TableName,
				JdbcPulseDaoImpl.PulseSettingsTable.Columns.CalendarLevel);
		query.select(JdbcPulseDaoImpl.PulseSettingsTable.TableName,
				JdbcPulseDaoImpl.PulseSettingsTable.Columns.CalendarStartDate);
		query.select(JdbcPulseDaoImpl.PulseSettingsTable.TableName,
				JdbcPulseDaoImpl.PulseSettingsTable.Columns.CalendarEndDate);
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition viewablePlansQuery = WorkflowQuery.getViewableObjectsQuery(user.getPayeeId(),
				WorkflowObject.Type.PULSE_PLAN);
		String viewablePlansQueryAlias = "viewablePlansQuery";
		Join viewablePlansJoin = new Join(viewablePlansQuery, "viewablePlansQuery", Join.Type.INNER);
		viewablePlansJoin.newConstraint(JdbcPulseDaoImpl.PulseTable.TableName, JdbcPulseDaoImpl.PulseTable.Columns.ID,
				Constraint.Operator.Equals, "viewablePlansQuery", JdbcPulseDaoImpl.PulseTable.Columns.ID);
		query.joinWith(viewablePlansJoin);
		Join pulseSettingJoin = new Join(JdbcPulseDaoImpl.PulseSettingsTable.TableName, Join.Type.INNER);
		pulseSettingJoin.newConstraint(JdbcPulseDaoImpl.PulseTable.TableName, JdbcPulseDaoImpl.PulseTable.Columns.ID,
				Constraint.Operator.Equals, JdbcPulseDaoImpl.PulseSettingsTable.TableName,
				JdbcPulseDaoImpl.PulseSettingsTable.Columns.CompPlanID);
		query.joinWith(pulseSettingJoin);
		QueryBuilder qb = Database.getQueryBuilder();
		List<CompPlan> planList = this.operations.query(qb.toSql(query), PulseMapper.getPulseMapper());
		compPlanResponse.addData("plans", planList);
		return compPlanResponse;
	}

	@Override
	public int GetCompPlanIdFromTabId(int webtabId) {
		QueryDefinition query = new QueryDefinition("Pulse");
		query.select("Pulse", "ID");
		Join join = new Join("WebTab", Join.Type.INNER);
		join.newConstraint("WebTab", "WorkflowObjectID", Constraint.Operator.Equals, "Pulse", "WorkflowObjectID");
		query.joinWith(join);
		query.newConstraint("WebTab", "ID", Constraint.Operator.Equals, webtabId);
		QueryBuilder queryBuilder = Database.getQueryBuilder();
		List<Integer> values = this.operations.query(queryBuilder.toSql(query), RowMapperUtil.getIntegerMapper());
		return values != null && values.size() > 0 ? (Integer) values.get(0) : -1;
	}

	@Override
	public void PutUserUrl(String url) {
		String payeeId = UserAccount.getCurrent().getPayeeId();
		QueryDefinition query = new QueryDefinition("PayeeImageUrl");
		query.newConstraint("PayeeImageUrl", "PayeeID", Constraint.Operator.Equals, payeeId);
		query.selectCount();
		if (this.operations.queryForObject(query.toSql(), Integer.class) > 0) {
			UpdateBuilder ub = Database.getUpdateBuilder();
			UpdateDefinition update = new UpdateDefinition("PayeeImageUrl");
			update.newConstraint("PayeeImageUrl", "PayeeID", Constraint.Operator.Equals, payeeId);
			update.set("ImageUrl", url);
			this.operations.update(ub.toSql(update));
		} else {
			InsertBuilder ib = Database.getInsertBuilder();
			InsertDefinition insert = new InsertDefinition("PayeeImageUrl");
			insert.addValue(payeeId);
			insert.addValue(url);
			this.operations.update(ib.toSql(insert));
		}

	}

	@Override
	public String GetUserUrl(String payeeId) {
		QueryDefinition query = new QueryDefinition("PayeeImageUrl");
		query.newConstraint("PayeeImageUrl", "PayeeID", Constraint.Operator.Equals, payeeId);
		query.selectCount();
		if (this.operations.queryForObject(query.toSql(), Integer.class) > 0) {
			QueryDefinition urlQuery = new QueryDefinition("PayeeImageUrl");
			urlQuery.newConstraint("PayeeImageUrl", "PayeeID", Constraint.Operator.Equals, payeeId);
			urlQuery.select("PayeeImageUrl", "ImageUrl");
			return (String) this.operations.queryForObject(urlQuery.toSql(), String.class);
		} else {
			return null;
		}
	}

	@Override
	public UserProfile GetUserProfile(String payeeId) {
		QueryDefinition query = this.getUserProfilesBaseQuery();
		query.select(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.PayeeID);
		query.select(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.Name);
		query.select(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.Email);
		query.select(JdbcPulseDaoImpl.PayeeImageUrlTable.TableName,
				JdbcPulseDaoImpl.PayeeImageUrlTable.Columns.ImageUrl);
		query.newConstraint(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.PayeeID,
				Constraint.Operator.Equals, payeeId);

		try {
			return (UserProfile) this.operations.queryForObject(query.toSql(), this.apiUserProfileMapper);
		} catch (EmptyResultDataAccessException var4) {
			return null;
		}
	}

	private QueryDefinition getUserProfilesBaseQuery() {
		QueryDefinition query = new QueryDefinition(JdbcPulseDaoImpl.PayeeTable.TableName);
		Join payeeImageJoin = new Join(JdbcPulseDaoImpl.PayeeImageUrlTable.TableName, Join.Type.LEFT);
		payeeImageJoin.newConstraint(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.PayeeID,
				Constraint.Operator.Equals, JdbcPulseDaoImpl.PayeeImageUrlTable.TableName,
				JdbcPulseDaoImpl.PayeeImageUrlTable.Columns.PayeeID);
		query.joinWith(payeeImageJoin);
		return query;
	}

	@Override
	public ArrayList<ReportSummary> getPlanSummary(int planId) {
		ArrayList<ReportSummary> summaryList = new ArrayList();
		PulseSetting currentPlanSetting = this.getCompPlan(planId).getSettings();

		for (CompPlanInfo.CompPlanReportType type : CompPlanInfo.CompPlanReportType.values()) {
			try {
				if (type == CompPlanInfo.CompPlanReportType.PerformanceReport) {
					List<CompPlanInfo.TagType> expectedTags = CompPlanInfo.getTagsForReport(type);
					HashMap<CompPlanInfo.TagType, TagMappedSchema> tagsMap = this.populateTagSchemaMap(planId,
							expectedTags);
					TagMappedSchema schema = tagsMap.get(CompPlanInfo.TagType.Actuals);
					String timeColumn = schema.getTaggedColumns().get(CompPlanInfo.TagColumn.Time).getColumnName();
					String valueColumn = schema.getTaggedColumns().get(CompPlanInfo.TagColumn.Value).getColumnName();
					String payeeColumn = schema.getTaggedColumns().get(CompPlanInfo.TagColumn.Payee).getColumnName();
					PulseReportQueryConfiguration queryConfiguration = this.getReportQueryConfiguration(schema,
							currentPlanSetting.getTimeID(), currentPlanSetting.getCalendarLevel());
					TopLevelQueryDefinition qd = this.getPerformanceDashboardQuery(currentPlanSetting, timeColumn,
							valueColumn, payeeColumn, queryConfiguration.getQueryDataSource().getName(), schema);
					Map<String, ArrayList<Object>> data = this.mapQueryToChartData(JdbcPulseDaoImpl.Time.Columns.Name,
							valueColumn, qd, queryConfiguration);
					Float sum = this.getTotalActuals(currentPlanSetting, schema, valueColumn, payeeColumn,
							queryConfiguration);
					ReportSummary sumActuals = new ReportSummary(type.toString(),
							CompPlanInfo.TagType.Actuals.toString(), sum == null ? 0.0F : sum, data);
					summaryList.add(sumActuals);
				}
			} catch (Exception ex) {
				logger.error("Error while executing dashboard query", ex);
			}

			try {
				if (type == CompPlanInfo.CompPlanReportType.SalesManagerOverview) {
					List<CompPlanInfo.TagType> expectedTags = CompPlanInfo.getTagsForReport(type);
					HashMap<CompPlanInfo.TagType, TagMappedSchema> tagsMap = this.populateTagSchemaMap(planId,
							expectedTags);
					TagMappedSchema schema = tagsMap.get(CompPlanInfo.TagType.Performance);
					String valueColumn = schema.getTaggedColumns().get(CompPlanInfo.TagColumn.Percentage).getAlias();
					PulseReportQueryConfiguration queryConfiguration = this.getReportQueryConfiguration(schema,
							currentPlanSetting.getTimeID(), currentPlanSetting.getCalendarLevel());
					TopLevelQueryDefinition qd = this.getSalesManagerDashboardQuery(schema, currentPlanSetting,
							queryConfiguration.getQueryDataSource().getName(), 5);
					SqlRowSet rowSet = this.operations.queryForRowSet(this.getReportQuerySql(qd, queryConfiguration));
					ArrayList<Object> xValues = new ArrayList();
					ArrayList<Object> yValues = new ArrayList();

					for (int i = 0; i < 5 && rowSet.next(); ++i) {
						this.getClass();
						xValues.add(rowSet.getString("Name"));
						yValues.add(rowSet.getFloat(valueColumn));
					}

					Map<String, ArrayList<Object>> data = new HashMap();
					data.put("xAxis", xValues);
					data.put("yAxis", yValues);
					Float average = this.getAveragePerformance(schema, currentPlanSetting);
					ReportSummary result = new ReportSummary(type.toString(),
							CompPlanInfo.TagType.Performance.toString(), average, data);
					summaryList.add(result);
				}
			} catch (Exception ex) {
				logger.error("Error while executing dashboard query", ex);
			}

			try {
				if (type == CompPlanInfo.CompPlanReportType.TransactionsAndProductionResults) {
					List<CompPlanInfo.TagType> expectedTags = CompPlanInfo.getTagsForReport(type);
					HashMap<CompPlanInfo.TagType, TagMappedSchema> tagsMap = this.populateTagSchemaMap(planId,
							expectedTags);
					QueryDefinition qd = this.getTransactionDashboardQuery(tagsMap, currentPlanSetting);
					Map<String, ArrayList<Object>> data = this.mapQueryToChartData(JdbcPulseDaoImpl.Time.Columns.Name,
							"Value", qd);
					float sum = this.getTransactionTotal(tagsMap, currentPlanSetting);
					ReportSummary result = new ReportSummary(type.toString(), CompPlanInfo.TagType.Actuals.toString(),
							sum, data);
					summaryList.add(result);
				}
			} catch (Exception ex) {
				logger.error("Error while executing dashboard query", ex);
			}

			try {
				if (type == CompPlanInfo.CompPlanReportType.CompensationSummary) {
					List<CompPlanInfo.TagType> expectedTags = CompPlanInfo.getTagsForReport(type);
					HashMap<CompPlanInfo.TagType, TagMappedSchema> tagsMap = this.populateTagSchemaMap(planId,
							expectedTags);
					TagMappedSchema earningsTag = tagsMap.get(CompPlanInfo.TagType.Earnings);
					String calendarLevel = currentPlanSetting.getCalendarLevel();
					PulseReportQueryConfiguration queryConfiguration = this.getReportQueryConfiguration(earningsTag,
							currentPlanSetting.getTimeID(), calendarLevel);
					QueryDefinition query = this.getEarningsReportDashboardQuery(earningsTag, currentPlanSetting,
							queryConfiguration);
					Map<String, ArrayList<Object>> data = new HashMap();
					Map<String, ArrayList<Object>> result = this.mapQueryToChartData(JdbcPulseDaoImpl.Time.Columns.Name,
							"Value", query, queryConfiguration);
					data.put("xAxis", result.get("xAxis"));
					data.put("yAxis", result.get("yAxis"));
					float sum = this.getEarningsTotal(tagsMap);
					ReportSummary summary = new ReportSummary(type.toString(), CompPlanInfo.TagType.Earnings.toString(),
							sum, data);
					summaryList.add(summary);
				}
			} catch (Exception ex) {
				logger.error("Error while executing dashboard query", ex);
			}
		}

		return summaryList;
	}

	private Float getTotalActuals(PulseSetting currentPlanSetting, TagMappedSchema schema, String valueColumn,
			String payeeColumn, PulseReportQueryConfiguration queryConfiguration) {
		String dataSourceAlias = schema.getTableName();
		QueryDefinition topPerformingPayees = this.getTopPerformersQuery(dataSourceAlias, valueColumn, payeeColumn,
				payeeColumn);
		TopLevelQueryDefinition result = this.addPayeeTableJoin(schema, currentPlanSetting, topPerformingPayees,
				dataSourceAlias, CompPlanInfo.CompPlanReportType.PerformanceReport);
		QueryDefinition totalActuals = new QueryDefinition(result.getQuery(), "topPerformingPayees");
		totalActuals.addSelect(
				new SelectAggregate(SelectAggregate.Type.SUM, "topPerformingPayees", "valueSum", "valueSum"));
		result.setQuery(totalActuals);
		Float sum = (Float) this.operations.queryForObject(this.getReportQuerySql(result, queryConfiguration),
				Float.class);
		return sum;
	}

	private Map<String, ArrayList<Object>> mapQueryToChartData(String nameColumn, String valueColumn,
			QueryDefinition qd, PulseReportQueryConfiguration queryConfiguration) {
		SqlRowSet rowSet = this.operations.queryForRowSet(this.getReportQuerySql(qd, queryConfiguration));
		return this.mapRowSetToChartData(nameColumn, valueColumn, rowSet);
	}

	private Map<String, ArrayList<Object>> mapQueryToChartData(String nameColumn, String valueColumn,
			QueryDefinition qd) {
		SqlRowSet rowSet = this.operations.queryForRowSet(qd.toSql());
		return this.mapRowSetToChartData(nameColumn, valueColumn, rowSet);
	}

	private Map<String, ArrayList<Object>> mapQueryToChartData(String nameColumn, String valueColumn,
			TopLevelQueryDefinition qd, PulseReportQueryConfiguration queryConfiguration) {
		SqlRowSet rowSet = this.operations.queryForRowSet(this.getReportQuerySql(qd, queryConfiguration));
		return this.mapRowSetToChartData(nameColumn, valueColumn, rowSet);
	}

	private Map<String, ArrayList<Object>> mapRowSetToChartData(String nameColumn, String valueColumn,
			SqlRowSet rowSet) {
		ArrayList<Object> xValues = new ArrayList();
		ArrayList<Object> yValues = new ArrayList();

		for (int i = 0; i < 12 && rowSet.next(); ++i) {
			xValues.add(rowSet.getString(nameColumn));
			yValues.add(rowSet.getFloat(valueColumn));
		}

		Collections.reverse(xValues);
		Collections.reverse(yValues);
		Map<String, ArrayList<Object>> data = new HashMap();
		data.put("xAxis", xValues);
		data.put("yAxis", yValues);
		return data;
	}

	private TopLevelQueryDefinition getPerformanceDashboardQuery(PulseSetting currentPlanSettings, String timeColumn,
			String valueColumn, String payeeColumn, String dataSourceAlias, TagMappedSchema tag) {
		QueryDefinition topPerformingPayees = this.getTopPerformersQuery(dataSourceAlias, valueColumn, payeeColumn,
				payeeColumn);
		TopLevelQueryDefinition result = this.addPayeeTableJoin(tag, currentPlanSettings, topPerformingPayees,
				dataSourceAlias, CompPlanInfo.CompPlanReportType.PerformanceReport);
		QueryDefinition topPerformersEntries = new QueryDefinition(dataSourceAlias);
		topPerformersEntries.select(dataSourceAlias, timeColumn);
		topPerformersEntries.select(dataSourceAlias, valueColumn);
		String topPerformingPayeesAlias = "topPerformingPayees";
		Join topPerformingPayeeJoin = new Join(new SqlDataSource(topPerformingPayees, "topPerformingPayees"),
				Join.Type.INNER);
		topPerformingPayeeJoin.newConstraint("topPerformingPayees", payeeColumn, Constraint.Operator.Equals,
				dataSourceAlias, payeeColumn);
		topPerformersEntries.joinWith(topPerformingPayeeJoin);
		String topPerformersEntriesAlias = "topPerformersEntries";
		QueryDefinition baseQuery = new QueryDefinition(topPerformersEntries, "topPerformersEntries");
		baseQuery.groupBy(timeColumn);
		baseQuery.select("topPerformersEntries", timeColumn);
		baseQuery.addSelect(
				new SelectAggregate(SelectAggregate.Type.SUM, "topPerformersEntries", valueColumn, valueColumn));
		String topPerformersTotalValueByTimeAlias = "topPerformersTotalValueByTime";
		QueryDefinition qd = new QueryDefinition(baseQuery, "topPerformersTotalValueByTime");
		Join timeJoin = new Join(JdbcPulseDaoImpl.Time.TableName, Join.Type.RIGHT);
		timeJoin.newConstraint("topPerformersTotalValueByTime", timeColumn, Constraint.Operator.Equals,
				JdbcPulseDaoImpl.Time.TableName, "Name_");
		qd.joinWith(timeJoin);
		qd.selectAll();
		qd.newConstraint(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.TimeID,
				Constraint.Operator.Equals, currentPlanSettings.getTimeID());
		qd.newConstraint(JdbcPulseDaoImpl.Time.TableName, "Level_", Constraint.Operator.Equals,
				currentPlanSettings.getCalendarLevel());
		qd.orderBy(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.Starting, true);
		result.setQuery(qd);
		return result;
	}

	private QueryDefinition getTopPerformersQuery(String dataSourceAlias, String valueColumn, String payeeColumnName,
			String payeeColumnAlias) {
		QueryDefinition topPerformersQuery = new QueryDefinition(dataSourceAlias);
		topPerformersQuery.limitTo(300);
		topPerformersQuery.select(dataSourceAlias, payeeColumnName, payeeColumnAlias);
		topPerformersQuery.selectDistinct();
		topPerformersQuery
				.addSelect(new SelectAggregate(SelectAggregate.Type.SUM, dataSourceAlias, valueColumn, "valueSum"));
		IConstraint effectiveConstraint = this.getEffectiveDateConstraint(dataSourceAlias);
		if (effectiveConstraint != null) {
			topPerformersQuery.addConstraint(effectiveConstraint);
		}

		topPerformersQuery.groupBy(dataSourceAlias, payeeColumnName);
		topPerformersQuery.orderBy("valueSum", true);
		return topPerformersQuery;
	}

	private Float getAveragePerformance(TagMappedSchema schema, PulseSetting currentPlanSetting) {
		PulseReportQueryConfiguration queryConfiguration = this.getReportQueryConfiguration(schema,
				currentPlanSetting.getTimeID(), currentPlanSetting.getCalendarLevel());
		TopLevelQueryDefinition query = this.getSalesManagerDashboardQuery(schema, currentPlanSetting,
				queryConfiguration.getQueryDataSource().getName(), Integer.MAX_VALUE);
		query.getQuery().clearOrderBys();
		QueryDefinition var10002 = query.getQuery();
		this.getClass();
		QueryDefinition avgQd = new QueryDefinition(var10002, "InnerQuery");
		String valueColumn = schema.getTaggedColumns().get(CompPlanInfo.TagColumn.Percentage).getAlias();
		SelectAggregate.Type var10003 = SelectAggregate.Type.AVG;
		this.getClass();
		avgQd.addSelect(new SelectAggregate(var10003, "InnerQuery", valueColumn, valueColumn));
		query.setQuery(avgQd);
		Float average = (Float) this.operations.queryForObject(this.getReportQuerySql(query, queryConfiguration),
				Float.class);
		average = average == null ? 0.0F : average;
		return average;
	}

	private String getLastPeriodName(String calendarID, String levelName) {
		QueryDefinition query = new QueryDefinition(JdbcPulseDaoImpl.Time.TableName);
		query.limitTo(1);
		query.select(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.Name);
		query.newConstraint(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.TimeID,
				Constraint.Operator.Equals, calendarID);
		query.newConstraint(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.Level,
				Constraint.Operator.Equals, levelName);
		query.orderBy(JdbcPulseDaoImpl.Time.Columns.Starting, true);
		return (String) this.operations.queryForObject(query.toSql(), String.class);
	}

	private TopLevelQueryDefinition getSalesManagerDashboardQuery(TagMappedSchema schema,
			PulseSetting currentPlanSetting, String mainDataSourceAlias, int limit) {
		String percentageColumnAlias = "Percentage";
		List<TagColumnSource> orderedColumns = this.reorderColumnsRankingsReport(schema.getTaggedColumns());
		TagColumnSource taggedPayeeColumn = orderedColumns.get(0);
		TagTimeColumnSource taggedTimeColumn = (TagTimeColumnSource) orderedColumns.get(1);
		TagColumnSource taggedValueColumn = orderedColumns.get(3);
		TagColumnSource taggedTypeColumn = orderedColumns.get(2);
		QueryDefinition lastPeriodAttainmentByTypeAndPayeeQuery = new QueryDefinition(mainDataSourceAlias);
		lastPeriodAttainmentByTypeAndPayeeQuery.select(mainDataSourceAlias, taggedPayeeColumn.getColumnName(),
				taggedPayeeColumn.getAlias());
		lastPeriodAttainmentByTypeAndPayeeQuery.select(mainDataSourceAlias, taggedTypeColumn.getColumnName(),
				taggedTypeColumn.getAlias());
		lastPeriodAttainmentByTypeAndPayeeQuery.select("tblChild", JdbcPulseDaoImpl.PayeeTable.Columns.Name);
		lastPeriodAttainmentByTypeAndPayeeQuery.addSelect(new SelectAggregate(SelectAggregate.Type.SUM,
				mainDataSourceAlias, taggedValueColumn.getColumnName(), "Percentage"));
		lastPeriodAttainmentByTypeAndPayeeQuery.newConstraint(mainDataSourceAlias, taggedTimeColumn.getColumnName(),
				Constraint.Operator.Equals,
				this.getLastPeriodName(currentPlanSetting.getTimeID(), currentPlanSetting.getCalendarLevel()));
		TopLevelQueryDefinition topQuery = this.addPayeeTableJoin(schema, currentPlanSetting,
				lastPeriodAttainmentByTypeAndPayeeQuery, mainDataSourceAlias,
				CompPlanInfo.CompPlanReportType.SalesManagerOverview);
		lastPeriodAttainmentByTypeAndPayeeQuery.groupBy(mainDataSourceAlias, taggedPayeeColumn.getColumnName());
		lastPeriodAttainmentByTypeAndPayeeQuery.groupBy(mainDataSourceAlias, taggedTypeColumn.getColumnName());
		lastPeriodAttainmentByTypeAndPayeeQuery.groupBy("tblChild", JdbcPulseDaoImpl.PayeeTable.Columns.Name);
		String lastPeriodAttainmentByTypeAndPayeeAlias = "lastPeriodAttainmentByTypeAndPayee";
		QueryDefinition averageAttainmentByPayeeIDQuery = new QueryDefinition(lastPeriodAttainmentByTypeAndPayeeQuery,
				"lastPeriodAttainmentByTypeAndPayee");
		if (limit < Integer.MAX_VALUE) {
			averageAttainmentByPayeeIDQuery.limitTo(limit);
		}

		averageAttainmentByPayeeIDQuery.addSelect(new SelectAggregate(SelectAggregate.Type.AVG,
				"lastPeriodAttainmentByTypeAndPayee", "Percentage", "Percentage"));
		averageAttainmentByPayeeIDQuery.select("lastPeriodAttainmentByTypeAndPayee", taggedPayeeColumn.getAlias());
		averageAttainmentByPayeeIDQuery.select("lastPeriodAttainmentByTypeAndPayee",
				JdbcPulseDaoImpl.PayeeTable.Columns.Name, "Name");
		averageAttainmentByPayeeIDQuery.groupBy("lastPeriodAttainmentByTypeAndPayee", taggedPayeeColumn.getAlias());
		averageAttainmentByPayeeIDQuery.groupBy("lastPeriodAttainmentByTypeAndPayee",
				JdbcPulseDaoImpl.PayeeTable.Columns.Name);
		if (limit < Integer.MAX_VALUE) {
			averageAttainmentByPayeeIDQuery.orderBy("Percentage", true);
		}

		topQuery.setQuery(averageAttainmentByPayeeIDQuery);
		return topQuery;
	}

	private float getTransactionTotal(HashMap<CompPlanInfo.TagType, TagMappedSchema> tags,
			PulseSetting currentPlanSetting) {
		Date startDate = currentPlanSetting.getCalendarStartDate();
		Date endDate = currentPlanSetting.getCalendarEndDate();
		UserAccount account = UserAccount.getCurrent();
		TagMappedSchema transaction = tags.get(CompPlanInfo.TagType.Transactions);
		TagMappedSchema creditTransaction = tags.get(CompPlanInfo.TagType.CreditedTransactions);
		QueryDefinition query = new QueryDefinition(transaction.getTableName(), "transactionTableAlias");
		TagColumnSource txTxID = transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.TransactionID);
		TagColumnSource creditxTxID = creditTransaction.getTaggedColumns().get(CompPlanInfo.TagColumn.TransactionID);
		IConstraint effectiveConstraint = this.getEffectiveDateConstraint(transaction.getTableName(),
				"transactionTableAlias");
		if (effectiveConstraint != null) {
			query.addConstraint(effectiveConstraint);
		}

		Join join = new Join(creditTransaction.getTableName(), "creditedTransactionTableAlias", Join.Type.INNER);
		Clause andClause = new AndClause();
		andClause.addConstraint(Constraint.newConstraint("transactionTableAlias", txTxID.getColumnName(),
				Constraint.Operator.Equals, "creditedTransactionTableAlias", creditxTxID.getColumnName()));
		andClause.addConstraint(Constraint.newConstraint("creditedTransactionTableAlias",
				creditTransaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Payee).getColumnName(),
				Constraint.Operator.Equals, account.getPayeeId()));
		join.addClause(andClause);
		effectiveConstraint = this.getEffectiveDateConstraint(creditTransaction.getTableName(),
				"creditedTransactionTableAlias");
		if (effectiveConstraint != null) {
			join.addConstraint(effectiveConstraint);
		}

		query.joinWith(join);
		if (startDate != null) {
			query.addConstraint(Constraint.newConstraint("transactionTableAlias",
					transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Time).getColumnName(),
					Constraint.Operator.GreaterThanEquals, startDate));
		}

		if (endDate != null) {
			query.addConstraint(Constraint.newConstraint("transactionTableAlias",
					transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Time).getColumnName(),
					Constraint.Operator.LessThanEquals, endDate));
		}

		query.addSelect(new SelectAggregate(SelectAggregate.Type.SUM, "transactionTableAlias",
				transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Value).getColumnName(), "Value"));
		Float sum = (Float) this.operations.queryForObject(query.toSql(), Float.class);
		return sum == null ? 0.0F : sum;
	}

	private float getEarningsTotal(HashMap<CompPlanInfo.TagType, TagMappedSchema> tagsMap) {
		TagMappedSchema earning = tagsMap.get(CompPlanInfo.TagType.Earnings);
		TagColumnSource payeeSelect = earning.getTaggedColumns().get(CompPlanInfo.TagColumn.Payee);
		TagColumnSource valueSelect = earning.getTaggedColumns().get(CompPlanInfo.TagColumn.Value);
		QueryDefinition totalQuery = new QueryDefinition(earning.getTableName());
		totalQuery.newConstraint(earning.getTableName(), payeeSelect.getColumnName(), Constraint.Operator.Equals,
				UserAccount.getCurrent().getPayeeId());
		totalQuery.addSelect(new SelectAggregate(SelectAggregate.Type.SUM, earning.getTableName(),
				valueSelect.getColumnName(), valueSelect.getAlias()));
		Float sum = (Float) this.operations.queryForObject(totalQuery.toSql(), Float.class);
		return sum == null ? 0.0F : sum;
	}

	private QueryDefinition getTransactionDashboardQuery(HashMap<CompPlanInfo.TagType, TagMappedSchema> tags,
			PulseSetting currentPlanSetting) {
		Date startDate = currentPlanSetting.getCalendarStartDate();
		Date endDate = currentPlanSetting.getCalendarEndDate();
		String level = currentPlanSetting.getCalendarLevel();
		String calendarId = currentPlanSetting.getTimeID();
		UserAccount account = UserAccount.getCurrent();
		TagMappedSchema transaction = tags.get(CompPlanInfo.TagType.Transactions);
		TagMappedSchema creditTransaction = tags.get(CompPlanInfo.TagType.CreditedTransactions);
		QueryDefinition query = new QueryDefinition(transaction.getTableName(), "transactionTableAlias");
		TagColumnSource txTxID = transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.TransactionID);
		TagColumnSource creditxTxID = creditTransaction.getTaggedColumns().get(CompPlanInfo.TagColumn.TransactionID);
		IConstraint effectiveConstraint = this.getEffectiveDateConstraint(transaction.getTableName(),
				"transactionTableAlias");
		if (effectiveConstraint != null) {
			query.addConstraint(effectiveConstraint);
		}

		Join join = new Join(creditTransaction.getTableName(), "creditedTransactionTableAlias", Join.Type.INNER);
		Clause andClause = new AndClause();
		andClause.addConstraint(Constraint.newConstraint("transactionTableAlias", txTxID.getColumnName(),
				Constraint.Operator.Equals, "creditedTransactionTableAlias", creditxTxID.getColumnName()));
		andClause.addConstraint(Constraint.newConstraint("creditedTransactionTableAlias",
				creditTransaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Payee).getColumnName(),
				Constraint.Operator.Equals, account.getPayeeId()));
		join.addClause(andClause);
		effectiveConstraint = this.getEffectiveDateConstraint(creditTransaction.getTableName(),
				"creditedTransactionTableAlias");
		if (effectiveConstraint != null) {
			join.addConstraint(effectiveConstraint);
		}

		query.joinWith(join);
		if (startDate != null) {
			query.addConstraint(Constraint.newConstraint("transactionTableAlias",
					transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Time).getColumnName(),
					Constraint.Operator.GreaterThanEquals, startDate));
		}

		if (endDate != null) {
			query.addConstraint(Constraint.newConstraint("transactionTableAlias",
					transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Time).getColumnName(),
					Constraint.Operator.LessThanEquals, endDate));
		}

		QueryDefinition timeQuery = new QueryDefinition(JdbcPulseDaoImpl.Time.TableName);
		timeQuery.selectAll();
		timeQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
				JdbcPulseDaoImpl.Time.Columns.TimeID, Constraint.Operator.Equals, calendarId));
		timeQuery.addConstraint(
				Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName, "Level_", Constraint.Operator.Equals, level));
		if (startDate != null) {
			timeQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
					JdbcPulseDaoImpl.Time.Columns.Starting, Constraint.Operator.GreaterThanEquals, startDate));
		}

		if (endDate != null) {
			timeQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
					JdbcPulseDaoImpl.Time.Columns.Ending, Constraint.Operator.LessThanEquals, endDate));
		}

		Join timeJoin = new Join(timeQuery, JdbcPulseDaoImpl.Time.TableName, Join.Type.RIGHT);
		Clause timeFilterClause = new AndClause();
		String dateColumn = transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Time).getColumnName();
		timeFilterClause.addConstraint(
				Constraint.newConstraint("transactionTableAlias", dateColumn, Constraint.Operator.GreaterThanEquals,
						JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.Starting));
		timeFilterClause.addConstraint(
				Constraint.newConstraint("transactionTableAlias", dateColumn, Constraint.Operator.LessThanEquals,
						JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.Ending));
		timeJoin.addClause(timeFilterClause);
		query.joinWith(timeJoin);
		query.groupBy(JdbcPulseDaoImpl.Time.TableName, "Name_");
		query.select(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.Name,
				JdbcPulseDaoImpl.Time.Columns.Name);
		query.addSelect(new SelectAggregate(SelectAggregate.Type.SUM, "transactionTableAlias",
				transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Value).getColumnName(), "Value"));
		query.addSelect(new SelectAggregate(SelectAggregate.Type.MIN, JdbcPulseDaoImpl.Time.TableName,
				JdbcPulseDaoImpl.Time.Columns.Starting, JdbcPulseDaoImpl.Time.Columns.Starting));
		query.orderBy(JdbcPulseDaoImpl.Time.Columns.Starting, true);
		return query;
	}

	private QueryDefinition getEarningsReportDashboardQuery(TagMappedSchema earningsTag,
			PulseSetting currentPlanSetting, PulseReportQueryConfiguration queryConfiguration) {
		Date startDate = currentPlanSetting.getCalendarStartDate();
		Date endDate = currentPlanSetting.getCalendarEndDate();
		String level = currentPlanSetting.getCalendarLevel();
		String calendarId = currentPlanSetting.getTimeID();
		String payeeId = UserAccount.getCurrent().getPayeeId();
		TagTimeColumnSource timeTagColumnSource = (TagTimeColumnSource) earningsTag.getTaggedColumns()
				.get(CompPlanInfo.TagColumn.Time);
		TagColumnSource typeTagColumnSource = earningsTag.getTaggedColumns().get(CompPlanInfo.TagColumn.EarningType);
		TagColumnSource payeeTagColumnSource = earningsTag.getTaggedColumns().get(CompPlanInfo.TagColumn.Payee);
		String mainDataSourceAlias = queryConfiguration.getQueryDataSource().getName();
		QueryDefinition query = new QueryDefinition(mainDataSourceAlias);
		query.select(mainDataSourceAlias, timeTagColumnSource.getColumnName(), timeTagColumnSource.getAlias());
		query.select(mainDataSourceAlias, payeeTagColumnSource.getColumnName(), payeeTagColumnSource.getAlias());
		query.addSelect(new SelectAggregate(SelectAggregate.Type.SUM, mainDataSourceAlias,
				earningsTag.getTaggedColumns().get(CompPlanInfo.TagColumn.Value).getColumnName(), "Value"));
		query.groupBy(payeeTagColumnSource.getColumnName());
		query.groupBy(timeTagColumnSource.getColumnName());
		query.having(mainDataSourceAlias, payeeTagColumnSource.getColumnName(), Constraint.Operator.Equals, payeeId);
		query.newConstraint(mainDataSourceAlias, payeeTagColumnSource.getColumnName(), Constraint.Operator.Equals,
				payeeId);
		QueryDefinition outerQuery = new QueryDefinition(query, mainDataSourceAlias);
		QueryDefinition timeQuery = new QueryDefinition(JdbcPulseDaoImpl.Time.TableName);
		timeQuery.selectAll();
		timeQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
				JdbcPulseDaoImpl.Time.Columns.TimeID, Constraint.Operator.Equals, calendarId));
		timeQuery.addConstraint(
				Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName, "Level_", Constraint.Operator.Equals, level));
		if (startDate != null) {
			timeQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
					JdbcPulseDaoImpl.Time.Columns.Starting, Constraint.Operator.GreaterThanEquals, startDate));
		}

		if (endDate != null) {
			timeQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
					JdbcPulseDaoImpl.Time.Columns.Ending, Constraint.Operator.LessThanEquals, endDate));
		}

		Join timeJoin = new Join(timeQuery, JdbcPulseDaoImpl.Time.TableName, Join.Type.RIGHT);
		timeJoin.newConstraint(mainDataSourceAlias, timeTagColumnSource.getAlias(), Constraint.Operator.Equals,
				JdbcPulseDaoImpl.Time.TableName, "Name_");
		outerQuery.joinWith(timeJoin);
		outerQuery.orderBy(JdbcPulseDaoImpl.Time.Columns.Starting, true);
		return outerQuery;
	}

	private void addTagDataToResponseForReport(CompPlanInfo.CompPlanReportType reportType, PulseSetting currentPlan,
			HashMap<CompPlanInfo.TagType, TagMappedSchema> tags, List<JSONTable> categories) {
		switch (reportType) {
		case SalesManagerOverview:
			for (Map.Entry<CompPlanInfo.TagType, TagMappedSchema> tag : tags.entrySet()) {
				categories.add(
						this.tagDataSalesManagerOverviewReport(tag.getKey().ordinal(), tag.getValue(), currentPlan));
			}
			break;
		case TransactionsAndProductionResults:
			categories.add(this.tagDataTransactionsReport(tags, currentPlan));
			break;
		case PerformanceReport:
			this.tagDataPerformanceReport(tags, currentPlan, categories);
			break;
		case CompensationSummary:
			this.tagDataCompensationSummaryReport(tags, currentPlan, categories);
			break;
		default:
			for (Map.Entry<CompPlanInfo.TagType, TagMappedSchema> tag : tags.entrySet()) {
				categories.add(this.tagData((String) null, tag.getKey().ordinal(), tag.getValue().getTableName(),
						tag.getValue().getTaggedColumns()));
			}
		}

	}

	private JSONTable tagData(String payeeID, int tagID, String tableName,
			HashMap<CompPlanInfo.TagColumn, TagColumnSource> tags) {
		QueryDefinition query = new QueryDefinition(tableName);

		for (TagColumnSource column : tags.values()) {
			query.select(column.getTableName(), column.getColumnName(), column.getAlias());
		}

		if (payeeID != null) {
			query.addConstraint(Constraint.newConstraint(tableName,
					tags.get(CompPlanInfo.TagColumn.Payee).getColumnName(), Constraint.Operator.Equals, payeeID));
		}

		IConstraint effectiveConstraint = this.getEffectiveDateConstraint(tableName);
		if (effectiveConstraint != null) {
			query.addConstraint(effectiveConstraint);
		}

		QueryBuilder qb = Database.getQueryBuilder();
		SqlRowSet tableData = this.operations.queryForRowSet(qb.toSql(query));
		JSONTable jsonTable = new JSONTable(CompPlanInfo.TagType.values()[tagID].name(), tableData);
		return jsonTable;
	}

	private void tagDataPerformanceReport(HashMap<CompPlanInfo.TagType, TagMappedSchema> tags,
			PulseSetting currentPlanSetting, List<JSONTable> categories) {
		categories.add(this.tagDataAggregate(currentPlanSetting, (String) null, CompPlanInfo.TagType.QuotaTargets,
				tags.get(CompPlanInfo.TagType.QuotaTargets), false, (List) null,
				CompPlanInfo.CompPlanReportType.PerformanceReport));
		categories.add(this.tagDataAggregate(currentPlanSetting, (String) null, CompPlanInfo.TagType.Actuals,
				tags.get(CompPlanInfo.TagType.Actuals), false, (List) null,
				CompPlanInfo.CompPlanReportType.PerformanceReport));
		categories.add(this.tagDataAggregate(currentPlanSetting, (String) null, CompPlanInfo.TagType.Performance,
				tags.get(CompPlanInfo.TagType.Performance), false, (List) null,
				CompPlanInfo.CompPlanReportType.PerformanceReport));
		categories.add(this.tagDataTransactionsCount(tags.get(CompPlanInfo.TagType.Transactions), currentPlanSetting,
				tags.get(CompPlanInfo.TagType.CreditedTransactions),
				CompPlanInfo.CompPlanReportType.PerformanceReport));
	}

	private void tagDataCompensationSummaryReport(HashMap<CompPlanInfo.TagType, TagMappedSchema> tags,
			PulseSetting currentPlanSetting, List<JSONTable> categories) {
		String calendarTimeID = currentPlanSetting.getTimeID();
		String calendarLevel = currentPlanSetting.getCalendarLevel();
		TagMappedSchema earnings = tags.get(CompPlanInfo.TagType.Earnings);
		List<String> earningsLevels = this.getAvailableTimeLevels(calendarTimeID, calendarLevel, earnings,
				CompPlanInfo.TagColumn.Time);
		TagMappedSchema bonus = tags.get(CompPlanInfo.TagType.Bonus);
		List<String> bonusLevels = this.getAvailableTimeLevels(calendarTimeID, calendarLevel, bonus,
				CompPlanInfo.TagColumn.Time);
		TagMappedSchema commissions = tags.get(CompPlanInfo.TagType.Commission);
		List<String> commissionLevels = this.getAvailableTimeLevels(calendarTimeID, calendarLevel, commissions,
				CompPlanInfo.TagColumn.Time);
		TagMappedSchema adjustments = tags.get(CompPlanInfo.TagType.ManualPayoutAdjustments);
		List<String> adjustmentsLevels = this.getAvailableTimeLevels(calendarTimeID, calendarLevel, adjustments,
				CompPlanInfo.TagColumn.Time);
		if (!bonusLevels.isEmpty()) {
			earningsLevels.retainAll(bonusLevels);
		}

		if (!commissionLevels.isEmpty()) {
			earningsLevels.retainAll(commissionLevels);
		}

		if (!adjustmentsLevels.isEmpty()) {
			earningsLevels.retainAll(adjustmentsLevels);
		}

		UserAccount account = UserAccount.getCurrent();
		categories.add(this.tagDataAggregate(currentPlanSetting, account.getPayeeId(), CompPlanInfo.TagType.Earnings,
				tags.get(CompPlanInfo.TagType.Earnings), true, earningsLevels,
				CompPlanInfo.CompPlanReportType.CompensationSummary));
		categories.add(this.tagDataAggregate(currentPlanSetting, account.getPayeeId(), CompPlanInfo.TagType.Bonus,
				tags.get(CompPlanInfo.TagType.Bonus), true, earningsLevels,
				CompPlanInfo.CompPlanReportType.CompensationSummary));
		categories.add(this.tagDataAggregate(currentPlanSetting, account.getPayeeId(), CompPlanInfo.TagType.Commission,
				tags.get(CompPlanInfo.TagType.Commission), true, earningsLevels,
				CompPlanInfo.CompPlanReportType.CompensationSummary));
		categories.add(this.tagDataAdjustmentsDetails(currentPlanSetting, account.getPayeeId(), adjustments));
		categories.add(this.tagDataAggregate(currentPlanSetting, account.getPayeeId(),
				CompPlanInfo.TagType.ManualPayoutAdjustments, adjustments, false, earningsLevels,
				CompPlanInfo.CompPlanReportType.CompensationSummary));
	}

	private String getReportQuerySql(QueryDefinition reportQuery, PulseReportQueryConfiguration queryConfiguration) {
		if (queryConfiguration.requiresCommonTableExpression()) {
			ArrayList<CommonTableExpression> cteList = new ArrayList();
			cteList.add(queryConfiguration.getQuerySourceTableExpression());
			TopLevelQueryDefinition topQuery = new TopLevelQueryDefinition(reportQuery, cteList, (Variable) null);
			return Database.getQueryBuilder().toSql(topQuery);
		} else {
			return reportQuery.toSql();
		}
	}

	private String getReportQuerySql(TopLevelQueryDefinition reportQuery,
			PulseReportQueryConfiguration queryConfiguration) {
		TopLevelQueryDefinition query = reportQuery;
		if (queryConfiguration.requiresCommonTableExpression()) {
			List<CommonTableExpression> ctes = new ArrayList(reportQuery.getCommonTableExpressions());
			query = new TopLevelQueryDefinition(reportQuery.getQuery(), ctes, reportQuery.getVariable());
			query.getCommonTableExpressions().add(queryConfiguration.getQuerySourceTableExpression());
		}

		return Database.getQueryBuilder().toSql(query);
	}

	private PulseReportQueryConfiguration getReportQueryConfiguration(TagMappedSchema tagSchema, String calendarTimeID,
			String calendarLevel) {
		String commonTableExpressionAlias = "mainDataSource";
		CommonTableExpression dataSourceCommonTableExpression = this
				.getCommonTableExpressionForReportQuerySourceIfNeeded("mainDataSource", tagSchema, calendarTimeID,
						calendarLevel);
		return dataSourceCommonTableExpression == null
				? new PulseReportQueryConfiguration(new SqlDataSource(tagSchema.getTableName()))
				: new PulseReportQueryConfiguration(new SqlDataSource("mainDataSource"),
						dataSourceCommonTableExpression);
	}

	private List<String> getAvailableTimeLevels(String calendarTimeID, String calendarLevel, TagMappedSchema tagSchema,
			CompPlanInfo.TagColumn timeTagColumn) {
		PulseReportQueryConfiguration queryConfiguration = this.getReportQueryConfiguration(tagSchema, calendarTimeID,
				calendarLevel);
		SqlDataSource mainDataSource = queryConfiguration.getQueryDataSource();
		String timeColumnName = tagSchema.getTaggedColumns().get(timeTagColumn).getColumnName();
		String timeTable = JdbcPulseDaoImpl.Time.TableName;
		String timeLevelTable = "TimeLevel";
		QueryDefinition query = new QueryDefinition("TimeLevel");
		query.select("TimeLevel", "Level");
		query.select("TimeLevel", "Order");
		QueryDefinition timeNameQuery = new QueryDefinition(timeTable);
		timeNameQuery.select(timeTable, "Level_");
		QueryDefinition tagTimePartitionquery = new QueryDefinition(mainDataSource);
		tagTimePartitionquery.addSelect(new SelectCustom("Top 1 [" + timeColumnName + "]", "Time"));
		SubQueryConstraint periodNameConstraint = new SubQueryConstraint(timeTable, "Name_",
				SubQueryConstraint.Operator.Equals, tagTimePartitionquery);
		timeNameQuery.addConstraint(periodNameConstraint);
		timeNameQuery.addConstraint(Constraint.newConstraint(timeTable, JdbcPulseDaoImpl.Time.Columns.TimeID,
				Constraint.Operator.Equals, calendarTimeID));
		QueryDefinition tagLevelOrderQuery = new QueryDefinition("TimeLevel");
		tagLevelOrderQuery.select("TimeLevel", "Order");
		SubQueryConstraint levelEqualConstraint = new SubQueryConstraint("TimeLevel", "Level",
				SubQueryConstraint.Operator.Equals, timeNameQuery);
		tagLevelOrderQuery.addConstraint(levelEqualConstraint);
		tagLevelOrderQuery.addConstraint(
				Constraint.newConstraint("TimeLevel", "TimeID", Constraint.Operator.Equals, calendarTimeID));
		SubQueryConstraint orderLessEqualConstraint = new SubQueryConstraint("TimeLevel", "Order",
				SubQueryConstraint.Operator.LessThanEquals, tagLevelOrderQuery);
		query.addConstraint(orderLessEqualConstraint);
		query.addConstraint(
				Constraint.newConstraint("TimeLevel", "TimeID", Constraint.Operator.Equals, calendarTimeID));
		query.orderBy("Order", true);
		SqlRowSet rowSet = this.operations.queryForRowSet(this.getReportQuerySql(query, queryConfiguration));
		List<String> timeLevels = new ArrayList();

		while (rowSet.next()) {
			timeLevels.add(rowSet.getString(1));
		}

		return timeLevels;
	}

	private JSONTable tagDataAdjustmentsDetails(PulseSetting currentPlanSetting, String payeeID,
			TagMappedSchema tagSchema) {
		PulseReportQueryConfiguration queryConfiguration = this.getReportQueryConfiguration(tagSchema,
				currentPlanSetting.getTimeID(), currentPlanSetting.getCalendarLevel());
		QueryDefinition query = this.getTagDataAdjustmentsDetailsQuery(currentPlanSetting, payeeID, tagSchema,
				queryConfiguration.getQueryDataSource().getName());
		SqlRowSet tableData = this.operations.queryForRowSet(this.getReportQuerySql(query, queryConfiguration));
		JSONTable jsonTable = new JSONTable("AdjustmentsDetails", tableData);
		return jsonTable;
	}

	private QueryDefinition getTagDataAdjustmentsDetailsQuery(PulseSetting currentPlanSetting, String payeeID,
			TagMappedSchema tagSchema, String dataSourceAlias) {
		String timeid = currentPlanSetting.getTimeID();
		Date startDate = currentPlanSetting.getCalendarStartDate();
		Date endDate = currentPlanSetting.getCalendarEndDate();
		QueryDefinition query = new QueryDefinition(dataSourceAlias);

		for (TagColumnSource column : tagSchema.getTaggedColumns().values()) {
			query.select(dataSourceAlias, column.getColumnName(), column.getAlias());
		}

		query.select("t", JdbcPulseDaoImpl.Time.Columns.Ending, "Date");
		if (payeeID != null) {
			query.addConstraint(Constraint.newConstraint(dataSourceAlias,
					tagSchema.getTaggedColumns().get(CompPlanInfo.TagColumn.Payee).getColumnName(),
					Constraint.Operator.Equals, payeeID));
		}

		IConstraint effectiveConstraint = this.getEffectiveDateConstraint(dataSourceAlias);
		if (effectiveConstraint != null) {
			query.addConstraint(effectiveConstraint);
		}

		QueryDefinition timeQuery = new QueryDefinition(JdbcPulseDaoImpl.Time.TableName);
		timeQuery.selectAll();
		timeQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
				JdbcPulseDaoImpl.Time.Columns.TimeID, Constraint.Operator.Equals, timeid));
		if (startDate != null) {
			timeQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
					JdbcPulseDaoImpl.Time.Columns.Starting, Constraint.Operator.GreaterThanEquals, startDate));
		}

		if (endDate != null) {
			timeQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
					JdbcPulseDaoImpl.Time.Columns.Ending, Constraint.Operator.LessThanEquals, endDate));
		}

		Join leftJoin = new Join(timeQuery, "t", Join.Type.LEFT);
		leftJoin.addConstraint(Constraint.newConstraint(dataSourceAlias,
				tagSchema.getTaggedColumns().get(CompPlanInfo.TagColumn.Time).getColumnName(),
				Constraint.Operator.Equals, "t", "Name_"));
		query.joinWith(leftJoin);
		query.orderBy(CompPlanInfo.TagColumn.Payee.name());
		query.orderBy("Date");
		return query;
	}

	private CompPlanInfo.TagColumn getTypeTagColumnByTagType(CompPlanInfo.TagType tagType) {
		switch (tagType) {
		case Performance:
			return CompPlanInfo.TagColumn.PerformanceType;
		case Bonus:
			return CompPlanInfo.TagColumn.BonusType;
		case Commission:
			return CompPlanInfo.TagColumn.CommissionType;
		case Earnings:
			return CompPlanInfo.TagColumn.EarningType;
		case Actuals:
			return CompPlanInfo.TagColumn.ActualsType;
		case ClubQualification:
			return CompPlanInfo.TagColumn.ClubType;
		case QuotaTargets:
			return CompPlanInfo.TagColumn.QuotaType;
		case Transactions:
			return CompPlanInfo.TagColumn.TransactionType;
		default:
			throw new RuntimeException(
					"Unable to determine type column for the speicified tag type: " + tagType.name());
		}
	}

	private CompPlanInfo.TagColumn getValueTagColumnByTagType(CompPlanInfo.TagType tagType) {
		return tagType == CompPlanInfo.TagType.Performance ? CompPlanInfo.TagColumn.Percentage
				: CompPlanInfo.TagColumn.Value;
	}

	private JSONTable tagDataAggregate(PulseSetting currentPlanSetting, String payeeID, CompPlanInfo.TagType type,
			TagMappedSchema tagSchema, boolean needType, List<String> availableTimeLevels,
			CompPlanInfo.CompPlanReportType reportType) {
		PulseReportQueryConfiguration queryConfiguration = this.getReportQueryConfiguration(tagSchema,
				currentPlanSetting.getTimeID(), currentPlanSetting.getCalendarLevel());
		String dataSourceAlias = queryConfiguration.getQueryDataSource().getName();
		JSONTable jsonTable = new JSONTable(type.name());
		TagTimeColumnSource timeTaggedColumnSource = (TagTimeColumnSource) tagSchema.getTaggedColumns()
				.get(CompPlanInfo.TagColumn.Time);
		TagColumnSource valueTaggedColumnSource = tagSchema.getTaggedColumns()
				.get(this.getValueTagColumnByTagType(type));
		TagColumnSource payeeTaggedColumnSource = tagSchema.getTaggedColumns().get(CompPlanInfo.TagColumn.Payee);
		String timeid = currentPlanSetting.getTimeID();
		Date startDate = currentPlanSetting.getCalendarStartDate();
		Date endDate = currentPlanSetting.getCalendarEndDate();
		boolean needPayeeFilter = reportType == CompPlanInfo.CompPlanReportType.PerformanceReport
				|| reportType == CompPlanInfo.CompPlanReportType.SalesManagerOverview;
		availableTimeLevels = availableTimeLevels == null ? this.getAvailableTimeLevels(currentPlanSetting.getTimeID(),
				currentPlanSetting.getCalendarLevel(), tagSchema, CompPlanInfo.TagColumn.Time) : availableTimeLevels;
		String typeColumnAlias = "Type";
		TopLevelQueryDefinition topQuery = null;
		QueryDefinition payeesInReportQuery = null;
		if (needPayeeFilter) {
			payeesInReportQuery = this.getTopPerformersQuery(dataSourceAlias, valueTaggedColumnSource.getColumnName(),
					payeeTaggedColumnSource.getColumnName(), payeeTaggedColumnSource.getAlias());
			topQuery = this.addPayeeTableJoin(tagSchema, currentPlanSetting, payeesInReportQuery, dataSourceAlias,
					reportType);
		} else {
			payeesInReportQuery = new QueryDefinition(JdbcPulseDaoImpl.PayeeTable.TableName);
			payeesInReportQuery.select(JdbcPulseDaoImpl.PayeeTable.TableName,
					JdbcPulseDaoImpl.PayeeTable.Columns.PayeeID, payeeTaggedColumnSource.getAlias());
			payeesInReportQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.PayeeTable.TableName,
					JdbcPulseDaoImpl.PayeeTable.Columns.PayeeID, Constraint.Operator.Equals, payeeID));
		}

		String payeesInReportQueryAlias = "payeesInReport";
		QueryDefinition payeesAndAllPeriodsInLevelCombinationsQuery = new QueryDefinition(payeesInReportQuery,
				"payeesInReport");
		payeesAndAllPeriodsInLevelCombinationsQuery.selectAll();
		String timeTable = JdbcPulseDaoImpl.Time.TableName;
		String timeIDColumn = JdbcPulseDaoImpl.Time.Columns.TimeID;
		String timeLevelColumn = JdbcPulseDaoImpl.Time.Columns.Level;
		String timeEndingColumn = JdbcPulseDaoImpl.Time.Columns.Ending;
		String timeNameColumn = JdbcPulseDaoImpl.Time.Columns.Name;
		String payeesAndAllPeriodsInLevelCombinationsQueryAlias = "payeesAndAllPeriodsInLevel";
		String taggedDataQueryDateColumn = "Date";
		QueryDefinition taggedTableDataQuery = new QueryDefinition(dataSourceAlias);
		taggedTableDataQuery.select(dataSourceAlias, payeeTaggedColumnSource.getColumnName(),
				payeeTaggedColumnSource.getTagColumn().name());
		taggedTableDataQuery.select(timeTable, timeEndingColumn, "Date");
		taggedTableDataQuery.select(dataSourceAlias, timeTaggedColumnSource.getColumnName(),
				timeTaggedColumnSource.getTagColumn().name());
		if (needType) {
			taggedTableDataQuery.select(dataSourceAlias,
					tagSchema.getTaggedColumns().get(this.getTypeTagColumnByTagType(type)).getColumnName(), "Type");
		}

		taggedTableDataQuery.select(dataSourceAlias, valueTaggedColumnSource.getColumnName(),
				CompPlanInfo.TagColumn.Value.name());
		Join timeJoin = new Join(timeTable, (String) null, Join.Type.INNER);
		timeJoin.addConstraint(Constraint.newConstraint(dataSourceAlias, timeTaggedColumnSource.getColumnName(),
				Constraint.Operator.Equals, timeTable, timeNameColumn));
		taggedTableDataQuery.joinWith(timeJoin);
		if (payeeID != null) {
			taggedTableDataQuery.addConstraint(Constraint.newConstraint(dataSourceAlias,
					payeeTaggedColumnSource.getColumnName(), Constraint.Operator.Equals, payeeID));
		}

		taggedTableDataQuery
				.addConstraint(Constraint.newConstraint(timeTable, timeIDColumn, Constraint.Operator.Equals, timeid));
		String taggedTableDataQueryAlias = "taggedTableData";
		Join taggedTableDataJoin = new Join(taggedTableDataQuery, "taggedTableData", Join.Type.LEFT);
		taggedTableDataJoin.addConstraint(
				Constraint.newConstraint("taggedTableData", "Date", Constraint.Operator.GreaterThanEquals,
						"payeesAndAllPeriodsInLevel", JdbcPulseDaoImpl.Time.Columns.Starting));
		if (type == CompPlanInfo.TagType.Performance) {
			taggedTableDataJoin.addConstraint(Constraint.newConstraint("taggedTableData", "Date",
					Constraint.Operator.Equals, "payeesAndAllPeriodsInLevel", JdbcPulseDaoImpl.Time.Columns.Ending));
		} else {
			taggedTableDataJoin.addConstraint(
					Constraint.newConstraint("taggedTableData", "Date", Constraint.Operator.LessThanEquals,
							"payeesAndAllPeriodsInLevel", JdbcPulseDaoImpl.Time.Columns.Ending));
		}

		taggedTableDataJoin.addConstraint(
				Constraint.newConstraint("payeesAndAllPeriodsInLevel", payeeTaggedColumnSource.getAlias(),
						Constraint.Operator.Equals, "taggedTableData", payeeTaggedColumnSource.getTagColumn().name()));
		QueryDefinition mainQuery = new QueryDefinition(payeesAndAllPeriodsInLevelCombinationsQuery,
				"payeesAndAllPeriodsInLevel");
		if (needPayeeFilter) {
			topQuery.setQuery(mainQuery);
		}

		mainQuery.joinWith(taggedTableDataJoin);
		mainQuery.select("payeesAndAllPeriodsInLevel", payeeTaggedColumnSource.getAlias(),
				CompPlanInfo.TagColumn.Payee.name());
		mainQuery.select("payeesAndAllPeriodsInLevel", "Level_", "Level");
		mainQuery.select("payeesAndAllPeriodsInLevel", "Name_", "Time");
		mainQuery.groupBy("payeesAndAllPeriodsInLevel", payeeTaggedColumnSource.getAlias());
		mainQuery.groupBy("Level_");
		mainQuery.groupBy("Name_");
		mainQuery.orderBy(CompPlanInfo.TagColumn.Payee.name());
		mainQuery.orderBy("Level_");
		mainQuery.orderBy("Starting_", SelectAggregate.Type.MIN);
		if (needType) {
			String nullTypeFunction = "ISNULL([taggedTableData].[Type], '')";
			SelectCustom nullFunctionItem = new SelectCustom(nullTypeFunction, "Type");
			mainQuery.addSelect(nullFunctionItem);
			mainQuery.groupBy("Type");
			mainQuery.orderBy("Type");
		}

		String nullFunction = type == CompPlanInfo.TagType.Performance
				? "ISNULL(cast(AVG([taggedTableData].[" + CompPlanInfo.TagColumn.Value.name()
						+ "]) as DECIMAL(18,2)), 0)"
				: "ISNULL(cast(SUM([taggedTableData].[" + CompPlanInfo.TagColumn.Value.name()
						+ "]) as DECIMAL(18,2)), 0)";
		SelectCustom nullableValueSelectItem = new SelectCustom(nullFunction, CompPlanInfo.TagColumn.Value.name());
		mainQuery.addSelect(nullableValueSelectItem);

		for (ISelectItem item : mainQuery.getSelect()) {
			if (item instanceof SelectItem) {
				jsonTable.addColumn(((SelectItem) item).getAlias());
			} else if (item instanceof SelectCustom) {
				jsonTable.addColumn(((SelectCustom) item).getAlias());
			}
		}

		for (String level : availableTimeLevels) {
			String periodsInSelectedLevelQueryAlias = "periodsInSelectedLevel";
			QueryDefinition periodsInSelectedLevelQuery = new QueryDefinition(timeTable);
			periodsInSelectedLevelQuery.selectAll();
			periodsInSelectedLevelQuery.addConstraint(
					Constraint.newConstraint(timeTable, timeIDColumn, Constraint.Operator.Equals, timeid));
			periodsInSelectedLevelQuery.addConstraint(
					Constraint.newConstraint(timeTable, timeLevelColumn, Constraint.Operator.Equals, level));
			payeesAndAllPeriodsInLevelCombinationsQuery.crossJoin(periodsInSelectedLevelQuery,
					"periodsInSelectedLevel");
			if (startDate != null) {
				periodsInSelectedLevelQuery.addConstraint(Constraint.newConstraint(timeTable,
						JdbcPulseDaoImpl.Time.Columns.Starting, Constraint.Operator.GreaterThanEquals, startDate));
			}

			if (endDate != null) {
				periodsInSelectedLevelQuery.addConstraint(Constraint.newConstraint(timeTable,
						JdbcPulseDaoImpl.Time.Columns.Ending, Constraint.Operator.LessThanEquals, endDate));
			}

			String querySql = needPayeeFilter ? this.getReportQuerySql(topQuery, queryConfiguration)
					: this.getReportQuerySql(mainQuery, queryConfiguration);
			SqlRowSet tableData = this.operations.queryForRowSet(querySql);
			jsonTable.appendData(tableData);
			payeesAndAllPeriodsInLevelCombinationsQuery.clearJoins();
		}

		return jsonTable;
	}

	private JSONTable tagDataTransactionsCount(TagMappedSchema txTag, PulseSetting currentPlanSetting,
			TagMappedSchema creditedTxTag, CompPlanInfo.CompPlanReportType reportType) {
		String timeTable = JdbcPulseDaoImpl.Time.TableName;
		String timeid = currentPlanSetting.getTimeID();
		Date startDate = currentPlanSetting.getCalendarStartDate();
		Date endDate = currentPlanSetting.getCalendarEndDate();
		TagColumnSource creditedTxPayeeTagColumnSource = creditedTxTag.getTaggedColumns()
				.get(CompPlanInfo.TagColumn.Payee);
		TagTimeColumnSource txTimeTagColumnSource = (TagTimeColumnSource) txTag.getTaggedColumns()
				.get(CompPlanInfo.TagColumn.Time);
		TagColumnSource creditedTxValueTagColumnSource = creditedTxTag.getTaggedColumns()
				.get(CompPlanInfo.TagColumn.CreditValue);
		String valueSumAlias = "creditedTransactionValueSum";
		QueryDefinition disctinctPayeesQuery = new QueryDefinition(creditedTxTag.getTableName());
		disctinctPayeesQuery.limitTo(300);
		disctinctPayeesQuery.select(creditedTxTag.getTableName(), creditedTxPayeeTagColumnSource.getColumnName(),
				creditedTxPayeeTagColumnSource.getTagColumn().name());
		disctinctPayeesQuery.select("tblChild", "Name_", "Name");
		disctinctPayeesQuery.selectDistinct();
		disctinctPayeesQuery.addSelect(new SelectAggregate(SelectAggregate.Type.SUM, creditedTxTag.getTableName(),
				creditedTxValueTagColumnSource.getColumnName(), "creditedTransactionValueSum"));
		IConstraint effectiveConstraint = this.getEffectiveDateConstraint(creditedTxTag.getTableName());
		if (effectiveConstraint != null) {
			disctinctPayeesQuery.addConstraint(effectiveConstraint);
		}

		disctinctPayeesQuery.groupBy(creditedTxTag.getTableName(), creditedTxPayeeTagColumnSource.getColumnName());
		disctinctPayeesQuery.groupBy("tblChild", "Name_");
		disctinctPayeesQuery.orderBy("creditedTransactionValueSum", true);
		TopLevelQueryDefinition topQuery = this.addPayeeTableJoin(creditedTxTag, currentPlanSetting,
				disctinctPayeesQuery, creditedTxTag.getTableName(), reportType);
		SqlDataSource p1 = new SqlDataSource(disctinctPayeesQuery, "p1");
		QueryDefinition distinctPeriodsQuery = new QueryDefinition(timeTable);
		distinctPeriodsQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
				JdbcPulseDaoImpl.Time.Columns.TimeID, Constraint.Operator.Equals, timeid));
		if (startDate != null) {
			distinctPeriodsQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
					JdbcPulseDaoImpl.Time.Columns.Starting, Constraint.Operator.GreaterThanEquals, startDate));
		}

		if (endDate != null) {
			distinctPeriodsQuery.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
					JdbcPulseDaoImpl.Time.Columns.Ending, Constraint.Operator.LessThanEquals, endDate));
		}

		QueryDefinition payeeQuery = new QueryDefinition(p1);
		payeeQuery.select("p1", CompPlanInfo.TagColumn.Payee.name());
		payeeQuery.select("p1", "Name");
		payeeQuery.select("p2", "Name_", CompPlanInfo.TagColumn.Time.name());
		payeeQuery.select("p2", "Level_", "Level");
		payeeQuery.select("p2", JdbcPulseDaoImpl.Time.Columns.Starting);
		payeeQuery.select("p2", JdbcPulseDaoImpl.Time.Columns.Ending);
		payeeQuery.crossJoin(distinctPeriodsQuery, "p2");
		SqlDataSource t1 = new SqlDataSource(payeeQuery, "t1");
		String var10002 = txTag.getTableName();
		this.getClass();
		QueryDefinition creditTxQuery = new QueryDefinition(var10002, "transactionTableAlias");
		TagColumnSource txTxIDTagColumnSource = txTag.getTaggedColumns().get(CompPlanInfo.TagColumn.TransactionID);
		TagColumnSource creditedTxTxIDColumnSource = creditedTxTag.getTaggedColumns()
				.get(CompPlanInfo.TagColumn.TransactionID);
		creditTxQuery.select("transactionTableAlias", txTxIDTagColumnSource.getColumnName(),
				txTxIDTagColumnSource.getTagColumn().name());
		creditTxQuery.select("creditedTransactionTableAlias", creditedTxPayeeTagColumnSource.getColumnName(),
				creditedTxPayeeTagColumnSource.getTagColumn().name());
		creditTxQuery.select("transactionTableAlias", txTimeTagColumnSource.getColumnName(),
				txTimeTagColumnSource.getTagColumn().name());
		effectiveConstraint = this.getEffectiveDateConstraint(txTag.getTableName(), "transactionTableAlias");
		if (effectiveConstraint != null) {
			creditTxQuery.addConstraint(effectiveConstraint);
		}

		Join creditJoin = new Join(creditedTxTag.getTableName(), "creditedTransactionTableAlias", Join.Type.INNER);
		creditJoin.addConstraint(Constraint.newConstraint("transactionTableAlias",
				txTxIDTagColumnSource.getColumnName(), Constraint.Operator.Equals, "creditedTransactionTableAlias",
				creditedTxTxIDColumnSource.getColumnName()));
		creditTxQuery.joinWith(creditJoin);
		Join leftJoin = new Join(creditTxQuery, "t2", Join.Type.LEFT);
		Clause andClause = new AndClause();
		andClause.addConstraint(Constraint.newConstraint("t2", "Time", Constraint.Operator.GreaterThanEquals, "t1",
				JdbcPulseDaoImpl.Time.Columns.Starting));
		andClause.addConstraint(Constraint.newConstraint("t2", "Time", Constraint.Operator.LessThanEquals, "t1",
				JdbcPulseDaoImpl.Time.Columns.Ending));
		andClause.addConstraint(Constraint.newConstraint("t1", CompPlanInfo.TagColumn.Payee.name(),
				Constraint.Operator.Equals, "t2", CompPlanInfo.TagColumn.Payee.name()));
		leftJoin.addClause(andClause);
		QueryDefinition query = new QueryDefinition(t1);
		query.joinWith(leftJoin);
		query.select("t1", CompPlanInfo.TagColumn.Payee.name());
		query.select("t1", CompPlanInfo.TagColumn.Time.name());
		query.select("t1", "Level");
		query.selectCustom("Count(" + CompPlanInfo.TagColumn.TransactionID.name() + ")",
				CompPlanInfo.TagColumn.Value.name());
		query.groupBy("t1", CompPlanInfo.TagColumn.Payee.name());
		query.groupBy("t1", "Level");
		query.groupBy("t1", CompPlanInfo.TagColumn.Time.name());
		query.orderBy("t1", CompPlanInfo.TagColumn.Payee.name());
		query.orderBy("t1", "Level");
		query.orderBy("t1", CompPlanInfo.TagColumn.Time.name());
		query.select("t1", "Name", "Name");
		query.groupBy("Name");
		topQuery.setQuery(query);
		QueryBuilder qb = Database.getQueryBuilder();
		SqlRowSet tableData = this.operations.queryForRowSet(qb.toSql(topQuery));
		JSONTable jsonTable = new JSONTable(CompPlanInfo.TagType.Transactions.name(), tableData);
		return jsonTable;
	}

	boolean isEffectiveDated(String table) {
		QueryDefinition query = new QueryDefinition("CustomTable");
		query.selectCount();
		query.newConstraint("CustomTable", "TableName", Constraint.Operator.Equals, table);
		query.newConstraint("CustomTable", "EffectiveDated", Constraint.Operator.Equals, 1);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) == 1;
	}

	IConstraint getEffectiveDateConstraint(String table) {
		return this.getEffectiveDateConstraint(table, table);
	}

	IConstraint getEffectiveDateConstraint(String table, String alias) {
		if (!this.isEffectiveDated(table)) {
			return null;
		} else {
			Date date = new Date();
			Clause andClause = new AndClause();
			andClause.addConstraint(
					Constraint.newConstraint(alias, "EffStart_", Constraint.Operator.LessThanEquals, date));
			andClause.addConstraint(
					Constraint.newConstraint(alias, "EffEnd_", Constraint.Operator.GreaterThanEquals, date));
			return andClause;
		}
	}

	private void selectTaggedColumn(String dataSourceAlias, TagColumnSource tagColumnSource, QueryDefinition query) {
		query.select(dataSourceAlias, tagColumnSource.getColumnName(), tagColumnSource.getTagColumn().name());
	}

	private JSONTable tagDataTransactionsReport(HashMap<CompPlanInfo.TagType, TagMappedSchema> tags,
			PulseSetting currentPlanSetting) {
		Date startDate = currentPlanSetting.getCalendarStartDate();
		Date endDate = currentPlanSetting.getCalendarEndDate();
		UserAccount account = UserAccount.getCurrent();
		TagMappedSchema transaction = tags.get(CompPlanInfo.TagType.Transactions);
		TagMappedSchema creditTransaction = tags.get(CompPlanInfo.TagType.CreditedTransactions);
		QueryDefinition query = new QueryDefinition(transaction.getTableName(), "transactionTableAlias");
		TagColumnSource txTxID = transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.TransactionID);
		TagColumnSource creditxTxID = creditTransaction.getTaggedColumns().get(CompPlanInfo.TagColumn.TransactionID);
		this.selectTaggedColumn("transactionTableAlias", txTxID, query);
		this.selectTaggedColumn("transactionTableAlias",
				transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Time), query);
		this.selectTaggedColumn("transactionTableAlias",
				transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.TransactionType), query);
		String castValue = "cast([transactionTableAlias].["
				+ transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Value).getColumnName()
				+ "] as DECIMAL(18,2))";
		query.selectCustom(castValue,
				transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Value).getTagColumn().name());
		String castCreditValue = "cast([creditedTransactionTableAlias].["
				+ creditTransaction.getTaggedColumns().get(CompPlanInfo.TagColumn.CreditValue).getColumnName()
				+ "] as DECIMAL(18,2))";
		query.selectCustom(castCreditValue,
				creditTransaction.getTaggedColumns().get(CompPlanInfo.TagColumn.CreditValue).getTagColumn().name());
		query.addSelect(new SelectTableAll("creditedTransactionTableAlias"));
		IConstraint effectiveConstraint = this.getEffectiveDateConstraint(transaction.getTableName(),
				"transactionTableAlias");
		if (effectiveConstraint != null) {
			query.addConstraint(effectiveConstraint);
		}

		Join join = new Join(creditTransaction.getTableName(), "creditedTransactionTableAlias", Join.Type.INNER);
		Clause andClause = new AndClause();
		andClause.addConstraint(Constraint.newConstraint("transactionTableAlias", txTxID.getColumnName(),
				Constraint.Operator.Equals, "creditedTransactionTableAlias", creditxTxID.getColumnName()));
		join.addClause(andClause);
		effectiveConstraint = this.getEffectiveDateConstraint(creditTransaction.getTableName(),
				"creditedTransactionTableAlias");
		if (effectiveConstraint != null) {
			join.addConstraint(effectiveConstraint);
		}

		query.joinWith(join);
		query.addConstraint(Constraint.newConstraint("creditedTransactionTableAlias",
				creditTransaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Payee).getColumnName(),
				Constraint.Operator.Equals, account.getPayeeId()));
		if (startDate != null) {
			query.addConstraint(Constraint.newConstraint("transactionTableAlias",
					transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Time).getColumnName(),
					Constraint.Operator.GreaterThanEquals, startDate));
		}

		if (endDate != null) {
			query.addConstraint(Constraint.newConstraint("transactionTableAlias",
					transaction.getTaggedColumns().get(CompPlanInfo.TagColumn.Time).getColumnName(),
					Constraint.Operator.LessThanEquals, endDate));
		}

		SqlRowSet tableData = this.operations.queryForRowSet(query.toSql());
		JSONTable jsonTable = new JSONTable(CompPlanInfo.TagType.Transactions.name(), tableData);
		return jsonTable;
	}

	private JSONTable tagDataSalesManagerOverviewReport(int tagID, TagMappedSchema tag,
			PulseSetting currentPlanSetting) {
		if (tagID < 0) {
			return null;
		} else {
			PulseReportQueryConfiguration queryConfiguration = this.getReportQueryConfiguration(tag,
					currentPlanSetting.getTimeID(), currentPlanSetting.getCalendarLevel());
			TopLevelQueryDefinition query = this.buildSalesManagerQuery(tag, currentPlanSetting,
					queryConfiguration.getQueryDataSource().getName());
			SqlRowSet tableData = this.operations.queryForRowSet(this.getReportQuerySql(query, queryConfiguration));
			JSONTable jsonTable = new JSONTable(CompPlanInfo.TagType.values()[tagID].name(), tableData);
			return jsonTable;
		}
	}

	private CommonTableExpression getCommonTableExpressionForReportQuerySourceIfNeeded(
			String commonTableExpressionAlias, TagMappedSchema tag, String calendarTimeID, String calendarLevel) {
		HashMap<CompPlanInfo.TagColumn, TagColumnSource> taggedColumns = tag.getTaggedColumns();
		List<TagTimeColumnSource> timeColumnsTaggedToDate = new ArrayList();
		Set<String> selectedColumns = new HashSet();
		String tableName = tag.getTableName();
		QueryDefinition mainDataSourceQuery = new QueryDefinition(tableName);

		for (TagColumnSource column : taggedColumns.values()) {
			if (column instanceof TagTimeColumnSource
					&& ((TagTimeColumnSource) column).getColumnType() == TagStructureTimeMappingColumnType.Date) {
				timeColumnsTaggedToDate.add((TagTimeColumnSource) column);
			} else if (!selectedColumns.contains(column.getColumnName())) {
				selectedColumns.add(column.getColumnName());
				mainDataSourceQuery.select(column.getTableName(), column.getColumnName());
			}
		}

		if (timeColumnsTaggedToDate.isEmpty()) {
			return null;
		} else {
			if (this.isEffectiveDated(tableName)) {
				mainDataSourceQuery.select(tableName, "EffStart_");
				mainDataSourceQuery.select(tableName, "EffEnd_");
			}

			for (int i = 0; i < timeColumnsTaggedToDate.size(); ++i) {
				TagTimeColumnSource taggedTimeColumn = timeColumnsTaggedToDate.get(i);
				String taggedTimeColumnName = taggedTimeColumn.getColumnName();
				if (!selectedColumns.contains(taggedTimeColumnName)) {
					String timeTableAlias = String.format("%s%d", JdbcPulseDaoImpl.Time.TableName, i);
					selectedColumns.add(taggedTimeColumnName);
					mainDataSourceQuery.select(timeTableAlias, JdbcPulseDaoImpl.Time.Columns.Name,
							taggedTimeColumnName);
					Join timeTableJoin = new Join(JdbcPulseDaoImpl.Time.TableName, timeTableAlias, Join.Type.INNER);
					timeTableJoin.newConstraint(tableName, taggedTimeColumn.getColumnName(),
							Constraint.Operator.GreaterThanEquals, timeTableAlias,
							JdbcPulseDaoImpl.Time.Columns.Starting);
					timeTableJoin.newConstraint(tableName, taggedTimeColumn.getColumnName(),
							Constraint.Operator.LessThanEquals, timeTableAlias, JdbcPulseDaoImpl.Time.Columns.Ending);
					mainDataSourceQuery.joinWith(timeTableJoin);
					mainDataSourceQuery.newConstraint(timeTableAlias, JdbcPulseDaoImpl.Time.Columns.Level,
							Constraint.Operator.Equals, calendarLevel);
					mainDataSourceQuery.newConstraint(timeTableAlias, JdbcPulseDaoImpl.Time.Columns.TimeID,
							Constraint.Operator.Equals, calendarTimeID);
				}
			}

			return new CommonTableExpression(commonTableExpressionAlias, mainDataSourceQuery);
		}
	}

	private TopLevelQueryDefinition buildSalesManagerQuery(TagMappedSchema tag, PulseSetting currentPlanSetting,
			String mainDataSourceAlias) {
		HashMap<CompPlanInfo.TagColumn, TagColumnSource> taggedColumns = tag.getTaggedColumns();
		String allPayeesPeriodsTypesCombinationQueryAlias = "allPayeesPeriodsTypesCombinations";
		String taggedTableAggregateByPeriodAndTypeAlias = "taggedTableAggregateByPeriodAndType";
		String topPerformersQueryAlias = "topPerformers";
		String taggedTableAllPeriodsQueryAlias = "taggedTableAllPeriods";
		String taggedTableAllTypesAlias = "taggedTableAllTypes";
		List<TagColumnSource> orderedColumns = this.reorderColumnsRankingsReport(taggedColumns);
		TagColumnSource taggedPayeeColumn = orderedColumns.get(0);
		TagTimeColumnSource taggedTimeColumn = (TagTimeColumnSource) orderedColumns.get(1);
		TagColumnSource taggedValueColumn = orderedColumns.get(3);
		TagColumnSource taggedTypeColumn = orderedColumns.get(2);
		QueryDefinition topPerformersQuery = this.getTopPerformersQuery(mainDataSourceAlias,
				taggedValueColumn.getColumnName(), taggedPayeeColumn.getColumnName(), taggedPayeeColumn.getAlias());
		TopLevelQueryDefinition topQuery = this.addPayeeTableJoin(tag, currentPlanSetting, topPerformersQuery,
				mainDataSourceAlias, CompPlanInfo.CompPlanReportType.SalesManagerOverview);
		QueryDefinition allPayeesPeriodsTypesCombinationsQuery = new QueryDefinition(topPerformersQuery,
				"topPerformers");
		allPayeesPeriodsTypesCombinationsQuery.select("topPerformers", orderedColumns.get(0).getAlias());
		allPayeesPeriodsTypesCombinationsQuery.select("taggedTableAllPeriods", taggedTimeColumn.getAlias());
		allPayeesPeriodsTypesCombinationsQuery.select("taggedTableAllTypes", orderedColumns.get(2).getAlias());
		QueryDefinition taggedTableAllPeriodsQuery = new QueryDefinition(mainDataSourceAlias);
		taggedTableAllPeriodsQuery.select(mainDataSourceAlias, taggedTimeColumn.getColumnName(),
				taggedTimeColumn.getAlias());
		taggedTableAllPeriodsQuery.selectDistinct();
		IConstraint effectiveConstraint = this.getEffectiveDateConstraint(mainDataSourceAlias);
		this.addTimeJoin(currentPlanSetting, mainDataSourceAlias, taggedTimeColumn, taggedTableAllPeriodsQuery);
		if (effectiveConstraint != null) {
			taggedTableAllPeriodsQuery.addConstraint(effectiveConstraint);
		}

		QueryDefinition taggedTableAllTypesQuery = new QueryDefinition(mainDataSourceAlias);
		taggedTableAllTypesQuery.select(mainDataSourceAlias, taggedTypeColumn.getColumnName(),
				taggedTypeColumn.getAlias());
		taggedTableAllTypesQuery.selectDistinct();
		if (effectiveConstraint != null) {
			taggedTableAllTypesQuery.addConstraint(effectiveConstraint);
		}

		allPayeesPeriodsTypesCombinationsQuery.crossJoin(taggedTableAllPeriodsQuery, "taggedTableAllPeriods");
		allPayeesPeriodsTypesCombinationsQuery.crossJoin(taggedTableAllTypesQuery, "taggedTableAllTypes");
		QueryDefinition mainQuery = new QueryDefinition(allPayeesPeriodsTypesCombinationsQuery,
				"allPayeesPeriodsTypesCombinations");

		for (TagColumnSource item : orderedColumns.subList(0, 3)) {
			mainQuery.select("allPayeesPeriodsTypesCombinations", item.getAlias());
			mainQuery.orderBy(item.getAlias());
		}

		String nullFunction = "ISNULL(CAST(taggedTableAggregateByPeriodAndType." + taggedValueColumn.getAlias()
				+ " AS decimal (18, 2)), 0)";
		SelectCustom nullableValueSelectItem = new SelectCustom(nullFunction, orderedColumns.get(3).getAlias());
		mainQuery.addSelect(nullableValueSelectItem);
		QueryDefinition taggedTableAggregateByPeriodAndTypeQuery = new QueryDefinition(mainDataSourceAlias);

		for (TagColumnSource column : orderedColumns.subList(0, 3)) {
			taggedTableAggregateByPeriodAndTypeQuery.select(mainDataSourceAlias, column.getColumnName(),
					column.getAlias());
		}

		taggedTableAggregateByPeriodAndTypeQuery.addSelect(new SelectAggregate(SelectAggregate.Type.SUM,
				mainDataSourceAlias, taggedValueColumn.getColumnName(), taggedValueColumn.getAlias()));

		for (TagColumnSource item : orderedColumns.subList(0, 3)) {
			taggedTableAggregateByPeriodAndTypeQuery.groupBy(item.getColumnName());
		}

		Join taggedTableAggregateByPeriodAndTypeJoin = new Join(taggedTableAggregateByPeriodAndTypeQuery,
				"taggedTableAggregateByPeriodAndType", Join.Type.LEFT);
		Clause andClause = new AndClause();

		for (TagColumnSource item : orderedColumns.subList(0, 3)) {
			andClause.newConstraint("allPayeesPeriodsTypesCombinations", item.getAlias(), Constraint.Operator.Equals,
					"taggedTableAggregateByPeriodAndType", item.getAlias());
		}

		taggedTableAggregateByPeriodAndTypeJoin.addClause(andClause);
		mainQuery.joinWith(taggedTableAggregateByPeriodAndTypeJoin);
		topQuery.setQuery(mainQuery);
		return topQuery;
	}

	private void addTimeJoin(PulseSetting currentPlanSetting, String mainDataSourceAlias,
			TagTimeColumnSource taggedTimeColumn, QueryDefinition taggedTableAllPeriodsQuery) {
		Join timeTableJoin = new Join(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.TableName,
				Join.Type.INNER);
		timeTableJoin.newConstraint(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.Name,
				Constraint.Operator.Equals, mainDataSourceAlias, taggedTimeColumn.getColumnName());
		timeTableJoin.addConstraint(Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName,
				JdbcPulseDaoImpl.Time.Columns.TimeID, Constraint.Operator.Equals, currentPlanSetting.getTimeID()));
		timeTableJoin.addConstraint(
				Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.Level,
						Constraint.Operator.Equals, currentPlanSetting.getCalendarLevel()));
		if (currentPlanSetting.getCalendarStartDate() != null) {
			timeTableJoin.addConstraint(
					Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.Starting,
							Constraint.Operator.GreaterThanEquals, currentPlanSetting.getCalendarStartDate()));
		}

		if (currentPlanSetting.getCalendarEndDate() != null) {
			timeTableJoin.addConstraint(
					Constraint.newConstraint(JdbcPulseDaoImpl.Time.TableName, JdbcPulseDaoImpl.Time.Columns.Ending,
							Constraint.Operator.LessThanEquals, currentPlanSetting.getCalendarEndDate()));
		}

		taggedTableAllPeriodsQuery.joinWith(timeTableJoin);
	}

	private TopLevelQueryDefinition addPayeeTableJoin(TagMappedSchema tag, PulseSetting currentPlanSetting,
			QueryDefinition query, String mainDataSourceAlias, CompPlanInfo.CompPlanReportType reportType) {
		Variable iterator = new Variable("USER", SelectItem.Type.STRING, UserAccount.getCurrent().getPayeeId());
		QueryDefinition cteQuery = new QueryDefinition("Payee_");
		cteQuery.select(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.PayeeID);
		cteQuery.select(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.Name);
		if (reportType != CompPlanInfo.CompPlanReportType.SalesManagerOverview
				&& reportType != CompPlanInfo.CompPlanReportType.PerformanceReport) {
			cteQuery.newConstraint("Payee_", "PayeeID_", Constraint.Operator.Equals, iterator);
		} else {
			cteQuery.newConstraint("Payee_", "Parent_", Constraint.Operator.Equals, iterator);
		}

		QueryDefinition cteQuery2 = new QueryDefinition("Payee_");
		cteQuery2.select(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.PayeeID);
		cteQuery2.select(JdbcPulseDaoImpl.PayeeTable.TableName, JdbcPulseDaoImpl.PayeeTable.Columns.Name);
		Join childJoin = new Join("tblChild", Join.Type.INNER);
		childJoin.newConstraint("Payee_", "Parent_", Constraint.Operator.Equals, "tblChild", "PayeeID_");
		cteQuery2.joinWith(childJoin);
		cteQuery.union(cteQuery2);
		CommonTableExpression commonTableExpression = new CommonTableExpression("tblChild", cteQuery);
		Join payeeJoin = new Join("tblChild", Join.Type.INNER);
		payeeJoin.newConstraint(mainDataSourceAlias,
				tag.getTaggedColumns().get(CompPlanInfo.TagColumn.Payee).getColumnName(), Constraint.Operator.Equals,
				"tblChild", JdbcPulseDaoImpl.PayeeTable.Columns.PayeeID);
		query.joinWith(payeeJoin);
		ArrayList<CommonTableExpression> cteList = new ArrayList();
		cteList.add(commonTableExpression);
		return new TopLevelQueryDefinition(query, cteList, iterator);
	}

	private List<TagColumnSource> reorderColumnsRankingsReport(
			HashMap<CompPlanInfo.TagColumn, TagColumnSource> columns) {
		TagColumnSource[] resultList = new TagColumnSource[4];

		for (Map.Entry<CompPlanInfo.TagColumn, TagColumnSource> column : columns.entrySet()) {
			switch (column.getKey()) {
			case Payee:
				resultList[0] = column.getValue();
				break;
			case Time:
				resultList[1] = column.getValue();
				break;
			case EarningType:
			case CommissionType:
			case ActualsType:
			case QuotaType:
			case ClubType:
			case PerformanceType:
				resultList[2] = column.getValue();
				break;
			case Value:
			case Percentage:
				resultList[3] = column.getValue();
			}
		}

		return Arrays.asList(resultList);
	}

	@Override
	public boolean isViewablePlan(int planId) {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition idQuery = WorkflowQuery.getViewableObjectsQuery(user.getPayeeId(),
				WorkflowObject.Type.PULSE_PLAN);
		QueryBuilder qb = Database.getQueryBuilder();
		idQuery.getSelect().clear();
		idQuery.selectCount();
		idQuery.newConstraint("Pulse", "ID", Constraint.Operator.Equals, planId);
		return this.operations.queryForObject(qb.toSql(idQuery), Integer.class) > 0;
	}

	private static class PayeeTable {
		static String TableName = "Payee_";

		static class Columns {
			static String PayeeID = "PayeeID_";
			static String Name = "Name_";
			static String Email = "Email_";
		}
	}

	private static class PulseTable {
		static String TableName = "Pulse";

		static class Columns {
			static String ID = "ID";
			static String Name = "Name";
			static String WorkflowObjectID = "WorkflowObjectID";
		}
	}

	private static class PulseSettingsTable {
		static String TableName = "PulseSettings";

		static class Columns {
			static String ID = "ID";
			static String CompPlanID = "CompPlanID";
			static String CalendarLevel = "CalendarLevel";
			static String CalendarStartDate = "CalendarStartDate";
			static String CalendarEndDate = "CalendarEndDate";
			static String WorkflowGroup = "WorkflowGroup";
			static String CalendarID = "CalendarID";
		}
	}

	private static class PayeeImageUrlTable {
		static String TableName = "PayeeImageUrl";

		static class Columns {
			static String PayeeID = "PayeeID";
			static String ImageUrl = "ImageUrl";
		}
	}

	private static class Time {
		static String TableName = "Time_";

		static class Columns {
			static String TimeID = "TimeID_";
			static String Name = "Name_";
			static String Starting = "Starting_";
			static String Ending = "Ending_";
			static String Level = "Level_";
		}
	}
}
