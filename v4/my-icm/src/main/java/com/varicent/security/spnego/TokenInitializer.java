package com.varicent.security.spnego;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.extensions.kerberos.KerberosServiceRequestToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import com.varicent.security.domain.UserAccount;

public class TokenInitializer implements AuthenticationSuccessHandler {
	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) throws IOException, ServletException {
		if (authentication instanceof KerberosServiceRequestToken) {
			KerberosServiceRequestToken ticket = (KerberosServiceRequestToken) authentication;
			Object principal = ticket.getPrincipal();
			if (principal instanceof UserAccount) {
				UserAccount user = (UserAccount) principal;
				Object token = request.getAttribute("xsrfToken");
				if (token instanceof String) {
					user.setToken((String) token);
				}
			}
		}

	}
}
