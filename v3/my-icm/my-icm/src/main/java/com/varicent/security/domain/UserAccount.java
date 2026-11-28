package com.varicent.security.domain;

import java.util.Collection;
import java.util.Date;
import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

import com.varicent.common.context.web.util.AuthorityUtilExt;
import com.varicent.common.payee.domain.Payee;
import com.varicent.core.util.Base64Token;

public class UserAccount extends User {
	private static final long serialVersionUID = 1L;
	private final Payee payee;
	private final Date lastLogin;
	private String token;
	private String salt;
	private Date lastPassChange;

	public static UserAccount getCurrent() {
		Authentication auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth != null) {
			Object principal = auth.getPrincipal();
			if (principal instanceof UserAccount) {
				return (UserAccount) principal;
			}
		}

		return null;
	}

	public UserAccount(String username, String password, String salt, Payee payee, Date lastLogin,
			boolean isAccountNonLocked, Date lastPassChange, Collection<GrantedAuthority> authorities)
			throws IllegalArgumentException {
		super(username, password, true, true, true, isAccountNonLocked, authorities);
		this.payee = new Payee(payee);
		this.lastLogin = lastLogin;
		this.token = Base64Token.encode(UUID.randomUUID());
		this.salt = salt;
		this.lastPassChange = lastPassChange;
	}

	public String getEmail() {
		return this.payee.getEmail();
	}

	public String getName() {
		return this.payee.getName();
	}

	public String getSalt() {
		return this.salt;
	}

	public Payee getPayee() {
		return this.payee;
	}

	public String getToken() {
		return this.token;
	}

	public void setToken(String token) {
		this.token = token;
	}

	public boolean isValidToken(String token) {
		return this.token.equals(token);
	}

	public String getPayeeId() {
		return this.payee.getId();
	}

	public String getPayeeName() {
		return this.payee.getName();
	}

	public String getPayeeString() {
		return this.payee.toString();
	}

	public Date getLastLogin() {
		return this.lastLogin;
	}

	public Date getLastPassChange() {
		return this.lastPassChange;
	}

	public boolean isLdapUser() {
		return AuthorityUtilExt.userHasAuthority("ROLE_LDAP");
	}

	public boolean isLocalUser() {
		return AuthorityUtilExt.userHasAuthority("ROLE_LOCAL");
	}

	public boolean isSSOUser() {
		return AuthorityUtilExt.userHasAuthority("ROLE_SSO");
	}

	public String GetFormattedUserName() {
		return this.payee.GetFormattedName();
	}
}
