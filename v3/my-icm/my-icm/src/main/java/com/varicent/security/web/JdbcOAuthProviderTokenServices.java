package com.varicent.security.web;

import java.io.UnsupportedEncodingException;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.ResultSet;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth.provider.token.OAuthProviderTokenImpl;
import org.springframework.security.oauth.provider.token.RandomValueProviderTokenServices;
import org.springframework.util.SerializationUtils;

import com.varicent.common.query.domain.Constraint;
import com.varicent.common.query.domain.CustomConstraint;
import com.varicent.common.query.domain.DeleteDefinition;
import com.varicent.common.query.domain.InsertDefinition;
import com.varicent.common.query.domain.QueryDefinition;
import com.varicent.core.database.Database;
import com.varicent.security.domain.UserAccount;

public class JdbcOAuthProviderTokenServices extends RandomValueProviderTokenServices {
	private Logger logger = LoggerFactory.getLogger(JdbcOAuthProviderTokenServices.class);
	private static final String TOKEN_TABLE_NAME = "OAuthToken";
	private static final String TOKEN_ID_HASH_COLUMN = "TokenIDHash";
	private static final String TOKEN_COLUMN = "Token";
	private static final String PAYEE_ID_COLUMN = "PayeeID";
	private static final String CREATION_DATE_COLUMN = "CreationDate";
	private final JdbcOperations operations;

	@Autowired
	public JdbcOAuthProviderTokenServices(DataSource dataSource) {
		this.operations = Database.getOperations(dataSource);
	}

	@Override
	protected OAuthProviderTokenImpl readToken(String tokenID) {
		if (this.logger.isDebugEnabled()) {
			this.logger.debug("readToken(token='{}')", tokenID);
		}

		OAuthProviderTokenImpl token = null;

		try {
			QueryDefinition query = new QueryDefinition("OAuthToken");
			query.select("OAuthToken", "Token");
			query.newConstraint("OAuthToken", "TokenIDHash", Constraint.Operator.Equals,
					this.convertToMD5HexString(tokenID));
			token = (OAuthProviderTokenImpl) this.operations.queryForObject(query.toSql(),
					new RowMapper<OAuthProviderTokenImpl>() {
						@Override
						public OAuthProviderTokenImpl mapRow(ResultSet rs, int rowNum) throws SQLException {
							return JdbcOAuthProviderTokenServices.this.deserializeToken(rs.getBytes("Token"));
						}
					});
		} catch (EmptyResultDataAccessException var4) {
			if (this.logger.isInfoEnabled()) {
				this.logger.info("Failed to find access token for token " + tokenID);
			}
		} catch (IllegalArgumentException var5) {
			this.logger.warn("Failed to deserialize access token for " + tokenID);
			this.deleteTokenFromStore(tokenID);
		}

		return token;
	}

	private OAuthProviderTokenImpl deserializeToken(byte[] token) {
		return (OAuthProviderTokenImpl) SerializationUtils.deserialize(token);
	}

	private byte[] serializeToken(OAuthProviderTokenImpl token) {
		return SerializationUtils.serialize(token);
	}

	private String convertToMD5HexString(String value) {
		if (value == null) {
			return null;
		} else {
			MessageDigest digest;
			try {
				digest = MessageDigest.getInstance("MD5");
			} catch (NoSuchAlgorithmException var5) {
				throw new IllegalStateException("MD5 algorithm not available.  Fatal (should be in the JDK).");
			}

			try {
				byte[] bytes = digest.digest(value.getBytes("UTF-8"));
				return String.format("%032x", new BigInteger(1, bytes));
			} catch (UnsupportedEncodingException var4) {
				throw new IllegalStateException("UTF-8 encoding not available.  Fatal (should be in the JDK).");
			}
		}
	}

	@Override
	protected void storeToken(String tokenValue, OAuthProviderTokenImpl token) {
		if (this.logger.isDebugEnabled()) {
			this.logger.debug("storeToken(token='{}')", tokenValue);
		}

		if (this.readToken(token.getValue()) != null) {
			this.deleteTokenFromStore(token.getValue());
		}

		UserAccount user = this.getUserAccountFromAuthentication(token.getUserAuthentication());
		if (user == null && token.isAccessToken()) {
			throw new AuthenticationServiceException(String
					.format("Unable to retrieve user account from the supplied OAuth access token: %s", tokenValue));
		} else {
			try {
				InsertDefinition insert = new InsertDefinition("OAuthToken",
						new String[] { "TokenIDHash", "Token", "PayeeID", "CreationDate" });
				insert.addValue(this.convertToMD5HexString(token.getValue()));
				insert.addValue(this.serializeToken(token));
				if (user == null) {
					assert !token.isAccessToken();

					insert.addNullValue();
				} else {
					insert.addValue(user.getPayeeId());
				}

				insert.addSystemDateTime();
				this.operations.execute(Database.getInsertBuilder().toSql(insert));
			} catch (RuntimeException ex) {
				this.logger.warn("Unable to store token", ex);
				throw ex;
			}
		}
	}

	private UserAccount getUserAccountFromAuthentication(Authentication authentication) {
		if (authentication != null) {
			Object principal = authentication.getPrincipal();
			if (principal instanceof UserAccount) {
				return (UserAccount) principal;
			}
		}

		return null;
	}

	private void deleteTokenFromStore(String tokenID) {
		DeleteDefinition delete = new DeleteDefinition("OAuthToken");
		delete.newConstraint("OAuthToken", "TokenIDHash", Constraint.Operator.Equals,
				this.convertToMD5HexString(tokenID));
		this.operations.execute(Database.getDeleteBuilder().toSql(delete));
	}

	@Override
	protected OAuthProviderTokenImpl removeToken(String tokenID) {
		OAuthProviderTokenImpl token = this.readToken(tokenID);
		this.deleteTokenFromStore(tokenID);
		return token;
	}

	public void removeExpiredTokens() {
		DeleteDefinition delete = new DeleteDefinition("OAuthToken");
		String creationDateConstraintSql = String.format("DATEDIFF(s, [%s].[%s], GETDATE()) >= %d", "OAuthToken",
				"CreationDate", this.getAccessTokenValiditySeconds());
		delete.newCustomConstraint(new CustomConstraint(creationDateConstraintSql));
		this.operations.execute(Database.getDeleteBuilder().toSql(delete));
	}
}
