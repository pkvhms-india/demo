package com.varicent.reporting.domain;

import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.math.expressions.ExpressionEvaluator;
import com.varicent.core.text.NumericFormat;

public class ComputedColumnInfo {
	private String computedColumnName;
	private String variableJavascript;
	private String functionJavascript;
	private int startSuffix;
	private int endSuffix;
	private ExpressionEvaluator evaluator;
	private boolean skipEvaluation;
	private NumericFormat numericFormat;
	private int order;

	public ComputedColumnInfo(String computedColumnName, String variableJavascript, String functionJavascript,
			int startSuffix, int endSuffix, ExpressionEvaluator evaluator, boolean skipEvaluation,
			NumericFormat numericFormat, int order) {
		this.computedColumnName = computedColumnName;
		this.variableJavascript = variableJavascript;
		this.functionJavascript = functionJavascript;
		this.startSuffix = startSuffix;
		this.endSuffix = endSuffix;
		this.evaluator = evaluator;
		this.skipEvaluation = skipEvaluation;
		this.numericFormat = numericFormat;
		this.order = order;
	}

	public NumericFormat getNumericFormat() {
		return this.numericFormat;
	}

	public String getComputedColumnName() {
		return this.computedColumnName;
	}

	public String getVariableJavascript() {
		return this.variableJavascript;
	}

	public String getFunctionJavascript() {
		return this.functionJavascript;
	}

	public int getStartSuffix() {
		return this.startSuffix;
	}

	public int getEndSuffix() {
		return this.endSuffix;
	}

	public ExpressionEvaluator getEvaluator() {
		return this.evaluator;
	}

	public boolean isSkipEvaluation() {
		return this.skipEvaluation;
	}

	public NumericFormat determineNumericFormat(DataTable data, int index, Scope scope)
			throws ReportOverLimitException {
		return null;
	}

	public int getOrder() {
		return this.order;
	}
}
