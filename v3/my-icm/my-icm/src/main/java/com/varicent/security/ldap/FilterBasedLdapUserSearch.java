package com.varicent.security.ldap;

import javax.naming.directory.SearchControls;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.ldap.core.ContextSource;
import org.springframework.ldap.core.DirContextOperations;
import org.springframework.ldap.core.support.BaseLdapPathContextSource;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.ldap.search.LdapUserSearch;
import org.springframework.util.Assert;

public class FilterBasedLdapUserSearch implements LdapUserSearch {
	private static final Logger logger = LoggerFactory.getLogger(FilterBasedLdapUserSearch.class);
	private ContextSource contextSource;
	private SearchControls searchControls = new SearchControls();
	private String searchBase = "";
	private String searchFilter;

	public FilterBasedLdapUserSearch(String searchBase, String searchFilter, BaseLdapPathContextSource contextSource) {
		Assert.notNull(contextSource, "contextSource must not be null");
		Assert.notNull(searchFilter, "searchFilter must not be null.");
		Assert.notNull(searchBase, "searchBase must not be null (an empty string is acceptable).");
		this.searchFilter = searchFilter;
		this.contextSource = contextSource;
		this.searchBase = searchBase;
		this.setSearchSubtree(true);
		if (searchBase.length() == 0) {
			logger.info(
					"SearchBase not set. Searches will be performed from the root: " + contextSource.getBaseLdapPath());
		}

	}

	@Override
	public DirContextOperations searchForUser(String username) {
		if (logger.isDebugEnabled()) {
			logger.debug("Searching for user '" + username + "', with user search " + this);
		}

		SpringSecurityLdapTemplate template = new SpringSecurityLdapTemplate(this.contextSource);
		template.setSearchControls(this.searchControls);

		try {
			return template.searchForSingleEntry(this.searchBase, this.searchFilter, new String[] { username });
		} catch (IncorrectResultSizeDataAccessException notFound) {
			if (notFound.getActualSize() == 0) {
				throw new UsernameNotFoundException("User " + username + " not found in directory.", username);
			} else {
				throw notFound;
			}
		}
	}

	public void setDerefLinkFlag(boolean deref) {
		this.searchControls.setDerefLinkFlag(deref);
	}

	public void setSearchSubtree(boolean searchSubtree) {
		this.searchControls.setSearchScope(searchSubtree ? 2 : 1);
	}

	public void setSearchTimeLimit(int searchTimeLimit) {
		this.searchControls.setTimeLimit(searchTimeLimit);
	}

	public void setReturningAttributes(String[] attrs) {
		this.searchControls.setReturningAttributes(attrs);
	}

	@Override
	public String toString() {
		StringBuffer sb = new StringBuffer();
		sb.append("[ searchFilter: '").append(this.searchFilter).append("', ");
		sb.append("searchBase: '").append(this.searchBase).append("'");
		sb.append(", scope: ").append(this.searchControls.getSearchScope() == 2 ? "subtree" : "single-level, ");
		sb.append(", searchTimeLimit: ").append(this.searchControls.getTimeLimit());
		sb.append(", derefLinkFlag: ").append(this.searchControls.getDerefLinkFlag()).append(" ]");
		return sb.toString();
	}
}
