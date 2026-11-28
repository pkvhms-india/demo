/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
var lastLockedPeriods;
var lastActivePeriods;
var maxAllowedPeriods;
var defaultAmounts;
var selectedPage;
var sortingCol;
var desc;

var maxPeriodCount;

jQuery(document).ready(function() {
	var form = jQuery('#filterForm'); 
	form.attr("action", "fixedterm/filter.do");
	
	jQuery("#datepicker").datepicker();
	jQuery("#fixedtermTab").attr("class" , "selected");
	
	jQuery("#applyButton").click(function() {
		apply();
	});
	
	jQuery("#unassignAllButton").click(function() {
		unassignAll();
	});
	
	jQuery('#headerCheckbox').click(function() {
		checkAll();
	});
	
	initializeTable();
	
	var totalPages = jQuery("#totalPagesId").val();
	for (var i = 1; i <= totalPages; i++) {
		jQuery('#page_' + i.toString()).children('a').bind("click", {page: i}, function(event){
			changePage(event.data.page);
		});
	}
	
	jQuery('#checkbox_hideInactivePayees').change(function(){
		var hideInactivePayeeForm = jQuery('#fixedtermForm');
		hideInactivePayeeForm.attr('action', 'fixedterm/hideInactive.do');
		hideInactivePayeeForm.submit();
	});
	
	jQuery('#saveButtonFixedterm').click(function(){
		var fixedtermForm = jQuery('#fixedtermForm');
		fixedtermForm.attr('action', 'fixedterm/save.do');
		jQuery('#saveButtonFixedterm').prop('disabled', 'disabled');
		fixedtermForm.submit();
	});
	
	lastLockedPeriods = new Array();
	lastActivePeriods = new Array();
	maxAllowedPeriods = new Array();
	defaultAmounts = new Array();
	
	jQuery('#fixedtermTable tr').each(function(index) {
		maxAllowedPeriods[index] = new Number(jQuery('#fixedTermMaxAllowedPeriod_' + index.toString()).val()).valueOf();
		lastActivePeriods[index] = new Number(jQuery('#lastActivePeriod_' + index.toString()).val()).valueOf();
		lastLockedPeriods[index] = new Number(jQuery('#lastLockedPeriod_' + index.toString()).val()).valueOf();
		defaultAmounts[index] = jQuery('#defaultAmount_' + index.toString()).val();
	});
	
	selectedPage = jQuery('#pageNumberId').val();
	sortingCol = jQuery('#sortColumnId').val();
	desc = jQuery('#descendingId').val();
	
	jQuery('.sortingLink').each( function(i) {
		jQuery(this).click( function() {
			
			sortingCol = jQuery(this).children('input').val()
			desc = (jQuery(this).hasClass('sortingDesc')) != true;
			
			jQuery('.sortingLink').removeClass('sortingAsc sortingDesc');
			
			changePage(selectedPage);
			
			if( desc )
				jQuery(this).addClass('sortingDesc');
			else
				jQuery(this).addClass('sortingAsc');
		});
	});
	
	// initialize current sorting 
	jQuery('#header' + sortingCol).removeClass('sortingNone');
	if( desc  == "true" )
		jQuery('#header' + sortingCol).addClass('sortingDesc');
	else
		jQuery('#header' + sortingCol).addClass('sortingAsc');
	
	jQuery('#massShorten').click(function() {
		var count = new Number (jQuery('#massEditPeriodCount').text()).valueOf();
		count--;
		jQuery('#massEditPeriodCount').text(count);
	});
	
	jQuery('#massExtend').click(function() {
		var count = new Number (jQuery('#massEditPeriodCount').text()).valueOf();
		count++;
		jQuery('#massEditPeriodCount').text(count);
	});
	
	maxPeriodCount = new Number (jQuery('#maxPeriodCountId').val()).valueOf();
	initializeMassEdit();
});

