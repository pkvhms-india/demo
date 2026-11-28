package com.varicent.status.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.varicent.common.config.service.ConfigManager;
import com.varicent.core.database.Database;
import com.varicent.status.domain.Status;

@Service("statusManager")
@Transactional(readOnly = true)
public class StatusManagerImpl implements StatusManager {
	private final ConfigManager configManager;

	@Autowired
	public StatusManagerImpl(ConfigManager configManager) {
		this.configManager = configManager;
	}

	@Override
	public Status getStatus() {
		return new Status(Database.getName(), this.configManager.getModelVersion(),
				this.configManager.isModelUnicode());
	}
}
