package com.varicent.security.spnego;

import java.util.Arrays;
import java.util.Date;

import org.springframework.dao.DataAccessException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.varicent.common.payee.dao.PayeeDao;
import com.varicent.common.payee.domain.Payee;
import com.varicent.security.dao.UserDao;
import com.varicent.security.domain.UserAccount;

public class UserMapper implements UserDetailsService {
	private final LdapUserSearch ldapUserSearch;
	private final PayeeDao payeeDao;
	private final UserDao userDao;

	public UserMapper(LdapUserSearch ldapUserSearch, PayeeDao payeeDao, UserDao userDao) {
		this.ldapUserSearch = ldapUserSearch;
		this.payeeDao = payeeDao;
		this.userDao = userDao;
	}

	@Override
	public UserDetails loadUserByUsername(String userPrincipalName)
			throws UsernameNotFoundException, DataAccessException {
		String userKey = this.ldapUserSearch.mapUserKeyFrom(userPrincipalName);
		Payee payee = this.payeeDao.getPayeeByKey(userKey);
		if (payee != null && this.userDao.isWebEnabled(payee.getId())) {
			UserAccount user = new UserAccount(userKey, "", (String) null, payee, (Date) null, true, (Date) null,
					Arrays.asList(new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_SSO")));
			return this.userDao.loginUser(user);
		} else {
			throw new UsernameNotFoundException(userKey);
		}
	}
}
