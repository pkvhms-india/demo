package com.varicent.security.service;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Random;

import javax.mail.MessagingException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.security.authentication.encoding.PasswordEncoder;
import org.springframework.security.authentication.encoding.ShaPasswordEncoder;
import org.springframework.security.crypto.codec.Base64;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.varicent.common.config.service.ConfigManager;
import com.varicent.core.exceptions.InvalidCurrentPasswordException;
import com.varicent.core.exceptions.InvalidNewPasswordException;
import com.varicent.core.exceptions.PasswordChangeException;
import com.varicent.core.exceptions.PasswordHistoryException;
import com.varicent.core.exceptions.WeakPasswordException;
import com.varicent.core.i18n.Messages;
import com.varicent.core.mail.Mailer;
import com.varicent.core.util.Validation;
import com.varicent.security.dao.UserDao;
import com.varicent.security.domain.UserAccount;

@Service("userManager")
@Transactional(readOnly = true)
public class UserManagerImpl implements UserManager {
	private static final int SALT_LENGTH = 64;
	private final UserDao userDao;
	private final ConfigManager configManager;
	private final Mailer mailer;
	private final Messages messages;

	@Autowired
	public UserManagerImpl(UserDao userDao, PasswordEncoder passwordEncoder, ConfigManager configManager, Mailer mailer,
			Messages messages) {
		this.userDao = userDao;
		this.configManager = configManager;
		this.mailer = mailer;
		this.messages = messages;
	}

	@Override
	@Transactional(readOnly = false)
	public void requestPasswordResetKey(String username, String url) throws MailException, MessagingException {
		if (this.configManager.isPasswordResetEnabled()) {
			String key = this.userDao.requestPasswordResetKey(username);
			if (key != null) {
				String subject = this.messages.getMessage(Messages.Key.EMAIL_PASSWORD_RESET_SUBJECT,
						LocaleContextHolder.getLocale());
				String content = this.messages.getMessage(Messages.Key.EMAIL_PASSWORD_RESET_MESSAGE,
						LocaleContextHolder.getLocale(), url + key);
				this.mailer.send(username, subject, content, this.configManager.isModelUnicode());
			}
		}

	}

	@Override
	@Transactional(readOnly = true)
	public boolean isValidResetKey(String key) {
		return this.configManager.isPasswordResetEnabled() && key != null ? this.userDao.isValidResetKey(key) : false;
	}

	@Override
	@Transactional(readOnly = false)
	public void resetPassword(String key, String newPassword, String confirmPassword) throws PasswordChangeException,
			WeakPasswordException, PasswordHistoryException, InvalidNewPasswordException {
		String payeeID = this.userDao.getPayeeIDFromResetPasswordKey(key);
		PasswordEncoder encoder = this.getEncoder(this.userDao.getEncryptionVersion(payeeID));
		if (!payeeID.isEmpty()) {
			String curPasswordHash = this.userDao.getPassword(payeeID);
			String salt = this.generateSalt();
			if (encoder.isPasswordValid(curPasswordHash, newPassword, salt)) {
				throw new InvalidNewPasswordException();
			}

			String encodedPassword = this.validatePassword(newPassword, confirmPassword, salt, 3);
			if (this.configManager.getWebPasswordHistory() > 0
					&& this.userDao.isPasswordInHistory(payeeID, encodedPassword, encoder)) {
				throw new PasswordHistoryException();
			}

			this.userDao.resetPassword(key, encodedPassword, salt);
		}

	}

	@Override
	@Transactional(readOnly = false)
	public void changePassword(UserAccount user, String password, String newPassword, String confirmPassword)
			throws InvalidCurrentPasswordException, InvalidNewPasswordException, PasswordChangeException,
			WeakPasswordException, PasswordHistoryException {
		String payeeID = user.getPayeeId();
		String curPasswordHash = this.userDao.getPassword(payeeID);
		int encryptionVersion = this.userDao.getEncryptionVersion(payeeID);
		String salt = this.userDao.getSalt(payeeID);
		PasswordEncoder encoder = this.getEncoder(encryptionVersion);
		if (!encoder.isPasswordValid(curPasswordHash, password, salt)) {
			throw new InvalidCurrentPasswordException();
		} else if (encoder.isPasswordValid(curPasswordHash, newPassword, salt)) {
			throw new InvalidNewPasswordException();
		} else {
			String newSalt = this.generateSalt();
			String encodedPassword = this.validatePassword(newPassword, confirmPassword, newSalt, 3);
			if (this.configManager.getWebPasswordHistory() > 0
					&& this.userDao.isPasswordInHistory(user.getPayeeId(), newPassword, encoder)) {
				throw new PasswordHistoryException();
			} else {
				this.userDao.changePassword(user, encodedPassword, newSalt);
			}
		}
	}

	private PasswordEncoder getEncoder(int encyrptionVersion) {
		PasswordEncoder encoder = null;
		switch (encyrptionVersion) {
		case 1:
		case 2:
			encoder = new ShaPasswordEncoder();
			break;
		case 3:
			encoder = new ShaPasswordEncoder(512);
		}

		((ShaPasswordEncoder) encoder).setEncodeHashAsBase64(true);
		return encoder;
	}

	private String validatePassword(String newPassword, String confirmPassword, String salt, int encryptionVersion)
			throws PasswordChangeException, WeakPasswordException {
		PasswordEncoder encoder = this.getEncoder(encryptionVersion);
		String encodedPassword = encoder.encodePassword(newPassword, salt);
		if (!encoder.isPasswordValid(encodedPassword, confirmPassword, salt)) {
			throw new PasswordChangeException();
		} else if (this.configManager.isStrongWebPasswordRequired() && !Validation.isStrongPassword(newPassword)) {
			throw new WeakPasswordException();
		} else {
			return encodedPassword;
		}
	}

	private String generateSalt() {
		Random r = new SecureRandom();
		byte[] salt = new byte[64];
		r.nextBytes(salt);
		return new String(Base64.encode(salt));
	}

	@Override
	@Transactional(readOnly = false)
	public UserAccount loginUser(UserAccount user) {
		return this.userDao.loginUser(user);
	}

	@Override
	@Transactional(readOnly = false)
	public void reportLoginSuccess(UserAccount user) {
		Locale locale = this.configManager.getUserLocale();
		if (locale == null) {
			locale = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getRequest()
					.getLocale();
		}

		LocaleContextHolder.setLocale(locale);
		this.userDao.reportLoginSuccess(user);
	}

	@Override
	@Transactional(readOnly = false)
	public boolean reportLoginFailure(String username) {
		boolean locked = false;
		if (this.configManager.isWebLockoutEnabled()) {
			locked = this.userDao.reportLoginFailure(username);
			if (locked) {
				SimpleMailMessage message = new SimpleMailMessage();
				message.setSubject(this.messages.getMessage(Messages.Key.EMAIL_USER_LOCKED_SUBJECT,
						LocaleContextHolder.getLocale()));
				if (this.configManager.isPasswordResetEnabled()) {
					message.setText(this.messages.getMessage(Messages.Key.EMAIL_USER_LOCKED_RESET_MESSAGE,
							LocaleContextHolder.getLocale(), username));
				} else {
					message.setText(this.messages.getMessage(Messages.Key.EMAIL_USER_LOCKED_DEFAULT_MESSAGE,
							LocaleContextHolder.getLocale(), username));
				}

				try {
					this.mailer.send(message, username);
				} catch (MailException var5) {
				}
			}
		}

		return locked;
	}

	@Override
	public void reportPasswordExpirePromptShown(UserAccount user) {
		this.userDao.reportPasswordExpirePromptShown(user);
	}
}
