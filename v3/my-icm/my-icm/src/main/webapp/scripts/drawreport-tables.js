/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  � Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
var setupExportOptions = function() {};

document.observe('click', function(e) {
    var activator = e.element();

    // Check if any of the drop down menus contains the element; if not, then we close the 
    // open drop down.  Also don't forget to check if it's the drop down itself being clicked
    var showHideColDD = jQuery('.showHideColDD');
    if (showHideColDD != null && !(activator.className == 'showHideColDD' || showHideColDD.has(activator).length != 0)) {
        $$('.showHideColDD').each(function(element) {
            var showHideContainer = $(element).up('.showHideContainer');
            var showHideColImgDiv = showHideContainer.down();
            var imgid = showHideColImgDiv.down().id + '';
            // Don't bother hiding if it's the dropdown toggle img we just clicked; it gets handled separately
            if (imgid != activator.id && jQuery(element).is(":visible")) {
                element.hide();
                jQuery(showHideColImgDiv).removeClass('showHideColImgDivOpen');
                jQuery(showHideContainer).css('visibility', 'hidden');
            }
        });
    }

    if (activator.hasClassName('exportDatagridToXLS') || activator.hasClassName('exportDatagridToXLSX') ||
        activator.hasClassName('exportFixedgridToXLS') || activator.hasClassName('exportFixedgridToXLSX')) {
        exportToExcel(activator);
    }

    if (activator.hasClassName('exportExcelDDElement')) {
        exportToExcel(activator.childNodes[0]);
    }
});

document.observe('dom:loaded', addObservers);

// Does event hookups on loaded html as well as other run-once functions
function addObservers() {
    $$('.showHideColDDElement').each(function(element) { element.observe('click', showHide) });
    $$('.showHideColImg').each(function(element) {
        // Add event for clicking
        element.observe('click', toggleShowHideDropDown)

        $('tableContainer').observe('mouseover', showMenuButton);
        $('tableContainer').observe('mouseleave', hideMenuButton);
    });
    $$('.exportExcelDDElement').each(function(element) { element.observe('click', exportToExcelDD) });
}

function exportToExcelDD(event) {
    var elem = event.target;
    var imgIcon = elem.down('img');
    if (imgIcon == null) // A child of exportExcelDDElement caught the click
        imgIcon = elem.up('.exportExcelDDElement').down('img');
    exportToExcel(imgIcon);
}

function exportToExcel(activator) {
    var exportForm = document.getElementById('exportOptions');

    if (activator.hasClassName('exportDatagridToXLS')) {
        $('isXLSXExport').value = 'false';
    }
    else if (activator.hasClassName('exportDatagridToXLSX')) {
        $('isXLSXExport').value = 'true';
    }
    /*
    else if (activator.hasClassName('exportFixedgridToXLS')) {
        $('isXLSXExport').value = 'false';
    }
    else if (activator.hasClassName('exportFixedgridToXLSX')) {
        $('isXLSXExport').value = 'true';
    }
    */

    setupExportOptions();
    exportForm.submit();
}

function showMenuButton(event) {
    var showHide = $('showHideContainer');
    jQuery(showHide).css('visibility', 'visible');
}
function hideMenuButton(event) {
    var showHide = $('showHideContainer');
    if (!jQuery(showHide.down('.showHideColDD')).is(':visible'))
        jQuery(showHide).css('visibility', 'hidden');
}

function closeDropDowns(event) {
    event.target.up('.showHideColDD').hide()
}

// Hides the show-hide columns drop down menu
function toggleShowHideDropDown(event) {
    var dropDownBox = jQuery('#dropdown-box');

    // This represents the state the dd should be in after this function
    var isOpen = !dropDownBox.is(':visible');

    // Now show the outline of the actual button
    if (isOpen) {
        dropDownBox.show();
        jQuery('#dropdown-toggleDiv').addClass('showHideColImgDivOpen');
    }
    else {
        dropDownBox.hide();
        jQuery('#dropdown-toggleDiv').removeClass('showHideColImgDivOpen');
    }
}

// Shows or hides a column when the menu item is clicked
function showHide(event) {
    // We could have possibly clicked on the checkmark image... somehow when we bind
    // the div's click to this event we end up binding the image as well, which is fine 
    // since we want to toggle even when clicking the check-mark image
    if (event.target.className != 'showHideColDDElement')
        showHideCB(event.target.up('.showHideColDDElement'));
    else
        showHideCB(event.target);
}

function showHideCB(showHideDivElem) {
    var colpos = showHideDivElem.down('input').value;
    var checkmarkImg = showHideDivElem.down('img');
    // Don't use checkmarkImg.hidden, it will collapse the img instead of simply hiding
    // currentlyHidden is the visibility of the column before you had clicked
    var currentlyHidden = checkmarkImg.style.visibility == 'hidden';

    var visibilityChanged = showHideColumn(colpos, currentlyHidden);

    if (!visibilityChanged) {
        return;
    }

    if (currentlyHidden) {
        checkmarkImg.style.visibility = 'visible';
    } else {
        checkmarkImg.style.visibility = 'hidden';
    }
}

