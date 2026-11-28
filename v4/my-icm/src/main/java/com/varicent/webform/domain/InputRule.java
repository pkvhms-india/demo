package com.varicent.webform.domain;

import org.springframework.util.Assert;

public class InputRule {
	private final int id;
	private final int elementId;
	private final String table;
	private final String column;
	private final Operator operator;
	private final Type type;
	private final String value;

	public InputRule(int id, int elementId, String table, String column, Operator operator, Type type, String value) {
		this.id = id;
		this.elementId = elementId;
		this.table = table;
		this.column = column;
		this.operator = operator;
		this.type = type;
		this.value = value;
	}

	public String getColumn() {
		return this.column;
	}

	public int getElementId() {
		return this.elementId;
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

	public boolean hasRHS() {
		return this.operator.hasRHS();
	}

	public static enum Operator {
		LESS_THAN("<"), LESS_THAN_EQUALS("<="), EQUALS("="), NOT_EQUALS("<>"), GREATER_THAN(">"),
		GREATER_THAN_EQUALS(">="), IS_NULL("=== 0"), IS_NOT_NULL("!== 0");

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

		public String getSymbol() {
			return this.symbol;
		}

		public boolean hasRHS() {
			return this != IS_NULL && this != IS_NOT_NULL;
		}

		@Override
		public String toString() {
			if (!this.symbol.equals(IS_NULL.symbol) && !this.symbol.equals("IS NULL")) {
				return !this.symbol.equals(IS_NOT_NULL.symbol) && !this.symbol.equals("IS NOT NULL") ? this.getSymbol()
						: "is not empty";
			} else {
				return "is empty";
			}
		}
	}

	public static enum Type {
		STRING, NUMERIC, DATE, FIELD;

		public int toSqlType() {
			switch (this) {
			case STRING:
				return 12;
			case NUMERIC:
				return 3;
			case DATE:
				return 91;
			case FIELD:
			default:
				Assert.state(false);
				return 0;
			}
		}
	}
}
