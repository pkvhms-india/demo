package com.varicent.reporting.web.view;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Header;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.jdom.Document;
import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;
import org.springframework.stereotype.Component;

import com.varicent.common.query.domain.Literal;
import com.varicent.core.text.NumericFormat;
import com.varicent.core.util.Excel;
import com.varicent.core.util.XPathWrapper;
import com.varicent.core.view.AbstractExcelView;
import com.varicent.core.view.ExcelUtility;
import com.varicent.reporting.domain.ui.ControlDisplayStyle;
import com.varicent.reporting.domain.ui.DataDisplayStyle;
import com.varicent.reporting.domain.ui.FixedGridDisplayStyle;
import com.varicent.reporting.domain.ui.ReportingCellStyle;
import com.varicent.reporting.domain.ui.ScalarDisplayStyle;

@Component
public class ReportingFixedgridExcelView extends AbstractExcelView {
	private Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
	private Map<String, CellStyle> formats;
	private Map<String, CellStyle> dateFormats;

	private Element getElement(String path, Object obj, Namespace ns) throws JDOMException {
		return (Element) XPathWrapper.selectSingleNode(obj, path, ns);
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

	@Override
	protected void buildExcelDocument(Map model, Workbook wb, HttpServletRequest request, HttpServletResponse response)
			throws Exception {
		Document doc = (Document) model.get("document");
		String fixedgridName = (String) model.get("fixedgridName");
		Sheet sheet = wb.createSheet(ExcelUtility.createSafeSheetName(fixedgridName));
		sheet.setDefaultColumnWidth(15);
		PrintSetup printSetup = sheet.getPrintSetup();
		printSetup.setLandscape(true);
		printSetup.setPaperSize((short) 1);
		Header header = sheet.getHeader();
		header.setCenter(fixedgridName);
		ExcelUtility excelUtility = ExcelUtility.getExcelSSUtility(wb);
		Element webReport = this.getElement("v:WebReport", doc, this.ns);
		Element xmlBody = this.getElement("v:XmlBody", webReport, this.ns);
		Map<String, DataDisplayStyle> styleMap = ExcelUtility.parseStyleDefinitions(webReport);
		this.formats = new HashMap();
		this.dateFormats = new HashMap();
		Element[] fixedgrids = this.getElements("v:FixedGridDisplay", xmlBody, this.ns);
		Element correctGrid = null;
		String gridStyleName = "";

		for (Element fixedgridDisplay : fixedgrids) {
			Element name = this.getElement("v:FixedGridName", fixedgridDisplay, this.ns);
			if (name.getValue().equals(fixedgridName)) {
				correctGrid = fixedgridDisplay;
				gridStyleName = this.getElement("v:StyleName", fixedgridDisplay, this.ns).getValue();
				break;
			}
		}

		FixedGridDisplayStyle gridStyle = (FixedGridDisplayStyle) styleMap.get(gridStyleName);
		ReportingCellStyle defaultCellStyle = gridStyle.getCellStyle();
		CellStyle defaultFormat = excelUtility.createTextCellStyle(defaultCellStyle);
		Element[] gridRows = this.getElements("v:GridRow", correctGrid, this.ns);
		int sheetRow = 0;

		for (Element gridRow : gridRows) {
			int column = 0;
			Row row = sheet.createRow(sheetRow);

			for (Element gridCell : this.getElements("v:GridCell", gridRow, this.ns)) {
				DisplayValues values = this.ExtractCellValues(gridCell);
				String styleName = values.getStyleName();
				String originalValue = "";
				switch (values.getType()) {
				case DECIMAL:
					String numericStyle = this.getElement("v:NumericScalarDisplay/v:NumericStyle", gridCell, this.ns)
							.getText();
					String precision = this.getElement("v:NumericScalarDisplay/v:Precision", gridCell, this.ns)
							.getText();
					originalValue = this.getElement("v:NumericScalarDisplay/v:RawValue", gridCell, this.ns).getText();
					NumericFormat numericFormat = new NumericFormat(Integer.parseInt(numericStyle),
							Integer.parseInt(precision));
					String numberFormat = Excel.getNumberFormat(numericFormat);
					DecimalFormat df = new DecimalFormat(Excel.getFormat(Integer.parseInt(precision), '.', ',', false));
					df.setGroupingUsed(true);
					if (styleName.equals("")) {
						Cell cell = row.createCell(column);
						cell.setCellValue(df.parse(originalValue).doubleValue());
						cell.setCellStyle(defaultFormat);
					} else {
						ReportingCellStyle currStyle = ((ScalarDisplayStyle) styleMap.get(styleName)).getStyle();
						currStyle.setBorders(gridStyle.getCellStyle());
						CellStyle currFormat = excelUtility.createDataCellStyle(currStyle, numberFormat);
						Cell cell = row.createCell(column);
						cell.setCellValue(df.parse(originalValue).doubleValue());
						cell.setCellStyle(currFormat);
					}
					break;
				case DATE:
					originalValue = this.getElement("v:DateScalarDisplay/v:RawValue", gridCell, this.ns).getText();
					Long rawDate = Long.parseLong(originalValue);
					if (rawDate == Long.MIN_VALUE) {
						Cell cell = row.createCell(column);
						cell.setCellValue(values.getValue());
						cell.setCellStyle(defaultFormat);
					} else {
						Date date = new Date(rawDate);
						String formatString = this
								.getElement("v:DateScalarDisplay/v:DateFormatString", gridCell, this.ns).getText();
						CellStyle currFormat;
						if (styleName.equals("")) {
							if (!this.dateFormats.containsKey(formatString)) {
								CellStyle var10000 = this.dateFormats.put(formatString,
										excelUtility.createDataCellStyle(formatString));
							}

							currFormat = this.dateFormats.get(formatString);
						} else {
							if (!this.dateFormats.containsKey(styleName)) {
								ReportingCellStyle currStyle = ((ScalarDisplayStyle) styleMap.get(styleName))
										.getStyle();
								currStyle.setBorders(gridStyle.getCellStyle());
								this.dateFormats.put(styleName,
										excelUtility.createDataCellStyle(currStyle, formatString));
							}

							currFormat = this.dateFormats.get(styleName);
						}

						Cell cell = row.createCell(column);
						cell.setCellValue(date);
						cell.setCellStyle(currFormat);
					}
					break;
				case STRING:
					if (!styleName.equals("")) {
						CellStyle currFormat;
						if (this.formats.containsKey(styleName)) {
							currFormat = this.formats.get(styleName);
						} else if (styleMap.containsKey(styleName)
								&& styleMap.get(styleName) instanceof ScalarDisplayStyle) {
							ReportingCellStyle currStyle = ((ScalarDisplayStyle) styleMap.get(styleName)).getStyle();
							currStyle.setBorders(gridStyle.getCellStyle());
							this.formats.put(styleName, excelUtility.createTextCellStyle(currStyle));
							currFormat = this.formats.get(styleName);
						} else if (styleMap.containsKey(styleName)
								&& styleMap.get(styleName) instanceof ControlDisplayStyle) {
							ReportingCellStyle currStyle = ((ControlDisplayStyle) styleMap.get(styleName)).getStyle();
							currStyle.setBorders(gridStyle.getCellStyle());
							this.formats.put(styleName, excelUtility.createTextCellStyle(currStyle));
							currFormat = this.formats.get(styleName);
						} else {
							currFormat = defaultFormat;
						}

						Cell cell = row.createCell(column);
						cell.setCellValue(values.getValue());
						cell.setCellStyle(currFormat);
					} else {
						Cell cell = row.createCell(column);
						cell.setCellValue(values.getValue());
						cell.setCellStyle(defaultFormat);
					}
				}

				++column;
			}

			++sheetRow;
		}

	}

	private DisplayValues ExtractCellValues(Element gridCell) throws JDOMException {
		String value = "";
		String styleName = "";
		DisplayValues values;
		if (this.getElement("v:NumericScalarDisplay", gridCell, this.ns) != null) {
			value = this.getElement("v:NumericScalarDisplay/v:SourceData", gridCell, this.ns).getValue();
			styleName = this.getElement("v:NumericScalarDisplay/v:StyleName", gridCell, this.ns).getValue();
			values = new DisplayValues(value, styleName, Literal.Type.DECIMAL);
		} else if (this.getElement("v:QuickTextDisplay", gridCell, this.ns) != null) {
			value = this.getElement("v:QuickTextDisplay/v:Text", gridCell, this.ns).getValue();
			styleName = this.getElement("v:QuickTextDisplay/v:StyleName", gridCell, this.ns).getValue();
			values = new DisplayValues(value, styleName);
		} else if (this.getElement("v:TextScalarDisplay", gridCell, this.ns) != null) {
			value = this.getElement("v:TextScalarDisplay/v:SourceData", gridCell, this.ns).getValue();
			styleName = this.getElement("v:TextScalarDisplay/v:StyleName", gridCell, this.ns).getValue();
			values = new DisplayValues(value, styleName);
		} else if (this.getElement("v:PickListControl", gridCell, this.ns) != null) {
			Element hideValueForExport = this.getElement("v:PickListControl/v:HideValueForExport", gridCell, this.ns);
			if (Integer.parseInt(hideValueForExport.getText()) == 0) {
				Element paramValueNode = this.getElement("v:PickListControl/v:ParameterDisplay", gridCell, this.ns);
				value = paramValueNode.getText();
			}

			styleName = this.getElement("v:PickListControl/v:StyleName", gridCell, this.ns).getValue();
			values = new DisplayValues(value, styleName);
		} else if (this.getElement("v:TextControl", gridCell, this.ns) != null) {
			Element hideValueForExport = this.getElement("v:TextControl/v:HideValueForExport", gridCell, this.ns);
			if (Integer.parseInt(hideValueForExport.getText()) == 0) {
				Element paramValueNode = this.getElement("v:TextControl/v:ParameterValue", gridCell, this.ns);
				value = paramValueNode.getText();
			}

			styleName = this.getElement("v:TextControl/v:StyleName", gridCell, this.ns).getValue();
			values = new DisplayValues(value, styleName);
		} else if (this.getElement("v:DateScalarDisplay", gridCell, this.ns) != null) {
			value = this.getElement("v:DateScalarDisplay/v:SourceData", gridCell, this.ns).getValue();
			styleName = this.getElement("v:DateScalarDisplay/v:StyleName", gridCell, this.ns).getValue();
			values = new DisplayValues(value, styleName, Literal.Type.DATE);
		} else {
			values = new DisplayValues(value, styleName);
		}

		return values;
	}

	private class DisplayValues {
		private String value;
		private String styleName;
		private Literal.Type type;

		public DisplayValues(String value, String styleName, Literal.Type type) {
			this.value = value;
			this.styleName = styleName;
			this.type = type;
		}

		public DisplayValues(String value, String styleName) {
			this.value = value;
			this.styleName = styleName;
			this.type = Literal.Type.STRING;
		}

		public String getValue() {
			return this.value;
		}

		public String getStyleName() {
			return this.styleName;
		}

		public Literal.Type getType() {
			return this.type;
		}
	}
}
