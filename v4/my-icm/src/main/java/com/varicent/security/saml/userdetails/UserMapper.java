package com.varicent.security.saml.userdetails;

import java.util.Arrays;
import java.util.Date;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.saml.SAMLCredential;
import org.springframework.security.saml.userdetails.SAMLUserDetailsService;

import com.varicent.common.payee.dao.PayeeDao;
import com.varicent.common.payee.domain.Payee;
import com.varicent.security.dao.UserDao;
import com.varicent.security.domain.UserAccount;

public class UserMapper implements SAMLUserDetailsService {
	private final PayeeDao payeeDao;
	private final UserDao userDao;

	public UserMapper(PayeeDao payeeDao, UserDao userDao) {
		this.payeeDao = payeeDao;
		this.userDao = userDao;
	}

	@Override
	public UserDetails loadUserBySAML(SAMLCredential credential) throws UsernameNotFoundException {
		String userKey = credential.getNameID().getValue();
		Payee payee = this.payeeDao.getPayeeByKey(userKey);
		if (payee != null && this.userDao.isWebEnabled(payee.getId())) {
			UserAccount user = new UserAccount(userKey, "", (String) null, payee, (Date) null, true, (Date) null,
					Arrays.asList(new SimpleGrantedAuthority("ROLE_USER"), new SimpleGrantedAuthority("ROLE_SSO")));
			return this.userDao.loginUser(user, false);
		} else {
			throw new UsernameNotFoundException(userKey);
		}
	}
}
