package com.varicent.reporting.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;

import javax.servlet.http.HttpServletResponse;

import org.codehaus.jackson.JsonParseException;
import org.codehaus.jackson.map.JsonMappingException;
import org.codehaus.jackson.map.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.saml.SAMLAuthenticationProvider;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.varicent.api.APIAuthenticationType;
import com.varicent.api.APIAuthenticationTypeResponse;
import com.varicent.api.APIExceptionResponse;
import com.varicent.api.APIExceptionResponseInfo;
import com.varicent.api.APIExceptionResponseTranslator;
import com.varicent.api.ReportSummary;
import com.varicent.api.UserProfile;
import com.varicent.core.exceptions.ContextInterceptorSessionCreationFailure;
import com.varicent.core.i18n.Messages;
import com.varicent.reporting.domain.exceptions.APIResourceNotFoundException;
import com.varicent.reporting.domain.exceptions.InvalidAPIRequestException;
import com.varicent.reporting.service.PulseManager;
import com.varicent.security.domain.UserAccount;

@RestController
public class PlanRestController {
	@Autowired(required = false)
	private SAMLAuthenticationProvider samlAuthProvider;
	private PulseManager pulseManager;
	private Messages messages;
	private Logger logger = LoggerFactory.getLogger(PlanRestController.class);
	private APIExceptionResponseTranslator exceptionResponseTranslator;

	@Autowired
	public void setPulseManager(PulseManager pulseManager) {
		this.pulseManager = pulseManager;
	}

	@Autowired
	public void setMessages(Messages messages) {
		this.messages = messages;
	}

	@Autowired
	public void setExceptionResponseTranslator(APIExceptionResponseTranslator exceptionResponseTranslator) {
		this.exceptionResponseTranslator = exceptionResponseTranslator;
	}

	@ExceptionHandler
	@ResponseBody
	public Object handleException(Exception exception, HttpServletResponse response) throws IOException {
		if (this.logger.isErrorEnabled()) {
			this.logger.error("An error has occured in the API controller.", exception);
		}

		if (exception instanceof ContextInterceptorSessionCreationFailure) {
			if (this.logger.isWarnEnabled()) {
				this.logger.warn(
						"Detected session creation attempt in ContextInterceptor.postHandle. The use case of ContextInterceptors and @ResponseBody-annotated controller actions is further described in https://jira.spring.io/browse/SPR-9226.Exception response WILL NOT be created. Closing response stream and returning null.");
			}

			response.getOutputStream().close();
			return null;
		} else {
			APIExceptionResponseInfo exceptionResponseInfo = this.exceptionResponseTranslator
					.getExceptionResponseInfo(exception);
			response.setStatus(exceptionResponseInfo.getHttpStatusCode());
			return this.exceptionResponseTranslator
					.getSerializableExceptionResponse(exceptionResponseInfo.getAPIExceptionResponse());
		}
	}

	@RequestMapping({ "/v1/**", "/**" })
	@ResponseStatus(HttpStatus.NOT_FOUND)
	@ResponseBody
	public Object defaultAction() {
		return this.exceptionResponseTranslator.getSerializableExceptionResponse(
				new APIExceptionResponse(this.messages.getMessage(Messages.Key.NOT_FOUND)));
	}

	@RequestMapping(value = { "/v1/plans/{planid}/reports" }, method = { RequestMethod.GET })
	@ResponseBody
	public Map<String, Object> getAllAvailableReports(@PathVariable("planid") String planid) {
		try {
			int planidInt = Integer.parseInt(planid);
			if (!this.pulseManager.isViewablePlan(planidInt)) {
				throw new AccessDeniedException("You do not have sufficient permissions to access this object");
			} else {
				return this.pulseManager.getAllAvailableReportsForPlan(planidInt).getData();
			}
		} catch (NumberFormatException var3) {
			throw new AccessDeniedException("You do not have sufficient permissions to access this object");
		}
	}

