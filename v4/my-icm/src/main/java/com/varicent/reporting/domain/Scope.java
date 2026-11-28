package com.varicent.reporting.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

import org.apache.commons.lang.StringUtils;
import org.springframework.util.Assert;

import com.varicent.BPM.domain.GenerateBPMHistoryDataStore;
import com.varicent.common.port.domain.Port;
import com.varicent.common.port.domain.PortSourceResolver;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.tab.domain.LinkTabVerifier;
import com.varicent.common.time.domain.TimePeriod;
import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.Constants;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.customize.dao.CustomizeDao;
import com.varicent.customize.domain.CustomType;
import com.varicent.reporting.dao.jdbc.BaseBufferMerger;
import com.varicent.reporting.dao.jdbc.BaseQuerySource;
import com.varicent.reporting.dao.jdbc.DataGridInputRule;
import com.varicent.reporting.dao.jdbc.ILazyLoadedAction;
import com.varicent.reporting.dao.jdbc.InputRowDataEntry;
import com.varicent.workflow.domain.GenerateMasterWorkflowDisputeDataStore;

public class Scope {
	private final int reportId;
	private final Map<String, ScopeObject> values;
	private final Set<String> parameterNames;
	private final Map<String, List<TimePeriod>> calendars;
	private final Map<String, Port> ports;
	private final Map<Integer, SourceDefinition> dataStores;
	private PortSourceResolver portResolver;
	private Map<String, ILazyLoadedAction> lazyLoadedActions;
	private Map<String, List<String>> actionParameterDependencies;
	private Set<String> parameterBasedValues;
	private HashMap<String, String> sourceToTableMap;
	private HashMap<String, List<SelectOption>> editableGridPicklistOptions;
	private HashMap<Integer, Boolean> gridIsVerticalMap;
	private HashMap<String, List<DataGridInputRule>> gridInputRuleMap;
	private HashMap<String, HashMap<String, String>> tableAliasToColumnMap;
	private HashMap<String, HashMap<String, String>> mainTableColumnToAliasMap;
	private HashMap<String, ColumnTypeMap> sourceColumnTypeMap;
	private HashMap<String, List<ColumnDefinition>> sourceKeyMap;
	private List<WebReportTableEdit> tableEditList;
	private List<String> bufferTables;
	private Stack<String> layoutStack;
	private HashMap<String, Boolean> isViewableMap;
	private HashMap<String, Boolean> isEditableMap;
	private HashMap<String, BaseBufferMerger> sourceToBufferMergerMap;
	private HashMap<String, ColumnTypeMap> tableColumnTypeMap;
	private Map<String, Integer> sourceToRowCountMap;
	private boolean ignorePagination = false;
	private boolean inquiryEnabledForReport = false;
	private LinkTabVerifier linkTabVerifier;

	public boolean isIgnorePagination() {
		return this.ignorePagination;
	}

	public boolean inquiryEnabledForReport() {
		return this.inquiryEnabledForReport;
	}

	public void setInquiryEnabledForReport(boolean enabled) {
		this.inquiryEnabledForReport = enabled;
	}

	public void setIgnorePagination(boolean ignorePagination) {
		this.ignorePagination = ignorePagination;
	}

	public Scope(int reportId) {
		this.reportId = reportId;
		this.values = new HashMap();
		this.parameterNames = new HashSet();
		this.calendars = new HashMap();
		this.ports = new HashMap();
		this.portResolver = new PortSourceResolver(new ArrayList());
		this.dataStores = new HashMap();
		this.actionParameterDependencies = new HashMap();
		this.lazyLoadedActions = new HashMap();
		this.sourceToTableMap = new HashMap();
		this.editableGridPicklistOptions = new HashMap();
		this.gridIsVerticalMap = new HashMap();
		this.layoutStack = new Stack();
		this.tableEditList = new ArrayList();
		this.tableAliasToColumnMap = new HashMap();
		this.mainTableColumnToAliasMap = new HashMap();
		this.gridInputRuleMap = new HashMap();
		this.tableColumnTypeMap = new HashMap();
		this.sourceColumnTypeMap = new HashMap();
		this.sourceKeyMap = new HashMap();
		this.parameterBasedValues = new HashSet();
		this.isEditableMap = new HashMap();
		this.isViewableMap = new HashMap();
		this.sourceToBufferMergerMap = new HashMap();
		this.dataStores.put(GenerateBPMHistoryDataStore.GetID(), GenerateBPMHistoryDataStore.GenerateBPMHistoryDS());
		this.dataStores.put(GenerateMasterWorkflowDisputeDataStore.GetID(),
				GenerateMasterWorkflowDisputeDataStore.GenerateMasterWorkflowDisputeDS());
		this.sourceToRowCountMap = new HashMap();
		this.linkTabVerifier = null;
	}

