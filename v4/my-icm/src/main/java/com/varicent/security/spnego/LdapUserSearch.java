package com.varicent.security.spnego;

import org.springframework.ldap.ConfigurationException;
import org.springframework.ldap.core.DirContextOperations;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.ldap.DefaultSpringSecurityContextSource;
import org.springframework.security.ldap.search.FilterBasedLdapUserSearch;
import org.springframework.util.Assert;

public class LdapUserSearch {
	private final String providerUrl;
	private final String managerDn;
	private final String managerPassword;
	private final String userSearchBase;
	private final String userSearchFilter;
	private final String userKeyAttribute;

	public LdapUserSearch(String providerUrl, String managerDn, String managerPassword, String userSearchBase,
			String userSearchFilter, String userKeyAttribute) {
		Assert.notNull(providerUrl, "providerUrl must not be null");
		Assert.notNull(managerDn, "managerDn must not be null.");
		Assert.notNull(managerPassword, "managerPassword must not be null.");
		Assert.notNull(userSearchBase, "userSearchBase must not be null.");
		Assert.notNull(userSearchFilter, "userSearchFilter must not be null.");
		Assert.notNull(userKeyAttribute, "userKeyAttribute must not be null.");
		this.providerUrl = providerUrl;
		this.managerDn = managerDn;
		this.managerPassword = managerPassword;
		this.userSearchBase = userSearchBase;
		this.userSearchFilter = userSearchFilter;
		this.userKeyAttribute = userKeyAttribute;
	}

	public String mapUserKeyFrom(String userPrincipalName) throws UsernameNotFoundException, ConfigurationException {
		DefaultSpringSecurityContextSource contextSource = new DefaultSpringSecurityContextSource(this.providerUrl);
		contextSource.setUserDn(this.managerDn);
		contextSource.setPassword(this.managerPassword);

		try {
			contextSource.afterPropertiesSet();
		} catch (Exception ex) {
			javax.naming.ConfigurationException cx = new javax.naming.ConfigurationException(
					"LDAP configuration error. " + ex.getMessage());
			throw new ConfigurationException(cx);
		}

		FilterBasedLdapUserSearch userSearch = new FilterBasedLdapUserSearch(this.userSearchBase, this.userSearchFilter,
				contextSource);
		userSearch.setSearchSubtree(true);
		userSearch.setReturningAttributes(new String[] { this.userKeyAttribute });
		DirContextOperations dirContext = null;

		try {
			dirContext = userSearch.searchForUser(userPrincipalName);
		} catch (Exception var6) {
			throw new UsernameNotFoundException("Could not locate user, '" + userPrincipalName + "'.");
		}

		return dirContext.getStringAttribute(this.userKeyAttribute);
	}
}
