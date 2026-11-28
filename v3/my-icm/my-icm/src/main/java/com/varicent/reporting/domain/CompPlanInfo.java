package com.varicent.reporting.domain;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class CompPlanInfo {
	private static Map<CompPlanReportType, List<TagType>> reportTagMapping = new HashMap();
	private static Map<String, CompPlanReportType> reportMap;

	public static List<TagType> getTagsForReport(CompPlanReportType report) {
		return reportTagMapping.get(report);
	}

	public static List<TagType> getTagsForDashboard() {
		return Arrays.asList(CompPlanInfo.TagType.values());
	}

	public static CompPlanReportType getReportByName(String reportName) {
		return reportMap.get(reportName);
	}

	static {
		reportMap = new TreeMap(String.CASE_INSENSITIVE_ORDER);
		reportTagMapping.put(CompPlanInfo.CompPlanReportType.TransactionsAndProductionResults,
				Arrays.asList(CompPlanInfo.TagType.CreditedTransactions, CompPlanInfo.TagType.Transactions));
		reportTagMapping.put(CompPlanInfo.CompPlanReportType.CompensationSummary,
				Arrays.asList(CompPlanInfo.TagType.Bonus, CompPlanInfo.TagType.Earnings,
						CompPlanInfo.TagType.Commission, CompPlanInfo.TagType.ManualPayoutAdjustments));
		reportTagMapping.put(CompPlanInfo.CompPlanReportType.PerformanceReport,
				Arrays.asList(CompPlanInfo.TagType.Actuals, CompPlanInfo.TagType.Performance,
						CompPlanInfo.TagType.CreditedTransactions, CompPlanInfo.TagType.QuotaTargets,
						CompPlanInfo.TagType.Transactions));
		reportTagMapping.put(CompPlanInfo.CompPlanReportType.SalesManagerOverview, Arrays
				.asList(CompPlanInfo.TagType.Actuals, CompPlanInfo.TagType.Performance, CompPlanInfo.TagType.Earnings));

		for (CompPlanReportType report : CompPlanInfo.CompPlanReportType.values()) {
			reportMap.put(report.name(), report);
		}

	}

	public static enum TagColumn {
		Undefined, TransactionID, Time, Value, CreditValue, Payee, TransactionType, EarningType, CommissionType,
		BonusType, ActualsType, QuotaType, ClubType, Adjuster, Comment, PerformanceType, Percentage;
	}

	public static enum TagType {
		Transactions, CreditedTransactions, QualifiedTransactions, Earnings, Commission, Bonus, ManualPayoutAdjustments,
		QuotaTargets, Guarantees, Actuals, ClubQualification, Performance;
	}

	public static enum CompPlanReportType {
		TransactionsAndProductionResults, CompensationSummary, PerformanceReport, SalesManagerOverview;
	}
}
