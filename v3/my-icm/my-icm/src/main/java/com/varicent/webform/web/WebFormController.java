package com.varicent.webform.web;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.propertyeditors.CustomDateEditor;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.util.Assert;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.util.WebUtils;

import com.varicent.common.config.service.ConfigManager;
import com.varicent.common.tab.domain.Tab;
import com.varicent.common.tab.domain.TabObject;
import com.varicent.core.exceptions.InvalidWebFormException;
import com.varicent.core.util.HttpRequestUtils;
import com.varicent.webform.domain.WebFormDefinition;
import com.varicent.webform.domain.ui.Filter;
import com.varicent.webform.service.WebFormManager;

@Controller
public class WebFormController {
	public static final String VIEW = "webforms/index";
	public static final String EDIT_SUBMIT = "webforms/editSubmit";
	public static final String WEBFORM_ID_PARAM = "FormID";
	public static final String FILTER_VALUE_PARAM_PREFIX = "_FV";
	public static final String ERROR_PARAM = "webFormError";
	private static final String ACTIVE_TAB_ATTRIBUTE = "activeTab";
	private final ConfigManager configManager;
	private final WebFormManager webFormManager;

	@Autowired
	public WebFormController(ConfigManager configManager, WebFormManager webFormManager) {
		this.configManager = configManager;
		this.webFormManager = webFormManager;
	}

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.registerCustomEditor(Date.class, (String) null,
				new CustomDateEditor(new SimpleDateFormat("dd/MM/yyyy"), true));
	}

	@ModelAttribute("formList")
	public List<WebFormDefinition> getFormList() {
		return this.webFormManager.getViewableForms();
	}

	private int getWebFormId(HttpServletRequest request) {
		Tab activeTab = (Tab) WebUtils.getSessionAttribute(request, "activeTab");
		if (activeTab.isWebForm()) {
			TabObject tabObject = (TabObject) activeTab;
			String webFormId = tabObject.getObjectId();
			return Integer.parseInt(webFormId);
		} else {
			Assert.state(false, "Invalid tab.");
			return Integer.MIN_VALUE;
		}
	}

	private boolean hasWebFormId(HttpServletRequest request) {
		Tab activeTab = (Tab) WebUtils.getSessionAttribute(request, "activeTab");
		return activeTab != null && activeTab.isWebForm();
	}

	@RequestMapping({ "/webforms/editSubmit.html" })
	public ModelAndView editSubmit(HttpServletRequest request) {
		return this.prepareView(request, "webforms/editSubmit", (Integer) null);
	}

	public ModelAndView prepareView(HttpServletRequest request, String viewName, Integer signoffId) {
		ModelAndView mav = new ModelAndView(viewName);
		WebFormCommand wfc = (WebFormCommand) WebUtils.getSessionAttribute(request, "command");
		int resultRevision = this.configManager.getResultRevision();
		if (wfc != null) {
			if (!wfc.hasId() && this.hasWebFormId(request)) {
				int id = this.getWebFormId(request);
				wfc.setId(id);
				wfc.setRedirectID(id);
			}

			if (wfc.hasRedirectID()) {
				wfc.toggleRedirectIfAppropriate(this.webFormManager.getFilters(wfc.getRedirectID()));
			}

			if (wfc.checkAndUpdateToken()) {
				try {
					this.populateModel(mav, wfc, HttpRequestUtils.getVisibleTabIdWorkflowObjectIdMap(request),
							resultRevision);
				} catch (InvalidWebFormException e) {
					WebUtils.setSessionAttribute(request, "webFormError", e);
				}
			}

			WebUtils.setSessionAttribute(request, "command", (Object) null);
		} else {
			wfc = this.getWebFormCommand(request);
			if (wfc.hasId()) {
				try {
					this.processLink(mav, wfc, HttpRequestUtils.getVisibleTabIdWorkflowObjectIdMap(request));
					WebUtils.setSessionAttribute(request, "webFormError", (Object) null);
				} catch (InvalidWebFormException e) {
					WebUtils.setSessionAttribute(request, "webFormError", e);
				}
			} else {
				wfc = new WebFormCommand();
				wfc.setSystemDate(this.webFormManager.getSystemDate());
				if (this.hasWebFormId(request)) {
					wfc.setId(this.getWebFormId(request));
				} else if (signoffId != null && signoffId > 0) {
					wfc.setId(signoffId);
				}

				try {
					this.populateModel(mav, wfc, HttpRequestUtils.getVisibleTabIdWorkflowObjectIdMap(request),
							resultRevision);
					WebUtils.setSessionAttribute(request, "webFormError", (Object) null);
				} catch (InvalidWebFormException e) {
					WebUtils.setSessionAttribute(request, "webFormError", e);
				}

				mav.addObject("command", wfc);
			}
		}

		mav.addObject("webFormError", WebUtils.getSessionAttribute(request, "webFormError"));
		WebUtils.setSessionAttribute(request, "webFormError", (Object) null);
		return mav;
	}

	private void clearErrorsForNewRequest(HttpServletRequest request) {
		Object cmd = WebUtils.getSessionAttribute(request, "command");
		if (!(cmd instanceof WebFormCommand)) {
			WebUtils.setSessionAttribute(request, "webFormError", (Object) null);
			WebUtils.setSessionAttribute(request, "command", (Object) null);
		}

	}

	@RequestMapping(value = { "/webforms/index.html" }, method = { RequestMethod.GET })
	public ModelAndView prepareView(HttpServletRequest request,
			@RequestParam(value = "signoffId", required = false) Integer signoffId) {
		this.clearErrorsForNewRequest(request);
		return this.prepareView(request, "webforms/index", signoffId);
	}

	@RequestMapping(value = { "/webforms/index.html" }, method = { RequestMethod.POST })
	public ModelAndView processForm(@ModelAttribute("command") WebFormCommand cmd, HttpServletRequest request) {
		ModelAndView mav = new ModelAndView("webforms/index");
		if (cmd.hasId() && cmd.checkAndUpdateToken()) {
			cmd.setSystemDate(this.webFormManager.getSystemDate());
			int resultRevision;
			if (cmd.hasFormChanged()) {
				cmd.clearFilter();
				resultRevision = this.configManager.getResultRevision();
			} else {
				resultRevision = cmd.getResultRevision();
			}

			try {
				this.populateModel(mav, cmd, HttpRequestUtils.getVisibleTabIdWorkflowObjectIdMap(request),
						resultRevision);
				WebUtils.setSessionAttribute(request, "webFormError", (Object) null);
			} catch (InvalidWebFormException e) {
				WebUtils.setSessionAttribute(request, "webFormError", e);
			}
		}

		return mav;
	}

	private WebFormCommand getWebFormCommand(HttpServletRequest request) {
		WebFormCommand wfc = new WebFormCommand();
		wfc.setSystemDate(this.webFormManager.getSystemDate());
		Collection<String> filterIds = new ArrayList();
		Collection<String> values = new ArrayList();
		Map<String, String> params = HttpRequestUtils.getParams(request);

		for (Map.Entry<String, String> pair : params.entrySet()) {
			String prefixedName = pair.getKey();
			if (prefixedName.startsWith("L_")) {
				String name = prefixedName.substring("L_".length());
				String value = pair.getValue();
				if (name.equals("FormID")) {
					wfc.setId(Integer.parseInt(value));
				} else if (name.startsWith("_FV")) {
					Integer filterId = Integer.parseInt(name.substring("_FV".length()));
					filterIds.add(String.valueOf(filterId));
					values.add(value);
				}
			}
		}

		wfc.setFilterIds((String[]) filterIds.toArray(new String[filterIds.size()]));
		wfc.setFilterValues((String[]) values.toArray(new String[values.size()]));
		return wfc;
	}

	private void processLink(ModelAndView mav, WebFormCommand wfc,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap) throws InvalidWebFormException {
		int resultRevision = this.configManager.getResultRevision();
		wfc.setResultRevision(resultRevision);
		this.populateModel(mav, wfc, visibleTabIdWorkflowObjectIdMap, resultRevision);
	}

	private void populateModel(ModelAndView mav, WebFormCommand cmd,
			Map<Integer, Integer> visibleTabIdWorkflowObjectIdMap, int resultRevision) throws InvalidWebFormException {
		List<Filter> filters = this.webFormManager.getFilters(cmd.getId());
		cmd.updateToken();
		cmd.initFilter(filters);
		mav.addObject("command", cmd);
		mav.addObject("canBatchExport", this.webFormManager.canBatchExport(cmd.getId()));
		mav.addObject("filters", filters);
		mav.addObject("form", this.webFormManager.getForm(cmd.getId(), false, cmd.getFilterValueMap(),
				visibleTabIdWorkflowObjectIdMap));
		mav.addObject("resultRevision", resultRevision);
		mav.addObject("resultRevisionTime", this.configManager.getResultTimestamp(resultRevision));
		String locale = LocaleContextHolder.getLocale().toString();
		cmd.setPageLocale(locale);
	}

	static {
		Assert.state("L_".length() == "P_".length());
	}
}