	public boolean isValFromScalarParameter(String name) {
		return this.parameterBasedValues.contains(name) || this.actionParameterDependencies.containsKey(name);
	}

	public void add(String name, BigDecimal value) {
		this.values.put(name, new ScopeObject(Scope.Type.DECIMAL, value));
	}

	public void add(String name, BigDecimal value, boolean isParameterBased) {
		this.add(name, value);
		if (isParameterBased) {
			this.parameterBasedValues.add(name);
		}

	}

	public void add(String name, DataTable value) {
		this.values.put(name, new ScopeObject(Scope.Type.DATATABLE, value));
	}

	public void add(String name, Date value) {
		this.values.put(name, new ScopeObject(Scope.Type.DATE, value));
	}

	public void add(String name, Type type, Object value) {
		this.values.put(name, new ScopeObject(type, value));
	}

	public void add(String name, Type type, Object value, boolean isParameterBased) {
		this.add(name, type, value);
		if (isParameterBased) {
			this.parameterBasedValues.add(name);
		}

	}

	public void add(String name, Literal value) {
		switch (value.getType()) {
		case DECIMAL:
			this.add(name, (BigDecimal) value.getValue());
			break;
		case LONG_STRING:
		case STRING:
			this.add(name, (String) value.getValue());
			break;
		case DATE:
			this.add(name, (Date) value.getValue());
			break;
		default:
			Assert.state(false);
		}

	}

	public void add(String name, Literal value, boolean isParameterBased) {
		this.add(name, value);
		if (isParameterBased) {
			this.parameterBasedValues.add(name);
		}

	}

	public void add(String name, String value) {
		this.values.put(name, new ScopeObject(Scope.Type.STRING, value));
	}

	public boolean hasBufferTablesIsKnown() {
		return this.bufferTables != null;
	}

	public boolean getHasBufferTables() {
		return this.bufferTables.size() > 0;
	}

	public void setBufferTables(List<String> bufferTables) {
		this.bufferTables = bufferTables;
	}

	public List<String> getBufferTables() {
		return this.bufferTables;
	}

	public void add(WebReportTableEdit edit) {
		this.tableEditList.add(edit);
	}

	public void addAllTableColumnType(String tableName, String sourceName, List<String> columnNames,
			CustomizeDao customizeDao) {
		if (!this.sourceColumnTypeMap.containsKey(sourceName)) {
			this.sourceColumnTypeMap.put(sourceName, new ColumnTypeMap(sourceName));
		}

		for (String columnName : columnNames) {
			if (this.sourceColumnTypeMap.get(sourceName).getColumnType(columnName) == null) {
				CustomType ct = customizeDao.getColumnType(sourceName, columnName);
				this.sourceColumnTypeMap.get(sourceName).addColumnType(columnName, ct);
			}

			this.addTableColumnType(tableName, columnName,
					this.sourceColumnTypeMap.get(sourceName).getColumnType(columnName));
		}

	}

	public void addTableColumnType(String tableName, String columnName, CustomType ct) {
		if (!this.tableColumnTypeMap.containsKey(tableName)) {
			this.tableColumnTypeMap.put(tableName, new ColumnTypeMap(tableName));
		}

		this.tableColumnTypeMap.get(tableName).addColumnType(columnName, ct);
	}