//returns true if a column's visibility was changed
function showHideColumn(colIndex, show) {

    // do not allow ID and Payee columns to be hidden
    if (colIndex <= 1) {
        return false;
    }

    //the table should be <table> <thead> <tr> <th> ... </tr> </thead> <tbody> <tr> <td> ... </tr> ... </tbody> </table>
    // -- so all rows are at the second level in this table.

    //for some really strange reason, Prototype extensions cannot be used on any element in IE7
    // until it has been selected using Prototype selectors. So if you select with jQuery, you
    // might not be able to use Prototype.
    var rows = jQuery('#dataTable').children().children();
    var hasTotals = false;
    var totalsRow;
    if (jQuery('#totalsTable').length > 0) {
        totalsRow = jQuery('#totalsTable').find('tr');
        hasTotals = true;
    }

    //don't allow all columns to be hidden
    var numVisibleColumns = 0;
    for (var i = 0;i < columnVisibilities.length;i++) {
        if (columnVisibilities[i]) {
            numVisibleColumns++;
        }
    }

    if (numVisibleColumns == 1 && show != true && columnVisibilities[colIndex] == true) {
        return false;
    }
    //

    if (show == true) {
        columnVisibilities[colIndex] = true;
    }
    else {
        columnVisibilities[colIndex] = false;
    }

    if (hasTotals) {
        if (show == true)
            totalsRow.children()[colIndex].style.display = '';
        else
            totalsRow.children()[colIndex].style.display = 'none';
    }

    var lastVisibleRow;
    for (var rowIndex = 0;rowIndex < rows.length;rowIndex++) {
        var row = jQuery(rows[rowIndex]);
        if (show == true) {
            row.children()[colIndex].style.display = '';
        }
        else {
            row.children()[colIndex].style.display = 'none';
        }

        if (row.has('th').length > 0) {
            //never remove headers
            continue;
        }

        //remove empty rows and adjust everything accordingly
        var visibleText = "";
        for (var i = 0;i < row.children().length;i++) {

            //check content in the column
            var spanElem = jQuery(row.children()[i]).children('span');

            if (columnVisibilities[i] && (spanElem.length == 0 || spanElem.css('display') != 'none'))
                visibleText += jQuery.trim(jQuery(row.children()[i]).text());
        }

        if (visibleText == "") {
            row[0].style.display = 'none';
        }
        else {
            row[0].style.display = '';
            if (lastVisibleRow != null) {
                if (lastVisibleRow.hasClass('drawreport_table_row_even')) {
                    row.addClass('drawreport_table_row_odd');
                    row.removeClass('drawreport_table_row_even');
                }
                else {
                    row.addClass('drawreport_table_row_even');
                    row.removeClass('drawreport_table_row_odd');
                }
            }
            lastVisibleRow = row;
        }
    }

    //fix position of sorting arrows
    var lastVisibleColumnIndex = -1;
    for (var i = 0;i < columnVisibilities.length;i++) {
        if (columnVisibilities[i])
            lastVisibleColumnIndex = i;
    }
    jQuery('#dataTable').find('.sortingLink').css('margin-right', '');
    jQuery('#dataTable').find('th').eq(lastVisibleColumnIndex).find('.sortingLink').css('margin-right', '25px');

    fixWidths();
    return true;
}

function fixWidths() {
    var sum = 0;
    var totalsSum = columnWidths[0] + columnWidths[1];
    for (var i = 0;i < columnVisibilities.length;i++) {
        if (columnVisibilities[i]) {
            sum += columnWidths[i];
            if (i > 1)
                totalsSum += columnWidths[i];
        }
    }

    if (sum == 0)
        return;

    var hasTotals = false;
    var totalsRow;
    if (jQuery('#totalsTable').length > 0) {
        totalsRow = jQuery('#totalsTable').find('td');
        hasTotals = true;
    }

    var headers = jQuery('#dataTable').find('th');
    for (var i = 0;i < headers.length;i++) {
        headers[i].style.width = ((columnWidths[i] * 100) / sum) + "%";
        if (hasTotals) {
            totalsRow[i].style.width = ((columnWidths[i] * 100) / totalsSum) + "%";
        }
    }
}

function setSelectedPage(newPageIndex, oldPageIndex) {
    if (newPageIndex == oldPageIndex)
        return;

    var oldPageSpan = null;
    if (oldPageIndex != null)
        oldPageSpan = jQuery('#page_' + oldPageIndex.toString());

    var newPageSpan = jQuery('#page_' + newPageIndex.toString());

    if (newPageSpan.length == 0)
        return;

    var newLink = newPageSpan.children('a');
    if (newLink != null)
        newLink.unbind('click');

    newPageSpan.empty();
    newPageSpan.append(newPageIndex);

    if (oldPageSpan != null && oldPageSpan.length > 0) {
        oldPageSpan.empty();
        oldPageSpan.append('<a href="#">' + oldPageIndex + '</a>');
        oldPageSpan.children('a').bind("click", { page: oldPageIndex }, function(event) {
            changePage(event.data.page);
        });
    }
}