	@RequestMapping(value = { "/v1/plans/{planid}/calendar" }, method = { RequestMethod.GET })
	@ResponseBody
	public Map<String, Object> getCalendar(@PathVariable("planid") String planid) {
		try {
			int planidInt = Integer.parseInt(planid);
			if (!this.pulseManager.isViewablePlan(planidInt)) {
				throw new AccessDeniedException("You do not have sufficient permissions to access this object");
			} else {
				return this.pulseManager.getCalendarForPlan(planidInt).getData();
			}
		} catch (NumberFormatException var3) {
			throw new AccessDeniedException("You do not have sufficient permissions to access this object");
		}
	}

	@RequestMapping(value = { "/v1/plans/{planid}/reports/{reportName}" }, method = { RequestMethod.GET })
	@ResponseBody
	public Map<String, Object> getCompPlanReport(@PathVariable("planid") String planid,
			@PathVariable("reportName") String reportName) {
		try {
			int planidInt = Integer.parseInt(planid);
			if (!this.pulseManager.isViewablePlan(planidInt)) {
				throw new AccessDeniedException("You do not have sufficient permissions to access this object");
			} else {
				return this.pulseManager.getCompPlanReport(planidInt, reportName).getData();
			}
		} catch (NumberFormatException var4) {
			throw new AccessDeniedException("You do not have sufficient permissions to access this object");
		}
	}

	@RequestMapping(value = { "/v1/authentication_type" }, method = { RequestMethod.GET })
	@ResponseBody
	public APIAuthenticationTypeResponse getLoginType() {
		APIAuthenticationType authenticationType = this.samlAuthProvider != null ? APIAuthenticationType.SSO
				: APIAuthenticationType.USERNAME_PASSWORD;
		return new APIAuthenticationTypeResponse(authenticationType);
	}

	@RequestMapping(value = { "/v1/plans" }, method = { RequestMethod.GET })
	@ResponseBody
	public Map<String, Object> getPlans() {
		return this.pulseManager.getViewablePlans().getData();
	}

	@RequestMapping(value = { "/v1/me" }, method = { RequestMethod.PUT })
	public void putURL(@RequestBody String data) throws JsonParseException, JsonMappingException, IOException {
		ObjectMapper jsonMapper = new ObjectMapper();

		String url;
		try {
			url = jsonMapper.readTree(data).get("user").get("pictureUrl").asText();
		} catch (Exception ex) {
			this.logger.error("Error parsing input JSON", ex);
			throw new InvalidAPIRequestException("Error parsing input JSON. Please check your request data.", ex);
		}

		this.pulseManager.PutUserUrl(url);
	}

	@RequestMapping(value = { "/v1/me" }, method = { RequestMethod.GET })
	@ResponseBody
	public Map<String, UserProfile> getCurrentUserProfile() throws IOException {
		UserAccount account = UserAccount.getCurrent();
		String payeeId = account.getPayeeId();
		String url = this.pulseManager.GetUserUrl(payeeId);
		String payeeName = account.getPayeeName();
		String email = account.getEmail();
		return Collections.singletonMap("user", new UserProfile(payeeId, payeeName, email, url));
	}

	@RequestMapping(value = { "/v1/users/{payeeid}" }, method = { RequestMethod.GET })
	@ResponseBody
	public Map<String, UserProfile> getUserProfile(@PathVariable("payeeid") String payeeId) {
		UserProfile userProfile = this.pulseManager.GetUserProfile(payeeId);
		if (userProfile == null) {
			throw new APIResourceNotFoundException("Unable to find the specified payee");
		} else {
			return Collections.singletonMap("user", userProfile);
		}
	}

	@RequestMapping(value = { "/v1/plans/{planid}/summary" }, method = { RequestMethod.GET })
	@ResponseBody
	public Map<String, ArrayList<ReportSummary>> getPlanSummary(@PathVariable("planid") int planid) {
		if (!this.pulseManager.isViewablePlan(planid)) {
			throw new AccessDeniedException("You do not have sufficient permissions to access this object");
		} else {
			return Collections.singletonMap("reports", this.pulseManager.getPlanSummary(planid));
		}
	}

	@RequestMapping(value = { "/v1/me" }, method = { RequestMethod.DELETE })
	@ResponseBody
	public void deleteUserPicture() throws IOException {
		this.pulseManager.deletePictureUrl();
	}
}