function initializeTable() {
	jQuery('#fixedtermTable tr').each(function(index) {
		
		if (jQuery('#active_' + index.toString()).val() == "true") {
			
			if (jQuery('#fixedDurationId_' + index.toString()).val() == "false") {
				jQuery('#shorten_' + index.toString()).click(function() {
					shorten(index, true);
				});
				jQuery('#extend_' + index.toString()).click(function() {
					extend(index, true);
				});
			}
			else {
				jQuery('#shorten_' + index.toString()).click(function() {
					alert(jQuery('#cannotRemovePeriodFixedDuration').val());
				});
				jQuery('#extend_' + index.toString()).click(function() {
					alert(jQuery('#cannotAddPeriodFixedDuration').val());
				});
			}
			
			jQuery('#unassign_' + index.toString()).click(function() {
				unassign(index);
			});
			
			if(jQuery('#lockedStartDateId_' + index.toString()).val() == "false") {
				jQuery('#newStartDateFormatted_' + index.toString()).datepicker();
				jQuery('#newStartDateFormatted_' + index.toString()).change(function() {
					updateStartPeriod(jQuery('#newStartDateFormatted_' + index.toString()).val(), index);
				});
			}
			
			jQuery('#fixedterm_' + index.toString()).click(function() { 
				var checked = jQuery('#fixedterm_' + index.toString()).prop('checked');
				
				// uncheck the header checkbox if any checkbox is unchecked.
				if (!checked)
					jQuery('#headerCheckbox').prop('checked', false);
				
			});
		}
		else {
			unassign(index);
		}
	});
}

function initializeMassEdit() {
	var span = jQuery('#massEditPeriods');
	var select = jQuery('#periodIndexSelect');
	if (select)
		select.remove();
	
	var  selectBlock = '<select id="periodIndexSelect">';
	selectBlock = selectBlock + '<option value=""></option>';// empty option
	for (var i = 1; i <= maxPeriodCount; i++) {
		var optionVal = i - 1; 
		selectBlock = selectBlock + '<option value="' + optionVal + '">' + i.toString() + '</option>';
	}
	
	selectBlock = selectBlock + '</select>';
	
	span.append(selectBlock);
}

function checkAll() {
	var checked = jQuery('#headerCheckbox').prop('checked');
	
	jQuery('#fixedtermTable tr').each(function(index) {
		if (jQuery('#active_' + index.toString()).val() == "true" && !jQuery('#fixedterm_' + index.toString()).prop('disabled')) {
			if(checked)
				jQuery('#fixedterm_' + index.toString()).prop('checked', true);
			else
				jQuery('#fixedterm_' + index.toString()).prop('checked', false);
		}
	});
}

function apply() {
	var selectedDate = jQuery('#datepicker').val();
	var massEditAmount = jQuery('#massAmount').val();
	var periodIndex = jQuery('#periodIndexSelect option:selected').val();
	var periodNumber = jQuery('#periodIndexSelect option:selected').text();
	var count = new Number (jQuery('#massEditPeriodCount').text()).valueOf();
	
	jQuery('#fixedtermTable tr').each(function(index) {
		if(jQuery('#fixedterm_' + index.toString()).prop('checked'))
		{
			if (selectedDate && jQuery('#lockedStartDateId_' + index.toString()).val() == "false") {
				updateStartPeriod(selectedDate, index);
				jQuery('#newStartDateFormatted_' + index.toString()).val(selectedDate);
			}
			
			if (count > 0 && jQuery('#fixedDurationId_' + index.toString()).val() == "false") {
				for (var i = 0; i < count; i++) {
					extend(index, false);
				}
			}
			
			if (count < 0 && jQuery('#fixedDurationId_' + index.toString()).val() == "false") {
				for (var i = count; i < 0; i++) {
					shorten(index, false);
				}
			}
			
			//a template with a schedule may have a fixed amount but still have editable amounts.
			if (periodNumber != "" && periodNumber > lastLockedPeriods[index] && 
			    jQuery('#amountSpan_' + index.toString() + '_Period_' + periodIndex.toString()).has('input[disabled]').length == 0 )
				jQuery('#newAmount_' + index.toString() + '_Period_' + periodIndex).val(massEditAmount);
		}
	});
	
	// clear mass edit panel
	jQuery('#massAmount').val("");
	jQuery('#datepicker').val("");
	
	jQuery('#periodIndexSelect').val("");
	
	jQuery('#massEditPeriodCount').text('0'); //reset
}

