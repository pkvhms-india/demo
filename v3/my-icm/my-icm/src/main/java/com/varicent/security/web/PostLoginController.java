package com.varicent.security.web;

import java.util.List;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.util.WebUtils;

import com.varicent.common.config.service.ConfigManager;
import com.varicent.common.tab.domain.Tab;
import com.varicent.common.tab.domain.TabGroup;
import com.varicent.common.theme.service.ThemeManager;
import com.varicent.core.context.VaricentContext;
import com.varicent.security.domain.UserAccount;
import com.varicent.status.domain.Status;
import com.varicent.status.service.StatusManager;

@Controller
public class PostLoginController {
	private static final String ACTIVE_TAB_ATTRIBUTE = "activeTab";
	private static final String TABS_ATTRIBUTE = "tabs";
	private static final String REDIRECT_PREFIX = "redirect:";
	private static final String DEFAULT_VIEW = "redirect:messages/index.html";
	private final StatusManager statusManager;
	private final ConfigManager configManager;
	private final ThemeManager themeManager;

	@Autowired
	public PostLoginController(StatusManager statusManager, ConfigManager configManager, ThemeManager themeManager) {
		this.statusManager = statusManager;
		this.configManager = configManager;
		this.themeManager = themeManager;
	}

	private String getFirstViewableTabUrl(HttpServletRequest request, List<Tab> tabs) throws Exception {
		if (tabs.isEmpty()) {
			return null;
		} else {
			Tab firstTab = tabs.get(0);
			String url = firstTab.getUrl();
			Tab activeTab = firstTab;
			if (firstTab.isTabGroup()) {
				TabGroup tabGroup = (TabGroup) firstTab;
				if (tabGroup.hasSubTabs()) {
					List<Tab> subTabs = tabGroup.getSubTabs();
					activeTab = subTabs.get(0);
				}

				url = tabGroup.getUrl();
			}

			WebUtils.setSessionAttribute(request, "activeTab", activeTab);
			return url;
		}
	}

	@RequestMapping(method = { RequestMethod.GET }, value = { "/home.html" })
	public String postLoginHandler(HttpServletRequest request, HttpServletResponse response) throws Exception {
		VaricentContext.initialize(this.configManager.getHelpEmail(), this.themeManager.getTheme());
		UserAccount user = UserAccount.getCurrent();
		if (user.isSSOUser()) {
			Status status = this.statusManager.getStatus();
			status.validateConfig();
		}

		List<Tab> tabs = (List) WebUtils.getSessionAttribute(request, "tabs");
		String url = this.getFirstViewableTabUrl(request, tabs);
		return url != null ? "redirect:" + url : "redirect:messages/index.html";
	}
}
