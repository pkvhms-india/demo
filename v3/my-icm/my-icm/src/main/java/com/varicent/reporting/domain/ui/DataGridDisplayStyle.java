package com.varicent.reporting.domain.ui;

import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;

import com.varicent.core.util.XPathWrapper;

public class DataGridDisplayStyle extends DataDisplayStyle {
	private ReportingCellStyle headerStyle = ReportingCellStyle.defaultStyle();
	private ReportingCellStyle evenRowStyle = ReportingCellStyle.defaultStyle();
	private ReportingCellStyle oddRowStyle = ReportingCellStyle.defaultStyle();
	private ReportingCellStyle computedRowStyle;
	private DataDisplayStyle gridStyle = new DataDisplayStyle();
	private int borderWidth;
	private boolean headerVerticalAlignmentBottom = false;

	public static DataGridDisplayStyle toDataGridDisplayStyle(Element root) throws JDOMException {
		DataGridDisplayStyle style = new DataGridDisplayStyle();
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element base = (Element) XPathWrapper.selectSingleNode(root, "v:BaseDisplayStyle", ns);
		Element header = (Element) XPathWrapper.selectSingleNode(root, "v:HeaderStyle/v:CellStyle", ns);
		Element even = (Element) XPathWrapper.selectSingleNode(root, "v:EvenRowStyle/v:CellStyle", ns);
		Element odd = (Element) XPathWrapper.selectSingleNode(root, "v:OddRowStyle/v:CellStyle", ns);
		Element isHeaderVerticalAlignmentBottom = (Element) XPathWrapper.selectSingleNode(root,
				"v:IsHeaderVerticalAlignmentBottom", ns);
		Element computedNode = (Element) XPathWrapper.selectSingleNode(root, "v:ComputedRowStyle", ns);
		Element computed = computedNode == null ? null
				: (Element) XPathWrapper.selectSingleNode(computedNode, "v:CellStyle", ns);
		Element grid = (Element) XPathWrapper.selectSingleNode(root, "v:GridStyle/v:BaseDisplayStyle", ns);
		setDataDisplayStyle(style, base);
		style.setHeaderStyle(ReportingCellStyle.toCellStyle(header));
		style.setEvenRowStyle(ReportingCellStyle.toCellStyle(even));
		style.setOddRowStyle(ReportingCellStyle.toCellStyle(odd));
		if (computed != null) {
			style.setComputedRowStyle(ReportingCellStyle.toCellStyle(computed));
		}

		if (grid != null) {
			style.setGridStyle(DataDisplayStyle.toDataDisplayStyle(grid));
		}

		if (isHeaderVerticalAlignmentBottom != null) {
			style.setHeaderVerticalAlignmentBottom(Boolean.parseBoolean(isHeaderVerticalAlignmentBottom.getText()));
		}

		if (style.getHeaderStyle().getBWBottom() == 1.0F) {
			style.setBorderWidth(1);
		}

		return style;
	}

	public ReportingCellStyle getEvenRowStyle() {
		return this.evenRowStyle;
	}

	public DataDisplayStyle getGridStyle() {
		return this.gridStyle;
	}

	public ReportingCellStyle getHeaderStyle() {
		return this.headerStyle;
	}

	public ReportingCellStyle getOddRowStyle() {
		return this.oddRowStyle;
	}

	public ReportingCellStyle getComputedRowStyle() {
		return this.computedRowStyle;
	}

	public int getBorderWidth() {
		return this.borderWidth;
	}

	public boolean isHeaderVerticalAlignmentBottom() {
		return this.headerVerticalAlignmentBottom;
	}

	public void setEvenRowStyle(ReportingCellStyle evenRowStyle) {
		this.evenRowStyle = evenRowStyle;
	}

	public void setGridStyle(DataDisplayStyle gridStyle) {
		this.gridStyle = gridStyle;
	}

	public void setHeaderStyle(ReportingCellStyle headerStyle) {
		this.headerStyle = headerStyle;
	}

	public void setOddRowStyle(ReportingCellStyle oddRowStyle) {
		this.oddRowStyle = oddRowStyle;
	}

	public void setComputedRowStyle(ReportingCellStyle computedRowStyle) {
		this.computedRowStyle = computedRowStyle;
	}

	public void setBorderWidth(int borderWidth) {
		this.borderWidth = borderWidth;
	}

	public void setHeaderVerticalAlignmentBottom(boolean isHeaderVerticalAlignmentBottom) {
		this.headerVerticalAlignmentBottom = isHeaderVerticalAlignmentBottom;
	}
}