function unassignAll() {
	jQuery('#fixedtermTable tr').each(function(index) {
		if(jQuery('#fixedterm_' + index.toString()).prop('checked'))
			unassign(index);
	});
}

function unassign(index) {
	jQuery('#row_' + index.toString() + ' input[type="checkbox"]').prop('disabled', 'disabled');
	jQuery('#row_' + index.toString() + ' input[type="text"]').prop('disabled', 'disabled');
	jQuery('#unassigned_' + index.toString()).val(true);
	
	jQuery('#shorten_' + index.toString()).unbind('click');
	jQuery('#extend_' + index.toString()).unbind('click');
	jQuery('#unassign_' + index.toString()).unbind('click');
	
	jQuery('#fixedterm_' + index.toString()).prop('checked', false);
}

function shorten(index, showMessage) {

	var lastLockedPeriod = lastLockedPeriods[index];
	var lastActivePeriod = lastActivePeriods[index];
	
	// cannot remove locked periods
	if (lastActivePeriod == lastLockedPeriod) {
		if (showMessage)
			alert(jQuery('#cannotRemoveLocked').val());
		
		return;
	}

	// use unassign if you want to remove all.
	if (lastActivePeriod == 1)
		return;
	
	// add new input element.
	lastActivePeriod--;
	
	jQuery('#amountSpan_' + index.toString() + '_Period_' + lastActivePeriod.toString() + 'input').remove();
	var amountSpan = jQuery('#amountSpan_' + index.toString() + '_Period_' + lastActivePeriod.toString());
	amountSpan.text(jQuery("#notApplicable").val());
	jQuery('#newActivated_' + index.toString() + '_Period_' + lastActivePeriod.toString()).val(false);
	
	lastActivePeriods[index] = lastActivePeriod;
}

function extend(index, showMessage) {

	var lastActivePeriod = lastActivePeriods[index];
	var maxAllowedPeriod = maxAllowedPeriods[index];
	var defaultAmount = defaultAmounts[index];
	//it doesn't count as fixed if the template uses a schedule
	var isFixedAmount = jQuery('#fixedAmountId_' + index.toString()).val() == "true";
	
	// no more periods are allowed.
	if (lastActivePeriod == maxAllowedPeriod) {
		
		if (showMessage)
			alert(jQuery('#cannotAddPeriodNotEnoughPeriod').val());
		
		return;
	}

	// add new input element.
	var amountSpan = jQuery('#amountSpan_' + index.toString() + '_Period_' + lastActivePeriod.toString());
	amountSpan.text("");
	var newAmountName = 'fixedTermAssignments[' + index.toString() + '].periodAmounts[' + lastActivePeriod.toString() + '].newAmount';
	var newAmountId = 'newAmount_' + index.toString() + '_Period_' + lastActivePeriod.toString();
	
	if(isFixedAmount && defaultAmount != "") {
		var input = getInput(newAmountId, newAmountName, 'hidden', defaultAmount);
		var textbox = getNonbindingDisabledTextInput(defaultAmount);
		amountSpan.append(input);
		amountSpan.append(textbox);
	}
	else {
		var input = getInput(newAmountId, newAmountName, 'text', defaultAmount);
		amountSpan.append(input);
	}
	
	jQuery('#newActivated_' + index.toString() + '_Period_' + lastActivePeriod.toString()).val(true);
	
	lastActivePeriods[index] = lastActivePeriod + 1;
	
	if (defaultAmount == "")
		setPeriodAmount(index, lastActivePeriod, newAmountId, isFixedAmount, amountSpan, newAmountName);
}

