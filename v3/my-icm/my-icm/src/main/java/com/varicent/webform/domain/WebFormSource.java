package com.varicent.webform.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.opensaml.xml.util.Base64;
import org.springframework.jdbc.support.rowset.SqlRowSet;

import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.DataField;
import com.varicent.common.query.domain.IConstraint;
import com.varicent.common.query.domain.ISelectItem;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SelectItem;
import com.varicent.common.query.domain.SourceDefinition;
import com.varicent.common.ui.domain.SelectOption;
import com.varicent.core.text.Format;
import com.varicent.core.text.NumericFormat;
import com.varicent.reporting.domain.LinkParam;
import com.varicent.webform.domain.ui.Cell;
import com.varicent.webform.domain.ui.WebFormCellStyle;

public class WebFormSource extends WebFormElement implements MultiValued, Expandable, Validatable {
	private final SourceDefinition definition;
	private final ColumnOptions[] columnOptions;
	private final EditableColumn[] editableColumns;
	private final List<InputRule> rules;
	private final List<WebFormFilter> filters;
	private final List<Link> links;
	private final Map<String, Integer> columnLookup;
	private Object[] rowCache;
	private final int numColumns;
	private SqlRowSet data;
	private boolean ready;
	private boolean atRowMax;

	public WebFormSource(int id, int row, int column, WebFormCellStyle style, SourceDefinition definition,
			List<WebFormFilter> filters, List<Link> links) {
		super(id, row, column, style);
		this.definition = definition;
		int columnCount = this.getColumnCount();
		this.columnOptions = new ColumnOptions[columnCount];
		this.editableColumns = new EditableColumn[columnCount];
		int i = 0;

		for (int n = columnCount; i < n; ++i) {
			this.columnOptions[i] = new ColumnOptions(id);
		}

		this.rules = new ArrayList();
		this.filters = new ArrayList(filters);
		if (links != null) {
			this.links = new ArrayList(links);
		} else {
			this.links = Arrays.asList();
		}

		List<ISelectItem> selectItems = definition.getQuery().getSelect();
		this.numColumns = selectItems.size();
		this.columnLookup = new HashMap();
		int indexCount = 0;

		for (ISelectItem iSelectItem : selectItems) {
			SelectItem selectItem = (SelectItem) iSelectItem;
			String logicalSourceName = selectItem.getTable();
			String displaySourceName = definition.toDisplaySourceName(logicalSourceName);
			String columnSelect = selectItem.getColumn();
			if (columnSelect.startsWith("_Column")) {
				QueryDefinition innerQuery = definition.getQuery().getSource().getQuery();
				if (innerQuery != null) {
					String resultColumn = this.resolveImplicitColumn(columnSelect, innerQuery);
					if (resultColumn != null) {
						columnSelect = resultColumn;
					} else {
						for (Join join : definition.getQuery().getJoins()) {
							innerQuery = join.getSource().getQuery();
							if (innerQuery != null) {
								resultColumn = this.resolveImplicitColumn(columnSelect, innerQuery);
								if (resultColumn != null) {
									columnSelect = resultColumn;
									break;
								}
							}
						}
					}
				}
			}

			String displayColumnName = displaySourceName + "." + columnSelect;
			this.columnLookup.put(displayColumnName, indexCount++);
		}

		this.rowCache = new Object[this.numColumns];
	}

	public String resolveImplicitColumn(String columnName, QueryDefinition query) {
		SelectItem resultSelect = null;

		for (ISelectItem iSelectItem : query.getSelect()) {
			if (iSelectItem instanceof SelectItem) {
				SelectItem selectItem = (SelectItem) iSelectItem;
				if (selectItem.getAlias().equals(columnName)) {
					resultSelect = selectItem;
				}
			}
		}

		if (resultSelect != null) {
			String table = resultSelect.getTable();
			String column = resultSelect.getColumn();
			if (table.startsWith("_I")) {
				String implicitColumn = this.resolveImplicitJoin(table, query);
				if (implicitColumn != null) {
					return implicitColumn + "." + column;
				}
			}
		}

		return null;
	}

	public String resolveImplicitJoin(String tableName, QueryDefinition query) {
		DataField resultDataField = null;
		Join resultJoin = null;

		for (Join join : query.getJoins()) {
			if (join.getSource().getAlias().equals(tableName)) {
				resultJoin = join;
				break;
			}
		}

		for (IConstraint iConstraint : resultJoin.getRestriction().getConstraints()) {
			if (iConstraint instanceof Constraint) {
				Constraint constraint = (Constraint) iConstraint;
				Object left = constraint.getLeft();
				Object right = constraint.getRight();
				if (left instanceof DataField && right instanceof DataField
						&& ((DataField) right).getTable().equals(tableName)) {
					resultDataField = (DataField) left;
					break;
				}
			}
		}

		if (resultDataField != null) {
			String table = resultDataField.getTable();
			String column = resultDataField.getColumn();
			return table.startsWith("_I") ? this.resolveImplicitJoin(table, query) + "." + column : column;
		} else {
			return null;
		}
	}

	@Override
	public void addRules(Collection<? extends InputRule> c) {
		this.rules.addAll(c);
	}

	public void configureColumns(Collection<ColumnOptions> options) {
		for (ColumnOptions option : options) {
			this.columnOptions[option.getIndex()] = option;
		}

	}

