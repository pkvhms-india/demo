package com.varicent.security.service;

import javax.mail.MessagingException;

import org.springframework.mail.MailException;

import com.varicent.core.exceptions.InvalidCurrentPasswordException;
import com.varicent.core.exceptions.InvalidNewPasswordException;
import com.varicent.core.exceptions.PasswordChangeException;
import com.varicent.core.exceptions.PasswordHistoryException;
import com.varicent.core.exceptions.WeakPasswordException;
import com.varicent.security.domain.UserAccount;

public interface UserManager {
	void changePassword(UserAccount var1, String var2, String var3, String var4) throws InvalidCurrentPasswordException,
			InvalidNewPasswordException, PasswordChangeException, WeakPasswordException, PasswordHistoryException;

	boolean isValidResetKey(String var1);

	UserAccount loginUser(UserAccount var1);

	void reportLoginSuccess(UserAccount var1);

	boolean reportLoginFailure(String var1);

	void requestPasswordResetKey(String var1, String var2) throws MailException, MessagingException;

	void resetPassword(String var1, String var2, String var3) throws PasswordChangeException, WeakPasswordException,
			PasswordHistoryException, InvalidNewPasswordException;

	void reportPasswordExpirePromptShown(UserAccount var1);
}
