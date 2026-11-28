package com.varicent.security.oraclecrm;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;

import javax.net.ssl.HttpsURLConnection;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.AbstractAuthenticationProcessingFilter;

public class CrmOnDemandEntryPoint extends AbstractAuthenticationProcessingFilter implements AuthenticationEntryPoint {
	private final String authenticationURL;
	private final String authenticationPath = "Services/SSOTokenValidate?odSsoToken=";

	protected CrmOnDemandEntryPoint(String compositeURL, String authenticationURL) {
		super(compositeURL);
		this.authenticationURL = authenticationURL;
	}

	@Override
	public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response)
			throws AuthenticationException {
		String urlString = request.getQueryString();
		String ssoToken = urlString.substring(urlString.indexOf("SSO=", 0) + 4);
		String body = "";

		try {
			URL url = new URL(this.authenticationURL + "Services/SSOTokenValidate?odSsoToken=" + ssoToken);
			URLConnection conn = url.openConnection();
			HttpsURLConnection secureConnection = (HttpsURLConnection) conn;
			if (secureConnection.getResponseCode() != 200) {
				throw new SecurityException();
			}

			BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
			body = reader.readLine();
		} catch (MalformedURLException var10) {
			throw new SecurityException();
		} catch (IOException var11) {
			throw new SecurityException();
		}

		CrmOnDemandAuthenticationToken token = new CrmOnDemandAuthenticationToken(body);
		return this.getAuthenticationManager().authenticate(token);
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
			throws IOException, ServletException {
	}
}
