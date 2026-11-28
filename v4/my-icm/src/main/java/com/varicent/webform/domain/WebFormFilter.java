package com.varicent.webform.domain;

import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.DataField;
import com.varicent.common.query.domain.IConstraint;
import com.varicent.common.query.domain.Literal;
import com.varicent.common.query.domain.SourceDefinition;

public class WebFormFilter {
	private final int id;
	private final String name;
	private final FilterType type;
	private final Operator operator;
	private final Display display;
	private final SourceDefinition definition;
	private int elementId;
	private String sourceTable;
	private String sourceColumn;

	public WebFormFilter(int id, String name, FilterType type, Operator operator, Display display,
			SourceDefinition definition) {
		this.id = id;
		this.name = name;
		this.type = type;
		this.operator = operator;
		this.display = display;
		this.definition = definition;
	}

	public WebFormFilter(int id, String name, FilterType type, Operator operator, Display display,
			SourceDefinition definition, int elementId, String sourceTable, String sourceColumn) {
		this(id, name, type, operator, display, definition);
		this.elementId = elementId;
		this.sourceTable = sourceTable;
		this.sourceColumn = sourceColumn;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		} else if (obj == null) {
			return false;
		} else if (this.getClass() != obj.getClass()) {
			return false;
		} else {
			WebFormFilter other = (WebFormFilter) obj;
			return this.id == other.id;
		}
	}

	public SourceDefinition getDefinition() {
		return this.definition;
	}

	public Display getDisplay() {
		return this.display;
	}

	public int getElementId() {
		return this.elementId;
	}

	public int getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	public Operator getOperator() {
		return this.operator;
	}

	public String getPlanId() {
		if (this.isSimple()) {
			return null;
		} else {
			for (IConstraint c : this.definition.getQuery().getRestriction().getConstraints()) {
				if (c instanceof Constraint) {
					Constraint constraint = (Constraint) c;
					DataField left = (DataField) constraint.getLeft();
					Literal right = (Literal) constraint.getRight();
					if (left.getColumn().equals("CompPlanID")) {
						return (String) right.getValue();
					}
				}
			}

			return null;
		}
	}

	public String getSourceColumn() {
		return this.sourceColumn;
	}

	public String getSourceTable() {
		return this.sourceTable;
	}

	@Override
	public int hashCode() {
		int result = 17;
		result = 37 * result + this.id;
		return result;
	}

	public boolean isCustom() {
		return this.type.equals(WebFormFilter.FilterType.CUSTOM);
	}

	public boolean isSimple() {
		return this.type.equals(WebFormFilter.FilterType.SIMPLE);
	}

	public boolean isWorkflow() {
		return this.type.equals(WebFormFilter.FilterType.WORKFLOW);
	}

	public static enum Display {
		SELECT, FIELD;
	}

	public static enum FilterType {
		SIMPLE, WORKFLOW, CUSTOM;
	}

	public static enum Operator {
		EQUALS, LESS_THAN, LESS_THAN_EQUALS, GREATER_THAN, GREATER_THAN_EQUALS;
	}
}
