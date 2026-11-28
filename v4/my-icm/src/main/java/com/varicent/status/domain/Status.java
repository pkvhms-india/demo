package com.varicent.status.domain;

import com.varicent.core.database.Database;
import com.varicent.core.exceptions.ModelVersionException;
import com.varicent.core.exceptions.UnicodeConfigException;

public class Status {
	private final String databaseName;
	private final int databaseVersion;
	private final boolean databaseUnicode;

	public Status(String databaseName, int databaseVersion, boolean databaseUnicode) {
		this.databaseName = databaseName;
		this.databaseVersion = databaseVersion;
		this.databaseUnicode = databaseUnicode;
	}

	public String getApplicationVersion() {
		return "9.0.2.20151223";
	}

	public String getDatabaseName() {
		return this.databaseName;
	}

	public int getDatabaseVersion() {
		return this.databaseVersion;
	}

	public int getExpectedDatabaseVersion() {
		return 1133;
	}

	public boolean isDatabaseUnicode() {
		return this.databaseUnicode;
	}

	public void validateConfig() throws ModelVersionException, UnicodeConfigException {
		if (Database.getSyntax().isSqlServer() && Database.getSyntax().isUnicode() != this.databaseUnicode) {
			throw new UnicodeConfigException();
		} else if (this.databaseVersion < 1133) {
			throw new ModelVersionException();
		}
	}
}
