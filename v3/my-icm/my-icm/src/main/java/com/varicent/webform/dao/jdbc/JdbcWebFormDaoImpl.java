package com.varicent.webform.dao.jdbc;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;
import javax.xml.stream.XMLStreamException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.stereotype.Repository;
import org.springframework.util.Assert;

import com.varicent.common.concurrency.dao.ConcurrencyDao;
import com.varicent.common.config.dao.ConfigDao;
import com.varicent.common.history.dao.HistoryDao;
import com.varicent.common.port.dao.PortDao;
import com.varicent.common.port.domain.Port;
import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.query.sql.QueryBuilder;
import com.varicent.common.query.xml.SourceDefinitionParser;
import com.varicent.common.reference.dao.ReferenceDao;
import com.varicent.common.reference.domain.Reference;
import com.varicent.common.schema.dao.SchemaDao;
import com.varicent.common.tab.domain.LinkTabVerifier;
import com.varicent.common.ui.dao.PickListDao;
import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.database.Database;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.support.RowMapperUtil;
import com.varicent.core.exceptions.CycleException;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.GlobalLockException;
import com.varicent.core.i18n.Messages;
import com.varicent.core.text.NumericFormat;
import com.varicent.core.util.Entry;
import com.varicent.customize.dao.CustomizeDao;
import com.varicent.customize.domain.CustomType;
import com.varicent.reporting.dao.jdbc.QuerySourceFetch;
import com.varicent.security.domain.UserAccount;
import com.varicent.webform.dao.LinkParser;
import com.varicent.webform.dao.WebFormDao;
import com.varicent.webform.domain.ColumnOptions;
import com.varicent.webform.domain.EditableColumn;
import com.varicent.webform.domain.InputRule;
import com.varicent.webform.domain.Link;
import com.varicent.webform.domain.WebFormAdmin;
import com.varicent.webform.domain.WebFormDefinition;
import com.varicent.webform.domain.WebFormElement;
import com.varicent.webform.domain.WebFormFilter;
import com.varicent.webform.domain.WebFormResource;
import com.varicent.webform.domain.WebFormSink;
import com.varicent.webform.domain.WebFormSource;
import com.varicent.webform.domain.WebFormText;
import com.varicent.webform.domain.WebFormValue;
import com.varicent.webform.domain.ui.CellSpan;
import com.varicent.webform.domain.ui.CellValue;
import com.varicent.webform.domain.ui.WebFormCellStyle;
import com.varicent.workflow.dao.WorkflowDao;
import com.varicent.workflow.dao.jdbc.WorkflowQuery;
import com.varicent.workflow.domain.WorkflowObject;

@Repository("webFormDao")
public class JdbcWebFormDaoImpl implements WebFormDao {
	private final DataSource ds;
	private final JdbcOperations operations;
	private final ConfigDao configDao;
	private final CustomizeDao customizeDao;
	private final HistoryDao historyDao;
	private final PickListDao pickListDao;
	private final ReferenceDao referenceDao;
	private final WorkflowDao workflowDao;
	private final SchemaDao schemaDao;
	private final PortDao portDao;
	private final ConcurrencyDao concurrencyDao;
	private final Messages messages;
	private final AdminQueue adminQueue;
	private final ChangeSetBuilder changeBuilder;
	private HashMap<String, List<ColumnDefinition>> sourceKeyColumns;
	BufferMerger bufferMerger;

	@Autowired
	public JdbcWebFormDaoImpl(DataSource ds, ConfigDao configDao, CustomizeDao customizeDao, HistoryDao historyDao,
			PickListDao pickListDao, ReferenceDao referenceDao, WorkflowDao workflowDao, AdminQueue adminQueue,
			ChangeSetBuilder changeBuilder, SchemaDao schemaDao, PortDao portDao, ConcurrencyDao concurrencyDao,
			Messages messages) {
		this.ds = ds;
		this.operations = Database.getOperations(ds);
		this.configDao = configDao;
		this.customizeDao = customizeDao;
		this.historyDao = historyDao;
		this.pickListDao = pickListDao;
		this.referenceDao = referenceDao;
		this.workflowDao = workflowDao;
		this.adminQueue = adminQueue;
		this.changeBuilder = changeBuilder;
		this.schemaDao = schemaDao;
		this.portDao = portDao;
		this.concurrencyDao = concurrencyDao;
		this.messages = messages;
		this.sourceKeyColumns = new HashMap();
	}

