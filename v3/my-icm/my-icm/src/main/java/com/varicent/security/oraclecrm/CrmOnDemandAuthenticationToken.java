package com.varicent.security.oraclecrm;

import java.util.Collection;

import org.springframework.security.authentication.AbstractAuthenticationToken;

public class CrmOnDemandAuthenticationToken extends AbstractAuthenticationToken {
	private static final long serialVersionUID = 1L;
	private final String id;

	public CrmOnDemandAuthenticationToken(String id) {
		super((Collection) null);
		this.id = id;
		this.setAuthenticated(false);
	}

	@Override
	public Object getCredentials() {
		return this.id;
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
