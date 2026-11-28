package com.varicent.reporting.domain;

public class AggregateTransformationConfig {
	private static int rowLimit;

	public static boolean limitEnabled() {
		return rowLimit > 0;
	}

	public static int getRowLimit() {
		return rowLimit;
	}

	public AggregateTransformationConfig(String rowLimitValue) {
		try {
			rowLimit = Integer.parseInt(rowLimitValue);
		} catch (Exception var3) {
			rowLimit = 0;
		}

	}
}
