/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
jQuery.noConflict();

jQuery(document).ready(function($) {

	$(".logout").click(function(e) {
		e.preventDefault();
		$("ul#dropdown").toggle();
		$(".logout").toggleClass("dropdown-open");
	});

	$("ul#dropdown").mouseup(function() {
		return false;
	});

	$(document).mouseup(function(e) {
		if($(e.target).parent("a.logout").length==0) {
			$(".logout").removeClass("dropdown-open");
			$("ul#dropdown").hide();
		}
	});
	
	var dropdownleft = 10 /* margin b/w dd right border and window right border */ - $("ul#dropdown").width();
	$("ul#dropdown").css("left", dropdownleft);
	
});
