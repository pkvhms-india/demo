package com.varicent.security.oraclecrm;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;

public class CrmOnDemandAuthenticationProvider implements AuthenticationProvider {
	private UserMapper userMapper;

	@Override
	public Authentication authenticate(Authentication authentication) throws AuthenticationException {
		CrmOnDemandAuthenticationToken token = (CrmOnDemandAuthenticationToken) authentication;
		String email = (String) token.getCredentials();
		UserDetails principal = this.userMapper.loadUserDetails(authentication);
		return new UsernamePasswordAuthenticationToken(principal, email, principal.getAuthorities());
	}

	@Override
	public boolean supports(Class<?> aClass) {
		return CrmOnDemandAuthenticationToken.class.isAssignableFrom(aClass);
	}

	public UserMapper getUserMapper() {
		return this.userMapper;
	}

	public void setUserMapper(UserMapper userMapper) {
		this.userMapper = userMapper;
	}
}
