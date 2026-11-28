/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
jQuery(window).load(function() {
	var tabsLogoSize = getTabsLogoSize(),
		expandedUtilSize = getExpandedUtilSize();
	
	jQuery(window).resize(function(){
		setUtilitiesPosition(tabsLogoSize, expandedUtilSize);
		expandBodySize();
		
		raiseResizeEvent();
	});
	
	//Subhead min-width so when page shrinks it still show up properly.
	jQuery("#subhead").css("min-width", Math.max(1024, tabsLogoSize + expandedUtilSize));
	
	accomodateTabSize();
	setUtilitiesPosition(tabsLogoSize, expandedUtilSize);
	
	fixStylingForGlobalization();
	
	expandBodySize();
	
	raiseResizeEvent();
	
	fixDatePickerWidth();
});

function raiseResizeEvent(){
	jQuery(window).trigger('windowResized');
}

function expandBodySize(){
	if(getIEVersionNumber() == 7){
		var expandedBy = jQuery(document).width() - jQuery('body').width();
		if (expandedBy <= 2) // prevents infinite loop in IE7
			return;
			
		jQuery('body').width(jQuery(document).width());
	}
}

function getIEVersionNumber() {
	var ieVersion = jQuery("input[name='IEVersion']").first();
	if (ieVersion && ieVersion.length == 1) {
		return ieVersion.value;
	}
	
	var ua = navigator.userAgent;
	var MSIEOffset = ua.indexOf("MSIE ");

	if (MSIEOffset == -1) {
		return 0;
	} else {
		return parseFloat(ua.substring(MSIEOffset + 5, ua.indexOf(";", MSIEOffset)));
	}
}

/* A tiny hack to check if we are running under ICM Admin View Presenter Report environment. */
function IsAdminViewPRMode() {
	var ieVersion = jQuery("input[name='IEVersion']").first();
	return ieVersion && ieVersion.length == 1;
}

function getFirefoxVersionNumber() {
	if (/Firefox[\/\s](\d+\.\d+)/.test(navigator.userAgent)) {
		return new Number(RegExp.$1);
	}
	return 0;
}

function fixStylingForGlobalization() {
	jQuery('.btnPaging#btnPrev, .btnPaging.btnPrev').each(function() {
		var thisPaging = jQuery(this),
			nextBtn = thisPaging.siblings('#btnNext');
		
		thisPaging.css('width', 'auto');
		
		if (thisPaging.width() > 78) thisPaging.css('left', -(thisPaging.width() - 78) + "px");
		
		if (nextBtn != null && nextBtn.width() < thisPaging.width()) nextBtn.width(thisPaging.width());
	});

	jQuery('.approve_button').each(function() {
		var button = jQuery(this);
		
		button.css('width', 'auto');
		
		if (button.width() > 73){
			var shift = button.width() - 73;
			
			button.css({ 'left': -shift + "px", 'padding-left': 15 + shift + "px" });
		}
	});
}

function getExpandedUtilSize() {
	var expandedUtilSize = 0,
		children = jQuery("#masthead #nav > div");
	
	// 60 = Left and right padding
	if (children.length > 2) expandedUtilSize = children.last().width() + 60;
	
	return expandedUtilSize;
}

function getTabsLogoSize(){
	var tabsLogoSize = 45;
	
		children = jQuery("#masthead #nav > div");
		
	tabsLogoSize += children.first().width();
	tabsLogoSize += children.eq(1).width();
	
	return tabsLogoSize;
}

jQuery(window).resize(function(){
	accomodateTabSize();
});

function accomodateTabSize(){
	var subHead = jQuery('#subhead'),
		mastHead = jQuery('#masthead'),
		subNav = jQuery('#n_subNavContainer'),
		msgs = jQuery('#message_center'),
		reportingContent = jQuery('#reporting_content'),
		width;
	
	width = Math.max(jQuery('#globalDiv').width(), jQuery(window).width(), msgs.outerWidth(true));

	if (width > subNav.width()) subHead.width(width);
	
	if (subNav.width() > subHead.width()) subHead.width(subNav.width() + 45);
	
	if(reportingContent.width() > subHead.width()) subHead.width(reportingContent.width() + 64);
	
	mastHead.width(subHead.width());
}

function setUtilitiesPosition(tabsLogoSize, expandedUtilSize) {
	var utils = document.getElementById("utilities"),
		windowWidth = jQuery(window).width(),
		subheadWidth = jQuery('#subhead').outerWidth(true),
		minWidth = 1024;

	if (utils) {
		if (subheadWidth != undefined) {
			utils.style.left = (subheadWidth - expandedUtilSize) + "px";
		} else if (windowWidth > Math.max(minWidth, expandedUtilSize + tabsLogoSize)) {
			utils.style.left = "auto";
		} else if (expandedUtilSize + tabsLogoSize > minWidth && expandedUtilSize + tabsLogoSize >= windowWidth) {
			utils.style.left = tabsLogoSize + "px";
		} else {
			utils.style.left = (minWidth - expandedUtilSize) + "px";
		}
	}
}

function fixDatePickerWidth(){
	if(getIEVersionNumber() != 7)
		return;
	
	jQuery('input.datepickerInput').each(function(){
		var input = jQuery(this);
		
		input.focus(function(){
			var div = input.data('datepicker').dpDiv;
			
			var dpWidth = jQuery(document).data('dpWidth');
			if(dpWidth == null) {
				dpWidth = 0;
				
				div.find('th span').each(function(){
					dpWidth += jQuery(this).width();
				});
				dpWidth += 100;
				
				jQuery(document).data('dpWidth', dpWidth);
			}
			
			var jDocument = jQuery(document);
			var inputPos = input.offset();
			
			var x = inputPos.left;
			if(x + dpWidth > jDocument.width())
				x = jDocument.width() - dpWidth;
				
			var y = inputPos.top + input.height();
			var divHeight = div.height();
			
			if(y + divHeight > jDocument.height())
				y = inputPos.top - divHeight;
			
			x = Math.max(0, x);
			y = Math.max(0, y);
				
			div.width(dpWidth);
			div.offset({top: y, left: x});
		});
	});
}