package com.varicent.reporting.domain;

import java.math.BigDecimal;

import com.varicent.core.math.expressions.ExpressionEvaluator;
import com.varicent.core.text.NumericFormat;
import com.varicent.core.util.JavascriptFormatInfo;

public class ComputedRowInfo {
	private String columnName;
	private String displayColumnName;
	private String value;
	private boolean formula;
	private ExpressionEvaluator evaluator;
	private boolean skip;
	private BigDecimal computedValue;
	private String variableJavascript;
	private String functionJavascript;
	private int javascriptStartSuffix;
	private int javascriptEndSuffix;
	NumericFormat numericFormat;
	private JavascriptFormatInfo javascriptFormatInfo;

	public ComputedRowInfo(String columnName, String displayColumnName, String value, boolean isFormula,
			ExpressionEvaluator expression, boolean skip) {
		this.columnName = columnName;
		this.displayColumnName = displayColumnName;
		this.value = value;
		this.formula = isFormula;
		this.evaluator = expression;
		this.skip = skip;
	}

	public JavascriptFormatInfo getJavascriptFormatInfo() {
		return this.javascriptFormatInfo;
	}

	public String getColumnName() {
		return this.columnName;
	}

	public String getDisplayColumnName() {
		return this.displayColumnName;
	}

	public String getValue() {
		return this.value;
	}

	public ExpressionEvaluator getEvaluator() {
		return this.evaluator;
	}

	public boolean isSkip() {
		return this.skip;
	}

	public BigDecimal getComputedValue() {
		return this.computedValue;
	}

	public void setComputedValue(BigDecimal computedValue) {
		this.computedValue = computedValue;
	}

	public String getVariableJavascript() {
		return this.variableJavascript;
	}

	public void setVariableJavascript(String variableJavascript) {
		this.variableJavascript = variableJavascript;
	}

	public String getFunctionJavascript() {
		return this.functionJavascript;
	}

	public void setFunctionJavascript(String functionJavascript) {
		this.functionJavascript = functionJavascript;
	}

	public void setJavascriptFormatInfo(JavascriptFormatInfo javascriptFormatInfo) {
		this.javascriptFormatInfo = javascriptFormatInfo;
	}

	public NumericFormat getNumericFormat() {
		return this.numericFormat;
	}

	public void setNumericFormat(NumericFormat numericFormat) {
		this.numericFormat = numericFormat;
	}

	public int getJavascriptStartSuffix() {
		return this.javascriptStartSuffix;
	}

	public void setJavascriptStartSuffix(int javascriptStartSuffix) {
		this.javascriptStartSuffix = javascriptStartSuffix;
	}

	public int getJavascriptEndSuffix() {
		return this.javascriptEndSuffix;
	}

	public void setJavascriptEndSuffix(int javascriptEndSuffix) {
		this.javascriptEndSuffix = javascriptEndSuffix;
	}

	public boolean isFormula() {
		return this.formula;
	}
}
