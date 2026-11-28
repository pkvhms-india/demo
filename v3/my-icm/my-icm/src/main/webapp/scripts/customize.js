/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
document.observe('dom:loaded', function() {
	var filter = $('customize_columns');
	var form;
	
	if (filter) {
		filter.hide();
		
		form = $('customize_input');
		
		$('toggler').observe('click', function() { filter.toggle(); });
		$('add').observe('click', function() { form.action = $F('add_action_url'); });
		$('clear').observe('click', function() { form['tableChanged'].value = 'true'; });
	}
});
