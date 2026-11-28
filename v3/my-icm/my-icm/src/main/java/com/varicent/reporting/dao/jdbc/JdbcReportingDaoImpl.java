package com.varicent.reporting.dao.jdbc;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.io.StringReader;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.sql.DataTruncation;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.text.NumberFormat;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.sql.DataSource;
import javax.xml.stream.FactoryConfigurationError;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.transform.Templates;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import org.apache.commons.lang.StringUtils;
import org.jdom.Document;
import org.jdom.JDOMException;
import org.jdom.input.SAXBuilder;
import org.opensaml.xml.util.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.stereotype.Repository;
import org.springframework.util.Assert;

import com.varicent.BPM.dao.jdbc.BPMMapper;
import com.varicent.BPM.dao.jdbc.BPMQuery;
import com.varicent.BPM.domain.BPMTokenParameter;
import com.varicent.common.audit.dao.AuditDao;
import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.dataStore.DataStoreDao;
import com.varicent.common.history.dao.HistoryDao;
import com.varicent.common.port.dao.PortDao;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.CustomConstraint;
import com.varicent.common.query.domain.InsertDefinition;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.OrClause;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.query.domain.UpdateDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.query.sql.insert.InsertBuilder;
import com.varicent.common.query.sql.update.UpdateBuilder;
import com.varicent.common.reference.dao.ReferenceDao;
import com.varicent.common.reference.domain.Reference;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.common.tab.domain.LinkTabVerifier;
import com.varicent.common.time.dao.TimeDao;
import com.varicent.common.ui.dao.PickListDao;
import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.Constants;
import com.varicent.core.database.Database;
import com.varicent.core.database.portability.MicrosoftSqlSyntax;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.support.DataRow;
import com.varicent.core.database.support.RowMapperUtil;
import com.varicent.core.exceptions.BadReportParameterException;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.IllegalValueException;
import com.varicent.core.exceptions.InvalidWebReportException;
import com.varicent.core.exceptions.MissingReportParameterException;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.exceptions.ReportTooBigException;
import com.varicent.core.i18n.FusionMapStrings1;
import com.varicent.core.i18n.FusionMapStrings2;
import com.varicent.core.i18n.FusionMapStrings3;
import com.varicent.core.i18n.FusionMapStrings4;
import com.varicent.core.i18n.FusionMapStrings5;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.core.text.Format;
import com.varicent.core.text.Parse;
import com.varicent.customize.dao.CustomizeDao;
import com.varicent.customize.dao.jdbc.JdbcCustomizeDaoImpl;
import com.varicent.customize.domain.CustomType;
import com.varicent.customize.web.CustomizeValidator;
import com.varicent.reporting.dao.ReportingDao;
import com.varicent.reporting.dao.Expander.DataGridExpander;
import com.varicent.reporting.dao.Expander.PickListExpander;
import com.varicent.reporting.dao.Expander.TextControlExpander;
import com.varicent.reporting.domain.ColumnInfo;
import com.varicent.reporting.domain.DataGridColumn;
import com.varicent.reporting.domain.DataGridInfo;
import com.varicent.reporting.domain.DataGridMetaData;
import com.varicent.reporting.domain.DataGridPage;
import com.varicent.reporting.domain.DataTable;
import com.varicent.reporting.domain.Image;
import com.varicent.reporting.domain.PaginatedResponse;
import com.varicent.reporting.domain.PicklistDisplayOptions;
import com.varicent.reporting.domain.Rendering;
import com.varicent.reporting.domain.ReportData;
import com.varicent.reporting.domain.Scope;
import com.varicent.reporting.domain.WebReportName;
import com.varicent.reporting.domain.WebReportTableEdit;
import com.varicent.reporting.web.ReportingCommand;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.dao.WorkflowDao;
import com.varicent.workflow.dao.jdbc.WorkflowInquiryQuery;
import com.varicent.workflow.dao.jdbc.WorkflowQuery;
import com.varicent.workflow.domain.WorkflowObject;