	public CustomType getTableColumnType(String tableName, String dsAliasedName) throws ReportOverLimitException {
		String dbColumnName = this.getDBColumnName(tableName, dsAliasedName);
		if (!this.tableColumnTypeMap.containsKey(tableName)) {
			return CustomType.TEXT;
		} else {
			CustomType ret = this.tableColumnTypeMap.get(tableName).getColumnType(dbColumnName);
			return ret == null ? CustomType.TEXT : ret;
		}
	}

	public List<WebReportTableEdit> getTableEditList() {
		return this.tableEditList;
	}

	public Boolean IsColumnEditable(String gridName, String columnName) {
		if (this.tableEditList != null && this.tableEditList.size() > 0) {
			for (WebReportTableEdit element : this.tableEditList) {
				WebReportTableEdit editInfo = element;
				if (editInfo.getDataGrid().equals(gridName)
						&& StringUtils.startsWith(editInfo.getColumn(), columnName)) {
					return editInfo.getAllowRowEdit();
				}
			}
		}

		return false;
	}

	public void addCalendars(Map<String, List<TimePeriod>> calendars) {
		for (Map.Entry<String, List<TimePeriod>> entry : calendars.entrySet()) {
			if (!this.calendars.containsKey(entry.getKey())) {
				this.calendars.put(entry.getKey(), entry.getValue());
			}
		}

	}

	public void addPorts(Map<String, Port> portMap) {
		for (Map.Entry<String, Port> port : portMap.entrySet()) {
			if (!this.ports.containsKey(port.getKey())) {
				this.ports.put(port.getKey(), port.getValue());
			}
		}

		this.portResolver = new PortSourceResolver(portMap.values());
	}

	public PortSourceResolver getPortResolver() {
		return this.portResolver;
	}

	public void addDataStores(Map<Integer, SourceDefinition> dataStoreMap) {
		for (Map.Entry<Integer, SourceDefinition> dataStore : dataStoreMap.entrySet()) {
			if (!this.dataStores.containsKey(dataStore.getKey())) {
				this.dataStores.put(dataStore.getKey(), dataStore.getValue());
			}
		}

	}

	public Map<Integer, SourceDefinition> getDataStoreMap() {
		return this.dataStores;
	}

	public void addNull(String name, Type type) {
		this.values.put(name, new ScopeObject(type, (Object) null));
	}

	public void addNull(String name, Type type, boolean isParameterBased) {
		this.addNull(name, type);
		if (isParameterBased) {
			this.parameterBasedValues.add(name);
		}

	}

	public void addParameterName(String name) {
		this.parameterNames.add(name);
	}

	public boolean containsSource(String name) throws ReportOverLimitException {
		if (this.values.containsKey(name)) {
			return true;
		} else if (this.lazyLoadedActions.containsKey(name)) {
			this.loadAction(name);
			return true;
		} else {
			return false;
		}
	}

	public List<TimePeriod> getCalendar(String timeID) {
		return this.calendars.get(timeID);
	}

	public Map<String, List<TimePeriod>> getCalendars() {
		return this.calendars;
	}

	public List<TimePeriod> getTimePeriods(String timeID, String levelID) {
		List<TimePeriod> periodList = new ArrayList();

		for (TimePeriod period : this.calendars.get(timeID)) {
			if (period.getLevel().equals(levelID)) {
				periodList.add(period);
			}
		}

		return periodList;
	}

	public Map<String, Port> getPorts() {
		return this.ports;
	}

	public int getTotalRowCount(String name) throws ReportOverLimitException {
		return (Integer) this.getDataTable(name, false, false, -1, -1, (List) null, true).getObject(0, 0);
	}

	public DataTable getDataTable(String name) throws ReportOverLimitException {
		return this.getDataTable(name, false, false, -1, -1, (List) null, false);
	}

	public DataTable getDataTable(String name, boolean paginated, int startLine, int pageSize, boolean isTotalRowCount)
			throws ReportOverLimitException {
		return this.getDataTable(name, false, paginated, startLine, pageSize, (List) null, isTotalRowCount);
	}

