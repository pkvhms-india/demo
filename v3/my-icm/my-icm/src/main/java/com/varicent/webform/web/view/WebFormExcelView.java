package com.varicent.webform.web.view;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.Header;
import org.apache.poi.ss.usermodel.Hyperlink;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import com.varicent.core.text.Format;
import com.varicent.core.text.NumericFormat;
import com.varicent.core.util.Excel;
import com.varicent.core.view.AbstractExcelView;
import com.varicent.core.view.ExcelUtility;
import com.varicent.webform.domain.ui.Cell;
import com.varicent.webform.domain.ui.CellSpan;
import com.varicent.webform.domain.ui.ResourceCell;
import com.varicent.webform.domain.ui.WebForm;
import com.varicent.webform.domain.ui.WebFormCellStyle;

@Component
public class WebFormExcelView extends AbstractExcelView {
	private Map<Integer, CellStyle> generateCellFormats(List<WebFormCellStyle> styles, ExcelUtility excelUtil) {
		Map<Integer, CellStyle> formats = new HashMap();

		for (WebFormCellStyle style : styles) {
			CellStyle format = excelUtil.createTextCellStyle(style);
			formats.put(style.getId(), format);
		}

		return formats;
	}

	@Override
	protected void buildExcelDocument(Map model, Workbook wb, HttpServletRequest request, HttpServletResponse response)
			throws Exception {
		List<WebForm> forms = (List) model.get("forms");
		if (forms != null && !forms.isEmpty()) {
			List<WebFormCellStyle> styles = (List) model.get("styles");
			ExcelUtility excelUtil = ExcelUtility.getExcelSSUtility(wb);
			Map<Integer, CellStyle> cellStyles = this.generateCellFormats(styles, excelUtil);
			Map<Integer, CellStyle> dateCellStyles = new HashMap();
			Map<String, CellStyle> numberCellStyles = new HashMap();
			int sheetNum = 1;
			int i = 0;

			for (int n = forms.size(); i < n; ++i) {
				if (!forms.get(i).hasTitle()) {
					wb.createSheet("Sheet " + sheetNum);
					++sheetNum;
				} else {
					String safeName = ExcelUtility.createSafeSheetName(forms.get(i).getFormTitle());
					if (wb.getSheet(safeName) == null) {
						wb.createSheet(safeName);
					} else {
						int suffix = 2;
						String currentName = "";

						while (true) {
							currentName = safeName + " (" + suffix + ")";
							if (wb.getSheet(currentName) == null) {
								wb.createSheet(safeName + " (" + suffix + ")");
								break;
							}

							++suffix;
						}
					}
				}
			}

			i = 0;

			for (int n = forms.size(); i < n; ++i) {
				WebForm form = forms.get(i);
				Sheet sheet = wb.getSheetAt(i);
				sheet.setDefaultColumnWidth(15);
				PrintSetup printSetup = sheet.getPrintSetup();
				printSetup.setLandscape(true);
				printSetup.setPaperSize((short) 1);
				Header header = sheet.getHeader();
				header.setCenter(sheet.getSheetName());
				Cell[][] rows = form.getGrid();
				String mediumDateFormatString = Format.getMediumDateFormatString();
				String longDateTimeFormatString = Format.getLongDateTimeFormat();
				int j = 0;

				for (int numRows = rows.length; j < numRows; ++j) {
					Row row = sheet.createRow(j);
					int k = 0;

					for (int numCols = rows[0].length; k < numCols; ++k) {
						Cell cell = rows[j][k];
						int styleId = cell.getStyle().getId();
						if (cell.isCode()) {
							org.apache.poi.ss.usermodel.Cell excelCellStyle = row.createCell(k);
							excelCellStyle.setCellValue("");
						} else if (cell.isNumber()) {
							String numberStyleId = this.getNumberStyleId(cell);
							if (!numberCellStyles.containsKey(numberStyleId)) {
								String format;
								if (cell.getNumericFormat() == null) {
									format = Excel.getFormat(2, '.', ',', false);
								} else {
									format = Excel.getNumberFormat(cell.getNumericFormat());
								}

								CellStyle cellStyle = excelUtil.createDataCellStyle(cell.getStyle(), format);
								numberCellStyles.put(numberStyleId, cellStyle);
							}

							CellStyle currCellStyle = numberCellStyles.get(numberStyleId);
							org.apache.poi.ss.usermodel.Cell excelCellStyle = row.createCell(k);
							excelCellStyle.setCellValue(Double.parseDouble(cell.getOriginal().toString()));
							excelCellStyle.setCellStyle(currCellStyle);
						} else if (cell.isDate()) {
							if (cell.getContent().contains(":")) {
								styleId *= -1;
							}

							if (!dateCellStyles.containsKey(styleId)) {
								CellStyle cellStyle;
								if (cell.getContent().contains(":")) {
									cellStyle = excelUtil.createDataCellStyle(cell.getStyle(),
											longDateTimeFormatString);
								} else {
									cellStyle = excelUtil.createDataCellStyle(cell.getStyle(), mediumDateFormatString);
								}

								dateCellStyles.put(styleId, cellStyle);
							}

							CellStyle currCellStyle = dateCellStyles.get(styleId);
							org.apache.poi.ss.usermodel.Cell excelCellStyle = row.createCell(k);
							excelCellStyle.setCellValue((Date) cell.getOriginal());
							excelCellStyle.setCellStyle(currCellStyle);
						} else if (cell.isWebResource()) {
							org.apache.poi.ss.usermodel.Cell excelCellStyle = row.createCell(k);
							CreationHelper createHelper = wb.getCreationHelper();
							Hyperlink link = createHelper.createHyperlink(1);
							link.setAddress(((ResourceCell) cell).getLocation());
							excelCellStyle.setHyperlink(link);
							excelCellStyle.setCellValue(((ResourceCell) cell).getName());
						} else if (cellStyles.containsKey(styleId)) {
							org.apache.poi.ss.usermodel.Cell excelCellStyle = row.createCell(k);
							excelCellStyle.setCellValue(cell.getContentForExcel());
							excelCellStyle.setCellStyle(cellStyles.get(styleId));
						} else {
							org.apache.poi.ss.usermodel.Cell excelCellStyle = row.createCell(k);
							excelCellStyle.setCellValue(cell.getContentForExcel());
						}
					}
				}

				CellSpan[][] spans = form.getSpans();
				int m = 0;

				for (int numRows = spans.length; m < numRows; ++m) {
					for (int k = 0; k < spans[0].length; ++k) {
						CellSpan span = spans[m][k];
						if (span != null) {
							sheet.addMergedRegion(
									new CellRangeAddress(m, m, span.getColumnStart(), span.getColumnEnd()));
						}
					}
				}
			}

		} else {
			wb.createSheet("Sheet1");
		}
	}

