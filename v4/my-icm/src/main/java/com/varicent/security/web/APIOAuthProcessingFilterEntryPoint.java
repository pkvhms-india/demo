package com.varicent.security.web;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth.provider.OAuthProcessingFilterEntryPoint;

public class APIOAuthProcessingFilterEntryPoint extends OAuthProcessingFilterEntryPoint {
	@Autowired
	private APIFilterExceptionResponseSerializer exceptionSerializer;
	private static Logger logger = LoggerFactory.getLogger(OAuthProcessingFilterEntryPoint.class);

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException, ServletException {
		if (logger.isDebugEnabled()) {
			logger.debug("An authentication exception has occured", authException);
		}

		this.exceptionSerializer.serializeToJSONResponse(authException, response);
	}
}
