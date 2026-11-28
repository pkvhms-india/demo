package com.varicent.security.web;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

public class ReferrerCheckFilter extends OncePerRequestFilter {

	private static final Set<String> SAFE_METHODS = Collections
			.unmodifiableSet(new LinkedHashSet<>(Arrays.asList("GET", "HEAD", "OPTIONS", "TRACE")));

	private Set<String> protectedGetPaths = Collections
			.unmodifiableSet(new LinkedHashSet<>(Arrays.asList("/logout.html", "/inquiries/download.do",
					"/inquiries/thumbnail.do", "/inquiries/assign.do", "/inquiries/unassign.do")));

	public void setProtectedGetPaths(Set<String> protectedGetPaths) {
		this.protectedGetPaths = Collections.unmodifiableSet(new LinkedHashSet<>(protectedGetPaths));
	}

	@Override
	public void doFilterInternal(HttpServletRequest httpRequest, HttpServletResponse httpResponse, FilterChain chain)
			throws IOException, ServletException {
		if (needsCheck(httpRequest) && !isSameOrigin(httpRequest)) {
			httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN);
			return;
		}
		chain.doFilter(httpRequest, httpResponse);
	}

	private boolean needsCheck(HttpServletRequest request) {
		String method = request.getMethod();
		if ((method == null) || !SAFE_METHODS.contains(method.toUpperCase(Locale.ENGLISH))) {
			return true;
		}
		String path = request.getRequestURI();
		if (path == null) {
			return false;
		}
		String contextPath = request.getContextPath();
		if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
			path = path.substring(contextPath.length());
		}
		return this.protectedGetPaths.contains(path);
	}

	boolean isSameOrigin(HttpServletRequest request) {
		String origin = request.getHeader("Origin");
		if (origin != null && !origin.isEmpty()) {
			return !"null".equalsIgnoreCase(origin.trim()) && matchesServer(request, origin);
		}
		String referrer = request.getHeader("Referer");
		if (referrer == null || referrer.isEmpty()) {
			return false;
		}
		return matchesServer(request, referrer);
	}

	boolean matchesServer(HttpServletRequest request, String candidateUrl) {
		URL url;
		try {
			url = new URL(candidateUrl.trim());
		} catch (MalformedURLException e) {
			return false;
		}

		String host = url.getHost();
		if (host == null || !host.equalsIgnoreCase(request.getServerName())) {
			return false;
		}

		int port = url.getPort() == -1 ? url.getDefaultPort() : url.getPort();
		return port == request.getServerPort();
	}

	@Override
	public void destroy() {
	}
}
