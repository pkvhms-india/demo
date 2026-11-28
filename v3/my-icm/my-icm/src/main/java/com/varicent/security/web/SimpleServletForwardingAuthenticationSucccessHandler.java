package com.varicent.security.web;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

public class SimpleServletForwardingAuthenticationSucccessHandler implements AuthenticationSuccessHandler {
	private String forwardPath;

	public SimpleServletForwardingAuthenticationSucccessHandler(String forwardPath) {
		this.forwardPath = forwardPath;
	}

	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) throws IOException, ServletException {
		request.getRequestDispatcher(this.forwardPath).forward(request, response);
	}

	public String getForwardPath() {
		return this.forwardPath;
	}

	public void setForwardPath(String forwardPath) {
		this.forwardPath = forwardPath;
	}
}
