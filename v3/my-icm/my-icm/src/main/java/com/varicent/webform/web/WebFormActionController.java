package com.varicent.webform.web;

import java.text.MessageFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.Enumeration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.propertyeditors.CustomDateEditor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.util.WebUtils;

import com.varicent.common.concurrency.service.ConcurrencyManager;
import com.varicent.common.config.service.ConfigManager;
import com.varicent.common.tab.domain.Tab;
import com.varicent.core.exceptions.CycleException;
import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.DatabaseConcurrencyException;
import com.varicent.core.exceptions.GlobalLockException;
import com.varicent.core.exceptions.InvalidWebFormException;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.core.text.Format;
import com.varicent.core.util.HttpRequestUtils;
import com.varicent.webform.domain.ui.CellValue;
import com.varicent.webform.domain.ui.WebForm;
import com.varicent.webform.service.WebFormManager;

@Controller
public class WebFormActionController {
	private static final Pattern EDITED_CELL_PATTERN = Pattern.compile("^edit_(\\d+)_(\\d+)_(\\d+)_(.*+)$");
	private static final String EXPORT_FILENAME_XLS = "webform-{0}.xls";
	private static final String EXPORT_FILENAME_XLSX = "webform-{0}.xlsx";
	private static final String VIEW = "redirect:index.html";
	private static final String EXCEL_VIEW = "webFormExcelView";
	private static final String ACTIVE_TAB_ATTRIBUTE = "activeTab";
	private final ConfigManager configManager;
	private final WebFormManager webFormManager;
	private final ConcurrencyManager concurrencyManager;

