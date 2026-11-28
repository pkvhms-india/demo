/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */

jQuery(document).ready(function($) {

	$(".status_dropdown_main").mouseup(function() {
		return false;
	});
	
	$('.status_dropdown_closed').click(function(e) {
		var menu_item = $(e.target).parent();
		var toOpen = $(menu_item).children('.status_dropdown_open');
		toOpen.show();
		toOpen.css('display', 'inline-block');		
		
		$(menu_item).children('.status_dropdown_closed').hide();
	});

	$(document).mouseup(function(e) {
		$('.status_dropdown_open').hide();
		$('.status_dropdown_closed').show();
	});
});