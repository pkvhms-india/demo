package com.varicent.reporting.web.view;

import java.awt.Color;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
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
import org.jdom.Attribute;
import org.jdom.Document;
import org.jdom.Element;
import org.jdom.JDOMException;
import org.jdom.Namespace;
import org.springframework.stereotype.Component;

import com.varicent.core.text.Format;
import com.varicent.core.text.NumericFormat;
import com.varicent.core.util.Excel;
import com.varicent.core.util.XPathWrapper;
import com.varicent.core.view.AbstractExcelView;
import com.varicent.core.view.ExcelUtility;
import com.varicent.reporting.domain.ColumnInfo;
import com.varicent.reporting.domain.PRDateFormat;
import com.varicent.reporting.domain.ui.DataDisplayStyle;
import com.varicent.reporting.domain.ui.DataGridDisplayStyle;
import com.varicent.reporting.domain.ui.ReportingCellStyle;
import com.varicent.reporting.domain.ui.ScalarDisplayStyle;

@Component
public class ReportingDatagridExcelView extends AbstractExcelView {
	private static final String HEADER_FORMAT = "header";
	private static final String EVEN_FORMAT = "even";
	private static final String ODD_FORMAT = "odd";
	private static final String COMPUTED_FORMAT = "computed";
	private static final String EVEN_DATE_FORMAT = "evenDate";
	private static final String ODD_DATE_FORMAT = "oddDate";
	private static final String COMPUTED_DATE_FORMAT = "computedDate";
	private static final String SECTION_NUMBER_FORMAT_PREFIX = "sectionNumber";
	private static final String NUMBER_PREFIX = "number";
	private static final String COLUMN_FORMAT_PREFIX = "column";
	private static final String TEXT_PREFIX = "text";
	private Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
	private Map<String, CellStyle> textCellStyles;
	private Map<String, CellStyle> dateCellStyles;
	private Map<String, CellStyle> numericCellStyles;
	private String[] columnNumericTypes;
	private String[] columnDateTypes;
	private String[] columnPrecisions;
	private ColumnInfo.Type[] columnInfoTypes;

	private static Element getElement(String path, Object obj, Namespace ns) throws JDOMException {
		return (Element) XPathWrapper.selectSingleNode(obj, path, ns);
	}

