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
    form.attr("action", "unassigned/filter.do");

    jQuery("#unassignedTab").attr("class", "selected");

    jQuery("#apply").click(function() {
        applyTemplate();
    });

    var totalPages = jQuery("#totalPagesId").val();
    for (var i = 1;i <= totalPages;i++) {
        jQuery('#page_' + i.toString()).children('a').bind("click", { page: i }, function(event) {
            changePage(event.data.page);
        });
    }
    jQuery('#navigation_next').bind("click", function(event) { nagivationNext(); });
    jQuery('#navigation_previous').bind("click", function(event) { navigationPrevious(); });


    jQuery('#headerCheckbox').click(function() {
        checkAll();
    });

    selectedPage = jQuery('#pageNumberId').val();
    sortingCol = jQuery('#sortColumnId').val();
    desc = jQuery('#descendingId').val();

    if (selectedPage / 20 <= 1) {
        disableButton("navigation_previous");
    }
    if (totalPages <= 20) {
        disableButton("navigation_next");
    }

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

    initializeTable();
});

function checkAll() {
    var checked = jQuery('#headerCheckbox').prop('checked');

    jQuery('#unassignedTable tr').each(function(index) {
        if (checked)
            jQuery('#payee_' + index.toString()).prop('checked', true);
        else
            jQuery('#payee_' + index.toString()).prop('checked', false);
    });
}

function initializeTable() {
    jQuery('#unassignedTable tr').each(function(index) {
        jQuery('#payee_' + index.toString()).click(function() {
            var checked = jQuery('#payee_' + index.toString()).prop('checked');

            // uncheck the header checkbox if any checkbox is unchecked.
            if (!checked)
                jQuery('#headerCheckbox').prop('checked', false);

        });
    });
}

function applyTemplate() {
    var selectedValue = jQuery('#Selected_Template').val();
    var selectedText = jQuery('#Selected_Template option:selected').text();

    jQuery('#unassignedTable tr').each(function(index) {
        if (jQuery('#payee_' + index.toString()).prop('checked')) {
            jQuery('#templateId_' + index.toString() + '_text').text(selectedText);
            jQuery('#templateId_' + index.toString()).val(selectedValue);
        }
    });
}

function nagivationNext() {
    //skip next 20 pages, mark the current page as the 20th page from the current page; show the next 20 pages from the marked page
    var pageIncrement = 20;
    var totalPages = jQuery("#totalPagesId").val();
    var originalCurrent = selectedPage;

    var nextStartingCurrent = Math.ceil((originalCurrent + 1) / 20) * 20;
    //our assumption is that the button should be disabled, so the next starting current should always be a valid range number
    setSelectedPage(nextStartingCurrent, originalCurrent);
    selectedPage = nextStartingCurrent;

    var endIndex = Math.min(selectedPage + 20, totalPages);
    //clear footer table, regenerate a new set of pages
    for (var index = 1;index <= totalPages;index++) {
        jQuery('#page_' + index.toString()).remove();
    }
    //regeneration
    for (var index = selectedPage;index <= endIndex;index++) {
        var row;
        var value;
        var payeeId;
        if (index == selectedPage) {
            value = ' ' + index + ' ';
        } else {
            value = '<a href="#">' + ' ' + index + ' ' + '</a>';
        }
        payeeId = 'page_' + index;
        row = getSpan(payeeId, value);
        jQuery('#pagetable').append(row);
        jQuery('#page_' + index.toString()).children('a').bind("click", { page: index }, function(event) {
            changePage(event.data.page);
        });
    }
    //adding the new regernation page is not enough, we need to rebind
    changePage(selectedPage);
    if (selectedPage + 20 >= totalPages) {
        disableButton("navigation_next");
    }
    enableButton("navigation_previous");
}

function navigationPrevious() {
    //skip next 20 pages, mark the current page as the 20th page from the current page; show the next 20 pages from the marked page
    var pageIncrement = 20;
    var totalPages = jQuery("#totalPagesId").val();
    var originalCurrent = selectedPage;

    var endIndex = Math.floor((originalCurrent) / 20) * 20;
    nextStartingCurrent = Math.max(1, endIndex - pageIncrement);
    //our assumption is that the button should be disabled, so the next starting current should always be a valid range number
    //next is 0 means that the cur selection is within the first 20 pages, so we do not do anything to the cur page

    setSelectedPage(nextStartingCurrent, originalCurrent);
    selectedPage = nextStartingCurrent;

    //clear footer table, regenerate a new set of pages
    for (var index = 1;index <= totalPages;index++) {
        jQuery('#page_' + index.toString()).remove();
    }
    //regeneration
    for (var index = selectedPage;index <= endIndex;index++) {
        var row;
        var value;
        var payeeId;
        if (index == selectedPage) {
            value = ' ' + index + ' ';
        } else {
            value = '<a href="#">' + ' ' + index + ' ' + '</a>';
        }
        payeeId = 'page_' + index;
        row = getSpan(payeeId, value);
        jQuery('#pagetable').append(row);
        jQuery('#page_' + index.toString()).children('a').bind("click", { page: index }, function(event) {
            changePage(event.data.page);
        });
    }
    //adding the new regernation page is not enough, we need to rebind
    changePage(selectedPage);
    //afterwork, ie disabling button for previous
    if (selectedPage == 1) {
        disableButton("navigation_previous");
    }
    //reenable next button
    enableButton("navigation_next");
}

