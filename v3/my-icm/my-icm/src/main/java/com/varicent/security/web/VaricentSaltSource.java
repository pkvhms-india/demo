package com.varicent.security.web;

import org.springframework.security.authentication.dao.SaltSource;
import org.springframework.security.core.userdetails.UserDetails;

import com.varicent.security.domain.UserAccount;

public class VaricentSaltSource implements SaltSource {
	@Override
	public Object getSalt(UserDetails paramUserDetails) {
		if (paramUserDetails instanceof UserAccount) {
			UserAccount userAccount = (UserAccount) paramUserDetails;
			if (userAccount != null) {
				return userAccount.getSalt();
			}
		}

		return null;
	}
}
