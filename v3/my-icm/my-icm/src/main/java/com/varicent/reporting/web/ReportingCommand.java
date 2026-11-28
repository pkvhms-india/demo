package com.varicent.reporting.web;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.context.i18n.LocaleContextHolder;

import com.varicent.core.text.Format;
import com.varicent.core.util.Entry;
import com.varicent.reporting.dao.jdbc.WildCardOptions;
import com.varicent.security.domain.CSRFCommand;

public class ReportingCommand extends CSRFCommand {
	private int id;
	private boolean reportChanged;
	private boolean canExport = true;
	private boolean canBatchExport = false;
	private int payeePicklistCount = 0;
	private String parameter = "";
	private Set<String> payeeIDUses = new HashSet();
	private List<String> portIDs = new ArrayList();
	private List<Entry<String, String>> payeeIDs = new ArrayList();
	private List<String> chartStreams = new ArrayList(40);
	private List<String> chartFileNames = new ArrayList(40);
	private List<List<Boolean>> colsToHide = new ArrayList();
	private String clientLocale;
	private boolean concertMode = false;
	private String pageLocale;
	private boolean resetSigStatus;
	private WildCardOptions wildCardOptions = null;

	public ReportingCommand() {
		for (int i = 0; i < this.colsToHide.size(); ++i) {
			this.colsToHide.add(new ArrayList());
		}

		this.pageLocale = LocaleContextHolder.getLocale().toString();
		this.clientLocale = Format.getShortDateFormatString().replace("yyyy", "yy");
	}

	public String getClientLocale() {
		return this.clientLocale;
	}

	public void setClientLocale(String clientLocale) {
		this.clientLocale = clientLocale;
	}

	public List<Boolean> getColumnsToHideForGrid(int pos) {
		return this.colsToHide.size() <= pos ? null : (List) this.colsToHide.get(pos);
	}

	public List<List<Boolean>> getColsToHide() {
		return this.colsToHide;
	}

	public void setColsToHide(List<List<Boolean>> cols) {
		this.colsToHide = cols;
	}

	public boolean getCanExport() {
		return this.canExport;
	}

	public boolean getCanBatchExport() {
		return this.canBatchExport;
	}

	public void setChartStreams(List<String> newStream) {
		this.chartStreams = newStream;
	}

	public List<String> getChartStreams() {
		return this.chartStreams;
	}

	public void setChartFileNames(List<String> newStream) {
		this.chartFileNames = newStream;
	}

	public List<String> getChartFileNames() {
		return this.chartFileNames;
	}

	public int getId() {
		return this.id;
	}

	public String getParameter() {
		return this.parameter;
	}

	public int getPayeePicklistCount() {
		return this.payeePicklistCount;
	}

	public boolean getReportChanged() {
		return this.reportChanged;
	}

	public boolean getConcertMode() {
		return this.concertMode;
	}

	public boolean hasId() {
		return this.id > 0;
	}

	public boolean hasReportChanged() {
		return this.reportChanged;
	}

	public boolean getUsesPayeeTable(String source) {
		return this.payeeIDUses.contains(source) || source.equals("Payee_");
	}

	public List<Entry<String, String>> getPicklistPayeeIDs() {
		return this.payeeIDs;
	}

	public boolean referencesPayeeTable(String portID) {
		return this.portIDs.contains(portID);
	}

	public boolean getResetSigStatus() {
		return this.resetSigStatus;
	}

	public void setUsesPayeeTable(String source) {
		this.payeeIDUses.add(source);
	}

	public void setPayeePicklistCount(int count) {
		this.payeePicklistCount = count;
	}

	public void setPayeePicklistParameter(String value) {
		this.parameter = value;
	}

	public void setCanExport(boolean canExport) {
		this.canExport = canExport;
	}

	public void setCanBatchExport(boolean canBatchExport) {
		this.canBatchExport = canBatchExport;
	}

	public void setId(int id) {
		this.id = id;
	}

	public void setConcertMode(boolean concertMode) {
		this.concertMode = concertMode;
	}

	public void setReportChanged(boolean reportChanged) {
		this.reportChanged = reportChanged;
	}

	public void setPayeePicklistIDs(List<Entry<String, String>> payeeIDs) {
		this.payeeIDs = payeeIDs;
	}

	public void addReferencesTable(List<String> portIDs) {
		this.portIDs.addAll(portIDs);
	}

	public void setWildCardOptions(WildCardOptions w) {
		this.wildCardOptions = w;
	}

	public WildCardOptions getWildCardOptions() {
		return this.wildCardOptions;
	}

	public String getPageLocale() {
		return this.pageLocale;
	}

	public void setPageLocale(String locale) {
		this.pageLocale = locale;
	}

	public void setResetSigStatus(boolean reset) {
		this.resetSigStatus = reset;
	}
}
