/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  � Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
var selectedPage;
var sortingCol;
var desc;

jQuery(document).ready(function() {
    var form = jQuery('#filterForm');
    form.attr("action", "ongoing/filter.do");

    jQuery("#datepicker").datepicker();
    jQuery("#ongoingTab").attr("class", "selected");

    jQuery("#applyButton").click(function() {
        apply();
    });

    jQuery("#unassignAllButton").click(function() {
        unassignAll();
    });

    initializeTable();

    var totalPages = jQuery("#totalPagesId").val();
    for (var i = 1;i <= totalPages;i++) {
        jQuery('#page_' + i.toString()).children('a').bind("click", { page: i }, function(event) {
            changePage(event.data.page);
        });
    }

    jQuery('#headerCheckbox').click(function() {
        checkAll();
    });

    jQuery('#hideInactivePayees').click(function() {
        var hidePayeesForm = jQuery('#ongoingForm');
        hidePayeesForm.attr('action', 'ongoing/hideInactive.do');
        hidePayeesForm.submit();
    });

    jQuery('#saveButtonOngoing').click(function() {
        var ongoingForm = jQuery('#ongoingForm');
        ongoingForm.attr('action', 'ongoing/save.do');
        jQuery('#saveButtonOngoing').prop('disabled', 'disabled');
        ongoingForm.submit();
    });

    selectedPage = jQuery('#pageNumberId').val();
    sortingCol = jQuery('#sortColumnId').val();
    desc = jQuery('#descendingId').val();

    jQuery('.sortingLink').each(function(i) {
        jQuery(this).click(function() {

            sortingCol = jQuery(this).children('input').val()
            desc = (jQuery(this).hasClass('sortingDesc')) != true;

            jQuery('.sortingLink').removeClass('sortingAsc sortingDesc');

            changePage(selectedPage);

            if (desc)
                jQuery(this).addClass('sortingDesc');
            else
                jQuery(this).addClass('sortingAsc');
        });
    });

    // initialize current sorting 
    jQuery('#header' + sortingCol).removeClass('sortingNone');
    if (desc == "true")
        jQuery('#header' + sortingCol).addClass('sortingDesc');
    else
        jQuery('#header' + sortingCol).addClass('sortingAsc');

    jQuery('#massShorten').click(function() {
        var count = new Number(jQuery('#massEditPeriodCount').val()).valueOf();
        count--;
        jQuery('#massEditPeriodCount').val(count);
    });
});

function initializeTable() {
    jQuery('#ongoingTable tr').each(function(index) {
        jQuery('#unassign_' + index.toString()).click(function() {
            unassign(index);
        });

        if (jQuery('#lockedStartDateId_' + index.toString()).val() == "false") {
            jQuery('#newStartDateFormatted_' + index.toString()).datepicker();
            jQuery('#newStartDateFormatted_' + index.toString()).change(function() {
                updateStartPeriod(jQuery('#newStartDateFormatted_' + index.toString()).val(), index);
            });
        }

        if (jQuery('#activeId_' + index.toString()).val() == 'false')
            unassign(index);

        jQuery('#ongoing_' + index.toString()).click(function() {
            var checked = jQuery('#ongoing_' + index.toString()).prop('checked');

            // uncheck the header checkbox if any checkbox is unchecked.
            if (!checked)
                jQuery('#headerCheckbox').prop('checked', false);

        });
    });
}

function checkAll() {
    var checked = jQuery('#headerCheckbox').prop('checked');

    jQuery('#ongoingTable tr').each(function(index) {
        if (jQuery('#activeId_' + index.toString()).val() == "true" && !jQuery('#ongoing_' + index.toString()).prop('disabled')) {
            if (checked)
                jQuery('#ongoing_' + index.toString()).prop('checked', true);
            else
                jQuery('#ongoing_' + index.toString()).prop('checked', false);
        }
    });
}

