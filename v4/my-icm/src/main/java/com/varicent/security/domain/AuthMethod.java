package com.varicent.security.domain;

public class AuthMethod {
	private static String AUTH_METHOD_LDAP = "LDAP";
	private static String authMethod;

	public static boolean isLdap() {
		return authMethod != null && authMethod.equalsIgnoreCase(AUTH_METHOD_LDAP);
	}

	public AuthMethod(String method) {
		authMethod = method;
	}
}
