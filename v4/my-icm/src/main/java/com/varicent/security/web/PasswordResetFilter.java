package com.varicent.security.web;

import java.io.IOException;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import com.varicent.security.domain.UserAccount;
import com.varicent.security.domain.UserRole;

public class PasswordResetFilter extends OncePerRequestFilter {
	@Override
	public void doFilterInternal(HttpServletRequest httpRequest, HttpServletResponse httpResponse, FilterChain chain)
			throws IOException, ServletException {
		String requestURL = httpRequest.getRequestURL().toString();
		if (requestURL.indexOf("user/password.htm") <= -1 && requestURL.indexOf("logout.htm") <= -1) {
			if (requestURL.endsWith(".html") || requestURL.endsWith(".do") || requestURL.endsWith(".jsp")) {
				SecurityContext ctx = SecurityContextHolder.getContext();
				Authentication auth = ctx.getAuthentication();
				Object authObject = auth.getPrincipal();
				if (authObject instanceof UserAccount) {
					UserAccount user = (UserAccount) authObject;

					for (GrantedAuthority role : user.getAuthorities()) {
						if (role.getAuthority().equals(UserRole.ROLE_PASSWORD_CHANGE.toString())
								&& !requestURL.endsWith("/theme/logo.do")) {
							httpResponse.sendRedirect(httpResponse
									.encodeRedirectURL(httpRequest.getContextPath() + "/user/password.html"));
							httpRequest.getSession().setAttribute("PasswordRedirectUrl", requestURL);
							httpRequest.getSession().setAttribute("PasswordRedirectParameters",
									httpRequest.getParameterMap());
							return;
						}

						if (role.getAuthority().equals(UserRole.ROLE_PASSWORD_EXPIRING.toString())
								&& !requestURL.endsWith("/theme/logo.do")) {
							httpResponse.sendRedirect(httpResponse
									.encodeRedirectURL(httpRequest.getContextPath() + "/user/password.html"));
							httpRequest.getSession().setAttribute("ExpiringWarning", true);
							return;
						}
					}
				}
			}

			chain.doFilter(httpRequest, httpResponse);
		} else {
			chain.doFilter(httpRequest, httpResponse);
		}
	}

	@Override
	public void destroy() {
	}
}
