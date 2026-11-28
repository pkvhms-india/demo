package com.varicent.reporting.domain;

import com.varicent.core.math.expressions.ExpressionEvaluator;

public class WebReportValidationRule {
	private ExpressionEvaluator evaluator;
	private String errorMessage;
	private int startSuffix;
	private int endSuffix;
	private String variableJavascript;
	private String functionJavascript;
	private boolean skipEvaluation;

	public WebReportValidationRule(ExpressionEvaluator evaluator, String errorMessage, int startSuffix, int endSuffix,
			String variableJavascript, String functionJavascript, boolean skipEvaluation) {
		this.evaluator = evaluator;
		this.errorMessage = errorMessage;
		this.startSuffix = startSuffix;
		this.endSuffix = endSuffix;
		this.variableJavascript = variableJavascript;
		this.functionJavascript = functionJavascript;
		this.skipEvaluation = skipEvaluation;
	}

	public ExpressionEvaluator getEvaluator() {
		return this.evaluator;
	}

	public String getErrorMessage() {
		return this.errorMessage;
	}

	public int getStartSuffix() {
		return this.startSuffix;
	}

	public int getEndSuffix() {
		return this.endSuffix;
	}

	public boolean isSkipEvaluation() {
		return this.skipEvaluation;
	}

	public String getVariableJavascript() {
		return this.variableJavascript;
	}

	public String getFunctionJavascript() {
		return this.functionJavascript;
	}
}
