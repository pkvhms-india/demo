/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
var Select = {
	add: function(select, option) {
		select.appendChild(new Element('option', { value: option }).update(option));
	},
	
	clear: function(select) { 
		select.childElements().each(function(child) { select.removeChild(child); });
	},
	
	selected: function(select) {
		return select.childElements().findAll(function(child) { return child.selected; }).pluck('value');
	}
};

// canSubmit needed for doFormSubmit in forms.js. 
var canSubmit = false;

document.observe('dom:loaded', function() {
	var form = $('webform_input');
	
	if (form) {
		canSubmit = true;
		form.onsubmit = doFormSubmit;
		
		var submitBtn = $('button_submit');
		var exportBtnXLS = $('button_export');//we do not add '_XLS' to button_export because the name is being used by custom javascript in the RTI model
		var exportBtnXLSX = $('button_export_XLSX');
		var exportBatchBtnXLS = $('button_export_batch');
		var exportBatchBtnXLSX = $('button_export_batch_XLSX');
		
		if (submitBtn)
			submitBtn.observe('click', function() { form.action = $F('action_url_submit'); });
		
		if (exportBtnXLS)
			exportBtnXLS.observe('click', function() { $('isXLSXExport').value = 'false'; form.action = $F('action_url_export'); });
		
		if (exportBtnXLSX)
			exportBtnXLSX.observe('click', function() { $('isXLSXExport').value = 'true'; form.action = $F('action_url_export'); });
		
		if (exportBatchBtnXLS)
			exportBatchBtnXLS.observe('click', function() { $('isXLSXExport').value = 'false'; form.action = $F('action_url_export_batch'); });
		
		if (exportBatchBtnXLSX)
			exportBatchBtnXLSX.observe('click', function() { $('isXLSXExport').value = 'true'; form.action = $F('action_url_export_batch'); });
	}
});

document.observe('dblclick', function(e) {
	var activator = e.element();
	var cells;
	
	if (activator.tagName !== 'IMG')
		return;
	
	var groupId = activator.up('span').identify();
	
	if (activator.hasClassName('keep')) {
		$$('#' + groupId + ' .keep').each(function(n) { n.previous('input').checked = true; });
	} else if (activator.hasClassName('approve')) {
		$$('#' + groupId + ' .approve').each(function(n) { n.previous('input').checked = true; });
	} else if (activator.hasClassName('reject')) {
		$$('#' + groupId + ' .reject').each(function(n) { n.previous('input').checked = true; });
	}
});