	public DataTable getDataTable(String name, boolean hideAllRows, boolean paginated, int startLine, int pageSize)
			throws ReportOverLimitException {
		return this.getDataTable(name, hideAllRows, paginated, startLine, pageSize, (List) null, false);
	}

	public DataTable getDataTable(String name, boolean hideAllRows, boolean paginated, int startLine, int pageSize,
			List<SortColumn> sortColumn, boolean isTotalRowCount) throws ReportOverLimitException {
		ILazyLoadedAction action = null;
		if (this.lazyLoadedActions.containsKey(name)) {
			action = this.lazyLoadedActions.get(name);
			if (hideAllRows && action instanceof InputRowDataEntry) {
				((InputRowDataEntry) action).setHideAllRows(hideAllRows);
			}

			if (action instanceof BaseQuerySource) {
				((BaseQuerySource) this.lazyLoadedActions.get(name)).setIsTotalOp(isTotalRowCount);
				if (paginated) {
					((BaseQuerySource) this.lazyLoadedActions.get(name)).setPaging(paginated, startLine, pageSize,
							sortColumn);
				}
			}
		}

		ScopeObject scopeObj = this.getScopeObject(name);
		DataTable result = (DataTable) scopeObj.getValue();
		if (paginated && action instanceof BaseQuerySource) {
			((BaseQuerySource) action).disablePaging();
			this.lazyLoadedActions.put(name, action);
			this.values.remove(name);
		} else if (hideAllRows && action instanceof InputRowDataEntry) {
			((InputRowDataEntry) action).setHideAllRows(false);
			this.lazyLoadedActions.put(name, action);
			this.values.remove(name);
		}

		return result;
	}

	private void loadAction(String name) throws ReportOverLimitException {
		ILazyLoadedAction action = this.lazyLoadedActions.get(name);
		action.forceExecute(this);
		this.lazyLoadedActions.remove(name);
	}

	public ScopeObject getScopeObject(String name) throws ReportOverLimitException {
		if (this.values.containsKey(name)) {
			return this.values.get(name);
		} else if (this.lazyLoadedActions.containsKey(name)) {
			this.loadAction(name);
			return this.values.get(name);
		} else {
			return null;
		}
	}

	public boolean hasDataTable(String name) throws ReportOverLimitException {
		boolean result = this.values.containsKey(name);
		if (!result && this.lazyLoadedActions.containsKey(name)) {
			this.loadAction(name);
			result = true;
		}

		return result;
	}

	public void add(String name, ILazyLoadedAction action) {
		if (!this.lazyLoadedActions.containsKey(name)) {
			this.lazyLoadedActions.put(name, action);
		}

	}

	public Date getDateTime(String name) throws ReportOverLimitException {
		return (Date) this.getScopeObject(name).getValue();
	}

	public BigDecimal getDecimal(String name) throws ReportOverLimitException {
		return (BigDecimal) this.getScopeObject(name).getValue();
	}

	public List<String> getLevels(String timeID) {
		List<TimePeriod> periods = this.getCalendar(timeID);
		List<String> levels = new ArrayList();
		if (periods != null) {
			for (TimePeriod period : periods) {
				if (!levels.contains(period.getLevel())) {
					levels.add(period.getLevel());
				}
			}
		}

		return levels;
	}

	public void AddActionParameterDependency(String action, List<String> parameters) {
		if (parameters != null) {
			List<String> paramCopy = new ArrayList(parameters);
			if (this.actionParameterDependencies.containsKey(action)) {
				for (String param : paramCopy) {
					if (!this.actionParameterDependencies.get(action).contains(param)) {
						this.actionParameterDependencies.get(action).add(param);
					}
				}
			} else {
				this.actionParameterDependencies.put(action, paramCopy);
			}

		}
	}

	public List<String> getActionParameterDependency(String source) {
		return this.actionParameterDependencies.containsKey(source)
				? (List) this.actionParameterDependencies.get(source)
				: null;
	}

	public Object getObject(String name) throws ReportOverLimitException {
		return this.getScopeObject(name).getValue();
	}