function disableButton(id) {
    jQuery('#' + id).css({ "opacity": "0.5" });
    jQuery('#' + id).prop("disabled", true);
}

function enableButton(id) {
    jQuery('#' + id).prop("disabled", false);
    jQuery('#' + id).css({ "opacity": "1.0" });
}

function changePage(page) {

    jQuery.getJSON("general/unassignedPage.do", {
        drawId: jQuery('#drawId').val(), workflowObjectId: jQuery('#workflowObjectId').val(),
        selectedPayeeId: jQuery('#selectedPayeeId').val(), selectedGroupId: jQuery('#selectedGroupId').val(),
        pageNumber: page, rowsPerPage: jQuery('#rowsPerPageId').val(), sortColumn: sortingCol, descending: desc
    }, function(command) {

        setSelectedPage(page, selectedPage);
        selectedPage = page;

        jQuery('#pageNumber').val(selectedPage);
        jQuery('#sortColumn').val(sortingCol);
        jQuery('#descending').val(desc);

        jQuery('#unassignedTable tr').each(function(index) {
            jQuery('#row_' + index.toString()).remove();
        });

        jQuery('#headerCheckbox').prop('checked', false);

        for (var index = 0;index < command.unassignedPayees.length;index++) {
            var idx = index.toString();

            var className = 'evenRow';
            if ((index % 2) == 1)
                className = 'oddRow';

            var row = getRowStart('row_' + idx, className);
            row = row + '<td>' + getCheckboxInput('payee_' + idx) + '</td>';

            var payeeId = command.unassignedPayees[index].id; //Cannot be null
            row = row + '<td>' + getInput('payeeId_' + idx, 'unassignedPayees[' + idx + '].id', 'hidden', payeeId);
            row = row + getSpan('payeeId_' + idx + '_text', payeeId) + '</td>';
            var payeeName = command.unassignedPayees[index].name;
            if (payeeName == null)
                payeeName = "";

            row = row + '<td>' + getInput('payeeName_' + idx, 'unassignedPayees[' + idx + '].name', 'hidden', payeeName);
            row = row + getSpan('payeeName_' + idx + '_text', payeeName) + '</td>';

            var payeeTitle = command.unassignedPayees[index].title;
            if (payeeTitle == null)
                payeeTitle = "";

            row = row + '<td>' + getInput('title_' + idx, 'unassignedPayees[' + idx + '].title', 'hidden', payeeTitle);
            row = row + getSpan('title_' + idx + '_text', payeeTitle) + '</td>';

            var payeeParent = command.unassignedPayees[index].parent;
            if (payeeParent == null)
                payeeParent = "";

            row = row + '<td>' + getInput('payeeParent_' + idx, 'unassignedPayees[' + idx + '].parent', 'hidden', payeeParent);
            row = row + getSpan('payeeParent_' + idx + '_text', payeeParent) + '</td>';

            var payeeReportsTo = command.unassignedPayees[index].reportsTo;
            if (payeeReportsTo == null)
                payeeReportsTo = "";

            row = row + '<td>' + getInput('payeeReportsTo_' + idx, 'unassignedPayees[' + idx + '].reportsTo', 'hidden', payeeReportsTo);
            row = row + getSpan('payeeReportsTo_' + idx + '_text', payeeReportsTo) + '</td>';

            var payeeDOH = command.unassignedPayees[index].dateOfHireFormatted;
            if (payeeDOH == null)
                payeeDOH = "";

            row = row + '<td>' + getInput('payeeDateOfHire_' + idx, 'unassignedPayees[' + idx + '].dateOfHireFormatted', 'hidden', payeeDOH);
            row = row + getSpan('payeeDateOfHire_' + idx + '_text', payeeDOH) + '</td>';

            var templateId = command.unassignedPayees[index].templateId;
            row = row + '<td>' + getInput('templateId_' + idx, 'unassignedPayees[' + idx + '].templateId', 'hidden', templateId);
            row = row + getSpan('templateId_' + idx + '_text', "") + '</td>';

            jQuery('#unassignedTable > tbody:last').append(row);
        }

        jQuery("#pageNumberText").text(page);
        initializeTable();
    });
}