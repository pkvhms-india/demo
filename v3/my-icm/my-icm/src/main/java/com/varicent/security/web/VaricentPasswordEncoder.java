package com.varicent.security.web;

import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.encoding.PasswordEncoder;
import org.springframework.security.authentication.encoding.ShaPasswordEncoder;

public class VaricentPasswordEncoder implements PasswordEncoder {
	private boolean migrationMode = false;

	public void setMigrationMode(boolean value) {
		this.migrationMode = value;
	}

	public boolean getMigrationMode() {
		return this.migrationMode;
	}

	@Override
	public String encodePassword(String rawpass, Object salt) throws DataAccessException {
		return null;
	}

	@Override
	public boolean isPasswordValid(String currentPasswordHash, String newPassword, Object salt)
			throws DataAccessException {
		boolean valid = false;
		ShaPasswordEncoder sha2Encoder = new ShaPasswordEncoder(512);
		sha2Encoder.setEncodeHashAsBase64(true);
		valid = sha2Encoder.isPasswordValid(currentPasswordHash, newPassword, salt);
		if (this.migrationMode && !valid) {
			ShaPasswordEncoder sha1Encoder = new ShaPasswordEncoder();
			sha1Encoder.setEncodeHashAsBase64(true);
			valid = sha1Encoder.isPasswordValid(currentPasswordHash, newPassword, salt);
		}

		return valid;
	}
}