	public TimePeriod getPeriod(String timeID, Date date, String level) {
		for (TimePeriod period : this.getCalendar(timeID)) {
			if (period.getLevel().equals(level) && period.getStarting().getTime() <= date.getTime()
					&& date.getTime() <= period.getEnding().getTime()) {
				return period;
			}
		}

		return null;
	}

	public int getReportID() {
		return this.reportId;
	}

	public boolean hasString(String name) throws ReportOverLimitException {
		return this.values.containsKey(name) && this.getType(name) == Scope.Type.STRING;
	}

	public String getString(String name) throws ReportOverLimitException {
		ScopeObject thing = this.getScopeObject(name);
		return thing != null ? (String) thing.getValue() : null;
	}

	public Literal.Type getLiteralType(String name) throws ReportOverLimitException {
		switch (this.getScopeObject(name).getType()) {
		case DECIMAL:
			return Literal.Type.DECIMAL;
		case DATE:
			return Literal.Type.DATETIME;
		case STRING:
			return Literal.Type.STRING;
		default:
			Assert.state(false);
			return Literal.Type.NULL;
		}
	}

	public Type getType(String name) throws ReportOverLimitException {
		return this.getScopeObject(name) == null ? Scope.Type.STRING : this.getScopeObject(name).getType();
	}

	public boolean isNull(String name) throws ReportOverLimitException {
		return this.getScopeObject(name) == null || this.getScopeObject(name).getValue() == null;
	}

	public boolean isNullDate(String name) throws ReportOverLimitException {
		if (this.getScopeObject(name).getType() != Scope.Type.DATE) {
			return false;
		} else {
			return this.getDateTime(name) == null || Constants.MIN_DATE.compareTo(this.getDateTime(name)) > 0;
		}
	}

	public void addSourceTableMap(String grid, String table) {
		this.sourceToTableMap.put(grid, table);
	}

	public String getTableFromSource(String grid) {
		return this.sourceToTableMap.get(grid);
	}

	public void addEditGridColumnOptions(String inputName, List<SelectOption> options) {
		this.editableGridPicklistOptions.put(inputName, options);
	}

	public HashMap<String, List<SelectOption>> getEditGridColumnOptions() {
		return this.editableGridPicklistOptions;
	}

	public void addIsVerticalPair(Integer grid, Boolean isVertical) {
		this.gridIsVerticalMap.put(grid, isVertical);
	}

	public Boolean isVertical(Integer grid) {
		return this.gridIsVerticalMap.get(grid);
	}

	public void addLayoutToStack(String name) {
		this.layoutStack.add(name);
	}

	public String popLayoutStack() {
		return this.layoutStack.pop();
	}

	public Stack<String> getLayoutStack() {
		return this.layoutStack;
	}

	public void insertTableColumnAliasMap(String source, String column, String alias) {
		if (!this.tableAliasToColumnMap.containsKey(source)) {
			this.tableAliasToColumnMap.put(source, new HashMap());
		}

		this.tableAliasToColumnMap.get(source).put(alias, column);
	}

	public String getDBColumnName(String source, String alias) throws ReportOverLimitException {
		if (!this.tableAliasToColumnMap.containsKey(source)) {
			if (!this.lazyLoadedActions.containsKey(source)) {
				return alias;
			}

			this.loadAction(source);
		}

		Map<String, String> aliasMap = this.tableAliasToColumnMap.get(source);
		return aliasMap != null && aliasMap.containsKey(alias) ? (String) aliasMap.get(alias) : alias;
	}

	public void insertMainTableColumnAliasMap(String source, String column, String alias) {
		if (!this.mainTableColumnToAliasMap.containsKey(source)) {
			this.mainTableColumnToAliasMap.put(source, new HashMap());
		}

		this.mainTableColumnToAliasMap.get(source).put(column, alias);
	}

	public String getSourceColumnAlias(String source, String column) throws ReportOverLimitException {
		if (!this.mainTableColumnToAliasMap.containsKey(source)) {
			if (!this.mainTableColumnToAliasMap.containsKey(source)) {
				return column;
			}

			this.loadAction(source);
		}

		return this.mainTableColumnToAliasMap.get(source).get(column);
	}

