package com.varicent.workflow.web;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.domain.WorkflowSignoff;
import com.varicent.workflow.service.WorkflowManager;

@Controller
public class WorkflowController {
	private static final String VIEW = "workflow/index";
	private final WorkflowManager workflowManager;

	@Autowired
	public WorkflowController(WorkflowManager workflowManager) {
		this.workflowManager = workflowManager;
	}

	@ModelAttribute("signoffs")
	public List<WorkflowSignoff> getSignoffs() {
		return this.workflowManager.getAssignedSignoffs();
	}

	@ModelAttribute("signoffLog")
	public List<WorkflowSignoff> getSignoffLog() {
		return this.workflowManager.getSignoffLog();
	}

	@ModelAttribute("token")
	public String getToken() {
		return UserAccount.getCurrent().issueToken();
	}

	@RequestMapping(method = { RequestMethod.GET }, value = { "/workflow/index.html" })
	public String prepareView() {
		return "workflow/index";
	}
}
