package com.varicent.security.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.support.SessionStatus;
import org.springframework.web.servlet.ModelAndView;

import com.varicent.common.config.service.ConfigManager;
import com.varicent.core.exceptions.InvalidNewPasswordException;
import com.varicent.core.exceptions.PasswordChangeException;
import com.varicent.core.exceptions.PasswordHistoryException;
import com.varicent.core.exceptions.WeakPasswordException;
import com.varicent.core.i18n.Messages;
import com.varicent.security.domain.UserAccount;
import com.varicent.security.service.UserManager;

@Controller
@RequestMapping({ "/passwordReset.html" })
public class PasswordResetController {
	private static final String VIEW = "user/passwordReset";
	private final UserManager userManager;
	private final ConfigManager configManager;

	@Autowired
	public PasswordResetController(UserManager userManager, ConfigManager configManager) {
		this.userManager = userManager;
		this.configManager = configManager;
	}

	@RequestMapping(method = { RequestMethod.GET })
	public String prepareView(ModelMap model, @RequestParam(value = "k", required = false) String key) {
		if (UserAccount.getCurrent() != null) {
			return "redirect:home.html";
		} else {
			if (key != null && this.userManager.isValidResetKey(key)) {
				model.addAttribute("validKey", true);
			}

			return "user/passwordReset";
		}
	}

	@ModelAttribute("strongPasswordRequired")
	public boolean isStrongPasswordRequired() {
		return this.configManager.isStrongWebPasswordRequired();
	}

	@RequestMapping(method = { RequestMethod.POST })
	public ModelAndView processSubmit(@RequestParam("k") String key,
			@ModelAttribute("command") PasswordResetCommand cmd, BindingResult result, SessionStatus status) {
		ModelAndView mav = new ModelAndView("user/passwordReset");
		if (!this.userManager.isValidResetKey(key)) {
			return mav;
		} else {
			mav.addObject("validKey", true);
			if (!this.isValidSubmit(result)) {
				return mav;
			} else {
				try {
					this.userManager.resetPassword(key, cmd.getNewPassword(), cmd.getConfirmPassword());
					mav.addObject("success", Messages.Key.PASSWORD_SUCCESS.toString());
				} catch (PasswordChangeException var7) {
					result.reject(Messages.Key.PASSWORD_MISMATCH.toString());
				} catch (WeakPasswordException var8) {
					result.reject(Messages.Key.PASSWORD_WEAK.toString());
				} catch (PasswordHistoryException var9) {
					result.reject(Messages.Key.PASSWORD_HISTORY.toString(),
							new Object[] { this.configManager.getWebPasswordHistory() }, (String) null);
				} catch (InvalidNewPasswordException var10) {
					result.reject(Messages.Key.PASSWORD_INVALID_NEW.toString());
				}

				status.setComplete();
				return mav;
			}
		}
	}

	private boolean isValidSubmit(Errors errors) {
		ValidationUtils.rejectIfEmptyOrWhitespace(errors, "newPassword", Messages.Key.PASSWORD_EMPTY_NEW.toString());
		ValidationUtils.rejectIfEmptyOrWhitespace(errors, "confirmPassword",
				Messages.Key.PASSWORD_EMPTY_CONFIRM.toString());
		return !errors.hasErrors();
	}
}
