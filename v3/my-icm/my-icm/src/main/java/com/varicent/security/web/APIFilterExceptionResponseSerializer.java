package com.varicent.security.web;

import java.io.IOException;

import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletResponse;

import org.codehaus.jackson.map.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.varicent.api.APIExceptionResponseInfo;
import com.varicent.api.APIExceptionResponseTranslator;

@Component
public class APIFilterExceptionResponseSerializer {
	@Autowired
	private APIExceptionResponseTranslator exceptionResponseTranslator;

	void serializeToJSONResponse(Object data, ServletResponse response) throws IOException {
		response.setContentType("application/json");
		ObjectMapper jsonObjectMapper = new ObjectMapper();
		jsonObjectMapper.writeValue(response.getOutputStream(), data);
	}

	public void serializeToJSONResponse(Exception exception, HttpServletResponse response) throws IOException {
		APIExceptionResponseInfo exceptionResponseInfo = this.exceptionResponseTranslator
				.getExceptionResponseInfo(exception);
		Object serializableExceptionResponse = this.exceptionResponseTranslator
				.getSerializableExceptionResponse(exceptionResponseInfo.getAPIExceptionResponse());
		int statusCode = exceptionResponseInfo.getHttpStatusCode();
		response.setStatus(statusCode);
		this.serializeToJSONResponse(serializableExceptionResponse, response);
	}
}
