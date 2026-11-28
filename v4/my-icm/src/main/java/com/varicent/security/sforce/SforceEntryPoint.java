package com.varicent.security.sforce;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.rmi.RemoteException;
import java.util.Enumeration;

import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.authentication.AbstractAuthenticationProcessingFilter;

import com.sforce.soap.partner.GetUserInfoResult;
import com.sforce.soap.partner.SessionHeader;
import com.sforce.soap.partner.SforceServiceLocator;
import com.sforce.soap.partner.SoapBindingStub;
import com.sforce.soap.partner.fault.ApiFault;
import com.sforce.soap.partner.fault.UnexpectedErrorFault;
import com.varicent.security.sforce.exceptions.SforceRequestProcessingException;

public class SforceEntryPoint extends AbstractAuthenticationProcessingFilter implements AuthenticationEntryPoint {
	private static final SforceServiceLocator ServiceLocator = new SforceServiceLocator();
	private static final String SalesforceNamespace;

	protected SforceEntryPoint(String sforceCompositeUrl) {
		super(sforceCompositeUrl);
	}

	public void commence(ServletRequest request, ServletResponse response, AuthenticationException exception)
			throws IOException, ServletException {
	}

	@Override
	public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response)
			throws AuthenticationException, IOException, ServletException {
		HttpSession session = request.getSession(false);
		if (session != null) {
			Enumeration<String> attrNames = session.getAttributeNames();

			while (attrNames.hasMoreElements()) {
				String attr = attrNames.nextElement();
				if (!attr.equals("SPRING_SECURITY_CONTEXT")) {
					session.removeAttribute(attr);
				}
			}
		}

		if (request.getRequestURI().endsWith(this.getFilterProcessesUrl())) {
			response.addHeader("P3P", "CP=\"IDC DSP COR ADM DEVi TAIi PSA PSD IVAi IVDi CONi HIS OUR IND CNT\"");
		}

		String sessionId = request.getParameter("SessionId");
		String serverUrl = request.getParameter("ServerURL");

		try {
			if (sessionId != null && sessionId.length() != 0) {
				if (serverUrl != null && serverUrl.length() != 0) {
					URL uri = new URL(serverUrl);
					String protocol = uri.getProtocol();
					if (protocol != null && "https".equalsIgnoreCase(protocol)) {
						String host = uri.getHost();
						String expectedDomain = "salesforce.com";
						if (host != null && uri.getHost().endsWith(expectedDomain)) {
							String query = uri.getQuery();
							if (query != null && query.length() > 0) {
								throw new SforceRequestProcessingException(
										"API Server URL should contain no query: " + query);
							} else {
								SessionHeader sh = new SessionHeader();
								sh.setSessionId(sessionId);
								SoapBindingStub binding = new SoapBindingStub();
								binding._setProperty("javax.xml.rpc.service.endpoint.address", uri.toString());
								binding.setHeader(SalesforceNamespace, "SessionHeader", sh);
								GetUserInfoResult userInfoResult = binding.getUserInfo();
								AbstractAuthenticationToken token = new SforceAuthenticationToken(
										userInfoResult.getUserEmail());
								return this.getAuthenticationManager().authenticate(token);
							}
						} else {
							throw new SforceRequestProcessingException(
									"API Server URL host domain restricted: " + host);
						}
					} else {
						throw new SforceRequestProcessingException("API Server URL Protocol not accepted: " + protocol);
					}
				} else {
					throw new SforceRequestProcessingException("ServerURL is missing or blank.");
				}
			} else {
				throw new SforceRequestProcessingException("SessionId is missing or blank.");
			}
		} catch (UnexpectedErrorFault e) {
			throw new SforceRequestProcessingException("Unable to connect to the API.\n\n" + e.getExceptionMessage());
		} catch (ApiFault e) {
			if (e.getExceptionCode().equals("API_DISABLED_FOR_ORG")) {
				throw new SforceRequestProcessingException(
						"This edition of salesforce.com does not provide API access.\nThe API is a standard feature of Enterprise and Unlimited Editions.\nCertify your application to gain API access to Professional Edition as well.\n\n"
								+ e.getExceptionMessage());
			} else {
				throw new SforceRequestProcessingException("An unknown error has occured." + e.getExceptionMessage());
			}
		} catch (RemoteException e) {
			throw new SforceRequestProcessingException("Unable to connect to the API.\n\n" + e.getMessage());
		} catch (MalformedURLException e) {
			throw new SforceRequestProcessingException("The Server URL is invalid.\n\n" + e.getMessage());
		}
	}

	@Override
	public void commence(HttpServletRequest arg0, HttpServletResponse arg1, AuthenticationException arg2)
			throws IOException, ServletException {
	}

	static {
		SalesforceNamespace = ServiceLocator.getServiceName().getNamespaceURI();
	}
}
