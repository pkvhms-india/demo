package com.varicent.reporting.domain;

import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

public class PRDateFormat {
	DateStyle dateStyle;

	public PRDateFormat(DateStyle style) {
		this.dateStyle = style;
	}

	public DateStyle getDateStyle() {
		return this.dateStyle;
	}

	public static PRDateFormat ReadPRDateFormatFromXml(XMLStreamReader streamReader) throws XMLStreamException {
		streamReader.nextTag();
		String style = XMLStreamUtility.getCurrentNodeValue(streamReader);
		PRDateFormat dateFormat = new PRDateFormat(PRDateFormat.DateStyle.values()[Integer.parseInt(style)]);
		streamReader.nextTag();
		return dateFormat;
	}

	public static enum DateStyle {
		Date, DateTime;
	}
}
