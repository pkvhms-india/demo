package com.varicent.security.sforce;

import java.util.Collection;

import org.springframework.security.authentication.AbstractAuthenticationToken;

public class SforceAuthenticationToken extends AbstractAuthenticationToken {
	private static final long serialVersionUID = 1L;
	private final String email;

	public SforceAuthenticationToken(String email) {
		super((Collection) null);
		this.email = email;
		this.setAuthenticated(false);
	}

	@Override
	public Object getCredentials() {
		return this.email;
	}

	@Override
	public Object getPrincipal() {
		return null;
	}

	@Override
	public void setAuthenticated(boolean isAuthenticated) throws IllegalArgumentException {
		if (isAuthenticated) {
			throw new IllegalArgumentException(
					"Cannot set this token to trusted - use constructor containing GrantedAuthority[]s instead");
		} else {
			super.setAuthenticated(false);
		}
	}
}