	@Override
	public WebFormFilter getExportFilter(int formId) {
		QueryDefinition query = WebFormQuery.getExportFilterQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		List<WebFormFilter> result = this.operations.query(qb.toSql(query), WebFormMapper.getFilterMapper());
		BufferMerger bufferMerger = this.getBufferMerger();

		for (WebFormFilter filter : result) {
			bufferMerger.mergeWithBufferUpdate(filter.getDefinition().getQuery());
		}

		return result.isEmpty() ? null : (WebFormFilter) result.get(0);
	}

	@Override
	public List<SelectOption> getFilterOptions(WebFormFilter filterDef) {
		if (filterDef.isSimple()) {
			QueryDefinition query = filterDef.getDefinition().getQuery();
			query.selectDistinct();
			QueryBuilder qb = Database.getQueryBuilder();
			return this.operations.query(qb.toSql(query), RowMapperUtil.getOptionMapper());
		} else if (filterDef.isCustom()) {
			SourceDefinition source = filterDef.getDefinition();
			source.constrainToWebUser();
			QueryDefinition query = source.getQuery();
			query.selectDistinct();
			QueryBuilder qb = Database.getQueryBuilder();
			return this.operations.query(qb.toSql(query), RowMapperUtil.getOptionMapper());
		} else if (filterDef.isWorkflow()) {
			return this.pickListDao.getWorkflowOptions(filterDef.getPlanId());
		} else {
			Assert.state(false);
			return null;
		}
	}

	BufferMerger getBufferMerger() {
		WebFormCache cache = new WebFormCache(this.ds, this.schemaDao);
		if (this.bufferMerger == null) {
			this.bufferMerger = new BufferMerger(this.schemaDao, this.concurrencyDao, cache, this.portDao.getPortMap(),
					this.operations);
		}

		return this.bufferMerger;
	}

	@Override
	public List<WebFormFilter> getFilters(int formId) {
		QueryDefinition query = WebFormQuery.getFilterQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		List<WebFormFilter> wfFilters = this.operations.query(qb.toSql(query), WebFormMapper.getFilterMapper());
		BufferMerger bufferMerger = this.getBufferMerger();

		for (WebFormFilter filter : wfFilters) {
			bufferMerger.mergeWithBufferUpdate(filter.getDefinition().getQuery());
		}

		return wfFilters;
	}

	public Map<Integer, String> getFormNameMap() {
		QueryDefinition query = WebFormQuery.getFormNameQuery();
		QueryBuilder qb = Database.getQueryBuilder();
		List<Entry<Integer, String>> entries = this.operations.query(qb.toSql(query),
				WebFormMapper.getWebFormNameMapper());
		Map<Integer, String> nameMap = new HashMap();

		for (Entry<Integer, String> entry : entries) {
			nameMap.put(entry.Key, entry.Value);
		}

		return nameMap;
	}

	@Override
	public String getFormName(int formId) {
		QueryDefinition query = WebFormQuery.getFormNameQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return (String) this.operations.queryForObject(qb.toSql(query), String.class);
	}

	@Override
	public int getElementWebFormId(int elementId) {
		QueryBuilder qb = Database.getQueryBuilder();
		QueryDefinition webFormElement = new QueryDefinition("WebFormElement");
		webFormElement.select("WebFormElement", "WebFormID");
		webFormElement.newConstraint("WebFormElement", "ElementID", Constraint.Operator.Equals, elementId);
		return (Integer) this.operations.queryForObject(qb.toSql(webFormElement), Integer.class);
	}

