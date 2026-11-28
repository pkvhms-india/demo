/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */

document.observe('dom:loaded', function() {
	$$("#n_subNav li:not(.nav)").each(function(element){element.observe('click', refreshTabs)});
	$$("#n_subNav #leftNav").each(function(element){element.observe('click', tabLeft)});
	$$("#n_subNav #rightNav").each(function(element){element.observe('click', tabRight)});
	refreshTabs();
});

jQuery(window).resize(function(){
	refreshTabs();
});

function refreshTabs() {
	var maxWidth = jQuery("#n_subNav").offsetParent().width();
	var items = jQuery("#n_subNav li:not(.nav)");
	var visibleTabFound = false;
	for (var i = 0; i < items.length; ++i) {
		if (!visibleTabFound && items[i].style.display === "none")
			continue;
			
		visibleTabFound = true;
		items[i].style.display = "";
		items[i].style.display = items[i].offsetLeft + jQuery(items[i]).width() > maxWidth ? "none" : "";
	}
	
	jQuery("#leftNav")[0].style.visibility = items[0].style.display === "none" ? "" : "hidden";
	jQuery("#rightNav")[0].style.visibility = items[items.length - 1].style.display === "none" ? "" : "hidden";	
}

function tabLeft() {
	var items = jQuery("#n_subNav li:not(.nav)");
	for (var i = 0; i < items.length - 1; ++i) {
		if (items[i].style.display === "none" && items[i + 1].style.display !== "none") {
			items[i].style.display = "";
			break;
		}
	}
	refreshTabs();
}

function tabRight() {
	var items = jQuery("#n_subNav li:not(.nav)");
	for (var i = 0; i < items.length; ++i) {
		if (items[i].style.display !== "none") {
			items[i].style.display = "none";
			break;
		}
	}
	refreshTabs();
}