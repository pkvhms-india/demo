package com.varicent.reporting.domain;

import java.io.IOException;
import java.io.Writer;

public class CustomWriter extends Writer {
	StringBuilder builder = new StringBuilder();

	@Override
	public void close() throws IOException {
	}

	@Override
	public void flush() throws IOException {
	}

	public void Reset() {
		this.builder.setLength(0);
	}

	public int getLength() {
		return this.builder.length();
	}

	@Override
	public String toString() {
		return this.builder.toString();
	}

	@Override
	public void write(char[] cbuf, int off, int len) throws IOException {
		for (int i = 0; i < len; ++i) {
			this.builder.append(cbuf[off + i]);
		}

	}
}
