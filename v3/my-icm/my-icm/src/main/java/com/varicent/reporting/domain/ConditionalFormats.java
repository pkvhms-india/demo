package com.varicent.reporting.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.core.math.expressions.ExpressionEvaluator;
import com.varicent.core.text.NumericFormat;
import com.varicent.reporting.dao.jdbc.ActionParser.ExpressionParser;

public class ConditionalFormats {
	private List<ConditionalFormat> conditionalFormats = new ArrayList();

	public void addConditionalFormat(XMLStreamReader streamReader) throws XMLStreamException {
		this.conditionalFormats.add(new ConditionalFormat(streamReader));
	}

	public String getConditionalStyle(DataTable data, int index, Scope scope) throws ReportOverLimitException {
		for (ConditionalFormat format : this.conditionalFormats) {
			ExpressionEvaluator expr = format.getExpression();
			if (expr.evaluateExpression(data, index, scope)) {
				return format.getStyle();
			}
		}

		return null;
	}

	public NumericFormat getNumericFormat(DataTable data, int index, Scope scope) throws ReportOverLimitException {
		for (ConditionalFormat format : this.conditionalFormats) {
			ExpressionEvaluator expr = format.getExpression();
			if (expr.evaluateExpression(data, index, scope)) {
				return format.getNumericFormat();
			}
		}

		return null;
	}

	public NumericFormat getNumericFormatWithValue(BigDecimal value) {
		for (ConditionalFormat format : this.conditionalFormats) {
			ExpressionEvaluator expr = format.getExpression();
			if (expr.evaluateExpressionWithSingleValue(value)) {
				return format.getNumericFormat();
			}
		}

		return null;
	}

	private class ConditionalFormat {
		private ExpressionEvaluator expression;
		private String style;
		private NumericFormat numericFormat;

		public ConditionalFormat(XMLStreamReader streamReader) throws XMLStreamException {
			streamReader.nextTag();
			streamReader.next();

			while (streamReader.getEventType() == 4) {
				streamReader.next();
			}

			streamReader.nextTag();
			ExpressionParser parser = new ExpressionParser();
			this.expression = parser.getExpression(streamReader);
			if (streamReader.getEventType() == 1 && streamReader.getLocalName().equals("Style")) {
				this.style = XMLStreamUtility.getCurrentNodeValue(streamReader);
			}

			if (streamReader.getEventType() == 1 && streamReader.getLocalName().equals("NumericFormat")) {
				this.numericFormat = NumericFormat.ReadNumericFormatFromXml(streamReader);
			}

			streamReader.nextTag();
		}

		public String getStyle() {
			return this.style;
		}

		public ExpressionEvaluator getExpression() {
			return this.expression;
		}

		public NumericFormat getNumericFormat() {
			return this.numericFormat;
		}
	}
}
