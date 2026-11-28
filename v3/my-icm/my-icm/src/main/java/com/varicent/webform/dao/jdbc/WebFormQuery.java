package com.varicent.webform.dao.jdbc;

import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.Join;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.common.query.domain.SubQueryConstraint;
import com.varicent.webform.domain.WebFormFilter;

class WebFormQuery {
	private static final String WDE_TABLE_PREFIX = "_WDE_";

	public static QueryDefinition getAdminDataQuery(String targetTable) {
		String editTable = "_WDE_" + targetTable;
		QueryDefinition query = new QueryDefinition(editTable);
		query.selectAll();
		return query;
	}

	public static QueryDefinition getAdminQuery(int formId) {
		QueryDefinition query = getElementQuery(formId);
		query.select("WebFormAdmin", "TargetTable");
		Join join = new Join("WebFormAdmin", Join.Type.INNER);
		join.newConstraint("WebFormElement", "ElementID", Constraint.Operator.Equals, "WebFormAdmin", "ElementID");
		query.joinWith(join);
		return query;
	}

	public static QueryDefinition getCellSpanQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebFormCellSpan");
		query.select("WebFormCellSpan", "Row");
		query.select("WebFormCellSpan", "ColumnStart");
		query.select("WebFormCellSpan", "ColumnEnd");
		query.newConstraint("WebFormCellSpan", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getColumnOptionsQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebFormColumnOptions");
		query.select("WebFormColumnOptions", "ElementID");
		query.select("WebFormColumnOptions", "Index");
		query.select("WebFormColumnOptions", "Required");
		query.select("WebFormColumnOptions", "Width");
		Join join = new Join("WebFormElement", Join.Type.INNER);
		join.newConstraint("WebFormColumnOptions", "ElementID", Constraint.Operator.Equals, "WebFormElement",
				"ElementID");
		query.joinWith(join);
		query.newConstraint("WebFormElement", "WebFormID", Constraint.Operator.Equals, formId);
		query.orderBy("WebFormColumnOptions", "Index");
		return query;
	}

	public static QueryDefinition getEditableColumnQuery(int elementId) {
		QueryDefinition query = new QueryDefinition("WebFormEditableColumn");
		query.selectAll();
		query.newConstraint("WebFormEditableColumn", "ElementID", Constraint.Operator.Equals, elementId);
		query.orderBy("WebFormEditableColumn", "Index");
		return query;
	}