	public List<DataGridInputRule> getInputRules(String dataGridName) {
		return this.gridInputRuleMap.get(dataGridName);
	}

	public void addInputRules(DataGridInputRule inputRule) {
		if (!this.gridInputRuleMap.containsKey(inputRule.getDataGrid())) {
			this.gridInputRuleMap.put(inputRule.getDataGrid(), new ArrayList());
		}

		this.gridInputRuleMap.get(inputRule.getDataGrid()).add(inputRule);
	}

	public void setPermissionMaps(HashMap<String, Boolean> viewableMap, HashMap<String, Boolean> editableMap) {
		this.isViewableMap = viewableMap == null ? new HashMap() : viewableMap;
		this.isEditableMap = editableMap == null ? new HashMap() : editableMap;
	}

	public void setLinkTabVerifier(LinkTabVerifier linkTabVerifier) {
		this.linkTabVerifier = linkTabVerifier;
	}

	public HashMap<String, Boolean> getViewableMap() {
		return this.isViewableMap;
	}

	public HashMap<String, Boolean> getEditableMap() {
		return this.isEditableMap;
	}

	public void addBufferMerger(String sourceName, BaseBufferMerger merger) {
		this.sourceToBufferMergerMap.put(sourceName, merger);
	}

	public BaseBufferMerger getBufferMerger(String sourceName) {
		return this.sourceToBufferMergerMap.containsKey(sourceName)
				? (BaseBufferMerger) this.sourceToBufferMergerMap.get(sourceName)
				: null;
	}

	public Set<String> getObjectNames() {
		return this.values.keySet();
	}

	public Set<String> getParameterNames() {
		return this.parameterNames;
	}

	public int getTotalReportRowCount() {
		int total = 0;

		for (int count : this.sourceToRowCountMap.values()) {
			total += count;
		}

		return total;
	}

	public void setSourceRowCount(String source, int count) {
		this.sourceToRowCountMap.put(source, count);
	}

	public Map<String, Integer> getSourceRowCounts() {
		return this.sourceToRowCountMap;
	}

	public Type getParameterType(String key) {
		return this.values.get(key).type;
	}

	public boolean isWebFormInTheTab(Integer webFormId, Integer webTabId) {
		return this.linkTabVerifier == null ? false : this.linkTabVerifier.isWebFormInTheTab(webFormId, webTabId);
	}

	public boolean isWebReportInTheTab(Integer webReportId, Integer webTabId) {
		return this.linkTabVerifier == null ? false : this.linkTabVerifier.isWebReportInTheTab(webReportId, webTabId);
	}

	@Override
	public String toString() {
		StringBuilder sb = new StringBuilder();
		String newline = System.getProperty("line.separator");

		for (Map.Entry<String, ScopeObject> entry : this.values.entrySet()) {
			String line = entry.getKey() + " : " + entry.getValue().toString();
			sb.append(line);
			sb.append(newline);
			sb.append("<br>");
		}

		return sb.toString();
	}

	public boolean sourceKeyColumnsKnown(String mainSource) {
		return this.sourceKeyMap.containsKey(mainSource);
	}

	public List<ColumnDefinition> getKeyColumns(String mainSource) {
		return this.sourceKeyMap.get(mainSource);
	}

	public void setSourceKeyColumns(String mainSource, List<ColumnDefinition> keyCols) {
		this.sourceKeyMap.put(mainSource, keyCols);
	}

	public static enum Type {
		DECIMAL, DATE, STRING, DATATABLE;
	}

	private class ScopeObject {
		private final Type type;
		private final Object value;

		public ScopeObject(Type type, Object value) {
			this.type = type;
			this.value = value;
		}

		public Type getType() {
			return this.type;
		}

		public Object getValue() {
			return this.value;
		}

		@Override
		public String toString() {
			return this.value == null ? "" : this.value.toString() + " (" + this.type.name() + ")";
		}
	}
}
