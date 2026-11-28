package com.varicent.security.dao;

import org.springframework.security.authentication.encoding.PasswordEncoder;

import com.varicent.security.domain.UserAccount;

public interface UserDao {
	int MaxEncryptionVersion = 3;

	boolean isWebEnabled(String var1);

	void changePassword(UserAccount var1, String var2, String var3);

	String getPassword(String var1);

	boolean isValidResetKey(String var1);

	UserAccount loginUser(UserAccount var1);

	UserAccount loginUser(UserAccount var1, boolean var2);

	void reportLoginSuccess(UserAccount var1);

	boolean reportLoginFailure(String var1);

	String requestPasswordResetKey(String var1);

	String getPayeeIDFromResetPasswordKey(String var1);

	void resetPassword(String var1, String var2, String var3);

	boolean isPasswordInHistory(String var1, String var2, PasswordEncoder var3);

	int getEncryptionVersion(String var1);

	String getSalt(String var1);

	void reportPasswordExpirePromptShown(UserAccount var1);
}
