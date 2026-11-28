package com.varicent.reporting.domain;

import com.varicent.common.query.domain.CommonTableExpression;
import com.varicent.common.query.domain.SqlDataSource;

public class PulseReportQueryConfiguration {
	CommonTableExpression querySourceTableExpression;
	SqlDataSource queryDataSource;

	public CommonTableExpression getQuerySourceTableExpression() {
		return this.querySourceTableExpression;
	}

	public void setQuerySourceTableExpression(CommonTableExpression querySourceTableExpression) {
		this.querySourceTableExpression = querySourceTableExpression;
	}

	public SqlDataSource getQueryDataSource() {
		return this.queryDataSource;
	}

	public void setQueryDataSource(SqlDataSource queryDataSource) {
		this.queryDataSource = queryDataSource;
	}

	public boolean requiresCommonTableExpression() {
		return this.querySourceTableExpression != null;
	}

	public PulseReportQueryConfiguration(SqlDataSource queryDataSource) {
		this(queryDataSource, (CommonTableExpression) null);
	}

	public PulseReportQueryConfiguration(SqlDataSource queryDataSource,
			CommonTableExpression querySourceTableExpression) {
		this.querySourceTableExpression = querySourceTableExpression;
		this.queryDataSource = queryDataSource;
	}
}