function apply() {
    var selectedDate = jQuery('#datepicker').val();
    var selectedAmount = jQuery('#amount').val();

    jQuery('#ongoingTable tr').each(function(index) {
        if (jQuery('#ongoing_' + index.toString()).prop('checked')) {
            if (selectedDate && jQuery('#lockedStartDateId_' + index.toString()).val() == "false") {
                updateStartPeriod(selectedDate, index);
                jQuery('#newStartDateFormatted_' + index.toString()).val(selectedDate);
            }

            if (selectedAmount && jQuery('#fixedAmountId_' + index.toString()).val() == "false")
                jQuery('#newAmount_' + index.toString()).val(selectedAmount);
        }
    });
}

function unassignAll() {
    jQuery('#ongoingTable tr').each(function(index) {
        if (jQuery('#ongoing_' + index.toString()).prop('checked'))
            unassign(index);
    });
}

function unassign(index) {
    // gray out the row and set the unassigned flag.
    jQuery('#row_' + index.toString() + ' input[type="checkbox"]').prop('disabled', 'disabled');
    jQuery('#row_' + index.toString() + ' input[type="text"]').prop('disabled', 'disabled');
    jQuery('#unassigned_' + index.toString()).val(true);

    jQuery('#unassign_' + index.toString()).unbind('click');

    jQuery('#ongoing_' + index.toString()).prop('checked', false);
}

