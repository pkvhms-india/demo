package com.varicent.reporting.dao.jdbc;

import com.varicent.core.exceptions.ReportOverLimitException;
import com.varicent.reporting.domain.Scope;

public interface ILazyLoadedAction extends IAction {
	void forceExecute(Scope var1) throws ReportOverLimitException;
}
