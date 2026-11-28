package com.varicent.security.spnego;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.extensions.kerberos.KerberosServiceRequestToken;
import org.springframework.web.filter.GenericFilterBean;

import com.varicent.security.domain.UserAccount;

public class TokenPersistenceFilter extends GenericFilterBean {
	@Override
	public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
			throws IOException, ServletException {
		SecurityContext context = SecurityContextHolder.getContext();
		if (context != null) {
			Authentication authentication = context.getAuthentication();
			if (authentication instanceof KerberosServiceRequestToken) {
				KerberosServiceRequestToken ticket = (KerberosServiceRequestToken) authentication;
				Object principal = ticket.getPrincipal();
				if (principal instanceof UserAccount) {
					UserAccount user = (UserAccount) principal;
					request.setAttribute("xsrfToken", user.getToken());
				}
			}
		}

		chain.doFilter(request, response);
		request.removeAttribute("xsrfToken");
	}
}
