/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
jQuery(document).ready(function() {
	if(jQuery('#groupIdSelect').length > 0)
	{
		//if a payee is selected, clear any group selection
		jQuery('#payeeIdSelect').change( function() {
			jQuery('#groupIdSelect').children('[selected]').removeAttr('selected');
			jQuery('#groupIdSelect').children('[value=0]').prop('selected',true);
		});
		
		//if a group is selected, clear any payee selection
		jQuery('#groupIdSelect').change( function() {
			jQuery('#payeeIdSelect').children('[selected]').removeAttr('selected');
			jQuery('#payeeIdSelect').children('[value=""]').prop('selected','selected');
		});
	}
});

function updateStartPeriod(selectedDate, index) {
	var levelVar = jQuery('#level_'+ index.toString()).val();
	var timeIdVar = jQuery('#timeId_'+ index.toString()).val();
	
	jQuery.getJSON("general/periodName.do", { date: selectedDate, timeId: timeIdVar, level: levelVar }, function(periodStartJson) {
		if (periodStartJson.periodStart) {
			jQuery('#startPeriod_' + index.toString()).val(periodStartJson.periodStart);
			jQuery('#startPeriod_' + index.toString()+ '_text').text(periodStartJson.periodStart);
		}
		else {
			jQuery('#startPeriod_' + index.toString()).val("");
			jQuery('#startPeriod_' + index.toString() + '_text').text("");
		}
	});
}

function getInput(id, name, type, value, className){
	if (className)
		return '<input id="' + id + '" name="' + name + '" class="' + className + '" type="' + type +'" value="' +  value + '"/>';
	
	return '<input id="' + id + '" name="' + name + '" type="' + type +'" value="' +  value + '"/>';
}

function getNonbindingDisabledTextInput(value, className){
	if (className)
		return '<input class="' + className + '" type="text" value="' +  value + '" disabled="disabled" />';
	
	return '<input type="text" value="' +  value + '" disabled="disabled" />';
}

function getCheckboxInput(id) {
	return '<input id="' + id + '" type="checkbox" ></input>'
}

function htmlEncode(value) {
	return jQuery('<div/>').text(value).html();
}

function htmlDecode(value) {
	return jQuery('<div/>').html(value).text();
}

function getRowStart(id, className) {
	return '<tr id="' + id + '" class="' + className + '">';
}

function getSpan(id, value, className){
	if(className != null)
	{
		 return '<span id="' + id + '" class="' + className + '">' + value + '</span>' 
	}
	
	return '<span id="' + id + '">' + value + '</span>';
}

function getHiddenInput(value) {
	return '<input type="hidden" value="' + value + '"/>';
}

function setSelectedPage(newPageIndex,oldPageIndex)
{
	if(newPageIndex == oldPageIndex)
		return;

	var oldPageSpan = null;
	if(oldPageIndex != null)
		oldPageSpan = jQuery('#page_' + oldPageIndex.toString());
		
	var newPageSpan = jQuery('#page_' + newPageIndex.toString());
	
	if( newPageSpan.length == 0 )
		return;	
	
	var newLink = newPageSpan.children('a');
	if(newLink != null)
		newLink.unbind('click');
		
	newPageSpan.empty();
	newPageSpan.append(newPageIndex);
	
	if(oldPageSpan != null && oldPageSpan.length > 0)
	{
		oldPageSpan.empty();
		oldPageSpan.append('<a href="#"> ' + oldPageIndex + ' </a>');
		oldPageSpan.children('a').bind("click", {page: oldPageIndex}, function(event){
			changePage(event.data.page);
		});
	}
}