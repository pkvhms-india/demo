package com.varicent.reporting.service;

import java.util.ArrayList;

import com.varicent.api.ReportSummary;
import com.varicent.api.UserProfile;
import com.varicent.reporting.domain.CompPlanResponse;

public interface PulseManager {
	CompPlanResponse getAllAvailableReportsForPlan(int var1);

	CompPlanResponse getCalendarForPlan(int var1);

	CompPlanResponse getCompPlanReport(int var1, String var2);

	CompPlanResponse getViewablePlans();

	int GetCompPlanIdFromTabId(int var1);

	void PutUserUrl(String var1);

	String GetUserUrl(String var1);

	UserProfile GetUserProfile(String var1);

	ArrayList<ReportSummary> getPlanSummary(int var1);

	void deletePictureUrl();

	boolean isViewablePlan(int var1);
}
