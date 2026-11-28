package com.varicent.reporting.dao.jdbc;

import org.springframework.util.Assert;

public class DataGridInputRule {
	private final int id;
	private final int reportId;
	private final String datagrid;
	private final String table;
	private final String column;
	private final Operator operator;
	private final Type type;
	private final String value;

	public DataGridInputRule(int id, int reportId, String table, String column, Operator operator, Type type,
			String value, String datagrid) {
		this.id = id;
		this.reportId = reportId;
		this.table = table;
		this.column = column;
		this.operator = operator;
		this.type = type;
		this.value = value;
		this.datagrid = datagrid;
	}

	public String getColumn() {
		return this.column;
	}

	public int getReportId() {
		return this.reportId;
	}

	public int getId() {
		return this.id;
	}

	public Operator getOperator() {
		return this.operator;
	}

	public String getTable() {
		return this.table;
	}

	public Type getType() {
		return this.type;
	}

	public String getValue() {
		return this.value;
	}

	public String getDataGrid() {
		return this.datagrid;
	}

	public static enum Operator {
		LESS_THAN("<"), LESS_THAN_EQUALS("<="), EQUALS("="), NOT_EQUALS("<>"), GREATER_THAN(">"),
		GREATER_THAN_EQUALS(">="), IS_NULL("=== \"\""), IS_NOT_NULL("!== \"\"");

		private final String symbol;

		public static Operator toOperator(String symbol) {
			if (symbol.equals(LESS_THAN.symbol)) {
				return LESS_THAN;
			} else if (symbol.equals(LESS_THAN_EQUALS.symbol)) {
				return LESS_THAN_EQUALS;
			} else if (symbol.equals(EQUALS.symbol)) {
				return EQUALS;
			} else if (symbol.equals(NOT_EQUALS.symbol)) {
				return NOT_EQUALS;
			} else if (symbol.equals(GREATER_THAN.symbol)) {
				return GREATER_THAN;
			} else if (symbol.equals(GREATER_THAN_EQUALS.symbol)) {
				return GREATER_THAN_EQUALS;
			} else if (!symbol.equals(IS_NULL.symbol) && !symbol.equals("IS NULL")) {
				return !symbol.equals(IS_NOT_NULL.symbol) && !symbol.equals("IS NOT NULL") ? EQUALS : IS_NOT_NULL;
			} else {
				return IS_NULL;
			}
		}

		private Operator(String symbol) {
			this.symbol = symbol;
		}

		public boolean hasRHS() {
			return this != IS_NULL && this != IS_NOT_NULL;
		}

		public static String operation(String symbol) {
			if (symbol.equals(LESS_THAN.symbol)) {
				return "<";
			} else if (symbol.equals(LESS_THAN_EQUALS.symbol)) {
				return "<=";
			} else if (symbol.equals(EQUALS.symbol)) {
				return "==";
			} else if (symbol.equals(NOT_EQUALS.symbol)) {
				return "!=";
			} else if (symbol.equals(GREATER_THAN.symbol)) {
				return ">";
			} else if (symbol.equals(GREATER_THAN_EQUALS.symbol)) {
				return ">=";
			} else if (!symbol.equals(IS_NULL.symbol) && !symbol.equals("IS NULL")) {
				return !symbol.equals(IS_NOT_NULL.symbol) && !symbol.equals("IS NOT NULL") ? "==" : IS_NOT_NULL.symbol;
			} else {
				return IS_NULL.symbol;
			}
		}

		@Override
		public String toString() {
			if (!this.symbol.equals(IS_NULL.symbol) && !this.symbol.equals("IS NULL")) {
				if (!this.symbol.equals(IS_NOT_NULL.symbol) && !this.symbol.equals("IS NOT NULL")) {
					return !this.symbol.equals(EQUALS.symbol) && !this.symbol.equals("==") ? operation(this.symbol)
							: "=";
				} else {
					return "is not empty";
				}
			} else {
				return "is empty";
			}
		}

		public String getSymbol() {
			return this.symbol;
		}
	}

	public static enum Type {
		STRING, NUMERIC, DATE, FIELD, SCALAR;

		public int toSqlType() {
			switch (this) {
			case STRING:
				return 12;
			case NUMERIC:
				return 3;
			case DATE:
				return 91;
			case SCALAR:
			case FIELD:
			default:
				Assert.state(false);
				return 0;
			}
		}
	}
}
