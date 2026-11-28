package com.varicent.reporting.domain.ui;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.core.util.XPathWrapper;

public class FixedGridDisplayStyle extends DataDisplayStyle {
	ReportingCellStyle cellStyle;
	int borderWidth;

	public static FixedGridDisplayStyle toFixedGridDisplayStyle(Element root) throws JDOMException {
		FixedGridDisplayStyle style = new FixedGridDisplayStyle();
		style.setCellStyle((Element) XPathWrapper.selectSingleNode(root, "v:RowStyle/v:CellStyle",
				Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml")));
		Element border = (Element) XPathWrapper.selectSingleNode(root, "v:RowStyle/v:CellStyle/v:BorderWidthTop",
				Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml"));
		style.setBorderWidth(Integer.parseInt(border.getValue()));
		Element base = (Element) XPathWrapper.selectSingleNode(root, "v:BaseDisplayStyle",
				Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml"));
		setDataDisplayStyle(style, base);
		return style;
	}

	public void setCellStyle(Element cellStyle) throws JDOMException {
		this.cellStyle = ReportingCellStyle.toCellStyle(cellStyle);
	}

	public ReportingCellStyle getCellStyle() {
		return this.cellStyle;
	}

	public int getBorderWidth() {
		return this.borderWidth;
	}

	public void setBorderWidth(int borderWidth) {
		this.borderWidth = borderWidth;
	}
}
