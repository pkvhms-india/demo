package com.varicent.security.web;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

public class APIHttp401AuthenticationEntryPoint implements AuthenticationEntryPoint {
	@Autowired
	private APIFilterExceptionResponseSerializer exceptionSerializer;

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
			throws IOException, ServletException {
		this.exceptionSerializer.serializeToJSONResponse(exception, response);
	}
}