function getPeriodAmountHeader(index) {
	return '<th>Period ' + index.toString() + '</th>'
}

function setPeriodAmount(rowIndex, periodIndex, newAmountId, isFixedAmount, amountSpan, newAmountName) {	
	jQuery.getJSON("general/getPeriodAmount.do", {drawId : jQuery('#drawId').val(),
		templateId : jQuery('#templateId_' + rowIndex.toString()).val(), periodIndex : periodIndex.toString()}, function(amount) {
			if (amount) {
				if (isFixedAmount && amount.periodAmount != "") {
					amountSpan.text("");
					
					var input = getInput(newAmountId, newAmountName, 'hidden', amount.periodAmount);
					var textbox = getNonbindingDisabledTextInput(amount.periodAmount);
					amountSpan.append(input);
					amountSpan.append(textbox);
				}
				else {
					jQuery('#' + newAmountId).val(amount.periodAmount);
				}
			}
	});
}

function changePage(page) {
	
	var activeOnly = false;
	if (jQuery('#checkbox_hideInactivePayees').prop('checked'))
		activeOnly = true;
	
	jQuery('#headerCheckbox').prop('checked', false);
	
	jQuery.getJSON("general/fixedtermPage.do", {drawId : jQuery('#drawId').val(), workflowObjectId : jQuery('#workflowObjectId').val(),
		selectedPayeeId : jQuery('#selectedPayeeId').val(), selectedGroupId : jQuery('#selectedGroupId').val(),
		pageNumber : page, rowsPerPage : jQuery('#rowsPerPageId').val(), sortColumn : sortingCol, descending : desc,
		activeOnly : activeOnly }, function(command) {
			
			setSelectedPage(page,selectedPage);
			selectedPage = page;
			
			jQuery('#pageNumber').val(selectedPage);
			jQuery('#sortColumn').val(sortingCol);
			jQuery('#descending').val(desc);
			
			lastLockedPeriods = new Array();
			lastActivePeriods = new Array();
			maxAllowedPeriods = new Array();
			defaultAmounts = new Array();
			
			// fix headers:
			jQuery('#fixedtermTable thead tr th').each(function(index) {
				if (index >= 5) {
					jQuery(this).remove();
				}
			});
			
			for (var i = 1; i <= command.maxPeriodCount; i++) {
				jQuery('#fixedtermTable thead tr').append(getPeriodAmountHeader(i));
			}
			
			jQuery('#fixedtermTable thead tr').append('<th>Modify/ Unassign</th>');
			
			jQuery('#fixedtermTable tbody tr').each(function(index) {
				jQuery(this).remove();
			});
			
			for(var index = 0; index < command.fixedTermAssignments.length; index++){
				var fixedterm = command.fixedTermAssignments[index];
				var idx = index.toString();

				maxAllowedPeriods[index] = fixedterm.periodAmountCount;
				lastActivePeriods[index] = fixedterm.lastActivePeriodIndex;
				lastLockedPeriods[index] = fixedterm.lastLockedPeriodIndex;
				defaultAmounts[index] = fixedterm.defaultAmount;
				if(fixedterm.defaultAmount == null)
					defaultAmounts[index] = "";
				
				var className = 'evenRow';
				if ((index % 2) == 1)
					className = 'oddRow';
				
				var row = getRowStart('row_' + idx, className);
				row = row + '<td>' + getCheckboxInput('fixedterm_' + idx) + '</td>';
				
				row = row + getInput('assignmentId_' + idx, 'fixedTermAssignments[' + idx + '].assignmentId', 'hidden', fixedterm.assignmentId);
				row = row + getInput('templateId_' + idx, 'fixedTermAssignments[' + idx + '].templateId', 'hidden', fixedterm.templateId);
				row = row + getInput('timeId_' + idx, 'fixedTermAssignments[' + idx + '].timeId', 'hidden', fixedterm.timeId);
				row = row + getInput('level_' + idx, 'fixedTermAssignments[' + idx + '].level', 'hidden', fixedterm.level);
				row = row + getInput('unassigned_' + idx, 'fixedTermAssignments[' + idx + '].unassigned', 'hidden', fixedterm.unassigned);
				row = row + getInput('rowVersion_' + idx, 'fixedTermAssignments[' + idx + '].rowVersion', 'hidden', fixedterm.rowVersion);
				row = row + getInput('active_' + idx, 'fixedTermAssignments[' + idx + '].active', 'hidden', fixedterm.active);
				row = row + getInput('lockedStartDateId_' + idx, 'fixedTermAssignments[' + idx + '].lockedStartDate', 'hidden', fixedterm.lockedStartDate);
				row = row + getInput('fixedAmountId_' + idx, 'fixedTermAssignments[' + idx + '].fixedAmount', 'hidden', fixedterm.fixedAmount);
				row = row + getInput('fixedDurationId_' + idx, 'fixedTermAssignments[' + idx + '].fixedDurationId', 'hidden', fixedterm.fixedDuration);
				
				row = row + '<td>' + getInput('payeeId_' + idx, 'fixedTermAssignments[' + idx + '].payeeId', 'hidden', fixedterm.payeeId);
				row = row + getSpan('payeeId_' + index.toString() + '_text', fixedterm.payeeId) + '</td>';
				
				row = row + '<td>' + getInput('payeeName_' + idx, 'fixedTermAssignments[' + idx + '].payeeName', 'hidden', fixedterm.payeeName);
				row = row + getSpan('payeeName_' + index.toString() + '_text', fixedterm.payeeName) + '</td>';
				
				row = row + '<td>' + getInput('templateName_' + idx, 'fixedTermAssignments[' + idx + '].templateName', 'hidden', fixedterm.templateName);
				row = row + getSpan('templateName_' + index.toString() + '_text', fixedterm.templateName) + '</td>';
				
				row = row + '<td>' + getInput('startPeriod_' + idx, 'fixedTermAssignments[' + idx + '].startPeriod', 'hidden', fixedterm.startPeriod);
				row = row + getInput('oldStartDateFormatted_' + idx, 'fixedTermAssignments[' + idx + '].oldStartDateFormatted', 'hidden', fixedterm.oldStartDateFormatted);
				
				if (!fixedterm.lockedStartDate) {
					row = row + getInput('newStartDateFormatted_' + idx, 'fixedTermAssignments[' + idx + '].newStartDateFormatted', 'text', fixedterm.newStartDateFormatted, 'datepickerInput');
				}
				else {
					row = row + getInput('newStartDateFormatted_' + idx, 'fixedTermAssignments[' + idx + '].newStartDateFormatted', 'hidden', fixedterm.newStartDateFormatted, 'datepickerInput');
					row = row + getNonbindingDisabledTextInput(fixedterm.newStartDateFormatted, 'datepickerInput');
				}
				
				row = row + getSpan('startPeriod_' + idx + '_text', " " + fixedterm.startPeriod) + '</td>';
				
				for (var i = 0; i < command.maxPeriodCount; i++) {
					
					if (i < fixedterm.periodAmountCount) {
						
						var newDrawAmount = "";
						if (fixedterm.periodAmounts[i].newDrawAmount)
							newDrawAmount = fixedterm.periodAmounts[i].newDrawAmount;
						
						var oldDrawAmount = "";
						if(fixedterm.periodAmounts[i].oldDrawAmount)
							oldDrawAmount = fixedterm.periodAmounts[i].oldDrawAmount;
						
						var newAmount = "";
						if (fixedterm.periodAmounts[i].newAmount)
							newAmount = fixedterm.periodAmounts[i].newAmount;
						
						var oldAmount = "";
						if (fixedterm.periodAmounts[i].oldAmount)
							oldAmount =  fixedterm.periodAmounts[i].oldAmount;
						
						row = row + '<td>' + getInput('oldActivated_' + idx + '_Period_' + i.toString(), 'fixedTermAssignments[' + idx + '].periodAmounts[' + i + '].oldActivated', 'hidden', fixedterm.periodAmounts[i].oldActivated);
						row = row + getInput('newActivated_' + idx + '_Period_' + i.toString(), 'fixedTermAssignments[' + idx + '].periodAmounts[' + i + '].newActivated', 'hidden', fixedterm.periodAmounts[i].newActivated);
						row = row + getInput('locked_' + idx + '_Period_' + i.toString(), 'fixedTermAssignments[' + idx + '].periodAmounts[' + i + '].locked', 'hidden', fixedterm.periodAmounts[i].locked);
						row = row + getInput('periodStart_' + idx + '_Period_' + i.toString(), 'fixedTermAssignments[' + idx + '].periodAmounts[' + i + '].periodStart', 'hidden', fixedterm.periodAmounts[i].periodStart);
						row = row + getInput('oldAmount_' + idx + '_Period_' + i.toString(), 'fixedTermAssignments[' + idx + '].periodAmounts[' + i + '].oldAmount', 'hidden', oldAmount);
						row = row + getInput('rowVersion_' + idx + '_Period_' + i.toString(), 'fixedTermAssignments[' + idx + '].periodAmounts[' + i + '].rowVersion', 'hidden', fixedterm.periodAmounts[i].rowVersion);
						
						row = row + '<span id="amountSpan_' + idx + '_Period_' + i +'">';
						
						var id = 'newAmount_' + idx + '_Period_' + i;
						var name = 'fixedTermAssignments[' + idx + '].periodAmounts[' + i + '].newAmount';
						var value = newAmount;
						
						if (fixedterm.periodAmounts[i].locked) {
							row = row + getInput(id, name, 'hidden', value);
							row = row + getNonbindingDisabledTextInput(value);
						}
						else if (fixedterm.periodAmounts[i].oldActivated) {
							if (fixedterm.fixedAmount){
								row = row + getInput(id, name, 'hidden', value);
								row = row + getNonbindingDisabledTextInput(value);	
							}	
							else{
								row = row + '<input id="' + id + '" name="' + name + '"type="text" value="' +  value + '"/>';	
							}
						}
						else {
							row = row + "N/A";
						}
						
						row = row + '</td>';
					}
					else {
						row = row + '<td>' + "N/A" + '</td>';
					}
				}
				
				row = row + '<td><a href="#"><img id="shorten_' + idx + '" class="assignmentImage" src="../images/remove.png" /></a>';
				row = row + '<a href="#"><img id="extend_' + idx + '" class="assignmentImage" src="../images/add.png" /></a>';
				row = row + '<a href="#"><img id="unassign_' + idx + '" class="assignmentImage" src="../images/clear.png" /></a></td></tr>';

			    jQuery('#fixedtermTable > tbody:last').append(row);
			    
				jQuery('#fixedterm_' + idx).attr('readonly', !fixedterm.active);
				jQuery('#newStartDateFormatted_' + index.toString()).attr('readonly', !fixedterm.active);
				
				jQuery('#shorten_' + index.toString()).attr('readonly', !fixedterm.active);
				jQuery('#extend_' + index.toString()).attr('readonly', !fixedterm.active);
				jQuery('#unassign_' + index.toString()).attr('readonly', !fixedterm.active);
			}
			
			initializeTable();
			maxPeriodCount = command.maxPeriodCount
			initializeMassEdit();
			
			jQuery("#pageNumberText").text(page);
	});
}