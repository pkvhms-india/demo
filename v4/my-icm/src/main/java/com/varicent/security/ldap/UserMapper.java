package com.varicent.security.ldap;

import java.util.Arrays;
import java.util.Collection;
import java.util.Date;

import org.springframework.ldap.core.DirContextOperations;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.ldap.userdetails.LdapUserDetailsMapper;
import org.springframework.util.StringUtils;

import com.varicent.common.payee.dao.PayeeDao;
import com.varicent.common.payee.domain.Payee;
import com.varicent.security.dao.UserDao;
import com.varicent.security.domain.UserAccount;

public class UserMapper extends LdapUserDetailsMapper {
	private final String userKeyAttribute;
	private final PayeeDao payeeDao;
	private final UserDao userDao;

	public UserMapper(String userKeyAttribute, PayeeDao payeeDao, UserDao userDao) {
		this.userKeyAttribute = userKeyAttribute;
		this.payeeDao = payeeDao;
		this.userDao = userDao;
	}

	@Override
	public UserDetails mapUserFromContext(DirContextOperations context, String username,
			Collection<? extends GrantedAuthority> authorities) {
		UserDetails details = super.mapUserFromContext(context, username, authorities);
		String userKey = context.getStringAttribute(this.userKeyAttribute);
		if (!StringUtils.hasLength(userKey)) {
			throw new DisabledException(this.userKeyAttribute);
		} else {
			Payee payee = this.payeeDao.getPayeeByKey(userKey);
			if (payee != null && this.userDao.isWebEnabled(payee.getId())) {
				UserAccount user = new UserAccount(details.getUsername(), "", (String) null, payee, (Date) null,
						details.isAccountNonLocked(), (Date) null, Arrays.asList(
								new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_LDAP")));
				return this.userDao.loginUser(user);
			} else {
				throw new UsernameNotFoundException(userKey);
			}
		}
	}
}