	public static QueryDefinition getElementFilterQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebFormSourceFilterMap");
		query.select("WebFormSourceFilter", "FilterID");
		query.select("WebFormSourceFilter", "Name");
		query.select("WebFormSourceFilter", "Type");
		query.select("WebFormSourceFilter", "Operator");
		query.select("WebFormSourceFilter", "Display");
		query.select("WebFormSourceFilter", "Query");
		query.select("WebFormSourceFilterMap", "ElementID");
		query.select("WebFormSourceFilterMap", "SourceTable");
		query.select("WebFormSourceFilterMap", "SourceColumn");
		Join join = new Join("WebFormSourceFilter", Join.Type.INNER);
		join.newConstraint("WebFormSourceFilterMap", "FilterID", Constraint.Operator.Equals, "WebFormSourceFilter",
				"FilterID");
		query.joinWith(join);
		Join elementJoin = new Join("WebFormElement", Join.Type.INNER);
		elementJoin.newConstraint("WebFormSourceFilterMap", "ElementID", Constraint.Operator.Equals, "WebFormElement",
				"ElementID");
		query.joinWith(elementJoin);
		query.newConstraint("WebFormElement", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getSourceFilterIdsQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebForm");
		query.select("WebFormSourceFilterMap", "FilterID");
		Join webFormElementJoin = new Join("WebFormElement", Join.Type.INNER);
		webFormElementJoin.newConstraint("WebForm", "WebFormID", Constraint.Operator.Equals, "WebFormElement",
				"WebFormID");
		query.joinWith(webFormElementJoin);
		Join webFormSourceFilterMapJoin = new Join("WebFormSourceFilterMap", Join.Type.INNER);
		webFormSourceFilterMapJoin.newConstraint("WebFormElement", "ElementID", Constraint.Operator.Equals,
				"WebFormSourceFilterMap", "ElementID");
		query.joinWith(webFormSourceFilterMapJoin);
		query.newConstraint("WebFormElement", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getExportFilterQuery(int formId) {
		String WebFormSourceFilter = "WebFormSourceFilter";
		QueryDefinition query = new QueryDefinition("WebFormSourceFilter");
		String FilterID = "FilterID";
		query.select("WebFormSourceFilter", "FilterID");
		query.select("WebFormSourceFilter", "Name");
		query.select("WebFormSourceFilter", "Type");
		query.select("WebFormSourceFilter", "Operator");
		query.select("WebFormSourceFilter", "Display");
		query.select("WebFormSourceFilter", "Query");
		String WebFormExportFilter = "WebFormExportFilter";
		Join exportJoin = new Join("WebFormExportFilter", Join.Type.INNER);
		exportJoin.newConstraint("WebFormSourceFilter", "FilterID", Constraint.Operator.Equals, "WebFormExportFilter",
				"FilterID");
		query.joinWith(exportJoin);
		query.newConstraint("WebFormExportFilter", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getFilterCountQuery(int formId, WebFormFilter.FilterType type) {
		QueryDefinition query = getFilterCountQuery(formId);
		query.newConstraint("WebFormSourceFilter", "Type", Constraint.Operator.Equals, type.ordinal());
		return query;
	}

	public static QueryDefinition getFilterFirstQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebForm");
		query.select("WebForm", "FilterFirst");
		query.newConstraint("WebForm", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getFilterQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebFormSourceFilter");
		query.select("WebFormSourceFilter", "FilterID");
		query.select("WebFormSourceFilter", "Name");
		query.select("WebFormSourceFilter", "Type");
		query.select("WebFormSourceFilter", "Operator");
		query.select("WebFormSourceFilter", "Display");
		query.select("WebFormSourceFilter", "Query");
		query.addConstraint(new SubQueryConstraint("WebFormSourceFilter", "FilterID", SubQueryConstraint.Operator.In,
				getFilterIdQuery(formId)));
		query.orderBy("WebFormSourceFilter", "FilterID");
		return query;
	}

	public static QueryDefinition getFormNameQuery() {
		QueryDefinition query = new QueryDefinition("WebForm");
		query.select("WebForm", "WebFormID");
		query.select("WebForm", "Name");
		return query;
	}

	public static QueryDefinition getFormNameQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebForm");
		query.select("WebForm", "Name");
		query.newConstraint("WebForm", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getFormQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebForm");
		query.selectAll();
		query.newConstraint("WebForm", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getInputRuleQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebFormInputRule");
		query.select("WebFormInputRule", "RuleID");
		query.select("WebFormInputRule", "ElementID");
		query.select("WebFormInputRule", "TableName");
		query.select("WebFormInputRule", "ColumnName");
		query.select("WebFormInputRule", "Operator");
		query.select("WebFormInputRule", "Type");
		query.select("WebFormInputRule", "Value");
		Join join = new Join("WebFormElement", Join.Type.INNER);
		join.newConstraint("WebFormInputRule", "ElementID", Constraint.Operator.Equals, "WebFormElement", "ElementID");
		query.joinWith(join);
		query.newConstraint("WebFormElement", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getJavaScriptQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebFormJavascript");
		query.select("WebFormJavascript", "JavascriptText");
		query.newConstraint("WebFormJavascript", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getProtectionQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebForm");
		query.select("WebForm", "Protected");
		query.newConstraint("WebForm", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getResourceQuery(int formId) {
		QueryDefinition query = getElementQuery(formId);
		query.select("WebFormResource", "Name");
		query.select("WebFormResource", "Location");
		query.select("WebFormResource", "Type");
		Join join = new Join("WebFormResource", Join.Type.INNER);
		join.newConstraint("WebFormElement", "ElementID", Constraint.Operator.Equals, "WebFormResource", "ElementID");
		query.joinWith(join);
		return query;
	}

	public static QueryDefinition getSinkQuery(int formId) {
		QueryDefinition query = getElementQuery(formId);
		query.select("WebFormSink", "TableName");
		Join join = new Join("WebFormSink", Join.Type.INNER);
		join.newConstraint("WebFormElement", "ElementID", Constraint.Operator.Equals, "WebFormSink", "ElementID");
		query.joinWith(join);
		return query;
	}

	public static QueryDefinition getSourceQuery(int formId) {
		QueryDefinition query = getElementQuery(formId);
		query.select("WebFormSource", "Query");
		query.select("WebFormSource", "Links");
		Join join = new Join("WebFormSource", Join.Type.INNER);
		join.newConstraint("WebFormElement", "ElementID", Constraint.Operator.Equals, "WebFormSource", "ElementID");
		query.joinWith(join);
		return query;
	}

	public static QueryDefinition getStyleQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebFormStyle");
		query.selectAll();
		Join join = new Join("WebFormElement", Join.Type.INNER);
		join.newConstraint("WebFormStyle", "StyleID", Constraint.Operator.Equals, "WebFormElement", "StyleID");
		query.joinWith(join);
		query.newConstraint("WebFormElement", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	public static QueryDefinition getTextQuery(int formId) {
		QueryDefinition query = getElementQuery(formId);
		query.select("WebFormText", "Text");
		query.select("WebFormText", "Link");
		Join join = new Join("WebFormText", Join.Type.INNER);
		join.newConstraint("WebFormElement", "ElementID", Constraint.Operator.Equals, "WebFormText", "ElementID");
		query.joinWith(join);
		return query;
	}

	public static QueryDefinition getValueQuery(int formId) {
		QueryDefinition query = getElementQuery(formId);
		query.select("WebFormValue", "Query", "_ValueQuery");
		query.select("WebFormValue", "Operation");
		query.select("WebFormValue", "Style", "_ValueStyle");
		query.select("WebFormValue", "Scale", "_ValueScale");
		Join join = new Join("WebFormValue", Join.Type.INNER);
		join.newConstraint("WebFormElement", "ElementID", Constraint.Operator.Equals, "WebFormValue", "ElementID");
		query.joinWith(join);
		return query;
	}

	public static QueryDefinition getWorkflowFilterQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebFormSourceFilter");
		query.select("WebFormSourceFilter", "FilterID");
		query.select("WebFormSourceFilter", "Name");
		query.select("WebFormSourceFilter", "Type");
		query.select("WebFormSourceFilter", "Operator");
		query.select("WebFormSourceFilter", "Display");
		query.select("WebFormSourceFilter", "Query");
		query.addConstraint(new SubQueryConstraint("WebFormSourceFilter", "FilterID", SubQueryConstraint.Operator.In,
				getFilterIdQuery(formId, WebFormFilter.FilterType.WORKFLOW)));
		return query;
	}

	private static QueryDefinition getElementQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebFormElement");
		query.select("WebFormElement", "ElementID");
		query.select("WebFormElement", "Row");
		query.select("WebFormElement", "Column");
		query.select("WebFormStyle", "StyleID");
		query.select("WebFormStyle", "FontFamily");
		query.select("WebFormStyle", "Style");
		query.select("WebFormStyle", "Size");
		query.select("WebFormStyle", "R");
		query.select("WebFormStyle", "G");
		query.select("WebFormStyle", "B");
		query.select("WebFormStyle", "BR");
		query.select("WebFormStyle", "BG");
		query.select("WebFormStyle", "BB");
		query.select("WebFormStyle", "Alignment");
		Join join = new Join("WebFormStyle", Join.Type.INNER);
		join.newConstraint("WebFormElement", "StyleID", Constraint.Operator.Equals, "WebFormStyle", "StyleID");
		query.joinWith(join);
		query.newConstraint("WebFormElement", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	private static QueryDefinition getFilterCountQuery(int formId) {
		QueryDefinition query = getFilterListQuery(formId);
		query.selectCount();
		return query;
	}

	private static QueryDefinition getFilterIdQuery(int formId) {
		QueryDefinition query = getFilterListQuery(formId);
		query.selectDistinct();
		query.select("WebFormSourceFilter", "FilterID");
		return query;
	}

	private static QueryDefinition getFilterIdQuery(int formId, WebFormFilter.FilterType type) {
		QueryDefinition query = getFilterIdQuery(formId);
		query.newConstraint("WebFormSourceFilter", "Type", Constraint.Operator.Equals, type.ordinal());
		return query;
	}

	private static QueryDefinition getFilterListQuery(int formId) {
		QueryDefinition query = new QueryDefinition("WebFormSourceFilter");
		Join filterJoin = new Join("WebFormSourceFilterMap", Join.Type.INNER);
		filterJoin.newConstraint("WebFormSourceFilter", "FilterID", Constraint.Operator.Equals,
				"WebFormSourceFilterMap", "FilterID");
		query.joinWith(filterJoin);
		Join elementJoin = new Join("WebFormElement", Join.Type.INNER);
		elementJoin.newConstraint("WebFormSourceFilterMap", "ElementID", Constraint.Operator.Equals, "WebFormElement",
				"ElementID");
		query.joinWith(elementJoin);
		query.newConstraint("WebFormElement", "WebFormID", Constraint.Operator.Equals, formId);
		return query;
	}

	private WebFormQuery() {
	}
}
