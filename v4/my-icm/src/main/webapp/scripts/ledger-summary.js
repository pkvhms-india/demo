/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
document.observe('dom:loaded', function() {
	$$('.adjustment_row', '.adjustment_details_row').invoke('hide');
});

document.observe('click', function(e) {
	var activator = e.element();
	
	document.pressed = activator.id;
	
	if (activator.tagName !== 'IMG')
		return;
	
	if (activator.hasClassName('adjustments')) {
		activator.up('tr').adjacent('.adjustment_row').invoke('toggle');
		activator.up('tr').adjacent('.adjustment_details_row').invoke('hide');
	} else if (activator.hasClassName('adjustmentInfo')) {
		activator.up('tr').next('.adjustment_details_row').toggle();
	}
});

function onSubmitForm() {
	var form = document.selector;
	
	// doRetrieveRows only has an affect when manual submit = true
	form.doRetrieveRows.value = false;
	
	if (document.pressed == 'button_export_XLS') {
		form.isXLSXExport.value = false;
		form.action="summary/export.do";
	} else if (document.pressed == 'button_export_XLSX') {
		form.isXLSXExport.value = true;
		form.action="summary/export.do";
	} else if (document.pressed == 'button_apply'){
		form.doRetrieveRows.value = true;
		form.action="summary.html";
	} else { 
		// Default to returning the view
		form.action="summary.html";
	}
}

//Just calling submit() does not seem to trigger form.onsubmit event
function submitForm() {
	onSubmitForm();
	document.selector.submit();	
}