	@Override
	public List<WebFormCellStyle> getStyles(int formId) {
		QueryDefinition query = WebFormQuery.getStyleQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), WebFormMapper.getStyleMapper());
	}

	@Override
	public List<WebFormDefinition> getViewableForms() {
		UserAccount user = UserAccount.getCurrent();
		QueryDefinition idQuery = WorkflowQuery.getViewableObjectsQuery(user.getPayeeId(),
				WorkflowObject.Type.WEB_FORM);
		QueryBuilder qb = Database.getQueryBuilder();
		List<Integer> formIds = this.operations.query(qb.toSql(idQuery), RowMapperUtil.getIntegerMapper());
		if (formIds.isEmpty()) {
			return Collections.emptyList();
		} else {
			List<WebFormDefinition> forms = new ArrayList();
			Map<Integer, String> formNameMap = this.getFormNameMap();

			for (int formId : formIds) {
				forms.add(new WebFormDefinition(formId, formNameMap.get(formId)));
			}

			return forms;
		}
	}

	@Override
	public WebFormFilter getWorkflowFilter(int formId) {
		QueryDefinition query = WebFormQuery.getWorkflowFilterQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		List<WebFormFilter> result = this.operations.query(qb.toSql(query), WebFormMapper.getFilterMapper());
		return result.isEmpty() ? null : (WebFormFilter) result.get(0);
	}

	@Override
	public boolean hasExportFilter(int formId) {
		QueryDefinition exportFilterQuery = WebFormQuery.getExportFilterQuery(formId);
		QueryBuilder qbExport = Database.getQueryBuilder();
		List<Integer> resultExportFilter = this.operations.query(qbExport.toSql(exportFilterQuery),
				RowMapperUtil.getIntegerMapper());
		QueryDefinition sourceFilterQuery = WebFormQuery.getSourceFilterIdsQuery(formId);
		QueryBuilder qbSource = Database.getQueryBuilder();
		List<Integer> resultSourceFilter = this.operations.query(qbSource.toSql(sourceFilterQuery),
				RowMapperUtil.getIntegerMapper());
		boolean matchFound = false;

		for (Integer resultFromEF : resultExportFilter) {
			for (Integer resultFromSF : resultSourceFilter) {
				if (resultFromEF == resultFromSF) {
					return true;
				}
			}
		}

		return matchFound;
	}

	@Override
	public boolean hasSimpleFilter(int formId) {
		QueryDefinition query = WebFormQuery.getFilterCountQuery(formId, WebFormFilter.FilterType.SIMPLE);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) > 0;
	}

	@Override
	public boolean hasWorkflowFilter(int formId) {
		QueryDefinition query = WebFormQuery.getFilterCountQuery(formId, WebFormFilter.FilterType.WORKFLOW);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) > 0;
	}

	@Override
	public boolean isFilterFirst(int formId) {
		QueryDefinition query = WebFormQuery.getFilterFirstQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) > 0;
	}

	@Override
	public WebFormDefinition loadFormDefinition(int formId, Map<Integer, String> filterValues,
			LinkTabVerifier linkTabVerifier) {
		WebFormCache cache = new WebFormCache(this.ds, this.schemaDao);
		List<WebFormFilter> formFilters = this.getFilters(formId);
		Map<String, Port> portMap = this.portDao.getPortMap();
		ElementProperties elementProps = new ElementProperties();
		elementProps.addInputRules(this.getInputRules(formId));
		elementProps.addColumnOptions(this.getColumnOptions(formId));
		elementProps.addElementFilters(this.getElementFilters(formId));
		QueryDefinition query = WebFormQuery.getFormQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		WebFormDefinition definition = (WebFormDefinition) this.operations.queryForObject(qb.toSql(query),
				WebFormMapper.getDefinitionMapper());
		definition.addElements(this.getAdminElements(formId, cache));
		definition.addElements(this.getResourceElements(formId));
		definition.addElements(this.getSinkElements(formId, cache, elementProps));
		definition.addElements(this.getSourceElements(formId, formFilters, filterValues, cache, elementProps, portMap,
				linkTabVerifier));
		definition.addElements(this.getTextElements(formId, linkTabVerifier));
		definition.addElements(this.getValueElements(formId, formFilters, filterValues, cache, elementProps, portMap));
		definition.setjavaScriptText(this.getJavascriptText(formId));
		definition.addSpans(this.getCellSpans(formId));
		return definition;
	}

	@Override
	public void submit(int formId, Map<Integer, String> filterValues, List<CellValue> cellValues,
			LinkTabVerifier linkTabVerifier)
			throws DataSubmitException, GlobalLockException, DatabaseConcurrencyException, CycleException {
		WebFormCache cache = new WebFormCache(this.ds, this.schemaDao);
		List<WebFormFilter> formFilters = this.getFilters(formId);
		Map<String, Port> portMap = this.portDao.getPortMap();
		ElementProperties elementProps = new ElementProperties();
		elementProps.addInputRules(this.getInputRules(formId));
		elementProps.addColumnOptions(this.getColumnOptions(formId));
		elementProps.addElementFilters(this.getElementFilters(formId));
		boolean isGlobalLocked = this.concurrencyDao.isGlobalLocked();
		boolean isFormProtected = this.isFormProtected(formId);
		UserInput input = new UserInput(this.getAdminElements(formId, cache), this.getSourceElements(formId,
				formFilters, filterValues, cache, elementProps, portMap, linkTabVerifier),
				this.getSinkElements(formId, cache, elementProps));
		input.distribute(cellValues, isGlobalLocked, isFormProtected);
		IChangeSet changes = this.changeBuilder.getChanges(formId, this.getFormName(formId), formFilters, filterValues,
				input, portMap, cache, isFormProtected);
		changes.commit();
		this.adminQueue.process(formId, input, cache, this.historyDao);
	}

	private List<WebFormAdmin> getAdminElements(int formId, final WebFormCache cache) {
		QueryDefinition query = WebFormQuery.getAdminQuery(formId);
		final QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), new RowMapper<WebFormAdmin>() {
			@Override
			public WebFormAdmin mapRow(ResultSet rs, int rowNumber) throws SQLException {
				int elementId = rs.getInt("ElementID");
				String targetTable = rs.getString("TargetTable");
				WebFormAdmin admin = new WebFormAdmin(elementId, rs.getInt("Row"), rs.getInt("Column"),
						WebFormMapper.getStyleMapper().mapRow(rs, rowNumber), cache.getTable(targetTable),
						JdbcWebFormDaoImpl.this.messages);
				if (JdbcWebFormDaoImpl.this.isEnabledForWDE(targetTable)) {
					QueryDefinition dataQuery = WebFormQuery.getAdminDataQuery(admin.getTable().getName());
					dataQuery.limitTo(1001);
					SqlRowSet data = JdbcWebFormDaoImpl.this.operations.queryForRowSet(qb.toSql(dataQuery));
					admin.setData(data);
				}

				return admin;
			}
		});
	}

	private List<CellSpan> getCellSpans(int formId) {
		QueryDefinition query = WebFormQuery.getCellSpanQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), WebFormMapper.getCellSpanMapper());
	}

	private List<ColumnOptions> getColumnOptions(int formId) {
		QueryDefinition query = WebFormQuery.getColumnOptionsQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), WebFormMapper.getColumnOptionsMapper());
	}

	private List<EditableColumn> getEditableColumns(final int formId, WebFormElement element) {
		if (!(element instanceof WebFormSink)) {
			if (element instanceof WebFormSource) {
				QueryDefinition query = WebFormQuery.getEditableColumnQuery(element.getId());
				QueryBuilder qb = Database.getQueryBuilder();
				return this.operations.query(qb.toSql(query), new RowMapper<EditableColumn>() {
					@Override
					public EditableColumn mapRow(ResultSet rs, int rowNumber) throws SQLException {
						String table = rs.getString("Table");
						String name = rs.getString("Column");
						boolean isComment = JdbcWebFormDaoImpl.this.isComment(table, name);
						List<SelectOption> pickListOptions = JdbcWebFormDaoImpl.this.getPickListOptions(formId, table,
								name);
						EditableColumn editableColumn = new EditableColumn(rs.getInt("Index"), table, name, isComment,
								pickListOptions);
						return editableColumn;
					}
				});
			} else {
				Assert.state(false);
				return Collections.emptyList();
			}
		} else {
			WebFormSink sink = (WebFormSink) element;
			List<EditableColumn> editableColumns = new ArrayList();

			for (ColumnDefinition column : sink.getTable().getColumns()) {
				String table = column.getTable();
				String name = column.getName();
				boolean isComment = this.isComment(table, name);
				List<SelectOption> pickListOptions = this.getPickListOptions(formId, table, name);
				EditableColumn editableColumn = new EditableColumn(column.getIndex(), table, name, isComment,
						pickListOptions);
				editableColumns.add(editableColumn);
			}

			return editableColumns;
		}
	}

	private boolean isComment(String table, String column) {
		CustomType type = this.customizeDao.getColumnType(table, column);
		if (type == null) {
			return column.equals("Comment");
		} else {
			return type == CustomType.COMMENT;
		}
	}

	private List<WebFormFilter> getElementFilters(int formId) {
		QueryDefinition query = WebFormQuery.getElementFilterQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), WebFormMapper.getElementFilterMapper());
	}

	private List<InputRule> getInputRules(int formId) {
		QueryDefinition query = WebFormQuery.getInputRuleQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), WebFormMapper.getRuleMapper());
	}

	private List<SelectOption> getPickListOptions(int formId, String table, String column) {
		Reference reference = this.referenceDao.getReference(table, column);
		if (reference == null) {
			if (table.equals("Account_") && column.equals("DrCr_")) {
				List<SelectOption> options = new ArrayList();
				options.add(new SelectOption((String) null, "Debit"));
				options.add(new SelectOption((String) null, "Credit"));
				return options;
			} else {
				return null;
			}
		} else {
			boolean isPayeePickList = reference.getReferencedTable().equals("Payee_")
					&& reference.getReferencedColumn().equals("PayeeID_");
			boolean restrictPayees = this.configDao.getBooleanValue(ConfigDao.Key.WEB_FORM_RESTRICT_PAYEES);
			if (isPayeePickList && restrictPayees) {
				WebFormFilter filter = this.getWorkflowFilter(formId);
				if (filter != null) {
					return this.pickListDao.getWorkflowOptions(filter.getPlanId());
				}
			}

			BufferMerger bufferMerger = this.getBufferMerger();
			return this.pickListDao.getWebFormOptions(table, column, bufferMerger);
		}
	}

	private List<WebFormResource> getResourceElements(int formId) {
		QueryDefinition query = WebFormQuery.getResourceQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), WebFormMapper.getResourceMapper());
	}

	private List<WebFormSink> getSinkElements(final int formId, final WebFormCache cache,
			final ElementProperties elementProps) {
		QueryDefinition query = WebFormQuery.getSinkQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), new RowMapper<WebFormSink>() {
			@Override
			public WebFormSink mapRow(ResultSet rs, int rowNumber) throws SQLException {
				int elementId = rs.getInt("ElementID");
				WebFormSink sink = new WebFormSink(elementId, rs.getInt("Row"), rs.getInt("Column"),
						WebFormMapper.getStyleMapper().mapRow(rs, rowNumber),
						cache.getTable(rs.getString("TableName")));
				sink.addRules(elementProps.getInputRules(elementId));
				sink.configureColumns(elementProps.getColumnOptions(elementId));
				sink.configureEditableColumns(JdbcWebFormDaoImpl.this.getEditableColumns(formId, sink));
				return sink;
			}
		});
	}

	private List<WebFormSource> getSourceElements(final int formId, final List<WebFormFilter> formFilters,
			final Map<Integer, String> filterValues, final WebFormCache cache, final ElementProperties elementProps,
			final Map<String, Port> portMap, final LinkTabVerifier linkTabVerifier) {
		final BufferMerger bufferMerger = new BufferMerger(this.schemaDao, this.concurrencyDao, cache, portMap,
				this.operations);
		QueryDefinition query = WebFormQuery.getSourceQuery(formId);
		final QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), new RowMapper<WebFormSource>() {
			@Override
			public WebFormSource mapRow(ResultSet rs, int rowNumber) throws SQLException {
				int elementId = rs.getInt("ElementID");
				SourceDefinition sourceDefinition = null;

				try {
					sourceDefinition = SourceDefinitionParser.getSourceDefinition(rs.getString("Query"));
				} catch (XMLStreamException e) {
					throw new RuntimeException(e);
				}

				String linksXml = rs.getString("Links");
				List<Link> links = null;
				if (linksXml != null) {
					try {
						LinkParser linkParser = new LinkParser(linkTabVerifier);
						linkParser.Open();
						links = linkParser.UnmarshalLinks(linksXml);
					} catch (Exception e) {
						throw new SQLException(e);
					}
				}

				WebFormSource source = new WebFormSource(elementId, rs.getInt("Row"), rs.getInt("Column"),
						WebFormMapper.getStyleMapper().mapRow(rs, rowNumber), sourceDefinition,
						elementProps.getElementFilters(elementId), links);
				if (!JdbcWebFormDaoImpl.this.suppressData(formFilters, source.getFilters(), filterValues)) {
					SourceTransformer transformer = new SourceTransformer(JdbcWebFormDaoImpl.this.schemaDao,
							source.getDefinition(), cache, portMap, bufferMerger);
					transformer.mergeWithWFBuffer();
					transformer.selectKeyColumns();
					transformer.orderByKeyColumns();
					transformer.applyFilters(formFilters, source.getFilters(), filterValues);
					transformer.remapQuery();
					QueryDefinition dataQuery = source.getDefinition().getQuery();
					dataQuery.limitTo(1001);
					String mainSource = source.getDefinition().getMainSource();
					if (!mainSource.startsWith("_Port")) {
						if (!JdbcWebFormDaoImpl.this.sourceKeyColumns.containsKey(mainSource)) {
							JdbcWebFormDaoImpl.this.sourceKeyColumns.put(mainSource,
									JdbcWebFormDaoImpl.this.schemaDao.getKeyColumns(mainSource));
						}

						dataQuery.addSelect(
								QuerySourceFetch.generateHashQuery(mainSource, JdbcWebFormDaoImpl.this.schemaDao,
										JdbcWebFormDaoImpl.this.customizeDao.isEffectiveDated(mainSource)));
					}

					SqlRowSet data = JdbcWebFormDaoImpl.this.operations.queryForRowSet(qb.toSql(dataQuery));
					source.setData(data);
					source.addRules(elementProps.getInputRules(elementId));
					source.configureColumns(elementProps.getColumnOptions(elementId));
					source.configureEditableColumns(JdbcWebFormDaoImpl.this.getEditableColumns(formId, source));
				}

				return source;
			}
		});
	}

	private List<WebFormText> getTextElements(int formId, final LinkTabVerifier linkTabVerifier) {
		QueryDefinition query = WebFormQuery.getTextQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), new RowMapper<WebFormText>() {
			@Override
			public WebFormText mapRow(ResultSet rs, int rowNumber) throws SQLException {
				String text = rs.getString("Text");
				if (Database.getSyntax().isEmptyString(text)) {
					text = "";
				}

				int elementId = rs.getInt("ElementID");
				int row = rs.getInt("Row");
				int col = rs.getInt("Column");
				WebFormCellStyle cellStyle = WebFormMapper.getStyleMapper().mapRow(rs, rowNumber);
				String linkXml = rs.getString("Link");
				Link link = null;
				if (linkXml != null) {
					try {
						LinkParser linkParser = new LinkParser(linkTabVerifier);
						linkParser.Open();
						link = linkParser.UnmarshalLink(linkXml);
					} catch (Exception e) {
						throw new SQLException(e);
					}
				}

				return new WebFormText(elementId, row, col, cellStyle, text, link);
			}
		});
	}

	private String getJavascriptText(int formId) {
		QueryDefinition query = WebFormQuery.getJavaScriptQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		String result = (String) this.operations.queryForObject(qb.toSql(query), RowMapperUtil.getStringMapper());
		return result;
	}

	private List<WebFormValue> getValueElements(int formId, final List<WebFormFilter> formFilters,
			final Map<Integer, String> filterValues, final WebFormCache cache, final ElementProperties elementProps,
			final Map<String, Port> portMap) {
		final BufferMerger bufferMerger = new BufferMerger(this.schemaDao, this.concurrencyDao, cache, portMap,
				this.operations);
		QueryDefinition query = WebFormQuery.getValueQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.query(qb.toSql(query), new RowMapper<WebFormValue>() {
			@Override
			public WebFormValue mapRow(ResultSet rs, int rowNumber) throws SQLException {
				int elementId = rs.getInt("ElementID");
				List<WebFormFilter> elementFilters = elementProps.getElementFilters(elementId);
				BigDecimal value = null;
				if (!JdbcWebFormDaoImpl.this.suppressData(formFilters, elementFilters, filterValues)) {
					SourceDefinition source;
					try {
						source = SourceDefinitionParser.getSourceDefinition(rs.getString("_ValueQuery"));
					} catch (XMLStreamException e) {
						throw new RuntimeException(e);
					}

					ValueCalculator.Operation op = ValueCalculator.Operation.values()[rs.getInt("Operation")];
					SourceTransformer transformer = new SourceTransformer(JdbcWebFormDaoImpl.this.schemaDao, source,
							cache, portMap, bufferMerger);
					transformer.mergeWithWFBuffer();
					transformer.applyFilters(formFilters, elementFilters, filterValues);
					transformer.remapQuery();
					ValueCalculator calculator = new ValueCalculator(JdbcWebFormDaoImpl.this.ds, source, op);
					value = calculator.calculate();
				}

				return new WebFormValue(elementId, rs.getInt("Row"), rs.getInt("Column"),
						WebFormMapper.getStyleMapper().mapRow(rs, rowNumber), value,
						new NumericFormat(rs.getInt("_ValueStyle"), rs.getInt("_ValueScale")), elementFilters);
			}
		});
	}

	private boolean isEnabledForWDE(String table) {
		QueryDefinition query = new QueryDefinition("WebDataEditColumn");
		query.selectCount();
		query.newConstraint("WebDataEditColumn", "TableName", Constraint.Operator.Equals, table);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) > 0;
	}

	private boolean isFormProtected(int formId) {
		QueryDefinition query = WebFormQuery.getProtectionQuery(formId);
		QueryBuilder qb = Database.getQueryBuilder();
		return this.operations.queryForObject(qb.toSql(query), Integer.class) > 0;
	}

	private boolean suppressData(List<WebFormFilter> formFilters, List<WebFormFilter> elementFilters,
			Map<Integer, String> filterValues) {
		Iterator<WebFormFilter> iter = elementFilters.iterator();

		for (int i = 0; i < formFilters.size(); ++i) {
			if (elementFilters.contains(formFilters.get(i))) {
				WebFormFilter filter = iter.next();
				if (filter.isWorkflow()) {
					if (filterValues.isEmpty()) {
						return true;
					}

					int filterId = filter.getId();
					if (!filterValues.containsKey(filterId)) {
						return true;
					}

					String value = filterValues.get(filterId);
					if (value.length() == 0) {
						return true;
					}

					Set<String> authorizedPayees = this.workflowDao.getAuthorizedPayeeIds(filter.getPlanId());
					if (!authorizedPayees.contains(value)) {
						return true;
					}
				}
			}
		}

		return false;
	}
}
