package com.varicent.reporting.domain;

import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.jdbc.support.rowset.SqlRowSetMetaData;
import org.springframework.util.Assert;

public class JSONTable {
	private String name;
	private List<String> columns;
	private List<List<String>> data;

	public JSONTable(String name) {
		this.name = name;
		this.columns = new ArrayList();
		this.data = new ArrayList();
	}

	public JSONTable(String name, SqlRowSet rowSet) {
		this(name);
		SqlRowSetMetaData metadata = rowSet.getMetaData();
		int i = 1;

		for (int n = metadata.getColumnCount(); i <= n; ++i) {
			String columnName = metadata.getColumnLabel(i);
			if (this.columns.contains(columnName)) {
				this.columns.add(columnName + "_");
			} else {
				this.columns.add(columnName);
			}
		}

		while (rowSet.next()) {
			List<String> curRow = new ArrayList();

			for (int k = 1; k <= this.columns.size(); ++k) {
				curRow.add(rowSet.getString(k));
			}

			this.data.add(curRow);
		}

	}

	public void appendData(SqlRowSet rowSet) {
		SqlRowSetMetaData metadata = rowSet.getMetaData();
		if (this.columns.isEmpty()) {
			int i = 1;

			for (int n = metadata.getColumnCount(); i <= n; ++i) {
				this.columns.add(metadata.getColumnLabel(i));
			}
		}

		Assert.state(this.columns.size() == metadata.getColumnCount());

		while (rowSet.next()) {
			List<String> curRow = new ArrayList();

			for (int i = 1; i <= this.columns.size(); ++i) {
				curRow.add(rowSet.getString(i));
			}

			this.data.add(curRow);
		}

	}

	public String getName() {
		return this.name;
	}

	public List<String> getColumns() {
		return this.columns;
	}

	public List<List<String>> getData() {
		return this.data;
	}

	public void addColumn(String column) {
		this.columns.add(column);
	}
}