function changePage(page) {

    var activeOnly = false;
    if (jQuery('#checkbox_hideInactivePayees').prop('checked'))
        activeOnly = true;

    jQuery('#headerCheckbox').prop('checked', false);

    jQuery.getJSON("general/ongoingPage.do", {
        drawId: jQuery('#drawId').val(), workflowObjectId: jQuery('#workflowObjectId').val(),
        selectedPayeeId: jQuery('#selectedPayeeId').val(), selectedGroupId: jQuery('#selectedGroupId').val(),
        pageNumber: page, rowsPerPage: jQuery('#rowsPerPageId').val(), sortColumn: sortingCol, descending: desc,
        activeOnly: activeOnly
    }, function(command) {

        setSelectedPage(page, selectedPage);
        selectedPage = page;

        jQuery('#pageNumber').val(selectedPage);
        jQuery('#sortColumn').val(sortingCol);
        jQuery('#descending').val(desc);

        jQuery('#ongoingTable tr').each(function(index) {
            jQuery('#row_' + index.toString()).remove();
        });

        for (var index = 0;index < command.ongoingAssignments.length;index++) {
            var ongoing = command.ongoingAssignments[index];
            var idx = index.toString();

            var className = 'evenRow';
            if ((index % 2) == 1)
                className = 'oddRow';

            var row = getRowStart('row_' + idx, className);
            row = row + '<td>' + getCheckboxInput('ongoing_' + idx) + '</td>';
            row = row + getInput('assignmentId_' + idx, 'ongoingAssignments[' + idx + '].assignmentId', 'hidden', ongoing.assignmentId);
            row = row + getInput('templateId_' + idx, 'ongoingAssignments[' + idx + '].templateId', 'hidden', ongoing.templateId);
            row = row + getInput('timeId_' + idx, 'ongoingAssignments[' + idx + '].timeId', 'hidden', ongoing.timeId);
            row = row + getInput('level_' + idx, 'ongoingAssignments[' + idx + '].level', 'hidden', ongoing.level);
            row = row + getInput('unassigned_' + idx, 'ongoingAssignments[' + idx + '].unassigned', 'hidden', ongoing.unassigned);
            row = row + getInput('rowVersion_' + idx, 'ongoingAssignments[' + idx + '].rowVersion', 'hidden', ongoing.rowVersion);
            row = row + getInput('activeId_' + idx, 'ongoingAssignments[' + idx + '].active', 'hidden', ongoing.active);
            row = row + getInput('lockedStartDateId_' + idx, 'ongoingAssignments[' + idx + '].lockedStartDate', 'hidden', ongoing.lockedStartDate);
            row = row + getInput('fixedAmountId_' + idx, 'ongoingAssignments[' + idx + '].fixedAmount', 'hidden', ongoing.fixedAmount);

            row = row + '<td>' + getInput('payeeId_' + idx, 'ongoingAssignments[' + idx + '].payeeId', 'hidden', ongoing.payeeId);
            row = row + getSpan('payeeId_' + index.toString() + '_text', ongoing.payeeId) + '</td>';

            var payeeName = ongoing.payeeName;
            if (payeeName == null)
                payeeName = "";

            row = row + '<td>' + getInput('payeeName_' + idx, 'ongoingAssignments[' + idx + '].payeeName', 'hidden', payeeName);
            row = row + getSpan('payeeName_' + index.toString() + '_text', payeeName) + '</td>';

            row = row + '<td>' + getInput('templateName_' + idx, 'ongoingAssignments[' + idx + '].templateName', 'hidden', ongoing.templateName);
            row = row + getSpan('templateName_' + index.toString() + '_text', ongoing.templateName) + '</td>';

            row = row + '<td>' + getInput('startPeriod_' + idx, 'ongoingAssignments[' + idx + '].startPeriod', 'hidden', ongoing.startPeriod);
            row = row + getInput('oldStartDateFormatted_' + idx, 'ongoingAssignments[' + idx + '].oldStartDateFormatted', 'hidden', ongoing.oldStartDateFormatted);

            if (!ongoing.lockedStartDate) {
                row = row + getInput('newStartDateFormatted_' + idx, 'ongoingAssignments[' + idx + '].newStartDateFormatted', 'text', ongoing.newStartDateFormatted, 'datepickerInput');
            }
            else {
                row = row + getInput('newStartDateFormatted_' + idx, 'ongoingAssignments[' + idx + '].newStartDateFormatted', 'hidden', ongoing.newStartDateFormatted, 'datepickerInput');
                row = row + getNonbindingDisabledTextInput(ongoing.newStartDateFormatted, 'datepickerInput');
            }

            row = row + getSpan('startPeriod_' + idx + '_text', " " + ongoing.startPeriod, 'startPeriod') + '</td>';

            row = row + '<td>' + getInput('endDate_' + idx, 'ongoingAssignments[' + idx + '].endDateFormatted', 'hidden', ongoing.endDateFormatted);
            row = row + getSpan('endDate_' + index.toString() + '_text', ongoing.endDateFormatted) + '</td>';

            row = row + '<td>' + getInput('oldAmount_' + idx + '_text', 'ongoingAssignments[' + idx + '].oldAmount', 'hidden', ongoing.oldAmount);

            if (!ongoing.fixedAmount) {
                row = row + getInput('newAmount_' + idx, 'ongoingAssignments[' + idx + '].newAmount', 'text', ongoing.newAmount) + '</td>';
            }
            else {
                row = row + getInput('newAmount_' + idx, 'ongoingAssignments[' + idx + '].newAmount', 'hidden', ongoing.newAmount);
                row = row + getNonbindingDisabledTextInput(ongoing.newAmount) + '</td>';
            }

            row = row + '<td><div class="action_item"><a href="#"><img id="unassign_' + idx + '" class="assignmentImage" src="../images/clear.png" /></a></div></td></tr>';

            jQuery('#ongoingTable > tbody:last').append(row);

            jQuery('#ongoing_' + idx).attr('readonly', !ongoing.active);
            jQuery('#newStartDate_' + index.toString()).attr('readonly', !ongoing.active);
            jQuery('#newAmount_' + index.toString()).attr('readonly', !ongoing.active);
            jQuery('#unassign_' + index.toString()).attr('readonly', !ongoing.active);
        }

        initializeTable();

        jQuery("#pageNumberText").text(page);
    });
}

