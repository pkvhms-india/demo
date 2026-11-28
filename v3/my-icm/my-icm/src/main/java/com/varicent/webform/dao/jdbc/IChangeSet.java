package com.varicent.webform.dao.jdbc;

import java.util.List;
import java.util.Map;

import com.varicent.core.exceptions.DataSubmitException;
import com.varicent.core.exceptions.GlobalLockException;
import com.varicent.core.exceptions.IllegalValueException;

interface IChangeSet {
	void addSinkChange(String var1, Map<String, String> var2) throws IllegalValueException;

	void addSourceChange(String var1, Map<String, String> var2, List<Object> var3) throws IllegalValueException;

	void commit() throws DataSubmitException, GlobalLockException;
}
