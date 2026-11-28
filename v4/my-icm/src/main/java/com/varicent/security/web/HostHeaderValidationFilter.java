package com.varicent.security.web;

import java.io.IOException;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class HostHeaderValidationFilter implements Filter {

	private static final String[] FORWARD_HEADERS = { "X-Forwarded-Host", "X-Host", "X-HTTP-Host-Override",
			"X-Forwarded-Server" };

	private Set<String> allowedHosts = Collections.emptySet();
	private boolean disabled;

	static final String EXTRA_HOSTS_PROPERTY = "icm.security.allowedHosts";

	@Override
	public void init(FilterConfig config) throws ServletException {
		String configured = config.getInitParameter("allowedHosts");
		if (configured == null || configured.trim().isEmpty() || "*".equals(configured.trim())) {
			this.disabled = true;
			return;
		}
		Set<String> hosts = new LinkedHashSet<>();
		addHosts(hosts, configured);
		addHosts(hosts, System.getProperty(EXTRA_HOSTS_PROPERTY));

		this.allowedHosts = Collections.unmodifiableSet(hosts);
	}

	private static void addHosts(Set<String> hosts, String commaSeparated) {
		if (commaSeparated == null) {
			return;
		}
		for (String host : commaSeparated.split(",")) {
			String trimmed = host.trim().toLowerCase(Locale.ENGLISH);
			if (!trimmed.isEmpty()) {
				hosts.add(trimmed);
			}
		}
	}

	@Override
	public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
			throws IOException, ServletException {
		if (this.disabled || !(servletRequest instanceof HttpServletRequest)) {
			chain.doFilter(servletRequest, servletResponse);
			return;
		}

		HttpServletRequest request = (HttpServletRequest) servletRequest;
		HttpServletResponse response = (HttpServletResponse) servletResponse;

		if (!isAllowed(request.getHeader("Host"))) {
			response.sendError(HttpServletResponse.SC_BAD_REQUEST);
			return;
		}
		for (String header : FORWARD_HEADERS) {
			String value = request.getHeader(header);
			if (value != null && !isAllowed(value)) {
				response.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}
		}

		chain.doFilter(servletRequest, servletResponse);
	}

	private boolean isAllowed(String headerValue) {
		if (headerValue == null) {
			return true;
		}
		String host = headerValue.trim().toLowerCase(Locale.ENGLISH);
		if (host.isEmpty()) {
			return false;
		}

		for (String candidate : host.split(",")) {
			String value = candidate.trim();
			if (value.isEmpty()) {
				return false;
			}
			if (this.allowedHosts.contains(value)) {
				continue;
			}
			int colon = value.lastIndexOf(':');
			if (colon <= 0 || !this.allowedHosts.contains(value.substring(0, colon))) {
				return false;
			}
		}
		return true;
	}

	@Override
	public void destroy() {
	}
}
