package com.varicent.status.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

import com.varicent.security.domain.UserAccount;
import com.varicent.status.domain.Status;
import com.varicent.status.service.StatusManager;

@Controller
public class StatusController {
	private static final String VIEW = "status/index";
	private final StatusManager statusManager;

	@Autowired
	public StatusController(StatusManager statusManager) {
		this.statusManager = statusManager;
	}

	@ModelAttribute("status")
	public Status getStatus() {
		return this.statusManager.getStatus();
	}

	@ModelAttribute("showDetails")
	public boolean showDetails() {
		return UserAccount.getCurrent() != null;
	}

	@RequestMapping({ "/status.html" })
	public String prepareView() {
		return VIEW;
	}
}
