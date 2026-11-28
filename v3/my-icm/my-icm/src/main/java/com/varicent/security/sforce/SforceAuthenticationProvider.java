package com.varicent.security.sforce;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

public class SforceAuthenticationProvider implements AuthenticationProvider {
	private final UserDetailsService userDetailsService;

	public SforceAuthenticationProvider(UserDetailsService userDetailsService) {
		this.userDetailsService = userDetailsService;
	}

	@Override
	public Authentication authenticate(Authentication authentication) throws AuthenticationException {
		SforceAuthenticationToken token = (SforceAuthenticationToken) authentication;
		String email = (String) token.getCredentials();
		UserDetails principal = this.userDetailsService.loadUserByUsername(email);
		return new UsernamePasswordAuthenticationToken(principal, email, principal.getAuthorities());
	}

	@Override
	public boolean supports(Class<?> aClass) {
		return SforceAuthenticationToken.class.isAssignableFrom(aClass);
	}
}
