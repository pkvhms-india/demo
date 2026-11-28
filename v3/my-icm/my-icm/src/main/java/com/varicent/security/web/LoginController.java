package com.varicent.security.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import com.varicent.common.admin.service.AdminManager;
import com.varicent.common.config.service.ConfigManager;
import com.varicent.common.theme.service.ThemeManager;
import com.varicent.core.context.VaricentContext;
import com.varicent.core.exceptions.ModelVersionException;
import com.varicent.core.exceptions.UnicodeConfigException;
import com.varicent.core.i18n.Messages;
import com.varicent.security.domain.AuthMethod;
import com.varicent.security.domain.UserAccount;
import com.varicent.status.domain.Status;
import com.varicent.status.service.StatusManager;

@Controller
public class LoginController {
	private static final String VIEW = "user/login";
	private final AdminManager adminManager;
	private final ThemeManager themeManager;
	private final StatusManager statusManager;
	private final Messages messages;
	private final ConfigManager configManager;

	@Autowired
	public LoginController(AdminManager adminManager, ThemeManager themeManager, StatusManager statusManager,
			Messages messages, ConfigManager configManager) {
		this.adminManager = adminManager;
		this.themeManager = themeManager;
		this.statusManager = statusManager;
		this.messages = messages;
		this.configManager = configManager;
	}

	@RequestMapping(method = { RequestMethod.GET }, value = { "/login.html" })
	public String loginHandler(ModelMap model) {
		this.configManager.setUserLocale(LocaleContextHolder.getLocale());
		if (UserAccount.getCurrent() != null) {
			return "redirect:home.html";
		} else {
			Status status = this.statusManager.getStatus();
			VaricentContext.initialize(this.configManager.getHelpEmail(), this.themeManager.getTheme());

			try {
				status.validateConfig();
				if (this.configManager.isPasswordResetEnabled()) {
					model.addAttribute("passwordReset", true);
				}
			} catch (ModelVersionException var4) {
				model.addAttribute("warning", this.messages.getMessage(Messages.Key.LOGIN_OLD_DATABASE_VERSION, 1133,
						status.getDatabaseVersion()));
			} catch (UnicodeConfigException var5) {
				model.addAttribute("warning", this.messages.getMessage(Messages.Key.LOGIN_INVALID_UNICODE_CONFIG));
			}

			if (AuthMethod.isLdap()) {
				model.addAttribute("ldapAuth", true);
			}

			return "user/login";
		}
	}
}
