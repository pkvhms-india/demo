package com.varicent.security.web;

import javax.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.support.SessionStatus;
import org.springframework.web.servlet.ModelAndView;

import com.varicent.common.config.service.ConfigManager;
import com.varicent.core.i18n.Messages;
import com.varicent.core.util.Validation;
import com.varicent.security.domain.UserAccount;
import com.varicent.security.service.UserManager;

@Controller
@RequestMapping({ "/passwordHelp.html" })
public class PasswordHelpController {
	private static final String VIEW = "user/passwordHelp";
	private final UserManager userManager;
	private final ConfigManager configManager;

	@Autowired
	public PasswordHelpController(UserManager userManager, ConfigManager configManager) {
		this.userManager = userManager;
		this.configManager = configManager;
	}

	@RequestMapping(method = { RequestMethod.GET })
	public String prepareView() {
		if (UserAccount.getCurrent() != null) {
			return "redirect:home.html";
		} else {
			return !this.isPasswordResetEnabled() ? null : "user/passwordHelp";
		}
	}

	private boolean isPasswordResetEnabled() {
		return this.configManager.isPasswordResetEnabled();
	}

	@RequestMapping(method = { RequestMethod.POST })
	public ModelAndView processSubmit(HttpServletRequest request, @ModelAttribute("command") PasswordHelpCommand cmd,
			BindingResult result, SessionStatus status) {
		if (!this.isPasswordResetEnabled()) {
			return null;
		} else {
			UserAccount user = UserAccount.getCurrent();
			if (user == null || !user.isLdapUser() && !user.isSSOUser()) {
				ModelAndView mav = new ModelAndView("user/passwordHelp");
				if (!this.isValidSubmit(result)) {
					return mav;
				} else if (!Validation.isValidEmail(cmd.getUsername())) {
					result.rejectValue("username", Messages.Key.PASSWORD_INVALID_EMAIL.toString(), "");
					return mav;
				} else {
					StringBuffer url = request.getRequestURL();
					String path = request.getServletPath();
					url.setLength(url.indexOf(path));
					url.append("/passwordReset.html?k=");

					try {
						this.userManager.requestPasswordResetKey(cmd.getUsername(), url.toString());
					} catch (Exception var10) {
					}

					mav.addObject("success", Messages.Key.PASSWORD_RESET_REQUEST_SUCCESS.toString());
					status.setComplete();
					return mav;
				}
			} else {
				return null;
			}
		}
	}

	private boolean isValidSubmit(Errors errors) {
		ValidationUtils.rejectIfEmpty(errors, "username", Messages.Key.USERNAME_EMPTY.toString());
		return !errors.hasErrors();
	}
}
