package com.varicent.security.web;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import com.varicent.common.audit.service.AuditManager;
import com.varicent.common.config.service.ConfigManager;
import com.varicent.core.i18n.Message;
import com.varicent.core.i18n.Messages;
import com.varicent.security.domain.UserAccount;

@Controller
public class LogoutController {
	private final AuditManager auditManager;
	private final ConfigManager configManager;

	@Autowired
	public LogoutController(AuditManager auditManager, ConfigManager configManager) {
		this.auditManager = auditManager;
		this.configManager = configManager;
	}

	@RequestMapping(method = { RequestMethod.GET }, value = { "/logout.html" })
	public String logoutHandler(HttpServletRequest request, HttpServletResponse response) {
		UserAccount user = UserAccount.getCurrent();
		HttpSession session = request.getSession(false);
		if (session != null) {
			session.invalidate();
			if (this.configManager.userLoggingEnabled()) {
				this.auditManager.log(new Message(Messages.Key.MODULE_WEB, new Object[0]),
						new Message(Messages.Key.EVENT_LOGOUT, new Object[0]),
						new Message(Messages.Key.EVENT_LOGOUT_MESSAGE, new Object[] { user.getUsername() }));
			}
		}

		SecurityContextHolder.clearContext();
		return LogoutConfig.getView();
	}
}
