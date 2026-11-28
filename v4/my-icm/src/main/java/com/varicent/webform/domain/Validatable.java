package com.varicent.webform.domain;

import java.util.Collection;

public interface Validatable {
	void addRules(Collection<? extends InputRule> var1);

	Collection<InputRule> getRules();
}
