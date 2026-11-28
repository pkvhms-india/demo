package com.varicent.security.web;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpServletResponseWrapper;

public class CleanSessionIDAndCookieFilter implements Filter {
	@Override
	public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
			throws IOException, ServletException {
		if (!(servletRequest instanceof HttpServletRequest)) {
			chain.doFilter(servletRequest, servletResponse);
		} else {
			HttpServletRequest httpRequest = (HttpServletRequest) servletRequest;
			HttpServletResponse httpResponse = (HttpServletResponse) servletResponse;
			HttpServletResponseWrapper wrappedResponse = new HttpServletResponseWrapper(httpResponse) {
				@Override
				public String encodeRedirectUrl(String url) {
					return this.RemoveJSessionID(url);
				}

				@Override
				public String encodeRedirectURL(String url) {
					return this.RemoveJSessionID(url);
				}

				@Override
				public String encodeUrl(String url) {
					return this.RemoveJSessionID(url);
				}

				@Override
				public String encodeURL(String url) {
					return this.RemoveJSessionID(url);
				}

				String RemoveJSessionID(String url) {
					return url;
				}
			};
			chain.doFilter(servletRequest, wrappedResponse);
		}
	}

	@Override
	public void init(FilterConfig config) throws ServletException {
	}

	@Override
	public void destroy() {
	}
}