	private String getNumberStyleId(Cell cell) {
		String numberStyleId = Integer.toString(cell.getStyle().getId());
		NumericFormat numericFormat = cell.getNumericFormat();
		if (numericFormat == null) {
			if (cell.getOriginal() instanceof Integer) {
				numericFormat = new NumericFormat(0, 0);
			} else if (cell.getOriginal() instanceof BigDecimal) {
				String strippedContent = cell.getContent().replaceAll("\\D", "");
				int bigPres = ((BigDecimal) cell.getOriginal()).precision();
				int bigScale = ((BigDecimal) cell.getOriginal()).scale();
				int extra = Math.max(bigPres - strippedContent.length(), bigPres - 15);
				numericFormat = new NumericFormat(0, bigScale - extra);
			}

			cell.setNumericFormat(numericFormat);
		}

		if (numericFormat != null) {
			int scale = this.getScale(cell.getContent());
			numberStyleId = numberStyleId + "_scale" + Integer.toString(scale) + "_style" + numericFormat.getStyle();
		}

		return numberStyleId;
	}

	private int getScale(String number) {
		if (number == null) {
			return 0;
		} else {
			DecimalFormat df = (DecimalFormat) NumberFormat.getInstance(LocaleContextHolder.getLocale());
			char separator = df.getDecimalFormatSymbols().getDecimalSeparator();
			int decimalIndex = number.indexOf(separator);
			return decimalIndex == -1 ? 0 : number.length() - (decimalIndex + 1);
		}
	}
}
