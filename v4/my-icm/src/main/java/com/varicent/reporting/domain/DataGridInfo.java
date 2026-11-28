package com.varicent.reporting.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;

import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.core.util.JavascriptFormatInfo;
import com.varicent.reporting.dao.Expander.DataGridSection;
import com.varicent.reporting.dao.jdbc.BaseBufferMerger;
import com.varicent.reporting.dao.jdbc.DataFieldEdit;
import com.varicent.reporting.dao.jdbc.RowFormInsert;

public class DataGridInfo {
	public String name;
	public String dataSourceName;
	public String gridType;
	public String timeID;
	public String tableName;
	public Boolean isEditable = false;
	public Boolean showSectionHeader = false;
	public Boolean isError = false;
	public Boolean paginated = true;
	public Boolean enableShowHideColumns = false;
	public Boolean showOnlyInputRow = false;
	public Boolean atTop = false;
	public Boolean hideAllRows = false;
	public Boolean inputRowAtTop = false;
	public Boolean hasInputRow = false;
	public Boolean isVertical = false;
	public Boolean freezeTopRow = false;
	public Boolean suppressHeader = false;
	public Boolean suppressPartitionValues = false;
	public int defaultPageSize = 100;
	public BaseBufferMerger merger;
	public List<DataGridSection> sections = new ArrayList();
	public Map<String, String> hiddenColumnMap = new HashMap();
	public Map<String, String> columnNameDisplayNameMap = new HashMap();
	public List<WebReportValidationRule> validationRules = new ArrayList();
	public Map<String, ComputedRowInfo> computedRowInfoMap = new HashMap();
	public Map<String, JavascriptFormatInfo> columnFormatInfoMap = new HashMap();
	public Map<String, SourceDefinition> filters = new HashMap();
	public DataTable data;
	public List<ColumnInfo> columnMap = new ArrayList();
	public List<SortColumn> sortColumns = new ArrayList();
	public Map<String, Integer> sortColumnIndex = new HashMap();
	public HashMap<String, List<RowFormInsert>> tableInsertListMap = new HashMap();
	public HashMap<String, List<DataFieldEdit>> tableEditListMap = new HashMap();
	public HashMap<String, RowFormInsert> columnInsertMap = new HashMap();
	public Map<String, Map<String, Integer>> columnPeriodToRank = new HashMap();
	public HashMap<String, ComputedColumnInfo> computedColumnInfoMap = new HashMap();
	public boolean editable;
	public int id;
	public boolean enableExportToExcel;
	public boolean enableInquiryCopy;
	public String styleName;
	public boolean needsHeader;

	public void initialize(int id, HashMap<String, List<RowFormInsert>> tableInsertListMap,
			HashMap<String, List<DataFieldEdit>> tableEditListMap, Boolean isError) {
		this.id = id;
		this.columnMap = new ArrayList();
		this.hiddenColumnMap = new HashMap();
		this.columnPeriodToRank = new Hashtable();
		this.sortColumnIndex = new HashMap();
		this.columnFormatInfoMap = new HashMap();
		this.columnNameDisplayNameMap = new HashMap();
		this.columnInsertMap = new HashMap();
		this.tableInsertListMap = tableInsertListMap;
		this.tableEditListMap = tableEditListMap;
		this.validationRules = new ArrayList();
		this.editable = true;
		this.merger = null;
		this.isError = isError;
	}
}
