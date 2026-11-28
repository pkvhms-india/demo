package com.varicent.reporting.domain.ui;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.core.util.XPathWrapper;

public class ControlDisplayStyle extends DataDisplayStyle {
	private ReportingCellStyle style = ReportingCellStyle.defaultStyle();

	public static ControlDisplayStyle toControlDisplayStyle(Element root) throws JDOMException {
		ControlDisplayStyle style = new ControlDisplayStyle();
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element base = (Element) XPathWrapper.selectSingleNode(root, "v:BaseDisplayStyle", ns);
		Element cellStyle = (Element) XPathWrapper.selectSingleNode(root, "v:CellStyle", ns);
		setDataDisplayStyle(style, base);
		style.setStyle(ReportingCellStyle.toCellStyle(cellStyle));
		return style;
	}

	public ReportingCellStyle getStyle() {
		return this.style;
	}

	public void setStyle(ReportingCellStyle style) {
		this.style = style;
	}
}
