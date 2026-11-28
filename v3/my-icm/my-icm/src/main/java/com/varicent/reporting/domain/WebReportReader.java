package com.varicent.reporting.domain;

import java.awt.Color;
import java.io.IOException;
import java.io.StringReader;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jdom.Attribute;
import org.jdom.Document;
import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;
import org.jdom.input.SAXBuilder;
import org.jdom.xpath.XPath;

import com.varicent.common.ui.domain.CellFont;
import com.varicent.common.ui.domain.CellStyle;
import com.varicent.core.util.XPathWrapper;
import com.varicent.reporting.domain.ui.Border;
import com.varicent.reporting.domain.ui.Borders;
import com.varicent.reporting.domain.ui.ControlDisplayStyle;
import com.varicent.reporting.domain.ui.DataDisplayStyle;
import com.varicent.reporting.domain.ui.DataGridDisplayStyle;
import com.varicent.reporting.domain.ui.FixedGridDisplayStyle;
import com.varicent.reporting.domain.ui.Padding;
import com.varicent.reporting.domain.ui.ReportingCellStyle;
import com.varicent.reporting.domain.ui.ScalarDisplayStyle;
import com.varicent.reporting.domain.ui.WorkflowLinkDisplayStyle;

public abstract class WebReportReader {
	private static final Color transparent = new Color(255, 255, 255, 255);
	private static final Borders emptyBorders = new Borders();
	private static final Padding noPadding = new Padding(0.0F, 0.0F, 0.0F, 0.0F);
	protected Padding dataGridPadding;
	private static final String placeHolderName = "PlaceHolderTag";
	private Document doc;
	private Map<Integer, Image> imageMap;
	private Map<String, DataDisplayStyle> styleMap;
	private Namespace ns;
	private Queue<Element> displays;
	private String webAddress;
	private WebReportPdfOptions pdfOptions;

	public WebReportReader(Document doc, Map<Integer, Image> imageMap, String webAddress) {
		this.doc = doc;
		this.imageMap = imageMap;
		this.webAddress = webAddress;
		this.ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		this.dataGridPadding = new Padding(3.0F, 3.0F, 3.0F, 3.0F);
	}

