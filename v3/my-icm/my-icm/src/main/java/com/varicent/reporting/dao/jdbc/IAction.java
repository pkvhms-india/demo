package com.varicent.reporting.dao.jdbc;

import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.reporting.domain.Scope;

public interface IAction {
	void execute(Scope var1) throws ReportOverLimitException;
}
