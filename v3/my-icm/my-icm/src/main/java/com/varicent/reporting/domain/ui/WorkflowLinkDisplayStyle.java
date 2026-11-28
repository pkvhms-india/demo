package com.varicent.reporting.domain.ui;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.core.util.XPathWrapper;

public class WorkflowLinkDisplayStyle extends DataDisplayStyle {
	private ReportingCellStyle headerStyle = ReportingCellStyle.defaultStyle();
	private ReportingCellStyle primaryStyle = ReportingCellStyle.defaultStyle();
	private ReportingCellStyle secondaryStyle = ReportingCellStyle.defaultStyle();

	public static WorkflowLinkDisplayStyle toWorkflowLinkDisplayStyle(Element root) throws JDOMException {
		WorkflowLinkDisplayStyle style = new WorkflowLinkDisplayStyle();
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element base = (Element) XPathWrapper.selectSingleNode(root, "v:BaseDisplayStyle", ns);
		Element header = (Element) XPathWrapper.selectSingleNode(root, "v:HeaderStyle/v:CellStyle", ns);
		Element primary = (Element) XPathWrapper.selectSingleNode(root, "v:PrimaryStyle/v:CellStyle", ns);
		Element secondary = (Element) XPathWrapper.selectSingleNode(root, "v:SecondaryStyle/v:CellStyle", ns);
		setDataDisplayStyle(style, base);
		if (header != null) {
			style.setHeaderStyle(ReportingCellStyle.toCellStyle(header));
		}

		style.setPrimaryStyle(ReportingCellStyle.toCellStyle(primary));
		style.setSecondaryStyle(ReportingCellStyle.toCellStyle(secondary));
		return style;
	}

	public ReportingCellStyle getHeaderStyle() {
		return this.headerStyle;
	}

	public ReportingCellStyle getPrimaryStyle() {
		return this.primaryStyle;
	}

	public ReportingCellStyle getSecondaryStyle() {
		return this.secondaryStyle;
	}

	private void setHeaderStyle(ReportingCellStyle style) {
		this.headerStyle = style;
	}

	private void setPrimaryStyle(ReportingCellStyle style) {
		this.primaryStyle = style;
	}

	private void setSecondaryStyle(ReportingCellStyle style) {
		this.secondaryStyle = style;
	}
}