	private static Element[] getElements(String path, Object obj, Namespace ns) throws JDOMException {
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

	public static int countRows(Document doc, String datagridName) throws Exception {
		Element correctGrid = null;
		Namespace ns = Namespace.getNamespace("v", "http://varicent.com/WebReport/RenderXml");
		Element webReport = getElement("v:WebReport", doc, ns);
		Element xmlBody = getElement("v:XmlBody", webReport, ns);
		Element[] datagrids = getElements("v:DataGridDisplay", xmlBody, ns);

		for (Element datagridDisplay : datagrids) {
			Element datagrid = getElement("v:DataGrid", datagridDisplay, ns);
			Element name = getElement("v:DataGridName", datagrid, ns);
			if (name.getValue().equals(datagridName)) {
				correctGrid = datagrid;
				break;
			}
		}

		Element[] rows = getElements("v:DataRow", correctGrid, ns);
		return rows.length;
	}

	@Override
	protected void buildExcelDocument(Map model, Workbook wb, HttpServletRequest request, HttpServletResponse response)
			throws Exception {
		Document doc = (Document) model.get("document");
		String datagridName = (String) model.get("datagridName");
		Sheet sheet = wb.createSheet(ExcelUtility.createSafeSheetName(datagridName));
		sheet.setDefaultColumnWidth(15);
		PrintSetup printSetup = sheet.getPrintSetup();
		printSetup.setLandscape(true);
		printSetup.setPaperSize((short) 1);
		Header header = sheet.getHeader();
		header.setCenter(datagridName);
		ExcelUtility excelUtility = ExcelUtility.getExcelSSUtility(wb);
		Element webReport = getElement("v:WebReport", doc, this.ns);
		Element xmlBody = getElement("v:XmlBody", webReport, this.ns);
		Element[] datagrids = getElements("v:DataGridDisplay", xmlBody, this.ns);
		Map<String, DataDisplayStyle> styleMap = ExcelUtility.parseStyleDefinitions(webReport);
		Element correctGrid = null;
		String styleName = "";

		for (Element datagridDisplay : datagrids) {
			Element datagrid = getElement("v:DataGrid", datagridDisplay, this.ns);
			Element name = getElement("v:DataGridName", datagrid, this.ns);
			if (name.getValue().equals(datagridName)) {
				correctGrid = datagrid;
				styleName = getElement("v:StyleName", datagridDisplay, this.ns).getValue();
				break;
			}
		}

		DataGridDisplayStyle gridStyle = (DataGridDisplayStyle) styleMap.get(styleName);
		this.createCellStyles(gridStyle, excelUtility);
		int sheetRow = 0;
		Element[] dataGridRows = getElements("v:DataRow", correctGrid, this.ns);

		for (Element dataGridRow : dataGridRows) {
			Row row = sheet.createRow(sheetRow);
			int column = 0;
			if (getElement("v:DataGridHeader", dataGridRow, this.ns) == null) {
				if (getElement("v:Row", dataGridRow, this.ns) != null) {
					Element subRow = getElement("v:Row", dataGridRow, this.ns);
					boolean even = subRow.getAttribute("index").getValue().equals("1");
					ReportingCellStyle cellStyle = even ? gridStyle.getEvenRowStyle() : gridStyle.getOddRowStyle();
					CellStyle textStyle = even ? (CellStyle) this.textCellStyles.get("even")
							: (CellStyle) this.textCellStyles.get("odd");
					String formatSuffix = even ? "even" : "odd";
					String dateFormatPfx = even ? "evenDate" : "oddDate";
					this.createRow(row, subRow, styleMap, excelUtility, cellStyle, textStyle, dateFormatPfx,
							formatSuffix, gridStyle.getBorderWidth(), column);
				} else if (getElement("v:ComputedRow", dataGridRow, this.ns) != null) {
					Element subRow = getElement("v:ComputedRow", dataGridRow, this.ns);
					ReportingCellStyle cellStyle = gridStyle.getComputedRowStyle();
					CellStyle textStyle = this.textCellStyles.get("computed");
					String formatSuffix = "computed";
					String dateFormatPfx = "computedDate";
					this.createRow(row, subRow, styleMap, excelUtility, cellStyle, textStyle, dateFormatPfx,
							formatSuffix, gridStyle.getBorderWidth(), column);
				} else {
					Element subRow = getElement("v:Section", dataGridRow, this.ns);
					Element[] elements = getElements("v:SectionCell", subRow, this.ns);

					for (Element rowCell : elements) {
						Element sectionValue = getElement("v:SectionValue", rowCell, this.ns);
						String type = getElement("v:SectionValue", rowCell, this.ns).getAttributeValue("DataType");
						ColumnInfo.Type cellType = ColumnInfo.Type.valueOf(type);
						String sectionStyleName = getElement("v:StyleName", rowCell, this.ns).getText();
						ReportingCellStyle sectionStyle = ((ScalarDisplayStyle) styleMap.get(sectionStyleName))
								.getStyle();
						switch (cellType) {
						case NUMERIC:
							Element numericFormat = getElement("v:NumericFormat", rowCell, this.ns);
							String precision = numericFormat != null ? numericFormat.getAttributeValue("Precision")
									: "";
							String numericStyle = numericFormat != null ? numericFormat.getAttributeValue("Style") : "";
							String numFormat = this.getNumberFormat(precision, numericStyle);
							DecimalFormat df = this.getDecimalFormat(precision);
							String columnFormatKey = sectionStyleName
									+ this.getColumnFormatKey("sectionNumber", column, "odd");
							if (!this.numericCellStyles.containsKey(columnFormatKey)) {
								CellStyle newStyle = excelUtility.createDataCellStyle(sectionStyle, numFormat);
								ExcelUtility.setBorderWidth(gridStyle.getBorderWidth(), newStyle);
								this.numericCellStyles.put(columnFormatKey, newStyle);
							}

							String originalValue = getElement("v:RawValue", rowCell, this.ns).getText();
							CellStyle currentCellStyle = this.numericCellStyles.get(columnFormatKey);

							try {
								double doubleValue = df.parse(originalValue).doubleValue();
								Cell cell = row.createCell(column);
								cell.setCellValue(doubleValue);
								cell.setCellStyle(currentCellStyle);
							} catch (Exception var48) {
								Cell cell = row.createCell(column);
								cell.setCellValue(originalValue);
								cell.setCellStyle(currentCellStyle);
							}
							break;
						case DATE:
							String originalValue1 = getElement("v:RawValue", rowCell, this.ns).getText();
							Element dateFormatElement = getElement("v:DateFormat", rowCell, this.ns);
							String dateFormat = this
									.getDateFormat(dateFormatElement == null ? "" : dateFormatElement.getText());
							if (!this.dateCellStyles.containsKey(sectionStyleName)) {
								CellStyle dateCellStyle = excelUtility.createDataCellStyle(sectionStyle, dateFormat);
								ExcelUtility.setBorderWidth(gridStyle.getBorderWidth(), dateCellStyle);
								this.dateCellStyles.put(sectionStyleName, dateCellStyle);
							}

							CellStyle currentCellStyle1 = this.dateCellStyles.get(sectionStyleName);

							try {
								Date date = new Date(Long.parseLong(originalValue1));
								Cell cell = row.createCell(column);
								cell.setCellValue(date);
								cell.setCellStyle(currentCellStyle1);
							} catch (Exception var47) {
								Cell cell = row.createCell(column);
								cell.setCellValue(originalValue1);
								cell.setCellStyle(currentCellStyle1);
							}
							break;
						case VARCHAR:
							if (!this.textCellStyles.containsKey(sectionStyleName)) {
								CellStyle cellStyle = excelUtility.createTextCellStyle(sectionStyle);
								ExcelUtility.setBorderWidth(gridStyle.getBorderWidth(), cellStyle);
								this.textCellStyles.put(sectionStyleName, cellStyle);
							}

							Cell cell = row.createCell(column);
							cell.setCellValue(sectionValue.getValue());
							cell.setCellStyle(this.textCellStyles.get(sectionStyleName));
						}

						++column;
					}
				}
			} else {
				Element dataGridHeader = getElement("v:DataGridHeader", dataGridRow, this.ns);
				Element[] headerCells = getElements("v:HeaderCell", dataGridHeader, this.ns);
				this.columnNumericTypes = new String[headerCells.length];
				this.columnDateTypes = new String[headerCells.length];
				this.columnInfoTypes = new ColumnInfo.Type[headerCells.length];
				this.columnPrecisions = new String[headerCells.length];
				boolean addHeaderCells = false;

				for (Element headerCell : headerCells) {
					String displayName = getElement("v:HeaderValue", headerCell, this.ns).getValue();
					if (displayName.trim().length() > 0) {
						addHeaderCells = true;
						break;
					}
				}

				if (addHeaderCells && dataGridHeader.getAttributeValue("SuppressHeader").equals("True")) {
					addHeaderCells = false;
				}

				if (!addHeaderCells) {
					--sheetRow;
				}

				for (int i = 0; i < headerCells.length; ++i) {
					Element headerCell = headerCells[i];
					CellStyle currentCellStyle = this.textCellStyles.get("header");
					if (headerCell.getAttribute("HeaderStyleName") != null) {
						String cellStyleName = headerCell.getAttributeValue("HeaderStyleName");
						if (this.textCellStyles.containsKey(cellStyleName)) {
							currentCellStyle = this.textCellStyles.get(cellStyleName);
						} else {
							ReportingCellStyle style = ((ScalarDisplayStyle) styleMap.get(cellStyleName)).getStyle();
							CellStyle cellStyle = excelUtility.createTextCellStyle(style,
									gridStyle.getHeaderStyle().getBackColor());
							this.textCellStyles.put(cellStyleName, cellStyle);
							currentCellStyle = this.textCellStyles.get(cellStyleName);
						}
					}

					Element numericStyle = getElement("v:NumericStyle", headerCell, this.ns);
					this.columnNumericTypes[column] = numericStyle == null ? "" : numericStyle.getText();
					Element dateStyle = getElement("v:DateStyle", headerCell, this.ns);
					this.columnDateTypes[column] = dateStyle == null ? "" : dateStyle.getText();
					Element precision = getElement("v:Precision", headerCell, this.ns);
					this.columnPrecisions[column] = precision == null ? "" : precision.getText();
					Element element = getElement("v:Type", headerCell, this.ns);
					this.columnInfoTypes[i] = ColumnInfo.Type.valueOf(element.getValue());
					if (addHeaderCells) {
						Cell cell = row.createCell(column);
						cell.setCellValue(getElement("v:HeaderValue", headerCell, this.ns).getValue());
						cell.setCellStyle(currentCellStyle);
					}

					++column;
				}
			}

			++sheetRow;
		}

		this.cleanupCellStyles();
	}

	private int createRow(Row row, Element subRow, Map<String, DataDisplayStyle> styleMap, ExcelUtility excelUtility,
			ReportingCellStyle cellStyle, CellStyle textStyle, String dateFormatPfx, String formatSuffix,
			int borderWidth, int column) throws JDOMException {
		Element[] elements = getElements("v:Cell", subRow, this.ns);
		Color rowColor = cellStyle.getBackColor();

		for (int i = 0; i < elements.length; ++i) {
			Element rowCell = elements[i];
			Element cellStyleName = getElement("v:StyleName", rowCell, this.ns);
			ReportingCellStyle style = cellStyleName != null
					? ((ScalarDisplayStyle) styleMap.get(cellStyleName.getValue())).getStyle()
					: null;
			Element rawValueElement = getElement("v:RawValue", rowCell, this.ns);
			String rawValue = rawValueElement.getText();
			Element valueElement = getElement("v:Value", rowCell, this.ns);
			String value = valueElement.getText();
			Attribute horizontalAlignmentAttribute = rowCell.getAttribute("TextAlignment");
			boolean hasTextAlignment = horizontalAlignmentAttribute != null;
			CellStyle currentCellStyle = null;
			switch (this.columnInfoTypes[i]) {
			case NUMERIC:
				String precision = this.columnPrecisions[column];
				String numericStyle = this.columnNumericTypes[column];
				Element cellPrecision = getElement("v:Precision", rowCell, this.ns);
				Element cellType = getElement("v:Type", rowCell, this.ns);
				if (cellPrecision != null) {
					precision = cellPrecision.getText();
				}

				if (cellType != null) {
					numericStyle = cellType.getText();
				}

				DecimalFormat df = this.getDecimalFormat(precision);
				if (value.length() == 0) {
					double dv = 0.0F;

					try {
						dv = df.parse(rawValue).doubleValue();
					} catch (Exception var36) {
					}

					df.format(dv);
				}

				String columnNumericFormatKey;
				if (cellStyleName != null) {
					columnNumericFormatKey = this.getColumnFormatKey(cellStyleName.getValue(), column, formatSuffix);
					if (!this.numericCellStyles.containsKey(columnNumericFormatKey)) {
						String numFormat = this.getNumberFormat(precision, numericStyle);
						CellStyle newCellStyle = excelUtility.createDataCellStyle(style, numFormat, rowColor);
						if (hasTextAlignment) {
							newCellStyle.setAlignment(excelUtility
									.getAlignment(this.getAlignment(horizontalAlignmentAttribute.getValue())));
						}

						ExcelUtility.setBorderWidth(borderWidth, newCellStyle);
						this.numericCellStyles.put(columnNumericFormatKey, newCellStyle);
					}
				} else {
					columnNumericFormatKey = this.getColumnFormatKey("number", column, formatSuffix);
					if (!this.numericCellStyles.containsKey(columnNumericFormatKey)) {
						String numFormat = this.getNumberFormat(precision, numericStyle);
						CellStyle newCellStyle = excelUtility.createDataCellStyle(cellStyle, numFormat, rowColor);
						if (hasTextAlignment) {
							newCellStyle.setAlignment(excelUtility
									.getAlignment(this.getAlignment(horizontalAlignmentAttribute.getValue())));
						}

						ExcelUtility.setBorderWidth(borderWidth, newCellStyle);
						this.numericCellStyles.put(columnNumericFormatKey, newCellStyle);
					}
				}

				currentCellStyle = this.numericCellStyles.get(columnNumericFormatKey);

				try {
					double doubleValue = df.parse(rawValue).doubleValue();
					Cell cell = row.createCell(column);
					cell.setCellValue(doubleValue);
					cell.setCellStyle(currentCellStyle);
				} catch (Exception var35) {
					Cell cell = row.createCell(column);
					cell.setCellValue(rawValue);
					cell.setCellStyle(currentCellStyle);
				}
				break;
			case DATE:
				String dateFormat = this.getDateFormat(this.columnDateTypes[column]);
				String columnFormatKey;
				if (cellStyleName == null) {
					columnFormatKey = this.getColumnFormatKey(dateFormatPfx, column, formatSuffix);
					if (!this.dateCellStyles.containsKey(columnFormatKey)) {
						CellStyle newCellStyle = excelUtility.createDataCellStyle(cellStyle, dateFormat);
						if (hasTextAlignment) {
							newCellStyle.setAlignment(excelUtility
									.getAlignment(this.getAlignment(horizontalAlignmentAttribute.getValue())));
						}

						ExcelUtility.setBorderWidth(borderWidth, newCellStyle);
						this.dateCellStyles.put(columnFormatKey, newCellStyle);
					}
				} else {
					columnFormatKey = this.getColumnFormatKey(cellStyleName.getValue(), column, formatSuffix);
					if (!this.dateCellStyles.containsKey(columnFormatKey)) {
						CellStyle dateCellStyle = excelUtility.createDataCellStyle(style, dateFormat, rowColor);
						if (hasTextAlignment) {
							dateCellStyle.setAlignment(excelUtility
									.getAlignment(this.getAlignment(horizontalAlignmentAttribute.getValue())));
						}

						ExcelUtility.setBorderWidth(borderWidth, dateCellStyle);
						this.dateCellStyles.put(columnFormatKey, dateCellStyle);
					}
				}

				currentCellStyle = this.dateCellStyles.get(columnFormatKey);

				try {
					Date date = new Date(Long.parseLong(rawValue));
					Cell cell = row.createCell(column);
					cell.setCellValue(date);
					cell.setCellStyle(currentCellStyle);
				} catch (Exception var34) {
					Cell cell = row.createCell(column);
					cell.setCellValue(value);
					cell.setCellStyle(currentCellStyle);
				}
				break;
			case VARCHAR:
			case COMMENT:
				if (cellStyleName == null) {
					if (hasTextAlignment) {
						String e = this.getColumnFormatKey("text", column, formatSuffix);
						if (!this.textCellStyles.containsKey(e)) {
							CellStyle newCellStyle = excelUtility.CloneCellStyle(textStyle);
							if (hasTextAlignment) {
								newCellStyle.setAlignment(excelUtility
										.getAlignment(this.getAlignment(horizontalAlignmentAttribute.getValue())));
							}

							ExcelUtility.setBorderWidth(borderWidth, newCellStyle);
							this.textCellStyles.put(e, newCellStyle);
						}

						currentCellStyle = this.textCellStyles.get(e);
					} else {
						currentCellStyle = textStyle;
					}
				} else {
					String columnFormatKey1 = this.getColumnFormatKey(cellStyleName.getValue(), column, formatSuffix);
					if (!this.textCellStyles.containsKey(columnFormatKey1)) {
						CellStyle newCellStyle = excelUtility.createTextCellStyle(style, rowColor);
						if (hasTextAlignment) {
							newCellStyle.setAlignment(excelUtility
									.getAlignment(this.getAlignment(horizontalAlignmentAttribute.getValue())));
						}

						ExcelUtility.setBorderWidth(borderWidth, newCellStyle);
						this.textCellStyles.put(columnFormatKey1, newCellStyle);
					}

					currentCellStyle = this.textCellStyles.get(columnFormatKey1);
				}

				Cell cell = row.createCell(column);
				cell.setCellValue(value);
				cell.setCellStyle(currentCellStyle);
			}

			++column;
		}

		return column;
	}

	private void createCellStyles(DataGridDisplayStyle gridStyle, ExcelUtility excelSSUtility) {
		this.textCellStyles = new HashMap();
		this.textCellStyles.put("even", excelSSUtility.createTextCellStyle(gridStyle.getEvenRowStyle()));
		this.textCellStyles.put("odd", excelSSUtility.createTextCellStyle(gridStyle.getOddRowStyle()));
		if (gridStyle.getComputedRowStyle() != null) {
			this.textCellStyles.put("computed", excelSSUtility.createTextCellStyle(gridStyle.getComputedRowStyle()));
		}

		this.textCellStyles.put("header", excelSSUtility.createTextCellStyle(gridStyle.getHeaderStyle()));
		this.dateCellStyles = new HashMap();
		this.numericCellStyles = new HashMap();
	}

	private void cleanupCellStyles() {
		this.textCellStyles = null;
		this.dateCellStyles = null;
		this.numericCellStyles = null;
	}

	private DecimalFormat getDecimalFormat(String precision) {
		DecimalFormatSymbols dfs = DecimalFormatSymbols.getInstance(Locale.US);
		DecimalFormat df;
		if (precision.equals("")) {
			df = new DecimalFormat(Excel.getFormat(2, '.', ',', false), dfs);
		} else {
			df = new DecimalFormat(Excel.getFormat(Integer.parseInt(precision), '.', ',', false), dfs);
		}

		df.setGroupingUsed(true);
		return df;
	}

	private String getNumberFormat(String precision, String numericStyle) {
		NumericFormat numericFormat;
		if (!numericStyle.equals("") && !precision.equals("")) {
			numericFormat = new NumericFormat(Integer.parseInt(numericStyle), Integer.parseInt(precision));
		} else {
			numericFormat = new NumericFormat(NumericFormat.Style.NUMBER, 2);
		}

		return Excel.getNumberFormat(numericFormat);
	}

	private String getDateFormat(String dateStyle) {
		if (dateStyle.equals("")) {
			return Format.getShortDateFormatString();
		} else {
			PRDateFormat.DateStyle style = PRDateFormat.DateStyle.values()[Integer.parseInt(dateStyle)];
			if (style == PRDateFormat.DateStyle.Date) {
				return Format.getMediumDateFormatString();
			} else {
				return style == PRDateFormat.DateStyle.DateTime ? Format.getLongDateTimeFormat() : null;
			}
		}
	}

	private String getColumnFormatKey(String prefix, int column, String formatSuffix) {
		return prefix + "_" + "column" + "_" + column + "_" + formatSuffix;
	}

	private com.varicent.common.ui.domain.CellStyle.Alignment getAlignment(String alignmentString) {
		if (alignmentString.equalsIgnoreCase(com.varicent.common.ui.domain.CellStyle.Alignment.JUSTIFY.toString())) {
			return com.varicent.common.ui.domain.CellStyle.Alignment.JUSTIFY;
		} else if (alignmentString
				.equalsIgnoreCase(com.varicent.common.ui.domain.CellStyle.Alignment.LEFT.toString())) {
			return com.varicent.common.ui.domain.CellStyle.Alignment.LEFT;
		} else if (alignmentString
				.equalsIgnoreCase(com.varicent.common.ui.domain.CellStyle.Alignment.CENTER.toString())) {
			return com.varicent.common.ui.domain.CellStyle.Alignment.CENTER;
		} else {
			return alignmentString.equalsIgnoreCase(com.varicent.common.ui.domain.CellStyle.Alignment.RIGHT.toString())
					? com.varicent.common.ui.domain.CellStyle.Alignment.RIGHT
					: com.varicent.common.ui.domain.CellStyle.Alignment.LEFT;
		}
	}
}
