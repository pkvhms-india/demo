package com.varicent.security.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpSession;

import org.joda.time.DateTime;
import org.joda.time.Days;
import org.joda.time.chrono.ISOChronology;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.ValidationUtils;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.support.SessionStatus;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.view.RedirectView;

import com.varicent.common.config.service.ConfigManager;
import com.varicent.core.exceptions.InvalidCurrentPasswordException;
import com.varicent.core.exceptions.InvalidNewPasswordException;
import com.varicent.core.exceptions.PasswordChangeException;
import com.varicent.core.exceptions.PasswordHistoryException;
import com.varicent.core.exceptions.WeakPasswordException;
import com.varicent.core.i18n.Messages;
import com.varicent.security.domain.UserAccount;
import com.varicent.security.domain.UserRole;
import com.varicent.security.service.UserManager;

@Controller
@RequestMapping({ "/user/password.html" })
public class PasswordController {
	private static final String VIEW = "user/password";
	private final UserManager userManager;
	private final ConfigManager configManager;

	@Autowired
	public PasswordController(UserManager userManager, ConfigManager configManager) {
		this.userManager = userManager;
		this.configManager = configManager;
	}

	public boolean isStrongPasswordRequired() {
		return this.configManager.isStrongWebPasswordRequired();
	}

	@RequestMapping(method = { RequestMethod.GET })
	public ModelAndView prepareView() {
		ModelAndView mav = new ModelAndView("user/password");
		PasswordCommand cmd = new PasswordCommand();
		cmd.setToken(UserAccount.getCurrent().getToken());
		HttpSession currentSession = session();
		String ExpireWarning = "ExpiringWarning";
		Object expireWarning = currentSession.getAttribute("ExpiringWarning");
		if (expireWarning != null) {
			UserAccount user = UserAccount.getCurrent();
			DateTime currentUTCTime = new DateTime(ISOChronology.getInstance());
			DateTime lastChangedUTCTime = new DateTime(user.getLastPassChange());
			Days daysElapsed = Days.daysBetween(lastChangedUTCTime, currentUTCTime);
			int lifespan = this.configManager.getWebPasswordExpireDays();
			int expiresIn = lifespan - daysElapsed.getDays();
			int notifyIn = this.configManager.getWebPasswordExpireFrequency();
			mav.addObject("expiringWarning", true);
			mav.addObject("expiringIn", expiresIn);
			mav.addObject("notifyIn", notifyIn);
			if (lastChangedUTCTime.plusDays(lifespan).compareTo(currentUTCTime.plusDays(notifyIn)) <= 0) {
				mav.addObject("lastWarning", true);
			}

			this.userManager.reportPasswordExpirePromptShown(UserAccount.getCurrent());
		}

		mav.addObject("command", cmd);
		currentSession.setAttribute("strongPasswordRequired", this.isStrongPasswordRequired());
		currentSession.removeAttribute("ExpiringWarning");
		return mav;
	}

	@RequestMapping(method = { RequestMethod.POST })
	public ModelAndView processSubmit(@ModelAttribute("command") PasswordCommand cmd, BindingResult result,
			SessionStatus status) {
		ModelAndView mav = new ModelAndView("user/password");
		if (!this.isValidSubmit(result)) {
			return mav;
		} else {
			UserAccount user = UserAccount.getCurrent();
			if (!user.isLdapUser() && !user.isSSOUser()) {
				if (cmd.getToken() != null && cmd.getToken().equals(UserAccount.getCurrent().getToken())) {
					boolean submitValid = false;

					try {
						this.userManager.changePassword(user, cmd.getOldPassword(), cmd.getNewPassword(),
								cmd.getConfirmPassword());
						mav.addObject("success", Messages.Key.PASSWORD_SUCCESS.toString());
						submitValid = true;
					} catch (InvalidCurrentPasswordException var12) {
						result.reject(Messages.Key.PASSWORD_INVALID_CURRENT.toString());
					} catch (InvalidNewPasswordException var13) {
						result.reject(Messages.Key.PASSWORD_INVALID_NEW.toString());
					} catch (PasswordChangeException var14) {
						result.reject(Messages.Key.PASSWORD_MISMATCH.toString());
					} catch (PasswordHistoryException var15) {
						result.reject(Messages.Key.PASSWORD_HISTORY.toString(),
								new Object[] { this.configManager.getWebPasswordHistory() }, (String) null);
					} catch (WeakPasswordException var16) {
						result.reject(Messages.Key.PASSWORD_WEAK.toString());
					}

					status.setComplete();
					HttpSession currentSession = session();
					String PasswordRedirectUrl = "PasswordRedirectUrl";
					String redirectURL = (String) currentSession.getAttribute("PasswordRedirectUrl");
					if (redirectURL != null && submitValid) {
						this.UpdateUserInfoInCache(user, cmd.getNewPassword());
						String PasswordRedirectParams = "PasswordRedirectParameters";
						Map<String, ?> redirectParams = (Map) currentSession.getAttribute("PasswordRedirectParameters");
						currentSession.removeAttribute("strongPasswordRequired");
						currentSession.removeAttribute("PasswordRedirectUrl");
						currentSession.removeAttribute("PasswordRedirectParameters");
						mav = new ModelAndView(new RedirectView(redirectURL), redirectParams);
						return mav;
					} else {
						return mav;
					}
				} else {
					cmd.setToken(UserAccount.getCurrent().getToken());
					mav.addObject("command", cmd);
					return mav;
				}
			} else {
				result.reject(Messages.Key.PASSWORD_DISABLED.toString());
				return mav;
			}
		}
	}

	public static HttpSession session() {
		ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
		return attr.getRequest().getSession(false);
	}

	private void UpdateUserInfoInCache(UserAccount user, String newPassword) {
		SecurityContext ctx = SecurityContextHolder.getContext();
		Authentication auth = ctx.getAuthentication();
		List<GrantedAuthority> userAuthorities = new ArrayList();

		for (GrantedAuthority role : user.getAuthorities()) {
			if (!role.getAuthority().equals(UserRole.ROLE_PASSWORD_CHANGE.toString())
					&& !role.getAuthority().equals(UserRole.ROLE_PASSWORD_EXPIRING.toString())) {
				userAuthorities.add(role);
			}
		}

		UserAccount newUserAccount = new UserAccount(user.getUsername(), newPassword, user.getSalt(), user.getPayee(),
				user.getLastLogin(), user.isAccountNonLocked(), user.getLastPassChange(), userAuthorities);
		UsernamePasswordAuthenticationToken upat = new UsernamePasswordAuthenticationToken(newUserAccount,
				auth.getCredentials(), userAuthorities);
		upat.setDetails(auth.getDetails());
		ctx.setAuthentication(upat);
	}

	private boolean isValidSubmit(Errors errors) {
		ValidationUtils.rejectIfEmptyOrWhitespace(errors, "oldPassword", Messages.Key.PASSWORD_EMPTY_OLD.toString());
		ValidationUtils.rejectIfEmptyOrWhitespace(errors, "newPassword", Messages.Key.PASSWORD_EMPTY_NEW.toString());
		ValidationUtils.rejectIfEmptyOrWhitespace(errors, "confirmPassword",
				Messages.Key.PASSWORD_EMPTY_CONFIRM.toString());
		return !errors.hasErrors();
	}
}
