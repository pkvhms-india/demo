package com.varicent.security.web;

import javax.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationListener;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.varicent.security.domain.UserAccount;
import com.varicent.security.service.UserManager;

@Component
public class AuthenticationSuccessEventListener implements ApplicationListener<AuthenticationSuccessEvent> {
	@Autowired
	private UserManager userManager;

	@Override
	public void onApplicationEvent(AuthenticationSuccessEvent event) {
		UserAccount user = (UserAccount) event.getAuthentication().getPrincipal();
		this.userManager.reportLoginSuccess(user);
		HttpSession session = session();
		if (session != null) {
			session.removeAttribute("error");
		}

	}

	public static HttpSession session() {
		ServletRequestAttributes attr = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
		return attr.getRequest().getSession(false);
	}
}
