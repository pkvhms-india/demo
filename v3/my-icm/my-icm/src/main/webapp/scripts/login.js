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

	jQuery('#globalDiv').width('100%');
	
	var inputUser = $('input[name=j_username]');
	var inputPass = $('input[name=j_password]');

	$(inputUser).focus();

	$(inputUser).focus(function() {

		var isEmpty = $(inputUser).val().length == 0;
		$(inputUser).toggleClass('empty', isEmpty);

	}).blur(function() {

		var isEmpty = $(inputUser).val().length == 0;
		$(inputUser).toggleClass('empty', isEmpty);

	}).keyup(function() {

		var isEmpty = $(inputUser).val().length == 0;
		$(inputUser).toggleClass('empty', isEmpty);

	});

	$(inputPass).focus(function() {

		var isEmpty = $(inputPass).val().length == 0;
		$(inputPass).toggleClass('empty', isEmpty);

	}).blur(function() {

		var isEmpty = $(inputPass).val().length == 0;
		$(inputPass).toggleClass('empty', isEmpty);

	}).keyup(function() {

		var isEmpty = $(inputPass).val().length == 0;
		$(inputPass).toggleClass('empty', isEmpty);

	});
});