@Repository("reportingDao")
public class JdbcReportingDaoImpl implements ReportingDao {
	private final Templates htmlTransform;
	private final String ActionTable = "WebReportAction";
	private final String ParameterTable = "WebReportParameter";
	private final String DataStoreActionTable = "DataStoreAction";
	private final String Order = "Order";
	private final String ReportId = "ReportId";
	private final String ActionXml = "ActionXml";
	private final String DataStoreID = "DataStoreID";
	private final String WebReportTableEdit = "WebReportTableEdit";
	private final int MAX_WILDCARD_RESULTS = 500;
	private String sourceNameWhenMissingKeyColumn = "";
	private final String BPM_PENDING_TABLE_PREFIX = "_BPMPending_";
	private final RowMapper<DataGridInputRule> ruleMapper = new RowMapper<DataGridInputRule>() {
		@Override
		public DataGridInputRule mapRow(ResultSet rs, int rowNumber) throws SQLException {
			int id = rs.getInt("RuleID");
			int reportId = rs.getInt("WebReportID");
			DataGridInputRule.Operator op = DataGridInputRule.Operator.toOperator(rs.getString("Operator"));
			DataGridInputRule.Type type = DataGridInputRule.Type.values()[rs.getInt("Type")];
			String value = rs.getString("Value");
			String tableName = rs.getString("Table");
			String columnName = rs.getString("Column");
			String datagrid = rs.getString("GridName");
			return new DataGridInputRule(id, reportId, tableName, columnName, op, type, value, datagrid);
		}
	};
	private final RowMapper<WebReportTableEdit> tableEditMapper = new RowMapper<WebReportTableEdit>() {
		@Override
		public WebReportTableEdit mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new WebReportTableEdit(rs.getInt("ReportId"), rs.getInt("EditID"), rs.getString("GridName"),
					rs.getString("Table"), rs.getString("Column"), rs.getBoolean("AllowRowEdit"));
		}
	};
	private final RowMapper<ActionHolder> actionOrderMapper = new RowMapper<ActionHolder>() {
		@Override
		public ActionHolder mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return JdbcReportingDaoImpl.this.new ActionHolder(rs.getString("ActionXml"), rs.getInt("Order"));
		}
	};
	private final RowMapper<WebReportName> webReportNameMapper = new RowMapper<WebReportName>() {
		@Override
		public WebReportName mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new WebReportName(rs.getInt("WebReportID"), rs.getString("Name"));
		}
	};
	private final RowMapper<String> payeeIDMapper = new RowMapper<String>() {
		@Override
		public String mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new String(rs.getString("PayeeID"));
		}
	};
	private final RowMapper<String> portReferenceMapper = new RowMapper<String>() {
		@Override
		public String mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new String(rs.getString("PortID"));
		}
	};
	private final RowMapper<Image> imageMapper = new RowMapper<Image>() {
		@Override
		public Image mapRow(ResultSet rs, int rowNumber) throws SQLException {
			return new Image(rs.getInt("WebReportID"), rs.getInt("ImageID"), rs.getBytes("Image"),
					rs.getString("ImageType"));
		}
	};
	private final DataSource ds;
	private final JdbcOperations operations;
	private final TimeDao timeDao;
	private final AuditDao auditDao;
	private final HistoryDao historyDao;
	private final PortDao portDao;
	private final DataStoreDao dataStoreDao;
	private final ConcurrencyDao concurrencyDao;
	private final SchemaDao schemaDao;
	private final PickListDao pickListDao;
	private final CustomizeDao customizeDao;
	private final ReferenceDao referenceDao;
	private final WorkflowDao workflowDao;
	private final Messages messages;
	private final FusionMapStrings1 fusion1;
	private final FusionMapStrings2 fusion2;
	private final FusionMapStrings3 fusion3;
	private final FusionMapStrings4 fusion4;
	private final FusionMapStrings5 fusion5;
	private final ReportInputValidator inputValidator;
	private List<String> bufferTables;

	@Autowired
	public JdbcReportingDaoImpl(DataSource ds, CustomizeDao customizeDao, TimeDao timeDao, AuditDao auditDao,
			ReferenceDao referenceDao, PortDao portDao, DataStoreDao dataStoreDao, ConcurrencyDao concurrencyDao,
			SchemaDao schemaDao, PickListDao pickListDao, HistoryDao historyDao, WorkflowDao workflowDao,
			Messages messages, ResourceLoader resourceLoader, ReportInputValidator validator, Messages allMessages,
			FusionMapStrings1 fusion1, FusionMapStrings2 fusion2, FusionMapStrings3 fusion3, FusionMapStrings4 fusion4,
			FusionMapStrings5 fusion5) {
		this.ds = ds;
		this.operations = Database.getOperations(ds);
		this.timeDao = timeDao;
		this.auditDao = auditDao;
		this.portDao = portDao;
		this.dataStoreDao = dataStoreDao;
		this.concurrencyDao = concurrencyDao;
		this.schemaDao = schemaDao;
		this.pickListDao = pickListDao;
		this.customizeDao = customizeDao;
		this.historyDao = historyDao;
		this.referenceDao = referenceDao;
		this.workflowDao = workflowDao;
		this.inputValidator = validator;
		this.messages = allMessages;
		this.fusion1 = fusion1;
		this.fusion2 = fusion2;
		this.fusion3 = fusion3;
		this.fusion4 = fusion4;
		this.fusion5 = fusion5;
		StreamSource xsltSource = null;

		try {
			InputStream inputStream = Thread.currentThread().getContextClassLoader()
					.getResourceAsStream("WebReportToHtml.xslt");
			xsltSource = new StreamSource(inputStream);
		} catch (Exception e) {
			try {
				Resource file = resourceLoader.getResource("/WEB-INF/classes/WebReportToHtml.xslt");
				xsltSource = new StreamSource(file.getFile());
			} catch (Exception var26) {
				throw new RuntimeException(e);
			}
		}

		try {
			TransformerFactory factory = TransformerFactory.newInstance();
			this.htmlTransform = factory.newTemplates(xsltSource);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	@Override
	public Image getImage(int reportId, int imageId) {
		QueryDefinition query = new QueryDefinition("WebReportImage");
		query.select("WebReportImage", "WebReportID");
		query.select("WebReportImage", "ImageID");
		query.select("WebReportImage", "Image");
		query.select("WebReportImage", "ImageType");
		query.newConstraint("WebReportImage", "WebReportID", Constraint.Operator.Equals, reportId);
		query.newConstraint("WebReportImage", "ImageID", Constraint.Operator.Equals, imageId);
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition workflowViewableReports = WorkflowQuery.getViewableObjectsQuery(user.getPayeeId(),
				WorkflowObject.Type.WEB_REPORT);
		QueryDefinition bpmActionableReports = BPMQuery.getActionableReportsQuery(user.getPayeeId());
		QueryDefinition bpmInitiableReports = BPMQuery.getInitializableReportsQuery(user.getPayeeId());
		workflowViewableReports.union(bpmActionableReports);
		workflowViewableReports.union(bpmInitiableReports);
		Join viewableReportsJoin = new Join(workflowViewableReports, "_viewableReports", Join.Type.INNER);
		viewableReportsJoin.newConstraint("WebReportImage", "WebReportID", Constraint.Operator.Equals,
				"_viewableReports", "WebReportID");
		query.joinWith(viewableReportsJoin);
		QueryBuilder qb = Database.getQueryBuilder();
		List<Image> result = this.operations.query(qb.toSql(query), this.imageMapper);
		return result.isEmpty() ? Image.empty() : (Image) result.get(0);
	}

	@Override
	public List<Image> getImages(int reportId) {
		QueryDefinition query = new QueryDefinition("WebReportImage");
		query.select("WebReportImage", "WebReportID");
		query.select("WebReportImage", "ImageID");
		query.select("WebReportImage", "Image");
		query.select("WebReportImage", "ImageType");
		query.newConstraint("WebReportImage", "WebReportID", Constraint.Operator.Equals, reportId);
		QueryBuilder qb = Database.getQueryBuilder();
		List<Image> result = this.operations.query(qb.toSql(query), this.imageMapper);
		return result;
	}

	@Override
	public List<WebReportName> getViewableReports() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition idQuery = WorkflowQuery.getViewableObjectsQuery(user.getPayeeId(),
				WorkflowObject.Type.WEB_REPORT);
		QueryDefinition webReportQuery = new QueryDefinition("WebReport");
		webReportQuery.select("WebReport", "WebReportID");
		webReportQuery.select("WebReport", "Name");
		webReportQuery.crossJoin(idQuery, "_viewableIDs");
		webReportQuery.newConstraint("WebReport", "WebReportID", Constraint.Operator.Equals, "_viewableIDs",
				"WebReportID");
		webReportQuery.newConstraint("WebReport", "DirectlyAccessible", Constraint.Operator.Equals, 1);
		webReportQuery.orderBy("WebReport", "Name");
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(webReportQuery), this.webReportNameMapper);
	}

	@Override
	public List<String> getAllPayeeID() {
		QueryDefinition webReportQuery = new QueryDefinition("Payee_");
		webReportQuery.select("Payee_", "PayeeID_");
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(webReportQuery), this.payeeIDMapper);
	}

	@Override
	public List<String> getPayeeIDReferencedPort() {
		QueryDefinition webReportQuery = new QueryDefinition("PortColumnReference");
		webReportQuery.select("PortColumnReference", "PortID");
		webReportQuery.newConstraint("PortColumnReference", "PortColumnName", Constraint.Operator.Equals, "Parent");
		webReportQuery.newConstraint("PortColumnReference", "ReferencedTable", Constraint.Operator.Equals, "Payee");
		webReportQuery.newConstraint("PortColumnReference", "ReferencedColumn", Constraint.Operator.Equals, "PayeeID");
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(webReportQuery), this.portReferenceMapper);
	}

	@Override
	public boolean isViewableReport(int reportId) {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition idQuery = WorkflowQuery.getViewableObjectsQuery(user.getPayeeId(),
				WorkflowObject.Type.WEB_REPORT);
		QueryBuilder qb = Database.getQueryBuilder();
		idQuery.getSelect().clear();
		idQuery.selectCount();
		idQuery.newConstraint("WebReport", "WebReportID", Constraint.Operator.Equals, reportId);
		return this.operations.queryForObject(qb.toSql(idQuery), Integer.class) > 0;
	}

	@Override
	public boolean isViewableReport(int reportId, String payeeId) {
		QueryDefinition idQuery = WorkflowQuery.getViewableObjectsQuery(payeeId, WorkflowObject.Type.WEB_REPORT);
		QueryBuilder qb = Database.getQueryBuilder();
		idQuery.getSelect().clear();
		idQuery.selectCount();
		idQuery.newConstraint("WebReport", "WebReportID", Constraint.Operator.Equals, reportId);
		return this.operations.queryForObject(qb.toSql(idQuery), Integer.class) > 0;
	}

	private String getRenderXml(int id) {
		QueryBuilder qb = Database.getQueryBuilder();
		QueryDefinition reportQuery = new QueryDefinition("WebReport");
		reportQuery.select("WebReport", "RenderXml");
		reportQuery.newConstraint("WebReport", "WebReportID", Constraint.Operator.Equals, id);
		List<String> result = this.operations.query(qb.toSql(reportQuery), RowMapperUtil.getStringMapper());
		Assert.state(result.size() == 1);
		String renderXml = result.get(0);
		QueryDefinition paramQuery = new QueryDefinition("WebReportParameter");
		this.getClass();
		paramQuery.newConstraint("WebReportParameter", "ReportId", Constraint.Operator.Equals, id);
		paramQuery.select("WebReportParameter", "ParameterXml");
		List<String> paramXml = this.operations.query(qb.toSql(paramQuery), RowMapperUtil.getStringMapper());
		if (paramXml.size() > 0) {
			String content = paramXml.get(0).trim();
			if (renderXml.contains("<Parameters>")) {
				renderXml = renderXml.replace("<Parameters>", "<Parameters>" + content);
			} else if (renderXml.contains("<Parameters />")) {
				renderXml = renderXml.replace("<Parameters />", "<Parameters>" + content + "</Parameters>");
			} else if (renderXml.contains("<Action/>")) {
				renderXml = renderXml.replace("<Parameters/>", "<Parameters>" + content + "</Parameters>");
			}
		}

		String actions = this.getReportActionsXml(id);
		if (actions != null && actions.length() > 0) {
			if (renderXml.contains("<Actions>")) {
				renderXml = renderXml.replace("<Actions>", "<Actions>" + actions);
			} else if (renderXml.contains("<Actions />")) {
				renderXml = renderXml.replace("<Actions />", "<Actions>" + actions + "</Actions>");
			} else if (renderXml.contains("<Action/>")) {
				renderXml = renderXml.replace("<Actions/>", "<Actions>" + actions + "</Actions>");
			}
		}

		return renderXml;
	}

	public String getReportActionsXml(int reportId) {
		return StringUtils.join(this.getReportActionsList(reportId).toArray());
	}

	public List<String> getReportActionsList(int reportId) {
		QueryBuilder qb = Database.getQueryBuilder();
		this.getClass();
		QueryDefinition actionsQuery = new QueryDefinition("WebReportAction");
		this.getClass();
		this.getClass();
		actionsQuery.select("WebReportAction", "ActionXml");
		this.getClass();
		this.getClass();
		actionsQuery.newConstraint("WebReportAction", "ReportId", Constraint.Operator.Equals, reportId);
		this.getClass();
		this.getClass();
		actionsQuery.orderBy("WebReportAction", "Order", false);
		return this.operations.query(qb.toSql(actionsQuery), RowMapperUtil.getStringMapper());
	}

	@Override
	public String getAction(int dataStoreID) {
		QueryBuilder qb = Database.getQueryBuilder();
		this.getClass();
		QueryDefinition dataStoreQuery = new QueryDefinition("DataStoreAction");
		this.getClass();
		this.getClass();
		dataStoreQuery.select("DataStoreAction", "ActionXml");
		this.getClass();
		this.getClass();
		dataStoreQuery.newConstraint("DataStoreAction", "DataStoreID", Constraint.Operator.Equals, dataStoreID);
		return (String) this.operations.queryForObject(qb.toSql(dataStoreQuery), String.class);
	}

	private boolean getAllowPDFExport(int id) {
		QueryBuilder qb = Database.getQueryBuilder();
		QueryDefinition reportQuery = new QueryDefinition("WebReport");
		reportQuery.select("WebReport", "AllowPDFExport");
		reportQuery.newConstraint("WebReport", "WebReportID", Constraint.Operator.Equals, id);
		List<Integer> result = this.operations.query(qb.toSql(reportQuery), RowMapperUtil.getIntegerMapper());
		return result.get(0) > 0;
	}

	@Override
	public ReportData getReportDataItemBySourceName(int reportId, String sourceName, String userID) throws Exception {
		try {
			List<String> actionList = this.getReportActionsList(reportId);
			Scope scope = new Scope(reportId);
			ExpandedXml.addSystemSources(scope, this.timeDao, this, 0, userID);
			XMLInputFactory factory = XMLInputFactory.newInstance();

			for (String action : actionList) {
				XMLStreamReader streamReader = factory.createXMLStreamReader(new StringReader(action));
				if (ExpandedXml.populateScopeBySourceName(scope, streamReader, this.ds, this.schemaDao,
						this.concurrencyDao, this, this.portDao, this.dataStoreDao, sourceName)) {
					break;
				}
			}

			ReportData reportData = new ReportData();

			for (String key : scope.getObjectNames()) {
				Scope.Type type = scope.getParameterType(key);
				switch (type) {
				case DECIMAL:
					reportData.data.put(key, scope.getDecimal(key));
					break;
				case DATE:
					reportData.data.put(key, scope.getDateTime(key));
					break;
				case STRING:
					reportData.data.put(key, scope.getString(key));
				}
			}

			return reportData;
		} catch (Exception e) {
			this.tryHandleBigReport(e);
			throw e;
		}
	}

	private boolean isInquiryEnabledForReport(int reportId) {
		QueryDefinition query = WorkflowInquiryQuery.getEnabledQuery(Integer.toString(reportId),
				WorkflowObject.Type.WEB_REPORT);
		Join objectJoin = null;
		Join workflowAssignmentJoin = new Join("WorkflowAssignment", Join.Type.INNER);
		objectJoin = new Join("WebReport", Join.Type.INNER);
		objectJoin.newConstraint("WebReport", "WebReportID", Constraint.Operator.Equals, "WorkflowDisputeCutoff",
				"ObjectID");
		workflowAssignmentJoin.newConstraint("WorkflowAssignment", "WorkflowObjectID", Constraint.Operator.Equals,
				"WebReport", "WorkflowObjectID");
		query.joinWith(objectJoin);
		query.joinWith(workflowAssignmentJoin);
		query.newConstraint("WorkflowDisputeCutoff", "WorkflowTreeID", Constraint.Operator.Equals, "WorkflowAssignment",
				"InquiryTreeID");
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) == 0;
	}

	@Override
	public Rendering getRenderingReport(int reportId, Map<String, Object> params,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap, HashMap<String, Boolean> isViewableMap,
			HashMap<String, Boolean> isEditableMap, int bpmFormID, ReportingCommand cmd, int tokenID,
			Boolean retrieveBPMParameters, Boolean enablePendingWorkflow)
			throws XMLStreamException, MissingReportParameterException, BadReportParameterException,
			InvalidWebReportException, ReportTooBigException, Exception {
		try {
			List<String> authorizedPayeeIds = this.getAuthorizedPayeeIds(reportId);
			Message errorMsg = null;
			HashMap<String, List<RowFormInsert>> tableInsertListMap = new HashMap();
			HashMap<String, List<DataFieldEdit>> tableEditListMap = new HashMap();
			errorMsg = this.checkInputRows(params, tableInsertListMap, reportId);
			boolean isError = errorMsg != null;
			if (!isError) {
				errorMsg = this.checkDataEdits(params, tableEditListMap, reportId);
				isError = errorMsg != null;
			}

			for (String key : new HashSet<>(params.keySet())) {
				if (key.startsWith("DE_") || key.startsWith("Edited_DE_")) {
					params.remove(key);
				}

				if (key.startsWith("Edited_IR_") || key.startsWith("IR_")) {
					params.remove(key);
				}
			}

			if (!isError) {
				errorMsg = this.applyDataInsertEdits(reportId, tableInsertListMap, tableEditListMap,
						enablePendingWorkflow, bpmFormID);
				if (errorMsg == null) {
					errorMsg = this.applyWebReportSignatureInserts(reportId, params);
				}

				isError = errorMsg != null;
			}

			ExpandedXml reader = new ExpandedXml(new StringReader(this.getRenderXml(reportId)), reportId, params,
					visibleTabIdWorkflowObjectIdMap, this.ds, this.customizeDao, this.timeDao, this.portDao, this,
					this.workflowDao, this.dataStoreDao, this.schemaDao, this.pickListDao, this.concurrencyDao,
					authorizedPayeeIds, false, false, isError, tableInsertListMap, tableEditListMap, isViewableMap,
					isEditableMap, bpmFormID, cmd, this.messages, this.fusion1, this.fusion2, this.fusion3,
					this.fusion4, this.fusion5, tokenID, retrieveBPMParameters, enablePendingWorkflow, false, false,
					this.isInquiryEnabledForReport(reportId));
			if (!isError) {
				errorMsg = reader.getErrorMessage();
				isError = errorMsg != null;
			}

			if (!isError && tokenID > 0) {
				this.insertBPMParameters(tokenID, reader.getScope());
			}

			Transformer trans = this.htmlTransform.newTransformer();
			trans.setParameter("concertMode", cmd.getConcertMode());
			trans.setOutputProperty("omit-xml-declaration", "yes");
			trans.setOutputProperty("method", "html");
			trans.setOutputProperty("indent", "no");
			StreamSource source = new StreamSource(reader);
			StringWriter sw = new StringWriter();
			StreamResult result = new StreamResult(sw);
			trans.transform(source, result);
			String generatedHtml = sw.toString();
			String styles = reader.getStyles();
			String backgroundImageStyle = this.getBackgroundImageStyle(reportId);
			String javascript = reader.getJavascript();
			if (isError && !StringUtils.isEmpty(this.sourceNameWhenMissingKeyColumn)) {
				HashMap<String, Map<String, String>> columnNameDisplayNameSourceMapping = reader
						.getColumnNameDisplayNameMapping();
				if (columnNameDisplayNameSourceMapping != null) {
					Object[] errorMsgParams = errorMsg.getParams();
					String columnDisplayName = (String) errorMsgParams[0];
					Map<String, String> columnNameDisplayNameMapping = columnNameDisplayNameSourceMapping
							.get(this.sourceNameWhenMissingKeyColumn);
					if (columnNameDisplayNameMapping != null) {
						String displayName = columnNameDisplayNameMapping.get(errorMsgParams[0]);
						if (displayName != null) {
							columnDisplayName = displayName;
						}
					}

					errorMsg = new Message(false, Messages.Key.WEBREPORT_ERROR_KEYCOLUMN_MISSING,
							new Object[] { columnDisplayName, errorMsgParams[1] });
				}
			}

			if (backgroundImageStyle != null) {
				styles = backgroundImageStyle + styles;
			}

			return new Rendering(styles, generatedHtml, javascript, this.getAllowPDFExport(reportId), errorMsg, params);
		} catch (TransformerConfigurationException e) {
			throw new RuntimeException(e);
		} catch (Exception e) {
			this.tryHandleBigReport(e);
			throw e;
		}
	}

	private void insertBPMParameters(int tokenID, Scope scope) throws IllegalValueException, ReportOverLimitException {
		String tableName = "BPMPreviousParameter";
		List<ColumnDefinition> columnDefinitions = this.schemaDao.getColumns(tableName);

		for (String parameter : scope.getObjectNames()) {
			if (tokenID > 0 && !ExpandedXml.isReservedName(parameter)) {
				if (!this.BPMParameterInitiated(tableName, tokenID, parameter)) {
					List<String> columns = new ArrayList();

					for (int i = 0; i < columnDefinitions.size(); ++i) {
						columns.add(columnDefinitions.get(i).getName());
					}

					InsertDefinition id = new InsertDefinition(tableName, columns);
					this.addInsertVal(id, tableName, this.getDefinition(columnDefinitions, "TokenId"), tokenID);
					id.addValue(parameter);
					this.addInsertVal(id, tableName, this.getDefinition(columnDefinitions, "ParamType"),
							scope.getType(parameter).toString().toUpperCase());
					Object scopeObject = scope.getObject(parameter);
					Scope.Type type = scope.getType(parameter);
					if (type.equals(Scope.Type.DATE)) {
						this.addInsertVal(id, tableName, this.getDefinition(columnDefinitions, "Value"),
								scopeObject == null ? Format.asISODate(Constants.MIN_DATE)
										: Format.asISODate(scope.getDateTime(parameter)));
					} else if (type.equals(Scope.Type.STRING)) {
						this.addInsertVal(id, tableName, this.getDefinition(columnDefinitions, "Value"),
								scopeObject == null ? "" : scopeObject.toString());
					} else {
						if (!type.equals(Scope.Type.DECIMAL)) {
							continue;
						}

						this.addInsertVal(id, tableName, this.getDefinition(columnDefinitions, "Value"),
								scopeObject == null ? "" : ((BigDecimal) scopeObject).toPlainString());
					}

					InsertBuilder ib = Database.getInsertBuilder();
					this.operations.update(ib.toSql(id));
				} else {
					UpdateDefinition ud = new UpdateDefinition(tableName);
					ud.newConstraint(tableName, "TokenId", Constraint.Operator.Equals, tokenID);
					ud.newConstraint(tableName, "ParamName", Constraint.Operator.Equals, parameter);
					Object scopeObject = scope.getObject(parameter);
					if (scope.getType(parameter).equals(Scope.Type.DATE)) {
						ud.set("Value", scopeObject == null ? Format.asISODate(Constants.MIN_DATE)
								: Format.asISODate(scope.getDateTime(parameter)));
					} else if (scope.getType(parameter).equals(Scope.Type.DECIMAL)) {
						ud.set("Value", scopeObject == null ? "" : ((BigDecimal) scopeObject).toPlainString());
					} else {
						ud.set("Value", scopeObject == null ? "" : scopeObject.toString());
					}

					UpdateBuilder ub = Database.getUpdateBuilder();
					this.operations.update(ub.toSql(ud));
				}
			}
		}

	}

	@Override
	public boolean BPMParameterInitiated(String tableName, int tokenID, String paramName) {
		QueryDefinition qd = new QueryDefinition(tableName);
		qd.selectCount();
		qd.newConstraint(tableName, "TokenId", Constraint.Operator.Equals, tokenID);
		qd.newConstraint(tableName, "ParamName", Constraint.Operator.Equals, paramName);
		QueryBuilder qb = Database.getQueryBuilder();
		String querySQL = qb.toSql(qd);
		querySQL = querySQL.substring(0, querySQL.indexOf(93) + 1) + " WITH (HOLDLOCK, TABLOCKX)"
				+ querySQL.substring(querySQL.indexOf(93) + 1);
		return this.operations.queryForObject(querySQL, Integer.class) > 0;
	}

	@Override
	public BPMTokenParameter[] getTokenParameters(int tokenID) {
		QueryBuilder qb = Database.getQueryBuilder();
		QueryDefinition query = new QueryDefinition("BPMPreviousParameter");
		query.newConstraint("BPMPreviousParameter", "TokenId", Constraint.Operator.Equals, tokenID);
		query.select("BPMPreviousParameter", "TokenId");
		query.select("BPMPreviousParameter", "ParamName");
		query.select("BPMPreviousParameter", "ParamType");
		query.select("BPMPreviousParameter", "Value");
		List<BPMTokenParameter> parameters = this.operations.query(qb.toSql(query),
				BPMMapper.GetTokenParameterMapper());
		return (BPMTokenParameter[]) parameters.toArray(new BPMTokenParameter[0]);
	}

	QueryDefinition getValidationRuleQuery(int reportId) {
		String tableName = "WebReportInputRule";
		String editTable = "WebReportTableEdit";
		QueryDefinition rulesQuery = new QueryDefinition(tableName);
		rulesQuery.select(tableName, "RuleID");
		rulesQuery.select(tableName, "WebReportID");
		rulesQuery.select(tableName, "EditID");
		rulesQuery.select(tableName, "Operator");
		rulesQuery.select(tableName, "Type");
		rulesQuery.select(tableName, "Value");
		rulesQuery.select(editTable, "GridName");
		rulesQuery.select(editTable, "Table");
		rulesQuery.select(editTable, "Column");
		Join webReportTableEditJoin = new Join(editTable, Join.Type.INNER);
		webReportTableEditJoin.newConstraint(tableName, "EditID", Constraint.Operator.Equals, editTable, "EditID");
		rulesQuery.joinWith(webReportTableEditJoin);
		rulesQuery.newConstraint(tableName, "WebReportID", Constraint.Operator.Equals, reportId);
		return rulesQuery;
	}

	@Override
	public List<DataGridInputRule> getValidationRules(int reportId) {
		QueryDefinition rulesQuery = this.getValidationRuleQuery(reportId);
		QueryBuilder qb = Database.getQueryBuilder();
		List<DataGridInputRule> result = this.operations.query(qb.toSql(rulesQuery), this.ruleMapper);
		return result;
	}

	boolean IsKey(List<ColumnDefinition> keyColumns, String column) {
		for (ColumnDefinition c : keyColumns) {
			if (c.getName().equals(column)) {
				return true;
			}
		}

		return false;
	}

	public Message checkDataEdits(Map<String, Object> params, HashMap<String, List<DataFieldEdit>> tableEditListMap,
			int reportId) {
		HashSet<String> entries = new HashSet();

		for (Map.Entry<String, Object> kvp : params.entrySet()) {
			if (kvp.getKey().startsWith("Edited_DE_")) {
				entries.add(kvp.getKey());
			}
		}

		HashMap<Integer, WebReportTableEdit> tableEditMap = this.getTableEditMap(reportId);

		for (String rawName : entries) {
			String noPrefix = rawName.substring("Edited_DE_".length());
			int editId = Integer.parseInt(noPrefix.substring(0, noPrefix.indexOf("_")));
			noPrefix = noPrefix.substring(noPrefix.indexOf("_") + 1);
			int dgId = Integer.parseInt(noPrefix.substring(0, noPrefix.indexOf("_")));
			String hash = noPrefix.substring(noPrefix.indexOf("_") + 1);
			if (!tableEditMap.containsKey(editId) || !tableEditMap.get(editId).getAllowRowEdit()) {
				return new Message(false, Messages.Key.WEBREPORT_ERROR_CONCURRENCY, new Object[0]);
			}

			WebReportTableEdit tableEdit = tableEditMap.get(editId);
			String table = tableEdit.getTable();
			String dataGrid = tableEdit.getDataGrid();
			String column = tableEdit.getColumn();
			if (!tableEditListMap.containsKey(table)) {
				tableEditListMap.put(table, new ArrayList());
			}

			tableEditListMap.get(table)
					.add(new DataFieldEdit(dataGrid, hash, table, column, params.get(rawName).toString(), dgId));
		}

		return null;
	}

	@Override
	public HashMap<Integer, WebReportTableEdit> getTableEditMap(int reportId) {
		QueryDefinition query = new QueryDefinition("WebReportTableEdit");
		query.selectAll();
		query.newConstraint("WebReportTableEdit", "ReportId", Constraint.Operator.Equals, reportId);
		QueryBuilder qb = Database.getQueryBuilder();
		List<WebReportTableEdit> edits = this.operations.query(qb.toSql(query), this.tableEditMapper);
		HashMap<Integer, WebReportTableEdit> map = new HashMap();

		for (WebReportTableEdit edit : edits) {
			map.put(edit.getEditId(), edit);
		}

		return map;
	}

	public Message checkInputRows(Map<String, Object> params, HashMap<String, List<RowFormInsert>> tableInsertMap,
			int reportId) {
		Message errorMsg = null;
		this.sourceNameWhenMissingKeyColumn = "";
		HashSet<String> entries = new HashSet();

		for (Map.Entry<String, Object> kvp : params.entrySet()) {
			if (kvp.getKey().startsWith("IR_") || kvp.getKey().startsWith("Edited_IR_")) {
				entries.add(kvp.getKey());
			}
		}

		HashMap<String, WebReportTableEdit> gridsToIgnore = new HashMap();
		HashMap<String, Boolean> gridEditedMap = new HashMap();
		HashMap<Integer, WebReportTableEdit> tableEditMap = this.getTableEditMap(reportId);

		for (String rawName : entries) {
			boolean isEdited = false;
			int editId;
			if (rawName.startsWith("IR_")) {
				editId = Integer.parseInt(rawName.substring("IR_".length()));
			} else {
				editId = Integer.parseInt(rawName.substring("Edited_IR_".length()));
				isEdited = true;
			}

			if (!tableEditMap.containsKey(editId)) {
				return new Message(false, Messages.Key.WEBREPORT_ERROR_CONCURRENCY, new Object[0]);
			}

			WebReportTableEdit tableEdit = tableEditMap.get(editId);
			if (gridEditedMap.containsKey(tableEdit.getDataGrid())) {
				gridEditedMap.put(tableEdit.getDataGrid(), gridEditedMap.get(tableEdit.getDataGrid()) || isEdited);
			} else {
				gridEditedMap.put(tableEdit.getDataGrid(), isEdited);
			}

			if (this.IsKey(this.schemaDao.getKeyColumns(tableEdit.getTable()), tableEdit.getColumn())
					&& (params.get(rawName) == null || params.get(rawName).toString().length() == 0)
					&& (!gridsToIgnore.containsKey(tableEdit.getDataGrid())
							|| tableEdit.getEditId() < gridsToIgnore.get(tableEdit.getDataGrid()).getEditId())) {
				gridsToIgnore.put(tableEdit.getDataGrid(), tableEdit);
			}
		}

		for (String rawName : entries) {
			boolean isEdited = false;
			int editId;
			if (rawName.startsWith("IR_")) {
				editId = Integer.parseInt(rawName.substring("IR_".length()));
			} else {
				editId = Integer.parseInt(rawName.substring("Edited_IR_".length()));
				isEdited = true;
			}

			WebReportTableEdit tableEdit = tableEditMap.get(editId);
			if (gridEditedMap.get(tableEdit.getDataGrid())) {
				if (errorMsg == null && gridsToIgnore.containsKey(tableEdit.getDataGrid())) {
					errorMsg = new Message(false, Messages.Key.WEBREPORT_ERROR_KEYCOLUMN_MISSING, new Object[] {
							gridsToIgnore.get(tableEdit.getDataGrid()).getColumn(), tableEdit.getTable() });
					this.sourceNameWhenMissingKeyColumn = tableEdit.getDataGrid();
				}

				if (!tableInsertMap.containsKey(tableEdit.getTable())) {
					tableInsertMap.put(tableEdit.getTable(), new ArrayList());
				}

				tableInsertMap.get(tableEdit.getTable()).add(new RowFormInsert(tableEdit.getDataGrid(),
						tableEdit.getColumn(), tableEdit.getTable(), params.get(rawName), isEdited));
			}
		}

		return errorMsg;
	}

	ColumnDefinition getDefinition(List<ColumnDefinition> definitions, String column) {
		for (ColumnDefinition def : definitions) {
			if (def.getName().equals(column)) {
				return def;
			}
		}

		return null;
	}

	RowFormInsert getInsert(List<RowFormInsert> inserts, String column) {
		for (RowFormInsert i : inserts) {
			if (i.getColumn().equals(column)) {
				return i;
			}
		}

		return null;
	}

	@Override
	public int getEditId(String gridName, String table, String column, int reportId) {
		String editTable = "WebReportTableEdit";
		QueryDefinition query = new QueryDefinition(editTable);
		query.newConstraint(editTable, "ReportId", Constraint.Operator.Equals, reportId);
		query.newConstraint(editTable, "Table", Constraint.Operator.Equals, table);
		query.newConstraint(editTable, "Column", Constraint.Operator.Equals, column);
		query.newConstraint(editTable, "GridName", Constraint.Operator.Equals, gridName);
		QueryBuilder qb = Database.getQueryBuilder();
		query.select(editTable, "EditID");
		List<Integer> result = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
		Assert.state(result.size() == 1);
		return result.get(0);
	}

	private Message rowExistsInBufferOrActualTable(List<ColumnDefinition> columnDefinitions,
			List<RowFormInsert> inserts, String table) {
		QueryDefinition bufferqd = new QueryDefinition("_WRDE_" + table);
		bufferqd.selectCount();
		QueryDefinition qd = new QueryDefinition(table);
		qd.selectCount();
		Locale locale = LocaleContextHolder.getLocale();

		for (ColumnDefinition colDef : columnDefinitions) {
			if (this.getInsert(inserts, colDef.getName()) != null) {
				Object insertedObject = this.getInsert(inserts, colDef.getName()).getValue();
				String colName = colDef.getName();
				if (colDef.isKey()) {
					Object upperCaseKeyColValue;
					if (insertedObject == null) {
						upperCaseKeyColValue = "";
					} else if (colDef.isDateTime()) {
						upperCaseKeyColValue = Parse.date((String) insertedObject);
					} else if (isNumeric((String) insertedObject, locale)) {
						upperCaseKeyColValue = Double.toString(this.getNumericValue((String) insertedObject, locale));
					} else {
						upperCaseKeyColValue = ((String) insertedObject).toUpperCase();
					}

					bufferqd.newConstraint("_WRDE_" + table, colName, Constraint.Operator.Equals, upperCaseKeyColValue);
					qd.newConstraint(table, colName, Constraint.Operator.Equals, upperCaseKeyColValue);
				}
			}
		}

		if (this.operations.queryForInt(bufferqd.toSql()) <= 0 && this.operations.queryForInt(qd.toSql()) <= 0) {
			return null;
		} else {
			return new Message(false, Messages.Key.WEBREPORT_ERROR_DUPLICATEKEY, new Object[0]);
		}
	}

	public static boolean isNumeric(String str, Locale locale) {
		try {
			NumberFormat nf = NumberFormat.getInstance(locale);
			nf.parse(str);
			return true;
		} catch (NumberFormatException var4) {
			return false;
		} catch (ParseException var5) {
			return false;
		}
	}

	public double getNumericValue(String str, Locale locale) {
		try {
			NumberFormat nf = NumberFormat.getInstance(locale);
			Number value = nf.parse(str);
			return value.doubleValue();
		} catch (NumberFormatException var5) {
			return Double.NaN;
		} catch (ParseException var6) {
			return Double.NaN;
		}
	}

	private Message applyWebReportSignatureInserts(int reportId, Map<String, Object> params)
			throws DataSubmitException {
		ArrayList<String> signatureIDs = (ArrayList) params.get("SIGNATURE_IDS");
		if (signatureIDs == null) {
			return null;
		} else {
			InsertBuilder ib = Database.getInsertBuilder();
			List<InsertDefinition> ids = new ArrayList();
			String table = "LogWebReportSignature";

			for (String signatureId : signatureIDs) {
				Object statusValue = params.get("SIG_STATUS_" + signatureId);
				int status = statusValue == null ? 0 : Integer.parseInt(statusValue.toString());
				InsertDefinition id = new InsertDefinition(table);
				id.addValue(reportId);
				id.addValue(signatureId);
				id.addValue(UserAccount.getCurrent().getPayeeId());
				id.addValue(status);
				id.addSystemDateTime();
				ids.add(id);
			}

			for (InsertDefinition id : ids) {
				try {
					this.operations.update(ib.toSql(id));
				} catch (DataIntegrityViolationException e) {
					Message errorMsg = HandleDataExceptions(e);
					return errorMsg;
				}
			}

			return null;
		}
	}

	private Message applyDataInsertEdits(int reportId, HashMap<String, List<RowFormInsert>> insertValues,
			HashMap<String, List<DataFieldEdit>> dataEdits, boolean enablePendingWorkflow, int bpmFormID)
			throws IllegalValueException, DataSubmitException, ReportOverLimitException, DatabaseConcurrencyException {
		HashMap<String, HashMap<String, ArrayList<RowFormInsert>>> tableDataMap = new HashMap();
		HashMap<String, HashMap<String, ArrayList<String>>> tableColMap = new HashMap();
		this.organizeIncomingEditInserts(insertValues, tableDataMap, tableColMap);
		Message errorMsg = this.validateInsertEdits(tableDataMap, dataEdits, enablePendingWorkflow);
		if (errorMsg != null) {
			return errorMsg;
		} else {
			List<InsertDefinition> ids = new ArrayList();
			List<UpdateDefinition> uds = new ArrayList();
			boolean globalLocked = this.concurrencyDao.isGlobalLocked();
			errorMsg = this.generateInserts(reportId, dataEdits, tableDataMap, tableColMap, errorMsg, ids, globalLocked,
					enablePendingWorkflow, bpmFormID);
			if (errorMsg != null) {
				return errorMsg;
			} else {
				for (String table : dataEdits.keySet()) {
					Map<String, List<DataFieldEdit>> hashToEditsMap = new HashMap();
					List<DataFieldEdit> edits = dataEdits.get(table);
					List<ColumnDefinition> keyColumns = this.schemaDao.getKeyColumns(table);
					List<ColumnDefinition> allColumns = this.schemaDao.getColumns(table);

					for (DataFieldEdit edit : edits) {
						if (!hashToEditsMap.containsKey(edit.getEncodedHashByte())) {
							hashToEditsMap.put(edit.getEncodedHashByte(), new ArrayList());
						}

						hashToEditsMap.get(edit.getEncodedHashByte()).add(edit);
					}

					try {
						this.inputValidator.validateEdits(dataEdits.get(table));
					} catch (DataSubmitException e) {
						return e.getMessageObject();
					}

					try {
						DataTable baseTable = this.getTableWithEncodedHash(table, allColumns, hashToEditsMap,
								enablePendingWorkflow, bpmFormID);
						if (this.inputValidator.createsCycle(table, allColumns, globalLocked, baseTable, hashToEditsMap,
								this.operations)) {
							return new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CYCLE_CREATED, new Object[0]);
						}

						if (baseTable.getRows().size() != hashToEditsMap.size()) {
							return new Message(Messages.Key.WEBREPORT_ERROR_CONCURRENCY, new Object[0]);
						}

						int size = baseTable.getColumns().size();

						for (DataRow row : baseTable.getRows()) {
							String hashString = Base64.encodeBytes((byte[]) row.getObject(size - 1));
							if (hashToEditsMap.containsKey(hashString)) {
								List<DataFieldEdit> rowEdits = hashToEditsMap.get(hashString);
								int acceptedGridID = Integer.MAX_VALUE;
								List<DataFieldEdit> columnsToEdit = new ArrayList();
								HashSet<String> columnNames = new HashSet();

								for (DataFieldEdit edit : rowEdits) {
									if (edit.getGridId() < acceptedGridID) {
										columnsToEdit = new ArrayList();
										columnNames = new HashSet();
										acceptedGridID = edit.getGridId();
									} else if (edit.getGridId() > acceptedGridID) {
										continue;
									}

									String column = edit.getColumn();
									if (columnNames.contains(column)) {
										throw new DatabaseConcurrencyException(new Message(
												Messages.Key.CONCURRENCY_ERROR_DATAINTEGRITY, new Object[0]));
									}

									columnNames.add(column);
									columnsToEdit.add(edit);
									if (this.timeDao.isLockedRow(table, row.getObjects(), this.schemaDao)) {
										throw new DataSubmitException(
												new Message(Messages.Key.ERROR_SUBMIT_LOCKED_ROW, new Object[0]));
									}
								}

								if (enablePendingWorkflow) {
									this.insertIntoBPMPendingTable(columnsToEdit, reportId, allColumns, table, row, ids,
											uds, bpmFormID);
								} else if (globalLocked) {
									this.handleGlobalActionUpdate(columnsToEdit, reportId, allColumns, table, row, ids,
											uds);
								} else {
									UpdateDefinition update = new UpdateDefinition(table);

									for (DataFieldEdit edit : rowEdits) {
										if (rowEdits.size() <= 1 || edit.getGridId() == acceptedGridID) {
											String column = edit.getColumn();
											boolean isNullable = this.isColumnNullable(allColumns, column);
											if (isNullable && edit.getNewValue().isEmpty()) {
												update.setNull(column);
											} else if (baseTable.getColumn(column).isDateTime()) {
												update.set(column, Parse.date(edit.getNewValue()));
											} else if (baseTable.getColumn(column).isNumeric()) {
												update.set(column, Literal.Type.DECIMAL,
														Parse.parseDecimal(edit.getNewValue(), false));
											} else {
												update.set(column, edit.getNewValue());
											}
										}
									}

									for (ColumnDefinition key : keyColumns) {
										String keyColumn = key.getName();
										int index = baseTable.getColumnIndex(keyColumn);
										if (baseTable.getColumn(keyColumn).isDateTime()) {
											update.newConstraint(table, keyColumn, Constraint.Operator.Equals,
													Parse.date(row.getValue(index)));
										} else if (baseTable.getColumn(keyColumn).isNumeric()) {
											update.newConstraint(table, keyColumn, Constraint.Operator.Equals,
													Parse.parseDecimal(row.getValue(index), false));
										} else {
											update.newConstraint(table, keyColumn, Constraint.Operator.Equals,
													row.getValue(index));
										}
									}

									uds.add(update);
								}
							}
						}
					} catch (DataIntegrityViolationException e) {
						return HandleDataExceptions(e);
					} catch (DataSubmitException ex) {
						return new Message(ex.getMessageObject().getKey(), ex.getMessageObject().getParams());
					}
				}

				return this.runInsertsAndUpdatesInSingleRevisionBlock(ids, uds, new int[] { reportId }, globalLocked);
			}
		}
	}

	@Override
	public Message runInsertsAndUpdatesInSingleRevisionBlock(List<InsertDefinition> ids, List<UpdateDefinition> uds,
			int[] reportIds, boolean globalLocked) throws DataSubmitException {
		Message errorMsg = null;
		InsertBuilder ib = Database.getInsertBuilder();
		UpdateBuilder ub = Database.getUpdateBuilder();
		List<String> reportNameList = new ArrayList();

		for (int reportId : reportIds) {
			reportNameList.add(this.getReportName(reportId));
		}

		String reportNames = Arrays.toString(reportNameList.toArray());

		try {
			this.historyDao.beginRevision();

			for (UpdateDefinition ud : uds) {
				try {
					if (this.operations.update(ub.toSql(ud)) > 0) {
						this.historyDao.assignRevision();
						if (!globalLocked) {
							this.auditDao.logRevision(new Message(Messages.Key.MODULE_REPORTING, new Object[0]),
									new Message(Messages.Key.EVENT_EDIT_UPDATE_SUBMIT, new Object[0]),
									new Message(Messages.Key.EVENT_WEBREPORT_UPDATE_SUBMIT_MESSAGE,
											new Object[] { reportNames, ud.getValueString(),
													UserAccount.getCurrent().GetFormattedUserName() }));
						}
					}
				} catch (DataIntegrityViolationException e) {
					errorMsg = HandleDataExceptions(e);
					Message var13 = errorMsg;
					return var13;
				}
			}

			for (InsertDefinition id : ids) {
				try {
					if (this.operations.update(ib.toSql(id)) > 0 && !globalLocked) {
						this.historyDao.assignRevision();
						this.auditDao.logRevision(new Message(Messages.Key.MODULE_REPORTING, new Object[0]),
								new Message(Messages.Key.EVENT_EDIT_SUBMIT, new Object[0]),
								new Message(Messages.Key.EVENT_WEBREPORT_INSERT_SUBMIT_MESSAGE,
										new Object[] { reportNames, id.getValueString(),
												UserAccount.getCurrent().GetFormattedUserName() }));
					}
				} catch (DataIntegrityViolationException e) {
					errorMsg = HandleDataExceptions(e);
					Message var28 = errorMsg;
					return var28;
				}
			}

			return errorMsg;
		} finally {
			this.historyDao.endRevision();
		}
	}

	private Message generateInserts(int reportId, HashMap<String, List<DataFieldEdit>> dataEdits,
			HashMap<String, HashMap<String, ArrayList<RowFormInsert>>> tableDataMap,
			HashMap<String, HashMap<String, ArrayList<String>>> tableColMap, Message errorMsg,
			List<InsertDefinition> ids, boolean globalLocked, boolean enablePendingWorkflow, int bpmFormID) {
		if (enablePendingWorkflow) {
			for (String table : tableDataMap.keySet()) {
				for (String grid : ((HashMap<String, ?>) tableDataMap.get(table)).keySet()) {
					List<ColumnDefinition> columnDefinitions = this.schemaDao.getColumns(table);
					InsertDefinition id = this.getBPMBaseInsertDefinition("_BPMPending_" + table, columnDefinitions);
					id.addValue(bpmFormID);
					id.addValue(BaseBufferMerger.Action.Insert.getValue());
					id.addSystemDateTime();
					id.addValue(0);

					for (ColumnDefinition r : columnDefinitions) {
						RowFormInsert insert = this.getInsert(tableDataMap.get(table).get(grid), r.getName());

						try {
							this.addInsertVal(id, table, r, insert == null ? "" : insert.getValue(),
									this.capitalizeStringKeys(table, r));
						} catch (IllegalValueException var27) {
							CustomType type = JdbcCustomizeDaoImpl.getColumnCustomType(r, this.operations);
							if (insert != null && insert.getValue() != null) {
								return CustomizeValidator.getErrorMessage(type, false, insert.getValue().toString(),
										insert.getColumn(), insert.getTable());
							}

							return CustomizeValidator.getErrorMessage(type, false, (String) null, insert.getColumn(),
									insert.getTable());
						}
					}

					ids.add(id);
				}
			}
		} else if (!globalLocked) {
			for (String table : tableDataMap.keySet()) {
				List<ColumnDefinition> columnDefinitions = this.schemaDao.getColumns(table);
				HashMap<String, ArrayList<RowFormInsert>> map = tableDataMap.get(table);
				HashMap<String, ArrayList<String>> cols = tableColMap.get(table);

				for (String key : map.keySet()) {
					ArrayList<String> columns = cols.get(key);
					List<RowFormInsert> values = map.get(key);
					InsertDefinition id = new InsertDefinition(table, columns);

					for (RowFormInsert r : values) {
						ColumnDefinition def = this.getDefinition(columnDefinitions, r.getColumn());

						try {
							this.addInsertVal(id, table, def, r.getValue(), this.capitalizeStringKeys(table, def));
						} catch (IllegalValueException var26) {
							CustomType type = JdbcCustomizeDaoImpl.getColumnCustomType(def, this.operations);
							if (r != null && r.getValue() != null) {
								return CustomizeValidator.getErrorMessage(type, false, r.getValue().toString(),
										def.getName(), def.getTable());
							}

							return CustomizeValidator.getErrorMessage(type, false, (String) null, def.getName(),
									def.getTable());
						}
					}

					if (errorMsg != null) {
						return errorMsg;
					}

					ids.add(id);
				}
			}
		} else {
			for (String table : tableDataMap.keySet()) {
				for (String grid : ((HashMap<String, ?>) tableDataMap.get(table)).keySet()) {
					List<ColumnDefinition> columnDefinitions = this.schemaDao.getColumns(table);
					List<String> colNames = new ArrayList();
					colNames.add("_PayeeID");
					colNames.add("_WebReportID");
					colNames.add("_Type");
					colNames.add("_Created");

					for (ColumnDefinition cd : columnDefinitions) {
						colNames.add(cd.getName());
					}

					String tempTableName = "_WRDE_" + table;
					InsertDefinition id = this.getBaseInsertDef(reportId, tempTableName, BaseBufferMerger.Action.Insert,
							colNames);

					for (ColumnDefinition r : columnDefinitions) {
						RowFormInsert insert = this.getInsert(tableDataMap.get(table).get(grid), r.getName());

						try {
							this.addInsertVal(id, table, r, insert == null ? "" : insert.getValue(),
									this.capitalizeStringKeys(table, r));
						} catch (IllegalValueException var25) {
							CustomType type = JdbcCustomizeDaoImpl.getColumnCustomType(r, this.operations);
							if (insert != null && insert.getValue() != null) {
								return CustomizeValidator.getErrorMessage(type, false, insert.getValue().toString(),
										insert.getColumn(), insert.getTable());
							}

							return CustomizeValidator.getErrorMessage(type, false, (String) null, insert.getColumn(),
									insert.getTable());
						}
					}

					ids.add(id);
				}
			}
		}

		return null;
	}

	private InsertDefinition getBPMBaseInsertDefinition(String table, List<ColumnDefinition> columnDefinitions) {
		List<String> colNames = new ArrayList();
		colNames.add("_FormID");
		colNames.add("_Type");
		colNames.add("_TimeStamp");
		colNames.add("_AwaitingFlush");

		for (ColumnDefinition cd : columnDefinitions) {
			colNames.add(cd.getName());
		}

		InsertDefinition id = new InsertDefinition(table, colNames);
		return id;
	}

	private Message validateInsertEdits(HashMap<String, HashMap<String, ArrayList<RowFormInsert>>> tableDataMap,
			HashMap<String, List<DataFieldEdit>> dataEdits, boolean enablePendingWorkflow) {
		Message errorMsg = null;

		for (String table : tableDataMap.keySet()) {
			List<ColumnDefinition> columnDefinitions = this.schemaDao.getColumns(table);

			for (String datagrid : ((HashMap<String, ?>) tableDataMap.get(table)).keySet()) {
				for (RowFormInsert col : tableDataMap.get(table).get(datagrid)) {
					ColumnDefinition def = this.getDefinition(columnDefinitions, col.getColumn());
					if (def.isDateTime() && !this.isColValEmpty(col)) {
						if (Parse.tryISODate(col.getValue().toString()) == null
								&& Parse.tryLocaleDate(col.getValue().toString()) == null) {
							errorMsg = CustomizeValidator.getErrorMessage(CustomType.DATE, false,
									col.getValue().toString(), col.getColumn(), col.getTable());
						}
					} else if (def.isNumeric() && !this.isColValEmpty(col)
							&& Parse.parseDecimal(col.getValue().toString(), false) == null) {
						errorMsg = CustomizeValidator.getErrorMessage(CustomType.NUMERIC, false,
								col.getValue().toString(), col.getColumn(), col.getTable());
					}

					if (col.getValue().equals(DataGridExpander.AUTO_GENERATE)) {
						QueryDefinition query = new QueryDefinition(table);
						if (this.bufferTables == null) {
							this.bufferTables = QuerySourceFetch.getGlobalActionBufferRecords(this.operations);
						}

						ReportBufferMerger merger = new ReportBufferMerger(this.schemaDao, this.concurrencyDao,
								new HashMap(), this.operations, this.bufferTables);
						merger.mergeWithBufferUpdate(query);
						query.select(table, col.getColumn());
						QueryBuilder qb = Database.getQueryBuilder();
						String columnName = "[" + col.getColumn() + "]";
						String numericQuery = qb.toSql(query) + "Where (ISNUMERIC(" + columnName + ") = 1) AND ("
								+ columnName + " NOT LIKE '0%')";
						numericQuery = "(SELECT " + columnName + " FROM (" + numericQuery + ")";
						numericQuery = "SELECT max(cast(" + columnName + " as bigint)) From" + numericQuery
								+ " a WHERE " + columnName + " NOT LIKE '%[^0-9]%') b";
						QueryDefinition queryBuffered = new QueryDefinition(merger.getBufferTable(table));
						QueryBuilder qbBuffered = Database.getQueryBuilder();
						String numericQueryBuffered = qbBuffered.toSql(queryBuffered) + " WHERE (ISNUMERIC("
								+ columnName + ") = 1) AND (" + columnName + " NOT LIKE '0%')";
						numericQueryBuffered = "(SELECT " + columnName + " FROM (" + numericQueryBuffered + ")";
						numericQueryBuffered = "SELECT MAX(CAST(" + columnName + " AS BIGINT)) FROM"
								+ numericQueryBuffered + " a WHERE " + columnName + " NOT LIKE '%[^0-9]%') b";

						try {
							List<Long> result = this.operations.query(numericQuery, RowMapperUtil.getLongMapper());
							Long newId = result.size() == 1 ? result.get(0) + 1L : 1L;
							List<Long> resultBuffered = this.operations.query(numericQueryBuffered,
									RowMapperUtil.getLongMapper());
							Long newIdBuffered = resultBuffered.size() == 1 ? resultBuffered.get(0) + 1L : 1L;
							newId = newId > newIdBuffered ? newId : newIdBuffered;
							if (enablePendingWorkflow) {
								QueryDefinition queryPending = new QueryDefinition("_BPMPending_" + table);
								QueryBuilder qbPending = Database.getQueryBuilder();
								String numericQueryPending = qbPending.toSql(queryPending) + " WHERE (ISNUMERIC("
										+ columnName + ") = 1) AND (" + columnName + " NOT LIKE '0%')";
								numericQueryPending = "(SELECT " + columnName + " FROM (" + numericQueryPending + ")";
								numericQueryPending = "SELECT MAX(CAST(" + columnName + " AS BIGINT)) FROM"
										+ numericQueryPending + " a WHERE " + columnName + " NOT LIKE '%[^0-9]%') b";
								List<Long> resultPending = this.operations.query(numericQueryPending,
										RowMapperUtil.getLongMapper());
								Long newIdPending = resultPending.size() == 1 ? resultPending.get(0) + 1L : 1L;
								newId = newId > newIdPending ? newId : newIdPending;
							}

							String newIdValue = Long.toString(newId);
							col.setValue(newIdValue);
						} catch (DataIntegrityViolationException var31) {
							new Message(Messages.Key.WEBREPORT_ERROR_AUTOGENERATE, new Object[] { table });
						}
					}
				}

				errorMsg = this.rowExistsInBufferOrActualTable(columnDefinitions, tableDataMap.get(table).get(datagrid),
						table);
				if (errorMsg != null) {
					return errorMsg;
				}

				try {
					this.inputValidator.validateInserts(tableDataMap.get(table).get(datagrid));
				} catch (DataSubmitException ex) {
					errorMsg = new Message(ex.getMessageObject().isInternalMessage(), ex.getMessageObject().getKey(),
							ex.getMessageObject().getParams());
				}
			}
		}

		for (String table : dataEdits.keySet()) {
			List<ColumnDefinition> columnDefinitions = this.schemaDao.getColumns(table);

			for (DataFieldEdit edit : dataEdits.get(table)) {
				ColumnDefinition def = this.getDefinition(columnDefinitions, edit.getColumn());
				if (def.isDateTime()) {
					if (!edit.getNewValue().isEmpty() && Parse.tryISODate(edit.getNewValue()) == null
							&& Parse.tryLocaleDate(edit.getNewValue()) == null) {
						return CustomizeValidator.getErrorMessage(CustomType.DATE, false, edit.getNewValue(),
								edit.getColumn(), edit.getTable());
					}
				} else if (def.isNumeric() && Parse.parseDecimal(edit.getNewValue(), false) == null) {
					return CustomizeValidator.getErrorMessage(CustomType.NUMERIC, false, edit.getNewValue(),
							edit.getColumn(), edit.getTable());
				}
			}
		}

		return errorMsg;
	}

	private void organizeIncomingEditInserts(HashMap<String, List<RowFormInsert>> insertValues,
			HashMap<String, HashMap<String, ArrayList<RowFormInsert>>> tableDataMap,
			HashMap<String, HashMap<String, ArrayList<String>>> tableColMap) {
		for (String table : insertValues.keySet()) {
			HashMap<String, ArrayList<RowFormInsert>> dataGridToRowValuesMap = new HashMap();
			HashMap<String, ArrayList<String>> dataGridToColumnMap = new HashMap();
			List<RowFormInsert> orderedInserts = new ArrayList();

			for (ColumnDefinition def : this.schemaDao.getColumns(table)) {
				for (RowFormInsert ins : insertValues.get(table)) {
					if (ins.getColumn().equals(def.getName())) {
						orderedInserts.add(ins);
					}
				}
			}

			for (RowFormInsert insert : orderedInserts) {
				if (dataGridToRowValuesMap.containsKey(insert.dataGrid)) {
					dataGridToRowValuesMap.get(insert.dataGrid).add(insert);
					dataGridToColumnMap.get(insert.dataGrid).add(insert.columnName);
				} else {
					ArrayList<RowFormInsert> rowInsert = new ArrayList();
					ArrayList<String> column = new ArrayList();
					rowInsert.add(insert);
					column.add(insert.columnName);
					dataGridToRowValuesMap.put(insert.dataGrid, rowInsert);
					dataGridToColumnMap.put(insert.dataGrid, column);
				}
			}

			ArrayList<String> mapKeySet = new ArrayList();
			mapKeySet.addAll(dataGridToRowValuesMap.keySet());

			for (String key : mapKeySet) {
				boolean isEmptyRow = true;

				for (RowFormInsert rfi : dataGridToRowValuesMap.get(key)) {
					if (rfi.getValue() != null && !((String) rfi.getValue()).isEmpty()) {
						isEmptyRow = false;
						break;
					}
				}

				if (isEmptyRow && dataGridToRowValuesMap.size() > 1) {
					dataGridToRowValuesMap.remove(key);
					dataGridToColumnMap.remove(key);
				}
			}

			if (!tableDataMap.containsKey(table)) {
				tableDataMap.put(table, dataGridToRowValuesMap);
				tableColMap.put(table, dataGridToColumnMap);
			}
		}

	}

	private boolean capitalizeStringKeys(String table, ColumnDefinition colDef) {
		return !this.isReferenceToPlcmTable(table, colDef);
	}

	private boolean isReferenceToPlcmTable(String table, ColumnDefinition colDef) {
		if (ColumnDefinition.getColumnCustomType(colDef, this.operations) != CustomType.LIST) {
			return false;
		} else {
			Reference reference = this.referenceDao.getReference(table, colDef.getName());
			String referencedTableType = this.customizeDao.getCustomTableType(reference.getReferencedTable());
			return referencedTableType != null && referencedTableType.startsWith("Plcm");
		}
	}

	private DataTable getTableWithEncodedHash(String table, List<ColumnDefinition> allCols,
			Map<String, List<DataFieldEdit>> hashToEditsMap, boolean enablePendingWorkflow, int bpmFormID) {
		DataTable result = null;

		for (String key : hashToEditsMap.keySet()) {
			List<ColumnDefinition> keyCols = new ArrayList();

			for (ColumnDefinition col : allCols) {
				if (col.isKey()) {
					keyCols.add(col);
				}
			}

			QueryDefinition qd = new QueryDefinition(table);

			for (ColumnDefinition cd : allCols) {
				qd.select(table, cd.getName());
			}

			qd.addSelect(QuerySourceFetch.generateHashQuery(table, keyCols, this.customizeDao.isEffectiveDated(table)));
			qd = new QueryDefinition(qd, table);
			qd.selectAll();
			qd.addConstraint(new CustomConstraint(
					"[" + table + "].[" + "_HashAlias" + "] = " + MicrosoftSqlSyntax.decode2BVarBinary(key)));
			if (enablePendingWorkflow) {
				this.unionHashQuery(table, allCols, hashToEditsMap, keyCols, qd, "_BPMPending_" + table, bpmFormID);
			} else {
				String bufferTable = "_WRDE_" + table;
				QueryDefinition unionQd = new QueryDefinition(bufferTable);

				for (ColumnDefinition col : allCols) {
					unionQd.select(bufferTable, col.getName());
				}

				unionQd.addSelect(QuerySourceFetch.generateHashQuery(bufferTable, keyCols,
						this.customizeDao.isEffectiveDated(bufferTable)));
				unionQd.newConstraint(bufferTable, "_Type", Constraint.Operator.Equals,
						BaseBufferMerger.Action.Insert.getValue());
				unionQd.newConstraint(bufferTable, "_PayeeID", Constraint.Operator.Equals,
						UserAccount.getCurrent().getPayeeId());
				unionQd = new QueryDefinition(unionQd, bufferTable);
				unionQd.selectAll();
				unionQd.addConstraint(new CustomConstraint(
						"[" + bufferTable + "].[" + "_HashAlias" + "] = " + MicrosoftSqlSyntax.decode2BVarBinary(key)));
				qd.union(unionQd);
			}

			QueryBuilder qb = Database.getQueryBuilder();
			SqlRowSet rowSet = this.operations.queryForRowSet(qb.toSql(qd));
			if (result == null) {
				result = new DataTable(table, rowSet);
			} else {
				result.addRows(rowSet);
			}
		}

		return result;
	}

	private void unionHashQuery(String table, List<ColumnDefinition> allCols,
			Map<String, List<DataFieldEdit>> hashToEditsMap, List<ColumnDefinition> keyCols, QueryDefinition qd,
			String bufferTable, int formId) {
		QueryDefinition unionQd = new QueryDefinition(bufferTable);

		for (ColumnDefinition col : allCols) {
			unionQd.select(bufferTable, col.getName());
		}

		unionQd.addSelect(QuerySourceFetch.generateHashQuery(bufferTable, keyCols,
				this.customizeDao.isEffectiveDated(bufferTable)));
		unionQd.newConstraint(bufferTable, "_Type", Constraint.Operator.Equals,
				BaseBufferMerger.Action.Insert.getValue());
		if (bufferTable.startsWith("_WRDE_")) {
			unionQd.newConstraint(bufferTable, "_PayeeID", Constraint.Operator.Equals,
					UserAccount.getCurrent().getPayeeId());
		}

		if (bufferTable.startsWith("_BPMPending_")) {
			unionQd.newConstraint(bufferTable, "_FormID", Constraint.Operator.Equals, formId);
		}

		unionQd = new QueryDefinition(unionQd, bufferTable);
		unionQd.selectAll();
		OrClause orWrapper = new OrClause();

		for (String key : hashToEditsMap.keySet()) {
			CustomConstraint cc = new CustomConstraint(
					"[" + bufferTable + "].[" + "_HashAlias" + "] = " + MicrosoftSqlSyntax.decode2BVarBinary(key));
			orWrapper.addConstraint(cc);
		}

		unionQd.addConstraint(orWrapper);
		qd.union(unionQd);
	}

	private boolean isColumnNullable(List<ColumnDefinition> allColumns, String column) {
		for (ColumnDefinition c : allColumns) {
			if (c.getName().equals(column)) {
				return c.isNullable();
			}
		}

		return false;
	}

	private boolean isColValEmpty(RowFormInsert col) {
		return col.getValue().toString().isEmpty();
	}

	private void insertIntoBPMPendingTable(List<DataFieldEdit> edits, int reportId, List<ColumnDefinition> allColumns,
			String table, DataRow row, List<InsertDefinition> ids, List<UpdateDefinition> uds, int bpmFormID)
			throws IllegalValueException {
		String bufferTable = "_BPMPending_" + table;
		HashMap<String, DataFieldEdit> editMap = new HashMap(edits.size());

		for (DataFieldEdit edit : edits) {
			editMap.put(edit.getColumn(), edit);
		}

		QueryDefinition query = new QueryDefinition(bufferTable);
		query.selectCount();

		for (ColumnDefinition col : allColumns) {
			if (col.isKey()) {
				query.newConstraint(bufferTable, col.getName(), Constraint.Operator.Equals,
						row.getObject(allColumns.indexOf(col)));
			}
		}

		query.newConstraint(bufferTable, "_FormID", Constraint.Operator.Equals, bpmFormID);
		if (this.operations.queryForObject(query.toSql(), Integer.class) > 0) {
			UpdateDefinition update = new UpdateDefinition(bufferTable);
			update.newConstraint(bufferTable, "_FormID", Constraint.Operator.Equals, bpmFormID);
			update.setSystemDateTime("_TimeStamp");

			for (ColumnDefinition col : allColumns) {
				if (col.isKey()) {
					update.newConstraint(bufferTable, col.getName(), Constraint.Operator.Equals,
							row.getObject(allColumns.indexOf(col)));
				}

				if (editMap.containsKey(col.getName())) {
					update.set(col, editMap.get(col.getName()).getNewValue());
				}
			}

			uds.add(update);
		} else {
			InsertDefinition id = this.getBPMBaseInsertDefinition(bufferTable, allColumns);
			id.addValue(bpmFormID);
			id.addValue(BaseBufferMerger.Action.Update.getValue());
			id.addSystemDateTime();
			id.addValue(0);

			for (ColumnDefinition col : allColumns) {
				boolean capitalize = this.capitalizeStringKeys(table, col);
				if (editMap.containsKey(col.getName())) {
					this.addInsertVal(id, bufferTable, col, editMap.get(col.getName()).getNewValue(), capitalize);
				} else {
					this.addInsertVal(id, bufferTable, col, row.getObject(allColumns.indexOf(col)), capitalize);
				}
			}

			ids.add(id);
		}

	}

	private void handleGlobalActionUpdate(List<DataFieldEdit> edits, int reportId, List<ColumnDefinition> allColumns,
			String table, DataRow row, List<InsertDefinition> ids, List<UpdateDefinition> uds)
			throws IllegalValueException {
		String bufferTable = "_WRDE_" + table;
		HashMap<String, DataFieldEdit> editMap = new HashMap(edits.size());

		for (DataFieldEdit edit : edits) {
			editMap.put(edit.getColumn(), edit);
		}

		QueryDefinition query = new QueryDefinition(bufferTable);
		query.selectCount();

		for (ColumnDefinition col : allColumns) {
			if (col.isKey()) {
				query.newConstraint(bufferTable, col.getName(), Constraint.Operator.Equals,
						row.getObject(allColumns.indexOf(col)));
			}
		}

		if (this.operations.queryForObject(query.toSql(), Integer.class) > 0) {
			UpdateDefinition update = new UpdateDefinition(bufferTable);
			update.set("_PayeeID", UserAccount.getCurrent().getPayeeId());
			update.set("_WebReportID", reportId);
			update.setSystemDateTime("_Created");

			for (ColumnDefinition col : allColumns) {
				if (col.isKey()) {
					update.newConstraint(bufferTable, col.getName(), Constraint.Operator.Equals,
							row.getObject(allColumns.indexOf(col)));
				}

				if (editMap.containsKey(col.getName())) {
					update.set(col, editMap.get(col.getName()).getNewValue());
				}
			}

			uds.add(update);
		} else {
			List<ColumnDefinition> columnDefinitions = this.schemaDao.getColumns(table);
			List<String> colNames = new ArrayList();
			colNames.add("_PayeeID");
			colNames.add("_WebReportID");
			colNames.add("_Type");
			colNames.add("_Created");

			for (ColumnDefinition cd : columnDefinitions) {
				colNames.add(cd.getName());
			}

			InsertDefinition id = new InsertDefinition(bufferTable, colNames);
			id.addValue(UserAccount.getCurrent().getPayeeId());
			id.addValue(reportId);
			id.addValue(BaseBufferMerger.Action.Update.getValue());
			id.addSystemDateTime();

			for (ColumnDefinition col : allColumns) {
				boolean capitalize = this.capitalizeStringKeys(table, col);
				if (editMap.containsKey(col.getName())) {
					this.addInsertVal(id, bufferTable, col, editMap.get(col.getName()).getNewValue(), capitalize);
				} else {
					this.addInsertVal(id, bufferTable, col, row.getObject(allColumns.indexOf(col)), capitalize);
				}
			}

			ids.add(id);
		}

	}

	static Message HandleDataExceptions(DataIntegrityViolationException e) throws DataSubmitException {
		return DataTruncation.class.isInstance(e.getCause())
				? new Message(false, Messages.Key.WEBREPORT_ERROR_TRUNCATION, new Object[0])
				: new Message(false, Messages.Key.WEBREPORT_ERROR_DUPLICATEKEY, new Object[0]);
	}

	void addInsertVal(InsertDefinition insert, String table, ColumnDefinition colDef, Object obj)
			throws IllegalValueException {
		this.addInsertVal(insert, table, colDef, obj, true);
	}

	void addInsertVal(InsertDefinition insert, String table, ColumnDefinition colDef, Object obj,
			boolean capitalizeStringKeyColumns) throws IllegalValueException {
		if (obj == null) {
			if (colDef.isNullable()) {
				insert.addNullValue();
			} else {
				insert.addValue(colDef, "");
			}
		} else if (colDef.isDateTime()) {
			if (obj instanceof Date) {
				insert.addValue((Date) obj);
			} else if (obj instanceof java.sql.Date) {
				insert.addValue((java.sql.Date) obj);
			} else if (obj instanceof Timestamp) {
				insert.addValue((Timestamp) obj);
			} else if (Parse.date(obj.toString()) != null) {
				insert.addValue(Parse.date(obj.toString()));
			} else {
				insert.addValue(colDef, obj.toString());
			}
		} else if (colDef.isNumeric() && obj instanceof BigDecimal) {
			insert.addValue((BigDecimal) obj);
		} else {
			insert.addValue(colDef, obj.toString(), capitalizeStringKeyColumns);
		}

	}

	InsertDefinition getBaseInsertDef(int reportId, String table, BaseBufferMerger.Action action) {
		InsertDefinition insert = new InsertDefinition(table);
		insert.addValue(UserAccount.getCurrent().getPayeeId());
		insert.addValue(reportId);
		insert.addValue(action.getValue());
		insert.addSystemDateTime();
		return insert;
	}

	InsertDefinition getBaseInsertDef(int reportId, String table, BaseBufferMerger.Action action,
			List<String> columnNames) {
		InsertDefinition insert = new InsertDefinition(table, columnNames);
		insert.addValue(UserAccount.getCurrent().getPayeeId());
		insert.addValue(reportId);
		insert.addValue(action.getValue());
		insert.addSystemDateTime();
		return insert;
	}

	void tryHandleBigReport(Throwable t) throws ReportTooBigException, ReportOverLimitException {
		if (this.getInnerException("com.sun.org.apache.xml.internal.dtm.DTMException", t) != null) {
			throw new ReportTooBigException(t);
		} else {
			Throwable inner = this.getInnerException("com.varicent.core.exceptions.ReportOverLimitException", t);
			if (inner != null) {
				throw (ReportOverLimitException) inner;
			}
		}
	}

	Throwable getInnerException(String strException, Throwable t) {
		Class<?> exception = null;

		try {
			exception = Class.forName(strException);

			Throwable cur;
			for (cur = t; !exception.isAssignableFrom(cur.getClass()); cur = cur.getCause()) {
				if (cur.getCause() == null) {
					return null;
				}
			}

			return cur;
		} catch (ClassNotFoundException var6) {
			return null;
		}
	}

	@Override
	public Document getExpandedXml(int reportId, Map<String, Object> params,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap, ReportingCommand cmd,
			HashMap<String, Boolean> isViewableMap, int bpmFormID, int tokenID, boolean forExport)
			throws XMLStreamException, MissingReportParameterException, BadReportParameterException,
			InvalidWebReportException, ReportOverLimitException, JDOMException, IOException, IllegalValueException {
		List<String> authorizedPayeeIds = this.getAuthorizedPayeeIds(reportId);
		ExpandedXml reader = new ExpandedXml(new StringReader(this.getRenderXml(reportId)), reportId, params,
				visibleTabIdWorkflowObjectIdMap, this.ds, this.customizeDao, this.timeDao, this.portDao, this,
				this.workflowDao, this.dataStoreDao, this.schemaDao, this.pickListDao, this.concurrencyDao,
				authorizedPayeeIds, true, true, false, new HashMap(), new HashMap(), isViewableMap, new HashMap(),
				bpmFormID, cmd, this.messages, this.fusion1, this.fusion2, this.fusion3, this.fusion4, this.fusion5,
				tokenID, true, false, false, forExport, this.isInquiryEnabledForReport(reportId));
		StringWriter sw = new StringWriter();
		char[] buff = new char[8192];
		int len = 8192;
		int read = 0;

		while (true) {
			read = reader.read(buff, 0, len);
			if (read == -1) {
				SAXBuilder builder = new SAXBuilder();
				Document doc = builder.build(new StringReader(sw.toString()));
				reader.close();
				return doc;
			}

			sw.write(buff, 0, read);
		}
	}

	@Override
	public Scope getScopeForParameter(int reportId, Map<String, Object> params,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap, ReportingCommand cmd,
			HashMap<String, Boolean> isViewableMap, int bpmFormID)
			throws ReportOverLimitException, IllegalValueException {
		List<String> authorizedPayeeIds = this.getAuthorizedPayeeIds(reportId);
		ExpandedXml reader = new ExpandedXml(new StringReader(this.getRenderXml(reportId)), reportId, params,
				visibleTabIdWorkflowObjectIdMap, this.ds, this.customizeDao, this.timeDao, this.portDao, this,
				this.workflowDao, this.dataStoreDao, this.schemaDao, this.pickListDao, this.concurrencyDao,
				authorizedPayeeIds, true, true, false, new HashMap(), new HashMap(), isViewableMap, new HashMap(),
				bpmFormID, cmd, this.messages, this.fusion1, this.fusion2, this.fusion3, this.fusion4, this.fusion5, -1,
				false, true, false, false, this.isInquiryEnabledForReport(reportId));
		Scope scope = reader.getScope();

		try {
			reader.close();
		} catch (IOException e) {
			e.printStackTrace();
		}

		return scope;
	}

	private List<String> getAuthorizedPayeeIds(int reportId) {
		QueryDefinition idQuery = WorkflowQuery.getAuthorizedPayeeIdToWebReport(reportId,
				UserAccount.getCurrent().getPayeeId());
		QueryBuilder qb = Database.getQueryBuilder();
		List<String> payeeIds = this.operations.query(qb.toSql(idQuery), RowMapperUtil.getStringMapper());
		payeeIds.remove(UserAccount.getCurrent().getPayeeId());
		payeeIds.add(0, UserAccount.getCurrent().getPayeeId());
		return payeeIds;
	}

	private Integer getBackgroundImageId(int reportId) {
		QueryDefinition query = new QueryDefinition("WebReportBackground");
		query.select("WebReportBackground", "ImageID");
		query.newConstraint("WebReportBackground", "WebReportID", Constraint.Operator.Equals, reportId);
		QueryBuilder qb = Database.getQueryBuilder();
		List<Integer> result = this.operations.query(qb.toSql(query), RowMapperUtil.getIntegerMapper());
		return result.isEmpty() ? null : (Integer) result.get(0);
	}

	private String getBackgroundImageStyle(int reportId) {
		StringBuilder sb = new StringBuilder();
		Integer backgroundImageId = this.getBackgroundImageId(reportId);
		if (backgroundImageId == null) {
			return null;
		} else {
			sb.append("div#reporting_content { background-image: url('");
			sb.append(Image.GetImageUrl(reportId, backgroundImageId));
			sb.append("'); }");
			return sb.toString();
		}
	}

	@Override
	public List<SelectOption> getFiltered(int reportId, String[] restrictParams, String[] restrictValues,
			String sourceTable, String sourceIDColumn, String sourceNameColumn, String targetPL, String sortCol,
			String sortDescending, boolean enablePendingWorkflow, boolean includeStatus)
			throws XMLStreamException, ReportOverLimitException {
		Scope scope = new Scope(reportId);
		ExpandedXml.addSystemSources(scope, this.timeDao, this, 0, enablePendingWorkflow);
		QueryBuilder qb = Database.getQueryBuilder();
		XMLInputFactory factory = XMLInputFactory.newInstance();
		QueryDefinition paramQuery = new QueryDefinition("WebReportParameter");
		this.getClass();
		paramQuery.newConstraint("WebReportParameter", "ReportId", Constraint.Operator.Equals, reportId);
		paramQuery.select("WebReportParameter", "ParameterXml");
		List<String> paramXml = this.operations.query(qb.toSql(paramQuery), RowMapperUtil.getStringMapper());
		Reader renderReader = new StringReader("<Parameters>" + paramXml.get(0).trim() + "</Parameters>");
		XMLStreamReader streamReader = factory.createXMLStreamReader(renderReader);
		streamReader.nextTag();
		Map<String, Object> filterParameterMap = new HashMap();

		for (int i = 0; i < restrictParams.length; ++i) {
			filterParameterMap.put(restrictParams[i], restrictValues[i]);
		}

		ExpandedXml.initializeParameters(new HashSet(), streamReader, scope, filterParameterMap);
		ReportingCommand cmd = new ReportingCommand();
		cmd.setId(reportId);
		QueryDefinition picklistQuery = new QueryDefinition("WebReportAction");
		picklistQuery.newConstraint("WebReportAction", "ActionName", Constraint.Operator.Equals, sourceTable);
		this.getClass();
		picklistQuery.newConstraint("WebReportAction", "ReportId", Constraint.Operator.Equals, reportId);
		this.getClass();
		picklistQuery.select("WebReportAction", "ActionXml");
		this.getClass();
		picklistQuery.select("WebReportAction", "Order");
		List<ActionHolder> result = this.operations.query(qb.toSql(picklistQuery), this.actionOrderMapper);
		String picklistXml = result.get(0).getXml();
		int picklistOrder = result.get(0).getOrder();
		QueryDefinition actionQuery = new QueryDefinition("WebReportAction");
		this.getClass();
		actionQuery.newConstraint("WebReportAction", "ReportId", Constraint.Operator.Equals, reportId);
		this.getClass();
		actionQuery.newConstraint("WebReportAction", "Order", Constraint.Operator.LessThan, picklistOrder);
		this.getClass();
		actionQuery.select("WebReportAction", "ActionXml");
		this.getClass();
		actionQuery.orderBy("WebReportAction", "Order");
		List<String> actionXml = this.operations.query(qb.toSql(actionQuery), RowMapperUtil.getStringMapper());
		actionXml.add(picklistXml);
		String combinedActions = "<WebReport><Actions>" + StringUtils.join(actionXml.toArray())
				+ "</Actions></WebReport>";

		for (int i = 0; i < restrictParams.length; ++i) {
			scope.add(restrictParams[i], restrictValues[i]);
		}

		Reader actionXmlReader = new StringReader(combinedActions);
		XMLStreamReader newStreamReader = factory.createXMLStreamReader(actionXmlReader);
		newStreamReader.nextTag();
		newStreamReader.nextTag();
		ExpandedXml.populateScope(scope, this.customizeDao, this.portDao, newStreamReader, cmd, this.ds,
				this.dataStoreDao, this.schemaDao, this.concurrencyDao, this, false);
		List<SelectOption> options = PickListExpander.getOptions(scope, sourceTable, sourceIDColumn, sourceNameColumn,
				this.operations, sortCol, sortDescending.equals("true"), includeStatus);
		return options;
	}

	@Override
	public List<SelectOption> searchField(int reportId, String searchString, String sourceTable,
			String sourceNameColumn, Map<String, Object> params, boolean enablePendingWorkflow)
			throws XMLStreamException, ReportOverLimitException {
		Scope scope = new Scope(reportId);
		ExpandedXml.addSystemSources(scope, this.timeDao, this, 0, enablePendingWorkflow);
		QueryBuilder qb = Database.getQueryBuilder();
		XMLInputFactory factory = XMLInputFactory.newInstance();
		QueryDefinition paramQuery = new QueryDefinition("WebReportParameter");
		this.getClass();
		paramQuery.newConstraint("WebReportParameter", "ReportId", Constraint.Operator.Equals, reportId);
		paramQuery.select("WebReportParameter", "ParameterXml");
		List<String> paramXml = this.operations.query(qb.toSql(paramQuery), RowMapperUtil.getStringMapper());
		Reader renderReader = new StringReader("<Parameters>" + paramXml.get(0).trim() + "</Parameters>");
		XMLStreamReader streamReader = factory.createXMLStreamReader(renderReader);
		streamReader.nextTag();
		ExpandedXml.initializeParameters(new HashSet(), streamReader, scope, params);
		ReportingCommand cmd = new ReportingCommand();
		cmd.setId(reportId);
		cmd.setWildCardOptions(new WildCardOptions(sourceNameColumn, searchString.concat("*"), 500));
		QueryDefinition actionQuery = new QueryDefinition("WebReportAction");
		actionQuery.newConstraint("WebReportAction", "ActionName", Constraint.Operator.Equals, sourceTable);
		this.getClass();
		actionQuery.newConstraint("WebReportAction", "ReportId", Constraint.Operator.Equals, reportId);
		this.getClass();
		actionQuery.select("WebReportAction", "ActionXml");
		this.getClass();
		actionQuery.select("WebReportAction", "Order");
		List<ActionHolder> result = this.operations.query(qb.toSql(actionQuery), this.actionOrderMapper);
		String textControlXml = result.get(0).getXml();
		int actionOrder = result.get(0).getOrder();
		actionQuery = new QueryDefinition("WebReportAction");
		this.getClass();
		actionQuery.newConstraint("WebReportAction", "ReportId", Constraint.Operator.Equals, reportId);
		this.getClass();
		actionQuery.newConstraint("WebReportAction", "Order", Constraint.Operator.LessThan, actionOrder);
		this.getClass();
		actionQuery.select("WebReportAction", "ActionXml");
		this.getClass();
		actionQuery.orderBy("WebReportAction", "Order");
		List<String> actionXml = this.operations.query(qb.toSql(actionQuery), RowMapperUtil.getStringMapper());
		actionXml.add(textControlXml);
		String combinedActions = "<WebReport><Actions>" + StringUtils.join(actionXml.toArray())
				+ "</Actions></WebReport>";
		Reader actionXmlReader = new StringReader(combinedActions);
		XMLStreamReader newStreamReader = factory.createXMLStreamReader(actionXmlReader);
		newStreamReader.nextTag();
		newStreamReader.nextTag();
		ExpandedXml.populateScope(scope, this.customizeDao, this.portDao, newStreamReader, cmd, this.ds,
				this.dataStoreDao, this.schemaDao, this.concurrencyDao, this, false);
		List<SelectOption> options = TextControlExpander.searchOptions(scope, sourceTable, sourceNameColumn);
		return options;
	}

	@Override
	public String getReportName(int reportId) {
		QueryDefinition query = new QueryDefinition("WebReport");
		query.select("WebReport", "Name");
		query.newConstraint("WebReport", "WebReportID", Constraint.Operator.Equals, reportId);
		QueryBuilder qb = Database.getQueryBuilder();
		return (String) this.operations.queryForObject(qb.toSql(query), String.class);
	}

	@Override
	public DataGridMetaData[] getReportMetadata(int reportid, HashMap<String, Boolean> isEditableMap,
			String[] gridNames, Map<String, Object> parameters) throws XMLStreamException, ReportOverLimitException {
		Map<String, String> gridXmlDefinitions = new HashMap();
		this.getGridDefinitionsForReport(reportid, gridXmlDefinitions);
		DataGridMetaData[] reportMetaData = new DataGridMetaData[gridXmlDefinitions.size()];
		Iterator<Map.Entry<String, String>> iter = gridXmlDefinitions.entrySet().iterator();

		for (int i = 0; i < gridNames.length; ++i) {
			reportMetaData[i] = this.createMetadataFromXml(reportid, gridNames[i], parameters,
					gridXmlDefinitions.get(gridNames[i]));
			reportMetaData[i].setIsEditable(isEditableMap.get(gridNames[i]));
		}

		return reportMetaData;
	}

	private void getGridDefinitionsForReport(int reportid, Map<String, String> gridXmlDefinitions) {
		String renderXml = this.getRenderXml(reportid);
		String dataGridOpenTag = "<DataGridDisplay>";
		String dataGridCloseTag = "</DataGridDisplay>";
		int idx = 0;

		int idxEnd;
		for (idxEnd = 0; idx >= 0; idx = idxEnd + 1) {
			idx = StringUtils.indexOf(renderXml, dataGridOpenTag, idx);
			idxEnd = StringUtils.indexOf(renderXml, dataGridCloseTag, idx);
			if (idx < 0 || idxEnd < 0) {
				break;
			}

			String dataGridExcerpt = StringUtils.substring(renderXml, idx, idxEnd + dataGridCloseTag.length());
			gridXmlDefinitions.put(this.extractGridName(dataGridExcerpt), dataGridExcerpt);
		}

	}

	@Override
	public DataGridMetaData getGridMetadata(int reportId, String gridName, Map<String, Object> parameters)
			throws XMLStreamException, ReportOverLimitException, DataAccessException, MissingReportParameterException,
			BadReportParameterException, FactoryConfigurationError {
		String dataGridXml = this.extractDataGridXml(reportId, gridName);
		return this.createMetadataFromXml(reportId, gridName, parameters, dataGridXml);
	}

	private DataGridMetaData createMetadataFromXml(int reportId, String gridName, Map<String, Object> parameters,
			String dataGridXml) throws FactoryConfigurationError, XMLStreamException, ReportOverLimitException {
		String sourceName = this.extractSourceName(dataGridXml);
		List<String> source = new ArrayList();
		source.add(sourceName);
		Scope scope = this.buildScope(reportId, Database.getQueryBuilder(), source, 0, false, parameters);
		scope.setInquiryEnabledForReport(this.isInquiryEnabledForReport(reportId));
		DataGridInfo webGridInfo = DataGridExpander.getDataGridInfo(dataGridXml, scope, this.schemaDao);
		String inputRowLocation = "top";
		if (!webGridInfo.atTop) {
			inputRowLocation = "bottom";
		}

		int totalRowCount = DataGridExpander.getTotalGridRows(scope, source.get(0));
		List<DataGridColumn> dgColumns = new ArrayList();

		for (int i = 0; i < webGridInfo.columnMap.size(); ++i) {
			ColumnInfo colMetaData = webGridInfo.columnMap.get(i);
			DataGridColumn col = new DataGridColumn();
			col.setDisplayName(colMetaData.getDisplayName());
			col.setName(colMetaData.getColumnName());
			col.setType(colMetaData.getType());
			col.setEditable(colMetaData.isEditable());
			List<SelectOption> picklistOptions = this.getSelectOptions(
					scope.getTableFromSource(webGridInfo.dataSourceName),
					scope.getDBColumnName(webGridInfo.dataSourceName, colMetaData.getColumnName()), scope,
					webGridInfo.filters.get(colMetaData.getColumnName()), colMetaData.getPicklistOptions());
			col.setPicklistOptions(picklistOptions);
			col.setIsComputed(webGridInfo.computedColumnInfoMap.containsKey(colMetaData.getDisplayName()));
			col.setTextAlignment(colMetaData.getHeaderTextAlignment().name().toLowerCase());
			col.setUseRowTextAlignment(colMetaData.isUseRowTextAlignment());
			col.setVisibleOnInit(colMetaData.getInitiallyShow());
			col.setVerticalAlignment(colMetaData.getVerticalAlignment());
			if (colMetaData.getPicklistOptions() != null) {
				col.setHideKey(colMetaData.getPicklistOptions().getHideKey());
				col.setHideDescription(colMetaData.getPicklistOptions().getHideDescription());
			}

			dgColumns.add(col);
		}

		DataGridMetaData metaData = new DataGridMetaData(gridName, totalRowCount, dgColumns);
		metaData.setInputRowLocation(inputRowLocation);
		metaData.setHasInputRow(webGridInfo.hasInputRow);
		metaData.setInquiryCopyEnabled(webGridInfo.enableInquiryCopy);
		metaData.setDefaultPageSize(webGridInfo.defaultPageSize);
		metaData.getEditPrefixes().addAll(this.getEditNamePrefixes(reportId, gridName, scope, webGridInfo));
		return metaData;
	}

	private List<SelectOption> getSelectOptions(String datasourceName, String columnName, Scope scope,
			SourceDefinition filter, PicklistDisplayOptions picklistOptions) {
		List<WebReportTableEdit> tableEditList = scope.getTableEditList();
		List<SelectOption> selectOptions = null;

		for (WebReportTableEdit wrte : tableEditList) {
			if (wrte.getTable().equals(datasourceName)
					&& (wrte.getColumn().equals(columnName) || wrte.getColumn().equals(columnName + "_"))) {
				BaseBufferMerger merger = scope.getBufferMerger(wrte.getTable());
				List<SelectOption> options = this.pickListDao.getWebReportOptions(wrte.getTable(), wrte.getColumn(),
						filter, merger, picklistOptions);
				if (options != null) {
					selectOptions = new ArrayList();

					for (SelectOption option : options) {
						selectOptions.add(new SelectOption(option.getName(), option.getValue()));
					}

					return selectOptions;
				}
			}
		}

		return selectOptions;
	}

	private String extractDataGridXml(int reportId, String gridName) {
		Map<String, String> gridXmlDefinitions = new HashMap();
		this.getGridDefinitionsForReport(reportId, gridXmlDefinitions);
		return gridXmlDefinitions.get(gridName);
	}

	private String extractGridName(String gridXml) {
		String nameOpenTag = "<Name>";
		String nameCloseTag = "</Name>";
		String name = "";
		int idx = 0;
		int idxEnd = 0;
		idx = StringUtils.indexOf(gridXml, nameOpenTag, idx);
		idxEnd = StringUtils.indexOf(gridXml, nameCloseTag, idx);
		if (idx >= 0) {
			name = StringUtils.substring(gridXml, idx + nameOpenTag.length(), idxEnd);
		}

		return name.trim();
	}

	private String extractSourceName(String gridXml) {
		String sourceOpenTag = "<Source>";
		String sourceCloseTag = "</Source>";
		String sourceName = "";
		int idx = 0;
		int idxEnd = 0;
		idx = StringUtils.indexOf(gridXml, sourceOpenTag, idx);
		idxEnd = StringUtils.indexOf(gridXml, sourceCloseTag, idx);
		if (idx > 0) {
			sourceName = StringUtils.substring(gridXml, idx + sourceOpenTag.length(), idxEnd);
		}

		return sourceName;
	}

	private Scope buildScope(int reportId, QueryBuilder qb, List<String> source, int bpmFormId,
			boolean enablePendingWorkflow, Map<String, Object> parameters)
			throws FactoryConfigurationError, XMLStreamException, ReportOverLimitException {
		Scope scope = new Scope(reportId);
		scope.setInquiryEnabledForReport(this.isInquiryEnabledForReport(reportId));
		ExpandedXml.addSystemSources(scope, this.timeDao, this, bpmFormId, enablePendingWorkflow);
		XMLInputFactory factory = XMLInputFactory.newInstance();
		QueryDefinition paramQuery = new QueryDefinition("WebReportParameter");
		this.getClass();
		paramQuery.newConstraint("WebReportParameter", "ReportId", Constraint.Operator.Equals, reportId);
		paramQuery.select("WebReportParameter", "ParameterXml");
		List<String> paramXml = this.operations.query(qb.toSql(paramQuery), RowMapperUtil.getStringMapper());
		Reader renderReader = new StringReader("<Parameters>" + paramXml.get(0).trim() + "</Parameters>");
		XMLStreamReader streamReader = factory.createXMLStreamReader(renderReader);
		streamReader.nextTag();
		ExpandedXml.initializeParameters(new HashSet(), streamReader, scope, parameters);
		ReportingCommand cmd = new ReportingCommand();
		cmd.setId(reportId);
		QueryDefinition queryA = new QueryDefinition("WebReportAction");
		queryA.newConstraint("WebReportAction", "ActionName", Constraint.Operator.Equals, source.get(0));
		this.getClass();
		queryA.newConstraint("WebReportAction", "ReportId", Constraint.Operator.Equals, reportId);
		this.getClass();
		queryA.select("WebReportAction", "ActionXml");
		this.getClass();
		queryA.select("WebReportAction", "Order");
		List<ActionHolder> result = this.operations.query(qb.toSql(queryA), this.actionOrderMapper);
		String sourceXml = result.get(0).getXml();
		int order = result.get(0).getOrder();
		QueryDefinition actionQuery = new QueryDefinition("WebReportAction");
		this.getClass();
		actionQuery.newConstraint("WebReportAction", "ReportId", Constraint.Operator.Equals, reportId);
		this.getClass();
		actionQuery.newConstraint("WebReportAction", "Order", Constraint.Operator.LessThan, order);
		this.getClass();
		actionQuery.select("WebReportAction", "ActionXml");
		this.getClass();
		actionQuery.orderBy("WebReportAction", "Order");
		List<String> actionXml = this.operations.query(qb.toSql(actionQuery), RowMapperUtil.getStringMapper());
		actionXml.add(sourceXml);
		String combinedActions = "<WebReport><Actions>" + StringUtils.join(actionXml.toArray())
				+ "</Actions></WebReport>";
		Reader actionXmlReader = new StringReader(combinedActions);
		XMLStreamReader newStreamReader = factory.createXMLStreamReader(actionXmlReader);
		newStreamReader.nextTag();
		newStreamReader.nextTag();
		ExpandedXml.populateScope(scope, this.customizeDao, this.portDao, newStreamReader, cmd, this.ds,
				this.dataStoreDao, this.schemaDao, this.concurrencyDao, this, false);
		return scope;
	}

	@Override
	public DataGridPage getGridRows(int reportId, String gridName, int startLine, int rowsRequested, String sortColumn,
			Boolean sortDescending, boolean enablePendingWorkflow, int bpmFormId, Map<Integer, Integer> workflowMap,
			Map<String, Object> parameters) throws XMLStreamException, ReportOverLimitException {
		String dataGridXml = this.extractDataGridXml(reportId, gridName);
		String sourceName = this.extractSourceName(dataGridXml);
		List<String> source = new ArrayList();
		source.add(sourceName);
		Scope scope = this.buildScope(reportId, Database.getQueryBuilder(), source, bpmFormId, enablePendingWorkflow,
				parameters);
		scope.setLinkTabVerifier(new LinkTabVerifier(workflowMap, this.workflowDao.getWebReportIdWorkflowIdMap(),
				this.workflowDao.getWebFormIdWorkflowIdMap()));
		DataGridInfo webGridInfo = DataGridExpander.getDataGridInfo((DataGridInfo) null, dataGridXml,
				(XMLStreamReader) null, scope, this.schemaDao, false, startLine, rowsRequested, sortColumn,
				sortDescending, false);
		DataTable table = webGridInfo.data;
		List<String> hashCodes = this.getHashCodes(reportId, table, scope);
		PaginatedResponse resp = new PaginatedResponse(gridName, table, hashCodes, webGridInfo.columnMap, scope,
				this.pickListDao, webGridInfo.tableName);
		return resp.buildPage();
	}

	private List<String> getHashCodes(int reportId, DataTable gridData, Scope scope)
			throws XMLStreamException, ReportOverLimitException {
		List<String> hashCodes = new ArrayList();
		List<DataRow> rows = gridData.getRows();
		if (gridData.getColumnIndex("_HashAlias") == -1) {
			return null;
		} else {
			for (int i = 0; i < rows.size(); ++i) {
				String hashCode = Base64.encodeBytes((byte[]) gridData.getObject(i, "_HashAlias"));
				hashCodes.add(hashCode);
			}

			return hashCodes;
		}
	}

	private List<String> getEditNamePrefixes(int reportId, String gridName, Scope scope, DataGridInfo webGridInfo)
			throws XMLStreamException, ReportOverLimitException {
		List<String> editNamePrefixes = new ArrayList();
		String srcName = webGridInfo.dataSourceName;

		for (int colIdx = 0; colIdx < webGridInfo.columnMap.size(); ++colIdx) {
			if (webGridInfo.columnMap.get(colIdx).isEditable()) {
				int editId = DataGridExpander.findEditId(gridName, reportId,
						scope.getDBColumnName(srcName, webGridInfo.columnMap.get(colIdx).getColumnName()),
						scope.getTableEditList());
				String editName = "DE_" + Integer.toString(editId) + "_";
				editNamePrefixes.add(editName);
			} else {
				editNamePrefixes.add((String) null);
			}
		}

		return editNamePrefixes;
	}

	public class ActionHolder {
		private String actionXml;
		private int actionOrder;

		public ActionHolder(String xml, int order) {
			this.actionXml = xml;
			this.actionOrder = order;
		}

		public String getXml() {
			return this.actionXml;
		}

		public int getOrder() {
			return this.actionOrder;
		}
	}
}
