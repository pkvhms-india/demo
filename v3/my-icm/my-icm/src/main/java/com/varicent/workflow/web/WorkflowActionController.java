package com.varicent.workflow.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.varicent.security.domain.UserAccount;
import com.varicent.workflow.service.WorkflowManager;

@Controller
public class WorkflowActionController {
	private static final String VIEW = "redirect:/workflow/index.html";
	private final WorkflowManager workflowManager;

	@Autowired
	public WorkflowActionController(WorkflowManager workflowManager) {
		this.workflowManager = workflowManager;
	}

	@RequestMapping({ "/workflow/approve.do" })
	public String approve(@RequestParam("id") int signoffId, @RequestParam("nodeId") int nodeId,
			@RequestParam("token") String token) {
		if (token.equals(UserAccount.getCurrent().getToken())) {
			this.workflowManager.approve(signoffId, nodeId);
		}

		return "redirect:/workflow/index.html";
	}
}
