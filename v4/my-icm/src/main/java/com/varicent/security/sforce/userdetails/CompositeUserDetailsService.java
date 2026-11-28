package com.varicent.security.sforce.userdetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;

import org.springframework.dao.DataAccessException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.varicent.security.domain.UserAccount;

public class CompositeUserDetailsService implements UserDetailsService {
	private final UserDetailsService userDetailsService;

	public CompositeUserDetailsService(UserDetailsService userDetailsService) {
		this.userDetailsService = userDetailsService;
	}

	@Override
	public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException, DataAccessException {
		UserAccount userDetails = (UserAccount) this.userDetailsService.loadUserByUsername(username);
		Collection<GrantedAuthority> grantedAuthorities = new ArrayList();

		for (GrantedAuthority auth : userDetails.getAuthorities()) {
			grantedAuthorities.add(auth);
		}

		grantedAuthorities.add(new SimpleGrantedAuthority("ROLE_SSO"));
		UserAccount account = new UserAccount(userDetails.getUsername(), userDetails.getPassword(),
				userDetails.getSalt(), userDetails.getPayee(), userDetails.getLastLogin(),
				userDetails.isAccountNonLocked(), (Date) null, new ArrayList(grantedAuthorities));
		return account;
	}
}
