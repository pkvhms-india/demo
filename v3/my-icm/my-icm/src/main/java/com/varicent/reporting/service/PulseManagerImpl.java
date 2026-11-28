package com.varicent.reporting.service;

import java.util.ArrayList;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.varicent.api.ReportSummary;
import com.varicent.api.UserProfile;
import com.varicent.reporting.dao.PulseDao;
import com.varicent.reporting.domain.CompPlanResponse;

@Service("pulseManager")
@Transactional(readOnly = true)
public class PulseManagerImpl implements PulseManager {
	private final PulseDao pulseDao;

	@Autowired
	public PulseManagerImpl(PulseDao pulseDao) {
		this.pulseDao = pulseDao;
	}

	@Override
	public CompPlanResponse getAllAvailableReportsForPlan(int planid) {
		return this.pulseDao.getAllAvailableReportsForPlan(planid);
	}

	@Override
	public CompPlanResponse getCalendarForPlan(int planid) {
		return this.pulseDao.getCalendarForPlan(planid);
	}

	@Override
	public CompPlanResponse getCompPlanReport(int planid, String reportName) {
		return this.pulseDao.getCompPlanReport(planid, reportName);
	}

	@Override
	public CompPlanResponse getViewablePlans() {
		return this.pulseDao.getViewablePlans();
	}

	@Override
	public int GetCompPlanIdFromTabId(int id) {
		return this.pulseDao.GetCompPlanIdFromTabId(id);
	}

	@Override
	public void PutUserUrl(String url) {
		this.pulseDao.PutUserUrl(url);
	}

	@Override
	public String GetUserUrl(String payeeId) {
		return this.pulseDao.GetUserUrl(payeeId);
	}

	@Override
	public UserProfile GetUserProfile(String payeeId) {
		return this.pulseDao.GetUserProfile(payeeId);
	}

	@Override
	public ArrayList<ReportSummary> getPlanSummary(int planId) {
		return this.pulseDao.getPlanSummary(planId);
	}

	@Override
	public void deletePictureUrl() {
		this.pulseDao.deletePictureUrl();
	}

	@Override
	public boolean isViewablePlan(int planid) {
		return this.pulseDao.isViewablePlan(planid);
	}
}
