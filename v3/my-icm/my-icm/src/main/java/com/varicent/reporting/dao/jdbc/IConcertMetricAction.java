package com.varicent.reporting.dao.jdbc;

import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.reporting.domain.Scope;

public interface IConcertMetricAction {
	boolean execute(Scope var1, String var2) throws ReportOverLimitException;
}
