package com.varicent.workflow.web;

import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.domain.DefaultInquiryCategory;
import com.varicent.workflow.domain.InquiryCategory;
import com.varicent.workflow.domain.WorkflowInquiry;
import com.varicent.workflow.domain.WorkflowInquiryCollection;
import com.varicent.workflow.service.WorkflowManager;

@Controller
public class InquiryListController {
	private static final String VIEW = "inquiries/index";
	private static final String VIEW_UNASSIGNED = "inquiries/unassigned";
	private static final String VIEW_ASSIGNED = "inquiries/assigned";
	private static final String VIEW_MYINQUIRIES = "inquiries/myinquiries";
	private static final String VIEW_INQUIRYLOG = "inquiries/inquirylog";
	private final WorkflowManager workflowManager;

	@Autowired
	public InquiryListController(WorkflowManager workflowManager) {
		this.workflowManager = workflowManager;
	}

	@ModelAttribute("inquiries")
	public WorkflowInquiryCollection getInquiries() {
		WorkflowInquiryCollection collection = this.workflowManager.getOpenAndClosedInquiries();
		String token = UserAccount.getCurrent().issueToken();

		for (WorkflowInquiry inquiry : collection.getUnassignedInquiries()) {
			inquiry.setToken(token);
		}

		for (WorkflowInquiry inquiry : collection.getAssignedInquiries()) {
			inquiry.setToken(token);
		}

		return collection;
	}

	@ModelAttribute("currentUserWorkflowGroups")
	public List<Integer> getUserWorkflowGroups() {
		return this.workflowManager.getGroupsByPayee(UserAccount.getCurrent().getPayeeId());
	}

	@ModelAttribute("defaultCategories")
	public Map<Integer, DefaultInquiryCategory> getDefaultCategories() {
		return this.workflowManager.getDefaultCategories();
	}

	@ModelAttribute("categories")
	public Map<Integer, InquiryCategory> getCategories() {
		return this.workflowManager.getUserDefinedCategories();
	}

	@RequestMapping(method = { RequestMethod.GET }, value = { "/inquiries/index.html" })
	public String prepareView(ModelMap model, HttpServletRequest request) {
		Object error = request.getSession().getAttribute("msgKey");
		if (error != null) {
			model.addAttribute("msgKey", error);
			request.getSession().removeAttribute("msgKey");
		}

		request.getSession().setAttribute("token", UserAccount.getCurrent().issueToken());
		this.prepareModel(model, (Integer) null);
		return "inquiries/index";
	}

	@RequestMapping(value = { "/inquiries/unassigned.html" }, method = { RequestMethod.GET })
	public String prepareViewUnassigned(ModelMap model, HttpServletRequest request,
			@RequestParam(value = "statusView", required = false) Integer statusView) {
		this.prepareModel(model, statusView);
		return "inquiries/unassigned";
	}

	@RequestMapping(value = { "/inquiries/assigned.html" }, method = { RequestMethod.GET })
	public String prepareViewAssigned(ModelMap model, HttpServletRequest request,
			@RequestParam(value = "statusView", required = false) Integer statusView) {
		this.prepareModel(model, statusView);
		return "inquiries/assigned";
	}

	@RequestMapping(value = { "/inquiries/myInquiries.html" }, method = { RequestMethod.GET })
	public String prepareViewMyInquiries(ModelMap model, HttpServletRequest request,
			@RequestParam(value = "statusView", required = false) Integer statusView) {
		this.prepareModel(model, statusView);
		return "inquiries/myinquiries";
	}

	@RequestMapping(value = { "/inquiries/inquiryLog.html" }, method = { RequestMethod.GET })
	public String prepareViewInquiryLog(ModelMap model, HttpServletRequest request,
			@RequestParam(value = "statusView", required = false) Integer statusView) {
		this.prepareModel(model, statusView);
		return "inquiries/inquirylog";
	}

	private void prepareModel(ModelMap model, Integer statusView) {
		if (statusView != null && (statusView == 1 || statusView == 2)) {
			model.addAttribute("statusView", statusView);
		}

	}
}
