package com.varicent.reporting.web;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.util.Assert;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.util.WebUtils;

import com.varicent.common.tab.domain.Tab;
import com.varicent.core.i18n.Messages;
import com.varicent.core.util.HttpRequestUtils;
import com.varicent.reporting.service.PulseManager;
import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.service.WorkflowManager;

@Controller
public class PlanController {
	private static final String VIEW = "compplanmanager/index";
	private static final String ACTIVE_TAB_ATTRIBUTE = "activeTab";
	private PulseManager m_pulseManager;
	private WorkflowManager m_workflowManager;
	private Messages m_messages;

	@Autowired
	public PlanController(PulseManager pulseManager, WorkflowManager workflowManager, Messages messages) {
		this.m_pulseManager = pulseManager;
		this.m_workflowManager = workflowManager;
		this.m_messages = messages;
	}

	@RequestMapping(value = { "/compplanmanager/*.html" }, method = { RequestMethod.GET })
	public ModelAndView prepareView(HttpServletRequest request, HttpServletResponse response) {
		this.clearErrorsForNewRequest(request);
		request.getSession().setAttribute("token", UserAccount.getCurrent().issueToken());
		ModelAndView mav = new ModelAndView("compplanmanager/index");
		this.getParams(request, false);
		Tab activeTab = (Tab) WebUtils.getSessionAttribute(request, "activeTab");
		boolean isModule;
		int compPlanID;
		switch (activeTab.getType()) {
		case WEB_MODULE:
			compPlanID = -1;
			isModule = true;
			break;
		case COMPPLANMANAGER:
		default:
			int id = activeTab.getId();
			compPlanID = this.m_pulseManager.GetCompPlanIdFromTabId(id);
			if (compPlanID < 0) {
				throw new IllegalStateException("No comp Plan found");
			}

			isModule = false;
		}

		mav.addObject("PlanID", compPlanID);
		mav.addObject("IsModule", isModule);
		response.addHeader("Cache-Control", "no-cache");
		response.addHeader("Pragma", "no-cache");
		return mav;
	}

	private void clearErrorsForNewRequest(HttpServletRequest request) {
		WebUtils.setSessionAttribute(request, "command", (Object) null);
		WebUtils.setSessionAttribute(request, "error", (Object) null);
	}

	private Map<String, Object> getParams(HttpServletRequest request, boolean post) {
		Map<String, String> rawParams = HttpRequestUtils.getParams(request);
		return this.getParams(rawParams, post);
	}

	private Map<String, Object> getParams(Map<String, String> rawParams, boolean post) {
		Map<String, Object> params = new HashMap();

		for (Map.Entry<String, String> pair : rawParams.entrySet()) {
			String prefixedName = pair.getKey();
			Object value = pair.getValue();
			Assert.state("L_".length() == "P_".length());
			if (!prefixedName.equalsIgnoreCase("x") && !prefixedName.equalsIgnoreCase("y")) {
				String name = prefixedName.substring("L_".length());
				if (post) {
					if (prefixedName.startsWith("L_") && !params.containsKey(name)) {
						params.put(name, value);
					} else if (prefixedName.startsWith("P_")) {
						if (params.containsKey(name)) {
							params.remove(name);
						}

						params.put(name, value);
					} else if (!prefixedName.startsWith("IR_") && !prefixedName.startsWith("Edited_IR_")) {
						if (prefixedName.startsWith("Edited_DE_")) {
							params.put(prefixedName, value);
						} else if (prefixedName.startsWith("SIG_ID_")) {
							ArrayList<String> signatureIds = (ArrayList) params.get("SIGNATURE_IDS");
							if (signatureIds == null) {
								signatureIds = new ArrayList();
							}

							signatureIds.add(prefixedName.substring("SIG_ID_".length()));
							params.put("SIGNATURE_IDS", signatureIds);
						} else if (prefixedName.startsWith("SIG_STATUS_")) {
							params.put(prefixedName, value);
						}
					} else {
						params.put(prefixedName, value);
					}
				} else if (prefixedName.startsWith("L_")) {
					params.put(name, value);
				}
			}
		}

		return params;
	}
}
