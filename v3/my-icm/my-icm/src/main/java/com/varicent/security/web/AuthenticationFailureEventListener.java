package com.varicent.security.web;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import com.varicent.core.i18n.Messages;
import com.varicent.security.service.UserManager;

@Component
public class AuthenticationFailureEventListener implements AuthenticationFailureHandler {
	@Autowired
	private UserManager userManager;
	private String defaultFailureUrl;

	@Override
	public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException e) throws IOException, ServletException {
		boolean locked = this.userManager.reportLoginFailure(e.getAuthentication().getName());
		HttpSession session = request.getSession(false);
		if (!locked && !(e instanceof LockedException)) {
			session.setAttribute("error", Messages.Key.LOGIN_ERROR.toString());
		} else {
			session.setAttribute("error", Messages.Key.LOGIN_LOCKED.toString());
		}

		response.sendRedirect(this.defaultFailureUrl);
	}

	public String getDefaultFailureUrl() {
		return this.defaultFailureUrl;
	}

	public void setDefaultFailureUrl(String defaultFailureUrl) {
		this.defaultFailureUrl = defaultFailureUrl;
	}
}
