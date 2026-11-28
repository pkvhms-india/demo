package com.varicent.reporting.domain;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.ui.dao.PickListDao;
import com.varicent.core.database.schema.ColumnDefinition;
import com.varicent.core.database.support.DataRow;
import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.text.Format;
import com.varicent.reporting.dao.Expander.DataGridExpander;
import com.varicent.reporting.dao.jdbc.BaseBufferMerger;

public class PaginatedResponse {
	private String gridName;
	private DataTable table;
	private List<String> hashCodes;
	private List<ColumnInfo> columnMap;
	private Scope scope;
	private PickListDao pickListDao;
	private Map<String, Map<String, String>> picklistDescriptionCache;
	private String tableName;

	public PaginatedResponse(String gridName, DataTable table, List<String> hashCodes, List<ColumnInfo> columnMap,
			Scope scope, PickListDao pickListDao, String tableName) {
		this.gridName = gridName;
		this.table = table;
		this.hashCodes = hashCodes;
		this.columnMap = columnMap;
		this.scope = scope;
		this.pickListDao = pickListDao;
		this.picklistDescriptionCache = new HashMap();
		this.tableName = tableName;
	}

	public String getGridName() {
		return this.gridName;
	}

	public void setGridName(String gridName) {
		this.gridName = gridName;
	}

	public List<String> getHashCodes() {
		return this.hashCodes;
	}

	public DataTable getTable() {
		return this.table;
	}

	public List<ColumnInfo> getColumnMap() {
		return this.columnMap;
	}

	public Scope getScope() {
		return this.scope;
	}

	public String getLinkTarget(int colIdx, int rowIdx) {
		return colIdx < this.columnMap.size() && this.columnMap.get(colIdx).getLink() != null
				? this.columnMap.get(colIdx).getLink().getLinkTarget()
				: null;
	}

	public String getLinkUrl(int colIdx, int rowIdx) {
		try {
			return colIdx < this.columnMap.size() && this.columnMap.get(colIdx).getLink() != null
					? this.columnMap.get(colIdx).getLink().generateLinkUrl(rowIdx, this.table, this.scope)
					: null;
		} catch (ReportOverLimitException var4) {
			return null;
		}
	}

	public DataGridPage buildPage() throws ReportOverLimitException {
		DataGridPage dgPage = new DataGridPage();
		dgPage.setGridName(this.getGridName());
		List<DataRow> rows = this.getTable().getRows();
		List<ColumnDefinition> columns = this.getTable().getColumns();
		Map<String, ColumnDefinition> columnNameToDefMap = this.generateColumnNameToDefMap(columns);
		BaseBufferMerger merger = this.scope.getBufferMerger(this.tableName);
		boolean hasPendingColumn = false;
		int pendingIdx = -1;

		for (int rowIdx = 0; rowIdx < rows.size(); ++rowIdx) {
			DataGridRow row = new DataGridRow();

			for (int colInfoIdx = 0; colInfoIdx < this.columnMap.size(); ++colInfoIdx) {
				ColumnInfo info = this.columnMap.get(colInfoIdx);
				ColumnDefinition column = columnNameToDefMap.get(info.getColumnName());
				Map<String, String> allPicklistOptions = null;
				if (info.getPicklistOptions() != null) {
					if (this.picklistDescriptionCache.containsKey(info.getColumnName())) {
						allPicklistOptions = this.picklistDescriptionCache.get(info.getColumnName());
					} else {
						allPicklistOptions = DataGridExpander.convertListToMap(
								this.pickListDao.getWebReportOptions(this.tableName, info.getColumnName(),
										(SourceDefinition) null, merger, info.getPicklistOptions()));
						this.picklistDescriptionCache.put(info.getColumnName(), allPicklistOptions);
					}
				}

				int colIdx = columns.indexOf(column);
				if (column.getName().equals("_IsPending")) {
					pendingIdx = colIdx;
					hasPendingColumn = true;
				} else if (!column.getName().equals("row") && !column.getName().equals("_HashAlias")) {
					ColumnData colData = new ColumnData();
					colData.setDisplayName(column.getName());
					colData.setName(column.getName());
					colData.setValue("");
					colData.setFormat("");
					colData.setLink((String) null);
					colData.setLinkTarget((String) null);
					colData.setPicklistDisplayValue((String) null);
					if (info != null) {
						colData.setDisplayName(info.getDisplayName());
						colData.setValue(Format.asPRValueString(rows.get(rowIdx).getObject(colIdx),
								info.getNumericFormat(), info.getDateFormat()).replace("\"", "\\\""));
						String value = colData.getValue();
						if (info.getPicklistOptions() != null && allPicklistOptions != null && value != null
								&& value.length() != 0) {
							PicklistDisplayOptions picklistOptions = info.getPicklistOptions();
							String picklistDisplayValue = "";
							if (picklistOptions.getHideDescription()) {
								picklistDisplayValue = "(" + value + ")";
							} else if (picklistOptions.getHideKey()) {
								picklistDisplayValue = allPicklistOptions.get(value);
							} else {
								picklistDisplayValue = "(" + value + ") " + allPicklistOptions.get(value);
							}

							colData.setPicklistDisplayValue(picklistDisplayValue);
						}

						colData.setFormat(info.getConditionalStyle(this.getTable(), rowIdx, this.getScope()));
						colData.setLink(this.getLinkUrl(colInfoIdx, rowIdx));
						colData.setLinkTarget(this.getLinkTarget(colInfoIdx, rowIdx));
					}

					row.getColumnData().add(colData);
				}
			}

			if (this.getHashCodes() != null) {
				row.setGuid(this.getHashCodes().get(rowIdx));
			}

			if (hasPendingColumn) {
				row.setPending(rows.get(rowIdx).getValue(pendingIdx));
			}

			dgPage.getRows().add(row);
		}

		return dgPage;
	}

	private Map<String, ColumnDefinition> generateColumnNameToDefMap(List<ColumnDefinition> defs) {
		Map<String, ColumnDefinition> nameToDefMap = new HashMap();

		for (ColumnDefinition column : defs) {
			nameToDefMap.put(column.getName(), column);
		}

		return nameToDefMap;
	}
}
