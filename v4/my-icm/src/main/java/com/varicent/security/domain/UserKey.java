package com.varicent.security.domain;

public class UserKey {
	private static String column;

	public static String getColumn() {
		return column;
	}

	public UserKey(String keyColumn) {
		column = keyColumn;
	}
}