	@Autowired
	public WebFormActionController(ConfigManager configManager, WebFormManager webFormManager,
			ConcurrencyManager concurrencyManager) {
		this.configManager = configManager;
		this.webFormManager = webFormManager;
		this.concurrencyManager = concurrencyManager;
	}

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.registerCustomEditor(Date.class, (String) null,
				new CustomDateEditor(new SimpleDateFormat("dd/MM/yyyy"), true));
	}

	@RequestMapping({ "/webforms/exportBatch.do" })
	public ModelAndView exportBatch(@ModelAttribute("command") WebFormCommand cmd, HttpServletRequest request,
			HttpServletResponse response) {
		ModelAndView mav = new ModelAndView("webFormExcelView");
		if (!cmd.checkAndUpdateToken()) {
			return mav;
		} else {
			try {
				this.assertSameResults(cmd.getResultRevision());
				int formId = cmd.getId();
				mav.addObject("forms", this.webFormManager.exportForms(formId, cmd.getFilterValueMap(),
						HttpRequestUtils.getVisibleTabIdWorkflowObjectIdMap(request)));
				mav.addObject("styles", this.webFormManager.getStyles(formId));
				boolean isXLSXExport = cmd.getIsXLSXExport();
				String fileName = MessageFormat.format(isXLSXExport ? "webform-{0}.xlsx" : "webform-{0}.xls",
						Format.asTimestamp(new Date()));
				mav.addObject("isXLSXExport", isXLSXExport);
				mav.addObject("fileName", fileName);
			} catch (DataSubmitException e) {
				WebUtils.setSessionAttribute(request, "webFormError", e);
				WebUtils.setSessionAttribute(request, "command", cmd);
				return new ModelAndView("redirect:index.html");
			} catch (InvalidWebFormException e) {
				WebUtils.setSessionAttribute(request, "webFormError", e);
			}

			return mav;
		}
	}

	@RequestMapping({ "/webforms/export.do" })
	public ModelAndView exportCurrent(@ModelAttribute("command") WebFormCommand cmd, HttpServletRequest request,
			HttpServletResponse response) {
		ModelAndView mav = new ModelAndView("webFormExcelView");
		if (!cmd.checkAndUpdateToken()) {
			return mav;
		} else {
			try {
				this.assertSameResults(cmd.getResultRevision());
				int formId = cmd.getId();
				WebForm form = this.webFormManager.getForm(formId, true, cmd.getFilterValueMap(),
						HttpRequestUtils.getVisibleTabIdWorkflowObjectIdMap(request));
				mav.addObject("forms", Arrays.asList(form));
				mav.addObject("styles", this.webFormManager.getStyles(formId));
				boolean isXLSXExport = cmd.getIsXLSXExport();
				String fileName = MessageFormat.format(isXLSXExport ? "webform-{0}.xlsx" : "webform-{0}.xls",
						Format.asTimestamp(new Date()));
				mav.addObject("isXLSXExport", isXLSXExport);
				mav.addObject("fileName", fileName);
			} catch (DataSubmitException e) {
				WebUtils.setSessionAttribute(request, "webFormError", e);
				WebUtils.setSessionAttribute(request, "command", cmd);
				return new ModelAndView("redirect:index.html");
			} catch (InvalidWebFormException e) {
				WebUtils.setSessionAttribute(request, "webFormError", e);
			}

			return mav;
		}
	}

	private String getActiveTabParameterUrl(HttpServletRequest request) {
		Tab activeTab = (Tab) WebUtils.getSessionAttribute(request, "activeTab");
		return activeTab == null ? "" : activeTab.getParameterUrl();
	}

	@RequestMapping({ "/webforms/edit.do" })
	public ModelAndView submitEdit(@ModelAttribute("command") WebFormCommand cmd, HttpServletRequest request)
			throws GlobalLockException {
		String errorParam = "webFormError";
		if (!cmd.checkAndUpdateToken()) {
			return new ModelAndView("redirect:index.html");
		} else {
			boolean isGlobalLocked = this.concurrencyManager.isGlobalLocked();
			String currentLocale = LocaleContextHolder.getLocale().toString();
			String pageLanguage = cmd.getPageLocale();
			if (cmd.getIsGLEdit() && !isGlobalLocked) {
				WebUtils.setSessionAttribute(request, errorParam, new DataSubmitException(
						new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0])));
			} else if (!currentLocale.equals(pageLanguage)) {
				WebUtils.setSessionAttribute(request, errorParam,
						new DataSubmitException(new Message(Messages.Key.LOCALE_PAGE_MISMATCH, new Object[0])));
			} else {
				try {
					this.webFormManager.submit(cmd.getId(), cmd.getFilterValueMap(), this.parseEditedCells(request),
							HttpRequestUtils.getVisibleTabIdWorkflowObjectIdMap(request));
				} catch (DataSubmitException e) {
					WebUtils.setSessionAttribute(request, errorParam, e);
				} catch (DatabaseConcurrencyException e) {
					WebUtils.setSessionAttribute(request, errorParam, e);
				} catch (CycleException e) {
					WebUtils.setSessionAttribute(request, errorParam, new DataSubmitException(e.getMessageObject()));
				}
			}

			cmd.setIsGLEdit(isGlobalLocked);
			WebUtils.setSessionAttribute(request, "command", cmd);
			String activeTabParameterUrl = this.getActiveTabParameterUrl(request);
			ModelAndView mav = new ModelAndView("redirect:index.html" + activeTabParameterUrl);
			return mav;
		}
	}

	private void assertSameResults(int resultRevision) throws DataSubmitException {
		if (this.configManager.getResultRevision() > resultRevision) {
			throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_CHANGES, new Object[0]));
		}
	}

	private List<CellValue> parseEditedCells(HttpServletRequest request) throws DataSubmitException {
		List<CellValue> values = new ArrayList();
		Enumeration<?> e = request.getParameterNames();

		while (e.hasMoreElements()) {
			String name = (String) e.nextElement();
			Matcher matcher = EDITED_CELL_PATTERN.matcher(name);
			if (matcher.matches()) {
				int elementId = Integer.parseInt(matcher.group(1));
				int row = Integer.parseInt(matcher.group(2));
				int column = Integer.parseInt(matcher.group(3));
				String hashKey = matcher.group(4);
				List<String> paramValues = Arrays.asList(request.getParameterValues(name));

				for (int i = 0; i < paramValues.size(); ++i) {
					paramValues.set(i, paramValues.get(i).trim());
					assertNoMarkup(paramValues.get(i));
				}

				values.add(new CellValue(elementId, row, column, paramValues, hashKey));
			}
		}

		Collections.sort(values);
		return values;
	}

	private static void assertNoMarkup(String value) throws DataSubmitException {
		if (value == null) {
			return;
		}
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			boolean control = c < 0x20 && c != '\t' && c != '\n' && c != '\r';
			if (c == '<' || c == '>' || control || c == 0x7F) {
				throw new DataSubmitException(new Message(Messages.Key.WEBFORMS_ERROR_SUBMIT_INTEGRITY, new Object[0]));
			}
		}
	}
}
