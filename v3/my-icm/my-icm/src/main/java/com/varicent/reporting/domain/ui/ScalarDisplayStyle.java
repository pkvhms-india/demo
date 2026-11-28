package com.varicent.reporting.domain.ui;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.core.util.XPathWrapper;

public class ScalarDisplayStyle extends DataDisplayStyle {
	private ReportingCellStyle style = ReportingCellStyle.defaultStyle();

	public static ScalarDisplayStyle toScalarDisplayStyle(Element root) throws JDOMException {
		ScalarDisplayStyle style = new ScalarDisplayStyle();
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element base = (Element) XPathWrapper.selectSingleNode(root, "v:BaseDisplayStyle", ns);
		Element cellStyle = (Element) XPathWrapper.selectSingleNode(root, "v:CellStyle", ns);
		setDataDisplayStyle(style, base);
		style.setStyle(ReportingCellStyle.toCellStyle(cellStyle, style.getBorders()));
		return style;
	}

	public ReportingCellStyle getStyle() {
		return this.style;
	}

	private void setStyle(ReportingCellStyle style) {
		this.style = style;
	}
}