	public void read() {
		try {
			Element webReport = this.getElement("v:WebReport", this.doc, this.ns);
			Element pdfOptionsNode = this.getElement("v:PdfOptions", webReport, this.ns);
			this.parsePdfOptions(pdfOptionsNode);
			this.ProcessPdfOptions();
			Element root = this.getElement("v:StyleDefinitions", webReport, this.ns);
			this.styleMap = this.parseStyleDefinitions(root);
			root = this.getElement("v:XmlBody", webReport, this.ns);
			this.displays = this.parseDisplays(root);
			if (this.displays.size() != 0) {
				Document layout = this.parseLayout(root);
				this.readLayout(this.getElement("TABLE", layout));
			}
		} catch (JDOMException e) {
			throw new RuntimeException(e);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	protected void ProcessPdfOptions() {
	}

	private void parsePdfOptions(Element root) throws JDOMException {
		Element orientationElem = this.getElement("v:PortraitOrientation", root, this.ns);
		boolean portraitOrientation = Integer.parseInt(orientationElem.getText()) == 1;
		Element autoScaleElem = this.getElement("v:AutoScale", root, this.ns);
		boolean autoScale = Integer.parseInt(autoScaleElem.getText()) == 1;
		Element scaleValElem = this.getElement("v:CustomScaleValue", root, this.ns);
		float customScaleValue = Float.parseFloat(scaleValElem.getText());
		Element pageNumElem = this.getElement("v:IncludePageNumber", root, this.ns);
		boolean pageNum = Integer.parseInt(pageNumElem.getText()) == 1;
		Element totalPageNumberElem = this.getElement("v:ShowTotalPageNumber", root, this.ns);
		boolean totalPageNumber = Integer.parseInt(totalPageNumberElem.getText()) == 1;
		Element footerTextElem = this.getElement("v:FooterText", root, this.ns);
		String footerText = footerTextElem.getText();
		this.pdfOptions = new WebReportPdfOptions(portraitOrientation, autoScale, customScaleValue, pageNum,
				totalPageNumber, footerText);
	}

	private Map<String, DataDisplayStyle> parseStyleDefinitions(Element root) throws JDOMException {
		Map<String, DataDisplayStyle> map = new HashMap();
		float scale = this.pdfOptions.getCalculatedScaleValue();
		this.scalePaddings(scale);

		for (Element child : this.getElements("v:BaseDisplayStyle", root, this.ns)) {
			String styleName = this.getElement("v:StyleName", child, this.ns).getText();
			DataDisplayStyle style = DataDisplayStyle.toDataDisplayStyle(child);
			this.scaleStyle(style, scale);
			map.put(styleName, style);
		}

		for (Element child : this.getElements("v:DataGridDisplayStyle", root, this.ns)) {
			String styleName = this.getElement("v:StyleName", child, this.ns).getText();
			DataDisplayStyle style = DataGridDisplayStyle.toDataGridDisplayStyle(child);
			this.scaleStyle(style, scale);
			map.put(styleName, style);
		}

		for (Element child : this.getElements("v:FixedGridDisplayStyle", root, this.ns)) {
			String styleName = this.getElement("v:StyleName", child, this.ns).getText();
			FixedGridDisplayStyle style = FixedGridDisplayStyle.toFixedGridDisplayStyle(child);
			this.scaleStyle(style, scale);
			map.put(styleName, style);
		}

		for (Element child : this.getElements("v:ScalarDisplayStyle", root, this.ns)) {
			String styleName = this.getElement("v:StyleName", child, this.ns).getText();
			ScalarDisplayStyle style = ScalarDisplayStyle.toScalarDisplayStyle(child);
			this.scaleStyle(style, scale);
			map.put(styleName, style);
		}

		for (Element child : this.getElements("v:ControlDisplayStyle", root, this.ns)) {
			String styleName = this.getElement("v:StyleName", child, this.ns).getText();
			DataDisplayStyle style = ControlDisplayStyle.toControlDisplayStyle(child);
			this.scaleStyle(style, scale);
			map.put(styleName, style);
		}

		for (Element child : this.getElements("v:ButtonDisplayStyle", root, this.ns)) {
			String styleName = this.getElement("v:StyleName", child, this.ns).getText();
			Element baseStyle = this.getElement("v:BaseDisplayStyle", child, this.ns);
			DataDisplayStyle style = DataDisplayStyle.toDataDisplayStyle(baseStyle);
			this.scaleStyle(style, scale);
			map.put(styleName, style);
		}

		for (Element child : this.getElements("v:ImageDisplayStyle", root, this.ns)) {
			String styleName = this.getElement("v:StyleName", child, this.ns).getText();
			Element baseStyle = this.getElement("v:BaseDisplayStyle", child, this.ns);
			DataDisplayStyle style = DataDisplayStyle.toDataDisplayStyle(baseStyle);
			this.scaleStyle(style, scale);
			map.put(styleName, style);
		}

		for (Element child : this.getElements("v:WorkflowLinkDisplayStyle", root, this.ns)) {
			String styleName = this.getElement("v:StyleName", child, this.ns).getText();
			WorkflowLinkDisplayStyle style = WorkflowLinkDisplayStyle.toWorkflowLinkDisplayStyle(child);
			this.scaleStyle(style, scale);
			map.put(styleName, style);
		}

		return map;
	}

	private Document parseLayout(Element root) throws JDOMException {
		StringBuilder sb = new StringBuilder();

		for (Element child : this.getElements("*", root, this.ns)) {
			if (child.getName().equals("HtmlSnippet")) {
				sb.append(child.getText());
			} else {
				sb.append("<PlaceHolderTag/>");
			}
		}

		String html = sb.toString();
		html.replaceAll("&lt;", "<");
		html.replaceAll("&gt;", ">");

		try {
			SAXBuilder builder = new SAXBuilder();
			return builder.build(new StringReader(sb.toString()));
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
	}

	private Queue<Element> parseDisplays(Element root) throws JDOMException {
		Queue<Element> queue = new LinkedList();

		for (Element child : this.getElements("*", root, this.ns)) {
			String name = child.getName();
			if (!name.equals("HtmlSnippet")) {
				queue.add(child);
			}
		}

		return queue;
	}

	private void readLayout(Element root) throws JDOMException, IOException {
		Element[] rows = this.getElements("TR", root);
		Element[] columns = this.getElements("TR[1]/TD", root);
		this.beginLayout(rows.length, this.parseColumnWidths(columns));

		for (Element row : rows) {
			this.readLayoutRow(row);
		}

		this.endLayout();
	}

	private void readLayoutRow(Element root) throws JDOMException, IOException {
		this.beginLayoutRow();

		for (Element cell : this.getElements("TD", root)) {
			this.readLayoutCell(cell);
		}

		this.endLayoutRow();
	}

	private void readLayoutCell(Element root) throws JDOMException, IOException {
		Element child = this.getElement("*", root);
		HorizontalAlignment horizontal = this.parseHorizontalAlignment(root);
		VerticalAlignment vertical = this.parseVerticalAlignment(root);
		Color background = transparent;
		if (child != null) {
			if (child.getName() == "PlaceHolderTag") {
				Element display = this.displays.poll();
				String styleName = this.getElement("v:StyleName", display, this.ns).getText();
				DataDisplayStyle style = this.styleMap.get(styleName);
				if (style instanceof ScalarDisplayStyle) {
					ScalarDisplayStyle scalarStyle = (ScalarDisplayStyle) style;
					horizontal = this.getHorizontalAlignment(scalarStyle.getStyle().getAlignment());
					background = scalarStyle.getStyle().getBackColor();
				} else if (style instanceof ControlDisplayStyle) {
					ControlDisplayStyle controlStyle = (ControlDisplayStyle) style;
					horizontal = this.getHorizontalAlignment(controlStyle.getStyle().getAlignment());
					background = controlStyle.getStyle().getBackColor();
				}

				this.beginLayoutCell(style.getPadding(), style.getBorders(), horizontal, vertical, background);
				this.readDisplay(display);
				this.endLayoutCell();
			} else if (child.getName() == "TABLE") {
				this.beginLayoutCell(noPadding, emptyBorders, horizontal, vertical, background);
				this.readLayout(child);
				this.endLayoutCell();
			}
		} else {
			this.beginLayoutCell(noPadding, getBordersFromStyleAttribute(root), horizontal, vertical, background);
			this.endLayoutCell();
		}

	}

	private static Borders getBordersFromStyleAttribute(Element root) {
		Attribute styleAttr = root.getAttribute("style");
		if (styleAttr == null) {
			return new Borders();
		} else {
			String style = styleAttr.getValue();
			return new Borders(getBorderFromStyle("top", style), getBorderFromStyle("bottom", style),
					getBorderFromStyle("left", style), getBorderFromStyle("right", style));
		}
	}

	private static Border getBorderFromStyle(String borderType, String styleString) {
		String regexSuffix = ":(\\d+)px solid #(.{6});";
		Pattern pattern = Pattern.compile("border-" + borderType + regexSuffix);
		Matcher matcher = pattern.matcher(styleString);
		Border border = new Border();
		if (matcher.find()) {
			border.setWidth(Integer.parseInt(matcher.group(1)));
			border.setColor(new Color(Integer.parseInt(matcher.group(2), 16)));
		}

		return border;
	}

	private void readDisplay(Element root) throws JDOMException, IOException {
		String nodeName = root.getName();
		String styleName = this.getElement("v:StyleName", root, this.ns).getText();
		if (nodeName.equals("FusionDisplay")) {
			this.readFusionDisplay(root, this.styleMap.get(styleName));
		} else if (nodeName.equals("DataGridDisplay")) {
			this.readDataGridDisplay(root, (DataGridDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("DateScalarDisplay")) {
			this.readDateScalarDisplay(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("FixedGridDisplay")) {
			this.readFixedGridDisplay(root, (FixedGridDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("ImageDisplay")) {
			this.readImageDisplay(root);
		} else if (nodeName.equals("NumericScalarDisplay")) {
			this.readNumericScalarDisplay(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("QuickTextDisplay")) {
			this.readQuickTextDisplay(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("TextScalarDisplay")) {
			this.readTextScalarDisplay(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("TextControl")) {
			this.readTextControl(root);
		} else if (nodeName.equals("DocumentLinkDisplay")) {
			this.readDocumentLinkDisplay(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("SignatureControl")) {
			this.readSignatureControl(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("PickListControl")) {
			this.readPickListControl(root, (ControlDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("WorkflowLinkControl")) {
			this.readWorkflowLinkControl(root, (WorkflowLinkDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("SubmitButtonDisplay")) {
		}

	}

	private void readFusionDisplay(Element root, DataDisplayStyle style) {
		try {
			this.addFusionDisplay(this.getElement("v:Name", root, this.ns).getText(),
					Integer.parseInt(this.getElement("v:Width", root, this.ns).getText()),
					Integer.parseInt(this.getElement("v:Height", root, this.ns).getText()));
		} catch (Exception var4) {
		}

	}

	private boolean shouldShowHeaderRow(Element[] headerValues) {
		boolean showHeader = false;

		for (Element headerValueElement : headerValues) {
			String headerValue = headerValueElement.getText();
			if (headerValue.length() > 0) {
				showHeader = true;
				break;
			}
		}

		return showHeader;
	}

	private void readDataGridDisplay(Element root, DataGridDisplayStyle style) throws JDOMException {
		Element[] rows = this.getElements("v:DataGrid/v:DataRow", root, this.ns);
		boolean containsDataRows = false;
		if (rows.length != 0) {
			this.beginDataGridDisplay();
			Element[] columns = this.getElements("v:DataGrid/v:DataRow[1]/v:DataGridHeader[1]/v:HeaderCell", root,
					this.ns);
			float[] columnWidths = new float[columns.length];

			for (int i = 0; i < columns.length; ++i) {
				columnWidths[i] = Float.parseFloat(columns[i].getAttributeValue("Width"));
			}

			Element suppressHeaderElement = this.getElement("v:DataGrid/v:DataRow[1]/v:DataGridHeader[1]", root,
					this.ns);
			boolean suppressHeader = suppressHeaderElement.getAttributeValue("SuppressHeader").equals("True");
			Element[] headerValues = this.getElements(
					"v:DataGrid/v:DataRow[1]/v:DataGridHeader[1]/v:HeaderCell/v:HeaderValue", root, this.ns);
			boolean showHeader = !suppressHeader && this.shouldShowHeaderRow(headerValues);
			this.beginDataGrid(rows.length, columnWidths, showHeader);
			boolean showGridLines = style.getBorderWidth() > 0;

			for (Element row : this.getElements("v:DataGrid/v:DataRow/*[1]", root, this.ns)) {
				String rowName = row.getName();
				if (rowName.equals("DataGridHeader")) {
					if (showHeader) {
						this.beginDataGridHeaderRow();
						this.readHeaderRow(row, style.getHeaderStyle(), style.isHeaderVerticalAlignmentBottom());
						this.endDataGridHeaderRow();
					}
				} else if (rowName.equals("Row")) {
					this.beginDataGridRow();
					if (row.getAttribute("index").getValue().equals("1")) {
						this.readRow(row, style.getEvenRowStyle());
					} else {
						this.readRow(row, style.getOddRowStyle());
					}

					this.endDataGridRow();
					if (!containsDataRows) {
						containsDataRows = true;
					}
				} else if (rowName.equals("ComputedRow")) {
					this.beginDataGridRow();
					this.readRow(row, style.getComputedRowStyle());
					this.endDataGridRow();
					if (!containsDataRows) {
						containsDataRows = true;
					}
				} else if (rowName.equals("Section")) {
					this.beginDataGridRow();
					this.readSectionRow(row, showGridLines, columns.length, 1);
					this.endDataGridRow();
				}
			}

			if (!containsDataRows) {
				this.readEmptyRow(columns.length);
			}

			this.endDataGrid(showGridLines);
			this.endDataGridDisplay();
		}
	}

	private void readHeaderRow(Element root, ReportingCellStyle defaultStyle, boolean isHeaderVerticalAlignmentBottom)
			throws JDOMException {
		Element[] columns = this.getElements("v:HeaderCell", root, this.ns);

		for (Element column : columns) {
			String styleName = column.getAttributeValue("HeaderStyleName");
			ReportingCellStyle cellStyle = styleName == null ? defaultStyle
					: ((ScalarDisplayStyle) this.styleMap.get(styleName)).getStyle();
			Color backColor = cellStyle.isTransparent() ? defaultStyle.getBackColor() : cellStyle.getBackColor();
			Element valueNode = this.getElement("v:HeaderValue", column, this.ns);
			VerticalAlignment verticalAlignment = isHeaderVerticalAlignmentBottom
					? WebReportReader.VerticalAlignment.Bottom
					: WebReportReader.VerticalAlignment.Middle;
			this.beginDataGridCell(this.dataGridPadding, this.getBorders(cellStyle, Color.BLACK),
					this.getHorizontalAlignment(cellStyle.getAlignment()), verticalAlignment, backColor);
			this.addValue(valueNode.getText(), cellStyle.getColor(), cellStyle.getFont(),
					this.parseLink(this.getLinkNode(column)), 0.0F);
			this.endDataGridCell();
		}

	}

	private void readRow(Element root, ReportingCellStyle defaultStyle) throws JDOMException {
		Element[] columns = this.getElements("v:Cell", root, this.ns);

		for (Element column : columns) {
			Element styleNode = this.getElement("v:StyleName", column, this.ns);
			ReportingCellStyle cellStyle = styleNode == null ? defaultStyle
					: ((ScalarDisplayStyle) this.styleMap.get(styleNode.getText())).getStyle();
			Color backColor = cellStyle.isTransparent() ? defaultStyle.getBackColor() : cellStyle.getBackColor();
			Element valueNode = this.getElement("v:Value", column, this.ns);
			HorizontalAlignment horizontalAlignment = WebReportReader.HorizontalAlignment.Left;
			Attribute textAlignmentAttr = column.getAttribute("TextAlignment");
			if (textAlignmentAttr != null) {
				horizontalAlignment = this.getHorizontalAlignment(textAlignmentAttr);
			} else {
				horizontalAlignment = this.getHorizontalAlignment(cellStyle.getAlignment());
			}

			int wrapWidth = 0;
			Element wrapNode = this.getElement("v:WrapText", column, this.ns);
			if (wrapNode != null && Boolean.parseBoolean(wrapNode.getText())) {
				wrapWidth = Integer.parseInt(this.getElement("v:MaxWidth", column, this.ns).getText());
			}

			Element verticalNode = this.getElement("v:VerticalAlignment", column, this.ns);
			VerticalAlignment align = WebReportReader.VerticalAlignment.Middle;
			if (verticalNode != null) {
				align = getVerticalAlignment(verticalNode.getText());
			}

			this.beginDataGridCell(this.dataGridPadding, this.getBorders(cellStyle, Color.BLACK), horizontalAlignment,
					align, backColor);
			this.addValue(valueNode.getText(), cellStyle.getColor(), cellStyle.getFont(),
					this.parseLink(this.getLinkNode(column)), wrapWidth);
			this.endDataGridCell();
		}

	}

	private static VerticalAlignment getVerticalAlignment(String alignmentString) {
		if (alignmentString.equalsIgnoreCase("TOP")) {
			return WebReportReader.VerticalAlignment.Top;
		} else if (alignmentString.equalsIgnoreCase("MIDDLE")) {
			return WebReportReader.VerticalAlignment.Middle;
		} else {
			return alignmentString.equalsIgnoreCase("BOTTOM") ? WebReportReader.VerticalAlignment.Bottom
					: WebReportReader.VerticalAlignment.Middle;
		}
	}

	private void readEmptyRow(int columnCount) {
		this.beginDataGridRow();

		for (int i = 0; i < columnCount; ++i) {
			this.beginDataGridCell(noPadding, emptyBorders, WebReportReader.HorizontalAlignment.Center,
					WebReportReader.VerticalAlignment.Middle, Color.white);
			this.endDataGridCell();
		}

		this.endDataGridRow();
	}

	private void readSectionRow(Element root, boolean showGridLines, int sectionWidth, int sectionHeight)
			throws JDOMException {
		Element[] sectionCells = this.getElements("v:SectionCell", root, this.ns);
		ReportingCellStyle style = ReportingCellStyle.defaultStyle();

		for (int i = 0; i < sectionHeight; ++i) {
			this.beginDataGridRow();

			for (Element sectionCell : sectionCells) {
				String sectionValue = this.getElement("v:SectionValue", sectionCell, this.ns).getText();
				String sectionStyleName = this.getElement("v:StyleName", sectionCell, this.ns).getText();
				style = ((ScalarDisplayStyle) this.styleMap.get(sectionStyleName)).getStyle();
				this.beginDataGridCell(this.dataGridPadding, emptyBorders,
						this.getHorizontalAlignment(style.getAlignment()), WebReportReader.VerticalAlignment.Middle,
						style.getBackColor());
				this.addValue(sectionValue, style.getColor(), style.getFont(),
						this.parseLink(this.getLinkNode(sectionCell)), 0.0F);
				this.endDataGridCell();
			}

			for (int j = sectionCells.length; j < sectionWidth; ++j) {
				this.beginDataGridCell(this.dataGridPadding, emptyBorders,
						this.getHorizontalAlignment(style.getAlignment()), WebReportReader.VerticalAlignment.Middle,
						style.getBackColor());
				this.endDataGridCell();
			}

			this.endDataGridRow();
		}

	}

	private void readDateScalarDisplay(Element root, ScalarDisplayStyle style) throws JDOMException {
		Element sourceData = this.getElement("v:SourceData", root, this.ns);
		this.beginScalarDisplay();
		this.addValue(sourceData.getText(), style.getStyle().getColor(), style.getStyle().getFont(),
				this.parseLink(this.getLinkNode(root)), 0.0F);
		this.endScalarDisplay();
	}

	private void readFixedGridDisplay(Element root, FixedGridDisplayStyle style) throws JDOMException {
		Element[] rows = this.getElements("v:GridRow", root, this.ns);
		if (rows.length != 0) {
			this.beginFixedGridDisplay();
			Element[] columns = this.getElements("v:GridRow[1]/v:GridCell", root, this.ns);
			float[] columnWidths = new float[columns.length];

			for (int i = 0; i < columns.length; ++i) {
				columnWidths[i] = columns[i].getAttribute("Width").getFloatValue();
			}

			this.beginFixedGrid(rows.length, columnWidths);
			Borders borders = new Borders();
			borders.setWidth(style.getBorderWidth());
			borders.setColor(Color.black);
			boolean showGridLines = style.getBorderWidth() > 0;

			for (Element gridRow : rows) {
				this.beginFixedGridRow();

				for (Element gridCell : this.getElements("v:GridCell", gridRow, this.ns)) {
					HorizontalAlignment horizontal = WebReportReader.HorizontalAlignment.Center;
					VerticalAlignment vertical = WebReportReader.VerticalAlignment.Middle;
					Color background = style.getCellStyle().getBackColor();
					Element display = this.getElement("*", gridCell, this.ns);
					if (display != null) {
						Element styleNode = this.getElement("v:StyleName", display, this.ns);
						DataDisplayStyle displayStyle = this.styleMap.get(styleNode.getText());
						if (displayStyle instanceof ScalarDisplayStyle) {
							ScalarDisplayStyle scalarStyle = (ScalarDisplayStyle) displayStyle;
							horizontal = this.getHorizontalAlignment(scalarStyle.getStyle().getAlignment());
							if (scalarStyle.getStyle().getBackColor().getAlpha() != 0) {
								background = scalarStyle.getStyle().getBackColor();
							}
						} else if (displayStyle instanceof ControlDisplayStyle) {
							ControlDisplayStyle controlStyle = (ControlDisplayStyle) displayStyle;
							horizontal = this.getHorizontalAlignment(controlStyle.getStyle().getAlignment());
							if (controlStyle.getStyle().getBackColor() != transparent) {
								background = controlStyle.getStyle().getBackColor();
							}
						}

						this.beginFixedGridCell(style.getPadding(), borders, horizontal, vertical, background);
						this.readFixedGridCell(display);
						this.endFixedGridCell();
					} else {
						this.beginFixedGridCell(noPadding, borders, horizontal, vertical, background);
						this.endFixedGridCell();
					}
				}

				this.endFixedGridRow();
			}

			this.endFixedGrid(showGridLines);
			this.endFixedGridDisplay();
		}
	}

	private void readFixedGridCell(Element root) throws JDOMException {
		String nodeName = root.getName();
		String styleName = this.getElement("v:StyleName", root, this.ns).getText();
		if (nodeName.equals("DateScalarDisplay")) {
			this.readDateScalarDisplay(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("NumericScalarDisplay")) {
			this.readNumericScalarDisplay(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("QuickTextDisplay")) {
			this.readQuickTextDisplay(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("DocumentLinkDisplay")) {
			this.readDocumentLinkDisplay(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("SignatureControl")) {
			this.readSignatureControl(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("TextScalarDisplay")) {
			this.readTextScalarDisplay(root, (ScalarDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("TextControl")) {
			this.readTextControl(root);
		} else if (nodeName.equals("PickListControl")) {
			this.readPickListControl(root, (ControlDisplayStyle) this.styleMap.get(styleName));
		} else if (nodeName.equals("SubmitButtonDisplay")) {
		}

	}

	private void readImageDisplay(Element root) throws JDOMException, IOException {
		Element imageIdElement = this.getElement("v:ImageID", root, this.ns);
		Element url = this.getElement("v:Link", root, this.ns);
		Integer imageId = new Integer(imageIdElement.getText());
		this.beginImageDisplay();
		this.addImage(this.imageMap.get(imageId), url == null ? null : this.parseLink(url));
		this.endImageDisplay();
	}

	private void readNumericScalarDisplay(Element root, ScalarDisplayStyle style) throws JDOMException {
		Element sourceData = this.getElement("v:SourceData", root, this.ns);
		this.beginNumericScalarDisplay();
		this.addValue(sourceData.getText(), style.getStyle().getColor(), style.getStyle().getFont(),
				this.parseLink(this.getLinkNode(root)), 0.0F);
		this.endNumericScalarDisplay();
	}

	private void readQuickTextDisplay(Element root, ScalarDisplayStyle style) throws JDOMException {
		Element textNode = this.getElement("v:Text", root, this.ns);
		this.beginQuickTextDisplay();
		this.addValue(textNode.getText(), style.getStyle().getColor(), style.getStyle().getFont(),
				this.parseLink(this.getLinkNode(root)), 0.0F);
		this.endQuickTextDisplay();
	}

	private void readDocumentLinkDisplay(Element root, ScalarDisplayStyle style) throws JDOMException {
		Element textNode = this.getElement("v:Text", root, this.ns);
		this.beginDocumentLinkDisplay();
		this.addValue(textNode.getText(), style.getStyle().getColor(), style.getStyle().getFont(), (String) null, 0.0F);
		this.endDocumentLinkDisplay();
	}

	private void readSignatureControl(Element root, ScalarDisplayStyle style) throws JDOMException {
		this.beginSignatureControlDisplay();
		Element signatureControl = this.getElement("v:AgreementText", root, this.ns);
		this.addValue(signatureControl.getText(), style.getStyle().getColor(), style.getStyle().getFont(),
				(String) null, 0.0F);
		this.endSignatureControlDisplay();
	}

	private void readTextScalarDisplay(Element root, ScalarDisplayStyle style) throws JDOMException {
		Element textNode = this.getElement("v:SourceData", root, this.ns);
		if (textNode.getText().length() == 0) {
			textNode.addContent("\n");
		}

		this.beginTextScalarDisplay();
		this.addValue(textNode.getText(), style.getStyle().getColor(), style.getStyle().getFont(),
				this.parseLink(this.getLinkNode(root)), 0.0F);
		this.endTextScalarDisplay();
	}

	protected void readTextControl(Element root) throws JDOMException {
		Element hideValueForExport = this.getElement("v:HideValueForExport", root, this.ns);
		if (Integer.parseInt(hideValueForExport.getText()) == 0) {
			Element paramValueNode = this.getElement("v:ParameterValue", root, this.ns);
			this.addControlValue(paramValueNode.getText(), (ControlDisplayStyle) null);
		}

	}

	protected void readPickListControl(Element root, ControlDisplayStyle style) throws JDOMException {
		Element hideValueForExport = this.getElement("v:HideValueForExport", root, this.ns);
		if (Integer.parseInt(hideValueForExport.getText()) == 0) {
			Element paramValueNode = this.getElement("v:ParameterDisplay", root, this.ns);
			this.addControlValue(paramValueNode.getText(), style);
		}

	}

	void PopulateWidth_r(float[] widths, int currentCol, float budget) {
		if (currentCol < widths.length) {
			if (currentCol == widths.length - 1) {
				widths[currentCol] = budget;
			} else {
				float currentColWidth = budget / (widths.length - currentCol);
				widths[currentCol] = currentColWidth;
				++currentCol;
				this.PopulateWidth_r(widths, currentCol, budget - currentColWidth);
			}

		}
	}

	float[] GenerateColWidths(int numColumn) {
		float[] widths = new float[numColumn];
		this.PopulateWidth_r(widths, 0, 100.0F);
		return widths;
	}

	protected void readWorkflowLinkControl(Element root, WorkflowLinkDisplayStyle style) throws JDOMException {
		boolean headerEnabled = Integer.parseInt(this.getElement("v:EnableHeaders", root, this.ns).getText()) == 1;
		Element[] rows = this.getElements("v:WorkflowLink", root, this.ns);
		if (headerEnabled) {
			Element[] columnNodes = this.getElements("v:ColumnHeaders/v:Column", root, this.ns);
			this.beginDataGrid(columnNodes.length, this.GenerateColWidths(columnNodes.length),
					headerEnabled && rows.length > 0);

			for (Element headerCol : columnNodes) {
				this.ReadWFLinkHeaderCell(headerCol.getText(), style.getHeaderStyle());
			}
		} else {
			int colCount = 0;
			if (rows.length > 0) {
				colCount = this.getElements("v:Cell", rows[0], this.ns).length;
			}

			this.beginDataGrid(colCount, this.GenerateColWidths(colCount), headerEnabled);
		}

		boolean isOddRow = true;

		for (Element row : rows) {
			for (Element cell : this.getElements("v:Cell", row, this.ns)) {
				this.ReadWFLinkRowCell(cell, isOddRow ? style.getPrimaryStyle() : style.getSecondaryStyle());
			}

			isOddRow = !isOddRow;
		}

		this.endDataGrid(false);
	}

	void ReadWFLinkHeaderCell(String columnName, CellStyle cellStyle) {
		Color backColor = cellStyle.getBackColor();
		this.beginDataGridCell(this.dataGridPadding, emptyBorders,
				this.getHorizontalAlignment(cellStyle.getAlignment()), WebReportReader.VerticalAlignment.Middle,
				backColor);
		this.addValue(columnName, cellStyle.getColor(), cellStyle.getFont(), (String) null, 0.0F);
		this.endDataGridCell();
	}

	void ReadWFLinkRowCell(Element row, CellStyle cellStyle) throws JDOMException {
		Color backColor = cellStyle.getBackColor();
		this.beginDataGridCell(this.dataGridPadding, emptyBorders,
				this.getHorizontalAlignment(cellStyle.getAlignment()), WebReportReader.VerticalAlignment.Middle,
				backColor);
		String value = this.getElement("v:Value", row, this.ns).getText();
		String link = this.getElement("v:URL", row, this.ns).getText();
		this.addValue(value, cellStyle.getColor(), cellStyle.getFont(),
				link != null && link.length() != 0 ? link : null, 0.0F);
		this.endDataGridCell();
	}

	private Element getElement(String path, Object obj) throws JDOMException {
		return (Element) XPath.selectSingleNode(obj, path);
	}

	private Element getElement(String path, Object obj, Namespace ns) throws JDOMException {
		return (Element) XPathWrapper.selectSingleNode(obj, path, ns);
	}

	private Element[] getElements(String path, Object obj) throws JDOMException {
		List<?> nodes = XPath.selectNodes(obj, path);
		if (nodes == null) {
			return new Element[0];
		} else {
			List<Element> elements = new ArrayList();

			for (int i = 0; i < nodes.size(); ++i) {
				elements.add((Element) nodes.get(i));
			}

			return (Element[]) elements.toArray(new Element[elements.size()]);
		}
	}

	private Element[] getElements(String path, Object obj, Namespace ns) throws JDOMException {
		List<?> nodes = XPathWrapper.selectNodes(obj, path, ns);
		if (nodes == null) {
			return new Element[0];
		} else {
			List<Element> elements = new ArrayList();

			for (int i = 0; i < nodes.size(); ++i) {
				elements.add((Element) nodes.get(i));
			}

			return (Element[]) elements.toArray(new Element[elements.size()]);
		}
	}

	public WebReportPdfOptions getPdfOptions() {
		return this.pdfOptions;
	}

	private float[] parseColumnWidths(Element[] columns) {
		float[] columnWidths = new float[columns.length];
		float defaultWidth = 100 / columns.length;

		for (int i = 0; i < columns.length; ++i) {
			columnWidths[i] = defaultWidth;
			Attribute styleAttr = columns[i].getAttribute("style");
			if (styleAttr != null) {
				String styleText = styleAttr.getValue().toLowerCase();
				Pattern pattern = Pattern.compile("width:([0-9\\.]*)%;");
				Matcher matcher = pattern.matcher(styleText);
				if (matcher.find()) {
					String val = matcher.group(1);
					columnWidths[i] = Float.valueOf(val);
				}
			}
		}

		return columnWidths;
	}

	private HorizontalAlignment parseHorizontalAlignment(Element root) {
		Attribute styleAttr = root.getAttribute("style");
		if (styleAttr == null) {
			return WebReportReader.HorizontalAlignment.Left;
		} else {
			String styleText = styleAttr.getValue();
			Pattern pattern = Pattern.compile("text-align:([a-zA-Z\\s]*);");
			Matcher matcher = pattern.matcher(styleText);
			if (!matcher.find()) {
				return WebReportReader.HorizontalAlignment.Center;
			} else {
				String val = matcher.group(1);
				if (val.equalsIgnoreCase("left")) {
					return WebReportReader.HorizontalAlignment.Left;
				} else if (val.equalsIgnoreCase("middle")) {
					return WebReportReader.HorizontalAlignment.Center;
				} else {
					return val.equalsIgnoreCase("right") ? WebReportReader.HorizontalAlignment.Right
							: WebReportReader.HorizontalAlignment.Justified;
				}
			}
		}
	}

	private VerticalAlignment parseVerticalAlignment(Element root) {
		Attribute styleAttr = root.getAttribute("style");
		if (styleAttr == null) {
			return WebReportReader.VerticalAlignment.Middle;
		} else {
			String styleText = styleAttr.getValue();
			Pattern pattern = Pattern.compile("vertical-align:([a-zA-Z\\s]*);");
			Matcher matcher = pattern.matcher(styleText);
			if (!matcher.find()) {
				return WebReportReader.VerticalAlignment.Middle;
			} else {
				String val = matcher.group(1);
				if (val.equalsIgnoreCase("top")) {
					return WebReportReader.VerticalAlignment.Top;
				} else if (val.equalsIgnoreCase("middle")) {
					return WebReportReader.VerticalAlignment.Middle;
				} else {
					return val.equalsIgnoreCase("bottom") ? WebReportReader.VerticalAlignment.Bottom
							: WebReportReader.VerticalAlignment.Middle;
				}
			}
		}
	}

	private HorizontalAlignment getHorizontalAlignment(CellStyle.Alignment textAlignment) {
		switch (textAlignment) {
		case CENTER:
			return WebReportReader.HorizontalAlignment.Center;
		case JUSTIFY:
			return WebReportReader.HorizontalAlignment.Justified;
		case LEFT:
			return WebReportReader.HorizontalAlignment.Left;
		case RIGHT:
			return WebReportReader.HorizontalAlignment.Right;
		default:
			return WebReportReader.HorizontalAlignment.Left;
		}
	}

	private HorizontalAlignment getHorizontalAlignment(Attribute textAlignmentAttr) {
		String alignmentString = textAlignmentAttr.getValue();
		if (alignmentString.equalsIgnoreCase(CellStyle.Alignment.JUSTIFY.toString())) {
			return WebReportReader.HorizontalAlignment.Justified;
		} else if (alignmentString.equalsIgnoreCase(CellStyle.Alignment.LEFT.toString())) {
			return WebReportReader.HorizontalAlignment.Left;
		} else if (alignmentString.equalsIgnoreCase(CellStyle.Alignment.CENTER.toString())) {
			return WebReportReader.HorizontalAlignment.Center;
		} else {
			return alignmentString.equalsIgnoreCase(CellStyle.Alignment.RIGHT.toString())
					? WebReportReader.HorizontalAlignment.Right
					: WebReportReader.HorizontalAlignment.Left;
		}
	}

	private Element getLinkNode(Element linkParentNode) throws JDOMException {
		return linkParentNode == null ? null : this.getElement("v:Link", linkParentNode, this.ns);
	}

	private String parseLink(Element linkNode) throws JDOMException {
		if (linkNode == null) {
			return null;
		} else {
			List<String> parameters = new ArrayList();

			try {
				for (Element param : this.getElements("v:Params/v:Param", linkNode, this.ns)) {
					parameters.add(URLEncoder.encode(param.getAttributeValue("Name"), "utf-8") + "=" + param.getText());
				}
			} catch (Exception var7) {
			}

			return parameters.size() > 0
					? this.webAddress + linkNode.getAttributeValue("Document") + "?" + this.join(parameters, "&")
					: linkNode.getAttributeValue("Document");
		}
	}

	private String join(List<String> s, String delimiter) {
		if (s.isEmpty()) {
			return "";
		} else {
			Iterator<String> iter = s.iterator();
			StringBuffer buffer = new StringBuffer(iter.next());

			while (iter.hasNext()) {
				buffer.append(delimiter).append(iter.next());
			}

			return buffer.toString();
		}
	}

	private Borders getBorders(ReportingCellStyle style, Color color) {
		return new Borders(new Border(color, style.getBWTop()), new Border(color, style.getBWBottom()),
				new Border(color, style.getBWLeft()), new Border(color, style.getBWRight()));
	}

	protected void beginLayout(int rows, float[] widths) {
	}

	protected void endLayout() {
	}

	protected void beginLayoutRow() {
	}

	protected void endLayoutRow() {
	}

	protected void beginLayoutCell(Padding padding, Borders borders, HorizontalAlignment horizontal,
			VerticalAlignment vertical, Color background) {
	}

	protected void endLayoutCell() {
	}

	protected abstract void addFusionDisplay(String var1, int var2, int var3);

	protected void beginDataGridDisplay() {
	}

	protected void endDataGridDisplay() {
	}

	protected abstract void beginDataGrid(int var1, float[] var2, boolean var3);

	protected void endDataGrid(boolean showGridLines) {
	}

	protected void beginDataGridHeaderRow() {
	}

	protected void endDataGridHeaderRow() {
	}

	protected void beginDataGridRow() {
	}

	protected void endDataGridRow() {
	}

	protected void beginDataGridCell(Padding padding, Borders borders, HorizontalAlignment horizontal,
			VerticalAlignment vertical, Color background) {
	}

	protected void endDataGridCell() {
	}

	protected void beginScalarDisplay() {
	}

	protected void endScalarDisplay() {
	}

	protected void beginFixedGridDisplay() {
	}

	protected void endFixedGridDisplay() {
	}

	protected void beginFixedGrid(int rows, float[] widths) {
	}

	protected void endFixedGrid(boolean showGridLines) {
	}

	protected void beginFixedGridRow() {
	}

	protected void endFixedGridRow() {
	}

	protected void beginFixedGridCell(Padding padding, Borders borders, HorizontalAlignment horizontal,
			VerticalAlignment vertical, Color background) {
	}

	protected void endFixedGridCell() {
	}

	protected void beginImageDisplay() {
	}

	protected void endImageDisplay() {
	}

	protected void beginNumericScalarDisplay() {
	}

	protected void endNumericScalarDisplay() {
	}

	protected void beginQuickTextDisplay() {
	}

	protected void endQuickTextDisplay() {
	}

	protected void beginDocumentLinkDisplay() {
	}

	protected void endDocumentLinkDisplay() {
	}

	protected void beginSignatureControlDisplay() {
	}

	protected void endSignatureControlDisplay() {
	}

	protected void beginTextScalarDisplay() {
	}

	protected void endTextScalarDisplay() {
	}

	protected void addValue(Object value, Color color, CellFont font, String link, float maxWidth) {
	}

	protected void addImage(Image image, String link) throws IOException {
	}

	protected void addControlValue(Object value, ControlDisplayStyle style) {
	}

	protected void scaleStyle(DataDisplayStyle style, float scale) {
	}

	protected void scalePaddings(float scale) {
	}

	public static enum HorizontalAlignment {
		Justified, Left, Center, Right;
	}

	public static enum VerticalAlignment {
		Top, Middle, Bottom;
	}
}
