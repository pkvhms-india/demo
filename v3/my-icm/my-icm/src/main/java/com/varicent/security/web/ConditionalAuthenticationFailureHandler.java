package com.varicent.security.web;

import java.io.IOException;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;

import com.varicent.common.config.web.HttpServletRequestResponsePredicate;
import com.varicent.common.config.web.HttpServletRequestResponsePredicateMatcher;

public class ConditionalAuthenticationFailureHandler implements AuthenticationFailureHandler {
	HttpServletRequestResponsePredicateMatcher<AuthenticationFailureHandler> predicateToAuthenticationSuccessHandlerMatcher;

	public ConditionalAuthenticationFailureHandler(
			Map<HttpServletRequestResponsePredicate, AuthenticationFailureHandler> conditionsToHandlers,
			AuthenticationFailureHandler defaultHandler) {
		this.predicateToAuthenticationSuccessHandlerMatcher = new HttpServletRequestResponsePredicateMatcher<>(
				conditionsToHandlers, defaultHandler);
	}

	@Override
	public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException exception) throws IOException, ServletException {
		AuthenticationFailureHandler handler = this.predicateToAuthenticationSuccessHandlerMatcher.match(request,
				response);
		if (handler == null) {
			handler = new SimpleUrlAuthenticationFailureHandler();
		}

		handler.onAuthenticationFailure(request, response, exception);
	}
}
