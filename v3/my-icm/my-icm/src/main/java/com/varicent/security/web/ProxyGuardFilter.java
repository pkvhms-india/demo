package com.varicent.security.web;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProxyGuardFilter implements Filter {

	private static final Logger LOG = LoggerFactory.getLogger(ProxyGuardFilter.class);

	private List<String> allowedTargets = Collections.emptyList();

	@Override
	public void init(FilterConfig config) throws ServletException {
		String configured = config.getInitParameter("allowedTargets");
		List<String> targets = new ArrayList<>();
		if (configured != null) {
			for (String target : Arrays.asList(configured.split(","))) {
				String trimmed = target.trim();
				if (!trimmed.isEmpty()) {

					targets.add(stripTrailingSlash(trimmed).toLowerCase(Locale.ENGLISH));
				}
			}
		}
		this.allowedTargets = Collections.unmodifiableList(targets);
	}

	@Override
	public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse, FilterChain chain)
			throws IOException, ServletException {
		if (!(servletRequest instanceof HttpServletRequest) || !(servletResponse instanceof HttpServletResponse)) {
			chain.doFilter(servletRequest, servletResponse);
			return;
		}

		HttpServletRequest request = (HttpServletRequest) servletRequest;
		HttpServletResponse response = (HttpServletResponse) servletResponse;

		String target = request.getQueryString();
		if (!isAllowed(target)) {
			LOG.warn("Blocked proxy request to '{}' from {}", target, request.getRemoteAddr());
			response.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}

		try {
			chain.doFilter(request, response);
		} catch (IOException e) {
			fail(response, target, e);
		} catch (ServletException e) {
			fail(response, target, e);
		} catch (RuntimeException e) {
			fail(response, target, e);
		}
	}

	boolean isAllowed(String target) {
		if (target == null || target.trim().isEmpty() || this.allowedTargets.isEmpty()) {
			return false;
		}

		String candidate = target.trim();
		for (int i = 0; i < candidate.length(); i++) {
			char c = candidate.charAt(i);
			if (c < 0x20 || c == 0x7F) {
				return false;
			}
		}

		URL url;
		try {
			url = new URL(candidate);
		} catch (MalformedURLException e) {
			return false;
		}

		String scheme = url.getProtocol().toLowerCase(Locale.ENGLISH);
		if ((!"http".equals(scheme) && !"https".equals(scheme)) || (url.getUserInfo() != null)) {
			return false;
		}

		String normalised = stripTrailingSlash(candidate).toLowerCase(Locale.ENGLISH);
		for (String allowed : this.allowedTargets) {
			if (normalised.equals(allowed)
					|| (normalised.startsWith(allowed) && normalised.charAt(allowed.length()) == '/')) {
				return true;
			}
		}
		return false;
	}

	private static void fail(HttpServletResponse response, String target, Exception e) throws IOException {
		LOG.error("Proxy request to '" + target + "' failed", e);
		if (!response.isCommitted()) {
			response.reset();
			response.sendError(HttpServletResponse.SC_BAD_GATEWAY);
		}
	}

	private static String stripTrailingSlash(String value) {
		return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
	}

	@Override
	public void destroy() {
	}
}
