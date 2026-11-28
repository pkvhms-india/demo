package com.varicent.reporting.domain;

public class ReportingConfigProperties {
	private static int rowLimit;
	private static boolean exceptionShowReportInfo;

	public static boolean limitEnabled() {
		return rowLimit > 0;
	}

	public static int getRowLimit() {
		return rowLimit;
	}

	public static boolean getExceptionShowReportInfo() {
		return exceptionShowReportInfo;
	}

	public ReportingConfigProperties(String rowLimitValue, String showReportInfo) {
		try {
			rowLimit = Integer.parseInt(rowLimitValue);
			exceptionShowReportInfo = Boolean.parseBoolean(showReportInfo);
		} catch (Exception var4) {
			rowLimit = 0;
		}

	}
}