	public void configureEditableColumns(Collection<EditableColumn> columns) {
		for (EditableColumn column : columns) {
			this.editableColumns[column.getIndex()] = column;
		}

	}

	@Override
	public Cell getCell(int index) {
		int localColumn = index - this.column;
		if (this.hasRow() && this.isInView(localColumn)) {
			int localRow = this.data.getRow() - 1;
			Cell cell = new Cell(this.id, localRow, localColumn, this.style);
			cell.setContent(this.getValue(localColumn));
			cell.setOriginal(this.getOriginalValue(localColumn));
			cell.setOptions(this.getOptions(localColumn));
			cell.setNumericFormat(this.getNumericFormat(this.getOriginalValue(localColumn)));
			List<SelectOption> pickList = this.getPickList(localColumn, cell.getContent());
			cell.setPickList(pickList);
			if (this.isEditable(localColumn)) {
				if (pickList != null) {
					cell.setInputType(Cell.InputType.SELECT);
				} else {
					cell.setInputType(this.isComment(localColumn) ? Cell.InputType.TEXTAREA : Cell.InputType.TEXTBOX);
				}

				String hashString = Base64.encodeBytes((byte[]) this.data.getObject(this.getColumnCount()));
				cell.setKeyId(hashString);
			}

			if (localColumn < this.links.size()) {
				Link link = this.links.get(localColumn);
				if (link != null) {
					Collection<LinkParam> origParams = link.getParams();
					Collection<LinkParam> params = new ArrayList(origParams.size());

					for (LinkParam param : origParams) {
						String paramType = param.getType();
						if (paramType.equals("RowValue")) {
							Integer lookupResult = this.columnLookup.get(param.getValue());
							if (lookupResult != null) {
								int columnIndex = lookupResult;
								Object objParamValue = this.rowCache[columnIndex];
								String paramName = param.getName();
								String paramValue = null;
								if (objParamValue != null) {
									if (objParamValue instanceof Date) {
										paramValue = Format.asShortDate((Date) objParamValue);
									} else {
										paramValue = objParamValue.toString();
									}
								}

								params.add(new LinkParam(paramName, paramType, paramValue));
							}
						} else {
							params.add(param);
						}
					}

					Link remappedLink = new Link(link.getDocument(), params);
					cell.setWebLink(remappedLink);
				}
			}

			return cell;
		} else {
			return Cell.emptyCell(this.style);
		}
	}

	@Override
	public int getColumnCount() {
		return this.definition.getQuery().getSelect().size();
	}

	public SqlRowSet getData() {
		return this.data;
	}

	public SourceDefinition getDefinition() {
		return this.definition;
	}

	public List<WebFormFilter> getFilters() {
		return this.filters;
	}

	@Override
	public int getLastColumn() {
		return this.column + this.numColumns - 1;
	}

	public String getMainSource() {
		return this.definition.getMainSource();
	}

	public ColumnOptions getOptions(int index) {
		return this.columnOptions[index];
	}

	@Override
	public Collection<InputRule> getRules() {
		return Collections.unmodifiableList(this.rules);
	}

	public boolean hasRow() {
		return this.ready;
	}

	@Override
	public boolean isAtRowMax() {
		return this.atRowMax;
	}

	@Override
	public boolean isLastRow() {
		return this.data == null ? true : this.atRowMax || this.data.isLast();
	}

	@Override
	public void nextRow() {
		if (this.data == null) {
			throw new IllegalStateException();
		} else {
			this.ready = this.data.next();
			if (this.data.getRow() > 1000) {
				this.atRowMax = true;
			}

			if (this.ready) {
				this.LoadRow();
			}

		}
	}

	private void LoadRow() {
		for (int i = 0; i < this.numColumns; ++i) {
			this.rowCache[i] = this.data.getObject(i + 1);
		}

	}

	public void reset() {
		if (this.data == null) {
			throw new IllegalStateException();
		} else {
			this.ready = this.data.first();
			if (this.ready) {
				this.LoadRow();
			}

			this.atRowMax = false;
		}
	}

	public void setData(SqlRowSet data) {
		this.data = data;
		this.ready = data != null && data.next();
		if (this.ready) {
			this.LoadRow();
		}

		this.atRowMax = false;
	}

	private List<SelectOption> getPickList(int index, String content) {
		EditableColumn editableColumn = this.editableColumns[index];
		return editableColumn == null ? new ArrayList() : editableColumn.getPickList(content);
	}

	private String getValue(int index) {
		if (this.data == null) {
			throw new IllegalStateException();
		} else {
			Object value = this.rowCache[index];
			return Format.asValueString(value, this.getNumericFormat(value));
		}
	}

	private Object getOriginalValue(int index) {
		if (this.data == null) {
			throw new IllegalStateException();
		} else {
			Object value = this.rowCache[index];
			return value;
		}
	}

	private NumericFormat getNumericFormat(Object value) {
		return !(value instanceof Number) ? null : NumericFormat.DECIMAL_SIGNIFICANT;
	}

	private boolean isComment(int index) {
		EditableColumn editableColumn = this.editableColumns[index];
		return editableColumn == null ? false : editableColumn.isComment();
	}

	private boolean isEditable(int index) {
		return this.editableColumns[index] != null;
	}

	public boolean isCellEntryEditable(int index) {
		int localColumn = index - this.column;
		return this.editableColumns[localColumn] != null;
	}

	private boolean isInView(int index) {
		return index < this.editableColumns.length;
	}
}
