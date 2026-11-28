/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
var before, after;

function doQuerySelectorAll(selector, element) {
    if (element && element.querySelectorAll) {
        return element.querySelectorAll(selector);
    } else if (document.querySelectorAll) {
        return document.querySelectorAll(selector);
    }

    //return doUnsupportedQuerySelectorAll(selector, element);
    return element ? jQuery(selector, element).get() : jQuery(selector).get();
}

function doQuerySelector(selector, element) {
    if (element && element.querySelector) {
        return element.querySelector(selector);
    } else if (document.querySelector) {
        return document.querySelector(selector);
    }

    //return doUnsupportedQuerySelector(selector, element);
    return element ? jQuery(selector, element)[0] : jQuery(selector)[0];
}

function doUnsupportedQuerySelectorAll(r, a) {
    var s = document.createStyleSheet(),
        a = a ? a.getElementsByTagName('*') : document.all,
        c = [],
        r = r.replace(/\[for\b/gi, '[htmlFor').split(','),
        i, j;

    for (i = r.length;i--;) {
        s.addRule(r[i], 'k:v');

        for (j = a.length;j--;)
            a[j].currentStyle.k && c.push(a[j]);

        s.removeRule(0);
    }

    return c;
}

function doUnsupportedQuerySelector(r, a) {
    var result = doUnsupportedQuerySelectorAll(r, a);

    return result == null ? null : result[0];
}

//SPM-22027. Probably caused by Websphere using a different TransformerFactory
// which is buggy. The string is good when retrived from DB, but is malformed 
// after going through the transformer in JDBCReportingDaoImpl.getRenderingReport().
// It is risky to change the library, so we are doing javascript fix instead.
function removeExcessLines() {
    var IEVersion = getIEVersionNumber();
    if (IEVersion < 6)	// only problematic with IE
        return;

    jQuery('div.DataGridDiv textarea').each(function() {
        var txt = jQuery(this).val();
        txt = txt.replace(/&#13;\r/gm, '\r'); //emoves excessive CR

        if (IEVersion < 10)
            txt = txt.replace(/\n\n/gm, '\n'); // removes excessive LF

        jQuery(this).val(txt);
    });
}

jQuery(document).ready(initializeCommon);
jQuery(document).ready(initTableHeaders);
jQuery(document).ready(initInquiryCopy);
jQuery(window).load(synchHeaderCells);
jQuery(document).ready(addObservers);
jQuery(document).ready(removeExcessLines);

jQuery(document).ready(function() {
    // Update the Header Padding
    $$('.showHideColDDElement').each(function(element) {
        updateHeaderPadding(element);
    });
});

function initializeCommon() {
    HiddenColumnsManager.initialize();
    hideEmptyHeaderRows();

    if (getIEVersionNumber() !== 7) applyHeaderColourToDropDowns();
}

//SPM-23270 - submit form on enter, to be consistent with IE.
document.onkeypress = function(e) {
    if (getIEVersionNumber() == 0 && e.keyCode == 13 && jQuery('form[name*="mainContent"] button').length != 0 && e.target.type != "textarea")
        jQuery('form[name*="mainContent"]').submit();
}

function onDocumentClicked(e) {
    var activator = e.target,
        jqActivator = jQuery(activator),
        // Check if any of the drop down menus contains the element; if not, then we close the 
        // open drop down.  Also don't forget to check if it's the drop down itself being clicked
        showHideColDD = doQuerySelectorAll('.showHideColDD');

    if (showHideColDD != null && !(activator.className === 'showHideColDD' || jQuery(showHideColDD).has(activator).length !== 0)) {
        var i, iLen,
            IEVersion = getIEVersionNumber();

        for (i = 0, iLen = showHideColDD.length;i < iLen;i++) {
            var element = jQuery(showHideColDD[i]),
                showHideContainer = element.parents('.showHideContainer:first'),
                showHideColImgDiv = showHideContainer.children(':first'),
                imgid = showHideColImgDiv.children(':first').attr('id') + '';

            // Don't bother hiding if it's the dropdown toggle img we just clicked; it gets handled separately
            if (imgid !== activator.id && element.is(":visible")) {
                var tableid = element.parents('td:first').children('table:first').attr('id');

                element.hide();
                showHideColImgDiv.removeClass('showHideColImgDivOpen');

                if (IEVersion !== 7 && IEVersion !== 8 && IEVersion !== 9) showHideContainer.css('visibility', 'hidden');
            }
        }
    }

    if (jqActivator.hasClass('exportDatagridToXLS') || jqActivator.hasClass('exportDatagridToXLSX') || jqActivator.hasClass('exportFixedgridToXLS') || jqActivator.hasClass('exportFixedgridToXLSX'))
        exportToExcel(activator);

    if (jqActivator.hasClass('exportExcelDDElement')) exportToExcel(activator.childNodes[0]);
}

function validateAndUpdate(object, datagridId) {
    object.prev().find('span').text(after);

    evaluate(datagridId);
    validateRow(datagridId, object.closest("tr"));
}

function onTextChanged(e) {
    var thisElem = jQuery(this),
        currentName = thisElem.attr("name");

    if (currentName.startsWith(e.data.start)) {
        thisElem.attr("name", "Edited_" + currentName);

        // datepickers already have their original value inthe input element since at this point the
        // old value is not retrievable
        if (thisElem.is('input') && (!thisElem.attr('class') || thisElem.attr('class').indexOf('datepickerInput') < 0))
            thisElem.attr("originalValue", thisElem.val());
        else if (thisElem.is('select'))
            thisElem.attr("originalValue", thisElem.find('option[selected]').text());
    }
}

function addDataEditObservers(parent) {
    parent.find('textarea[name^="DE_"], input[name^="DE_"]').on('change keydown paste textInput', { start: 'DE_' }, onTextChanged);
    parent.find('select[name^="DE_"]').on('change', { start: 'DE_' }, onTextChanged);
    parent.find('textarea[name^="IR_"], input[name^="IR_"]').on('change keydown paste textInput', { start: 'IR_' }, onTextChanged);
    parent.find('select[name^="IR_"]').on('change', { start: 'IR_' }, onTextChanged);
}

function addValidateUpdateObservers(grid) {
    var table = grid,
        datagridId = table.id,
        j, jLen,
        tableInputs = doQuerySelectorAll('input', table);
    textareas = doQuerySelectorAll('textarea', table);

    // input text boxes and datepickers...
    for (j = 0, jLen = tableInputs.length;j < jLen;j++) {
        var input = tableInputs[j],
            inputClass = input.className;

        if (inputClass !== '' && inputClass.indexOf('datepickerInput') !== -1) {
            jQuery(input).datepicker({
                onClose: function() {
                    var datePicker = jQuery(this);

                    after = datePicker.datepicker("getDate");

                    if (before != after) validateAndUpdate(datePicker, datePicker.parents('.DataGridDiv table').attr('id'));
                },
                dateFormat: jQuery("#clientLocale").val().toLowerCase()
            });
        } else {
            jQuery(input).on('focusout', { datagridId: datagridId }, function(e) {
                var thisElem = jQuery(this);

                after = thisElem.val();

                if (before != after) validateAndUpdate(thisElem, e.data.datagridId);
            });
        }
    }

    // comment boxes
    for (j = 0, jLen = textareas.length;j < jLen;j++) {
        var textarea = textareas[j];

        jQuery(textarea).on('focusout', { datagridId: datagridId }, function(e) {
            var thisElem = jQuery(this);

            after = thisElem.val();

            if (before != after) validateAndUpdate(thisElem, e.data.datagridId);
        });
    }

    // selects...
    jQuery(doQuerySelectorAll('.inputRowSelect', table)).on('change', { datagridId: datagridId }, onSelectChanged);

    // SPM-24464 Firefox, unlike other browsers, does not trigger onchange event for select controls until said control loses focus.
    // Use keyup event instead.
    if (getFirefoxVersionNumber() !== 0) {
        jQuery(doQuerySelectorAll('.inputRowSelect', table)).on('keyup', { datagridId: datagridId }, onSelectChanged);
    }
}

// Does event hookups on loaded html as well as other run-once functions
function addObservers() {
    var IEVersion = getIEVersionNumber(),
        hasAjax = false,
        i, iLen,
        dataGridTables = doQuerySelectorAll('.DataGridDiv table'),
        sourceParams = doQuerySelectorAll('input.SourceParam'),
        reportID = doQuerySelector('[name="mainContent"] > input[name="id"]') ? doQuerySelector('[name="mainContent"] > input[name="id"]').value : undefined,
        submissionInProgress = false;
    // SPM-21781 and SPM-21755. Blame for more info.
    $$('.sortingLink').each(function(element) { element.observe('click', sort) });
    $$('.showHideColImg').each(function(element) { element.observe('click', toggleShowHideDropDown) });
    $$('.showHideColDDElement').each(function(element) { element.observe('click', showHideColumn) });

    jQuery(document)
        .on('focus', '.DataGridDiv table input', function() {
            var input = jQuery(this);

            if (input.attr('class') === 'datepickerInput hasDatepicker') {
                before = input.datepicker("getDate");
            } else {
                before = input.val();
            }
        }).on('focus', '.DataGridDiv table textarea', function() {
            before = this.value;
        }).on('focus', '.DataGridDiv table .inputRowSelect', function() {
            before = this.value;
        }).on('click', onDocumentClicked);

    addDataEditObservers(jQuery(document));

    if (!IsAdminViewPRMode()) {
        jQuery('form[name*="mainContent"]').submit(function() {
            if (submissionInProgress)
                return false;
            jQuery('.error').text("");
            validateOnSubmit();
            submissionInProgress = canSubmit;

            if (submissionInProgress)
                jQuery('#export_form input[type=submit]').prop('disabled', 'true');	// disable the export button

            return canSubmit;
        });
    }

    for (i = 0, iLen = dataGridTables.length;i < iLen;i++) {
        addValidateUpdateObservers(dataGridTables[i]);
    }

    if (IEVersion !== 7 && IEVersion !== 8 && IEVersion !== 9) {
        jQuery('.showHideColImg').each(function(idx, img) {
            var img = jQuery(img);
            var container = img.closest('.showHideContainer');

            container.css('visibility', 'hidden');

            img.closest('td').on({
                'mouseover': function(e) {
                    container.css('visibility', 'visible');
                },
                'mouseleave': function(e) {
                    if (container.find('.showHideColDD:first').is(':not(:visible)')) {
                        container.css('visibility', 'hidden');
                    }
                }
            })
        });
    }

    jQuery.ajaxSetup({
        cache: false
    });

    var hasAjax = false;
    jQuery('input.SourceParam').each(function() {
        var SourceParamInput = jQuery(this); //source picklist hidden input

        if (SourceParamInput.attr("id") != "") {
            var targetPL = jQuery(this).siblings('.NamePL');
            var sourceTable = jQuery(this).siblings('.SourceTable').val();
            var sourceIDColumn = jQuery(this).siblings('.SourceIDColumn').val();
            var sourceNameColumn = jQuery(this).siblings('.SourceNameColumn').val();
            var reportID = jQuery('[name="mainContent"]').children('input[name="id"]').val();
            var sortCol = jQuery(this).siblings('.SortCol').val();
            var sortDescending = jQuery(this).siblings('.SortDescending').val();
            var hideId = jQuery(this).siblings('.HideId').val();
            var select = jQuery(this).siblings('span').children('select');
            select.change(function() {
                jQuery(this).parent().siblings('.picklist-img[name="info"]').hide();
            });
            jQuery('input.FillsParameter').each(function() {

                if (jQuery(this).val() == "P_" + SourceParamInput.attr("id")) {
                    var srcSelect = jQuery(this).siblings('span').children('select');
                    SourceParamInput.val(srcSelect.val());
                    srcSelect.change(function() {
                        SourceParamInput.val(srcSelect.val());

                        filterPicklist(SourceParamInput, targetPL, sourceTable, sourceIDColumn, sourceNameColumn, reportID, sortCol, sortDescending, hideId);

                        clearDescendentPL(srcSelect, false);
                    });
                    hasAjax = true;
                }
            });
        }
    });

    jQuery('.TextControl > .SourceTable').each(function() {
        var sourceParamInput = jQuery(this);
        var sourceTable = sourceParamInput.val();
        var sourceNameColumn = sourceParamInput.siblings('.SourceNameColumn').val();
        var textInput = sourceParamInput.siblings('input[type="text"]');
        var reportID = jQuery('[name="mainContent"]').children('input[name="id"]').val();

        jQuery(textInput).autocomplete({
            source: function(request, response) {
                var paramMap = {};
                var paramFields = jQuery('#reporting_content input[type=hidden][name^=L_]');
                paramFields.each(function() {
                    var paramObj = jQuery(this);
                    var paramName = paramObj.attr('name').substring(2);
                    var paramVal = paramObj.val();

                    paramMap[paramName] = paramVal;
                });

                jQuery.post('reporting/searchField.do',
                    {
                        reportIdString: reportID,
                        sourceTable: sourceTable,
                        searchString: textInput.val(),
                        sourceNameColumn: sourceNameColumn,
                        params: paramMap
                    },
                    function(data) {
                        response(jQuery.map(data, function(item) {
                            return {
                                label: item.name,
                                value: item.value
                            }
                        }))
                    },
                    "json");

            },
            dataType: "json",
            cache: false,
            focus: function(event, ui) {
                return false;
            },
            select: function(event, ui) {
                this.value = ui.item.label;
                return false;
            }
        }).data("ui-autocomplete")._renderItem = function(ul, item) {
            return jQuery("<li></li>")
                .data("ui-autocomplete-item", item)
                .append(jQuery("<a></a>").attr("title", item.label).text(item.label)).appendTo(ul);
        };

    });

    expandPicklistWidth();

    if (hasAjax) {
        var flag = false,
            selectElems = doQuerySelectorAll('select');

        for (i = 0, iLen = selectElems.length;i < iLen;i++) {
            var select = selectElems[i];

            if (jQuery(select).siblings('input.FillsParameter').length) {
                var defaultValue = doQuerySelector('[defaultSelected="true"]', select);

                if (defaultValue != null && defaultValue.value !== select.value) {
                    flag = true;
                    break;
                }
            }
        }

        if (flag) {
            for (i = 0, iLen = selectElems.length;i < iLen;i++) {
                var s = jQuery(selectElems[i]);

                if (s.siblings('input.FillsParameter').length && s.siblings('input.SourceParam').length === 0) s.trigger('change');
            }
        }
    }

    jQuery(window).bind('windowResized', expandPicklistWidth);
}

function onSelectChanged(e) {
    var inputRow = jQuery(this);

    after = inputRow.val();

    if (before != after) {
        // selection value can still change without focus change so set before to after.
        // incase user stays focused but changes the value.
        before = after;
        validateAndUpdate(inputRow, e.data.datagridId);
    }
}

function expandPicklistWidth() {
    jQuery('select').each(function() {
        if (jQuery(this).hasClass('inputRowSelect') == false) {
            var row = jQuery(this);
            if (row.parents('#inquiry_form').length === 0) {
                row.width(row.parent().width());
            }
        }
    });
}

function arraysEqual(arr1, arr2) {
    if (arr1 == arr2) {
        return true;
    } else if (arr1 === undefined || arr2 === undefined || arr1.length !== arr2.length) {
        return false;
    }
    for (var i = 0;i < arr1.length;i++) {
        if (arr1[i] !== arr2[i]) {
            return false;
        }
    }
    return true;
}

function filterPicklist(SourceParamInput, targetPL, sourceTable, sourceIDColumn, sourceNameColumn, reportID, sortCol, sortDescending, hideId) {
    var paramValues = [SourceParamInput.val()];
    var paramNames = [SourceParamInput.attr("id")];

    jQuery('.SourceParam').each(function() {
        if (jQuery.inArray(jQuery(this).attr("id"), paramNames) == -1) {
            paramValues.push(jQuery(this).val());
            paramNames.push(jQuery(this).attr("id"));
        }
    });

    var selectPL = SourceParamInput.siblings('span').children('select');
    selectPL.data("paramValues", paramValues);
    selectPL.data("paramNames", paramNames);
    selectPL.parent().siblings('img.picklist-img[name="spinner"]').show();
    var className = selectPL.children('option').attr('class');
    selectPL.html("");

    jQuery.ajax({
        url: 'reporting/getFiltered.do',
        type: 'POST',
        dataType: 'json',
        data: {
            reportIdString: reportID, restrictParams: paramNames, restrictValues: paramValues,
            sourceTable: sourceTable, sourceIDColumn: sourceIDColumn, sourceNameColumn: sourceNameColumn, targetPL: targetPL.val(),
            sortCol: sortCol, sortDescending: sortDescending, includeStatus: true
        },
        traditional: true,
        retries: 3,
        success: function(resultList) {
            /* SPM-22715: Since this is an asynchronous AJAX call back, we cannot guarantee if the query parameters have been changed
             * during the interval between the firing of the AJAX call and its completion. As a result, we should only update the picklist
             * if we are certain the parameters are not changed. */
            if (arraysEqual(selectPL.data("paramValues"), paramValues) && arraysEqual(selectPL.data("paramNames"), paramNames)) {
                selectPL.html("");
                selectPL.parent().siblings('.picklist-img[name="spinner"]').hide();

                if (resultList.length > 0 && resultList[0].name === "_RowLimitReached" && resultList[0].value === "true") {
                    var msg = "Showing first " + (resultList.length - 1).toString() + " results";
                    selectPL.parent().siblings('.picklist-img[name="info"]').show();
                    selectPL.parent().siblings('.picklist-img[name="info"]').prop("alt", msg);
                    selectPL.parent().siblings('.picklist-img[name="info"]').prop("title", msg);
                }

                var start = resultList.length > 0 && resultList[0].name === "_RowLimitReached" ? 1 : 0;
                var options = [];
                options.push(jQuery("<option></option>").attr('class', className));
                var i;
                for (i = start;i < resultList.length;i++) {
                    var text;
                    if (hideId == "false") {
                        text = "(" + resultList[i].value + ") " + resultList[i].name;
                    } else {
                        text = resultList[i].name;
                    }
                    options.push(jQuery("<option></option>").attr('class', className).attr('value', resultList[i].value).text(text));
                }
                selectPL.append(options);
                expandPicklistWidth();
            }
        },
        error: function(request, status, error) {
            var res = request.responseText;
            //if there are too many rows, we don't want to show infinite spinner.
            if (res.indexOf("This pick list exceeds the maximum number of rows") > -1) {
                selectPL.parent().siblings('.picklist-img[name="spinner"]').hide();
                var msg = "There are too many rows returned by query";
                selectPL.parent().siblings('.picklist-img[name="info"]').show();
                selectPL.parent().siblings('.picklist-img[name="info"]').prop("alt", msg);
                selectPL.parent().siblings('.picklist-img[name="info"]').prop("title", msg);
            }
            else if (this.retries > 0) {
                this.retries--;
                jQuery.ajax(this);
            }

        }
    });
}

//Parameter 'parent' is the upstream picklist that was changed, need to clear selection for all downstream picklists
function clearDescendentPL(root, keepOptions) {
    jQuery('input.SourceParam').each(function() {
        if ("P_" + jQuery(this).attr("id") == root.siblings('input.FillsParameter').val()) {
            var childSelect = jQuery(this).siblings('span').children('select');
            childSelect.prop("selectedIndex", 0);
            if (!keepOptions) {
                if (getIEVersionNumber() == 8) {
                    var selectElement = childSelect[0];

                    if (selectElement.options.length > 1) {
                        selectElement.options.length = 1;
                    }
                }
                else {
                    childSelect.children('option').each(function() {
                        if (jQuery(this).text() != "") {
                            jQuery(this).remove();
                        }
                    });
                }
            }

            clearDescendentPL(childSelect, false);
        }
    });
}

exportClicked = false;

function exportToExcel(activator) {

    if (exportClicked)
        return;

    exportClicked = true;
    // Submit 'pdfExport' form because it submits original values (i.e. not necessarily what you see on the screen)
    var exportForm = document.getElementById('pdfExportForm');
    var oldAction = exportForm.action;

    if (Element.hasClassName(activator, 'exportDatagridToXLS')) {
        exportForm.action = 'exportDatagridToXLS.do';
    }
    else if (Element.hasClassName(activator, 'exportDatagridToXLSX')) {
        exportForm.action = 'exportDatagridToXLSX.do';
    }
    else if (Element.hasClassName(activator, 'exportFixedgridToXLS')) {
        exportForm.action = 'exportFixedgridToXLS.do';
    }
    else if (Element.hasClassName(activator, 'exportFixedgridToXLSX')) {
        exportForm.action = 'exportFixedgridToXLSX.do';
    }
    exportForm.exportName.value = activator.name;
    exportForm.submit();
    exportForm.action = oldAction;
    setTimeout(enableExport, 200);
}

function enableExport() {
    exportClicked = false;
}

function getReportID() {
    var idElement = $$('input[type="hidden"][name="id"]')[0];
    return idElement.getValue();
}

function hideEmptyHeaderRows() {
    var i, iLen,
        headerRows = doQuerySelectorAll('.DGHeaderRow');

    for (i = 0, iLen = headerRows.length;i < iLen;i++) {
        var row = headerRows[i],
            tableId = jQuery(row).closest('table').attr('id'),
            shouldHide = true,
            child = row.children,
            col,
            childLength = child.length;

        for (col = 0;col < childLength;col++) {
            if (HiddenColumnsManager.isTableColumnVisible(tableId, col) && !jQuery(child[col]).hasClass('Empty')) {
                //neither initially hidden nor empty
                shouldHide = false;
                break;
            }
        }

        if (shouldHide) {
            for (col = 0;col < childLength;col++) {
                if (HiddenColumnsManager.isTableColumnVisible(tableId, col)) child[col].style.display = 'none';
            }
        }
    }
}

function applyHeaderColourToDropDowns() {
    jQuery('.showHideContainer').each(function(idx, container) {
        var container = jQuery(container);
        container.find('.showHideColDD').css('border-color', container.css('color'));
    });
}

// Hides the show-hide columns drop down menu
function toggleShowHideDropDown(event) {
    var self = jQuery(this);
    var root = self.closest(".showHideContainer");
    var dropDownBox = jQuery('.showHideColDD', root);

    // This represents the state the dd should be in after this function
    var isOpen = !dropDownBox.is(':visible');

    // Now show the outline of the actual button
    if (isOpen) {
        dropDownBox.show();
        self.addClass('showHideColImgDivOpen');
    }
    else {
        dropDownBox.hide();
        self.removeClass('showHideColImgDivOpen');
    }
}

// Shows or hides a column when the menu item is clicked
function showHideColumn(event) {
    var column = event.target;

    // We could have possibly clicked on the checkmark image... somehow when we bind
    // the div's click to this event we end up binding the image as well, which is fine 
    // since we want to toggle even when clicking the check-mark image
    if (column.className !== 'showHideColDDElement') {
        showHideCB(column.up('.showHideColDDElement'));
    } else {
        showHideCB(column);
    }

    // Update the Header Padding
    $$('.showHideColDDElement').each(function(element) {
        updateHeaderPadding(element);
    });
}

function updateHeaderPadding(showHideDivElem) {
    var table = showHideDivElem.up('td').down('table');
    var tableid = table.id;
    var tbody = table.getElementsByTagName('tbody')[0];
    var rows = tbody.childElements();
    var firstRow = undefined;
    if (rows.length > 0)
        firstRow = rows[0];

    if (firstRow && firstRow.hasClassName("DGHeaderRow") && !firstRow.hasClassName("frozenHeader")) {
        var maxVisible = 0;
        for (col = 0;col < firstRow.childElements().length;col++) {
            // Checking to see if the column is visible				
            var headerVisible = HiddenColumnsManager.isTableColumnVisible(tableid, col);

            if (headerVisible)
                maxVisible = col;
        }

        //Set padding to last element
        setPaddingsForShowHideColumn(firstRow, maxVisible);
    }
}

function setPaddingsForShowHideColumn(row, maxVisible) {
    //Set padding to last element
    for (col = 0;col < row.childElements().length;col++) {
        if (col == maxVisible)
            jQuery(row.childElements()[col]).css('padding-right', '30px');
        else
            jQuery(row.childElements()[col]).css('padding-right', '');
    }
}

var originalColumnWidths = {};
var allowHiding = true;

function getColumnIsVisible(grid, colpos) {
    var container = grid.find('.showHideContainer');
    var menuItems = container.find('.showHideColDDElement');

    var menuItem = jQuery(menuItems.get(colpos));
    return !(menuItem.find('img').css('visibility') == 'hidden');
}

function setColumnIsVisible(grid, colpos, visibilityStr) {
    var container = grid.find('.showHideContainer');
    var menuItems = container.find('.showHideColDDElement');

    var menuItem = jQuery(menuItems.get(colpos));
    menuItem.find('img').css('visibility', visibilityStr);
}

function showHideCB(showHideDivElem) {
    var colpos = jQuery(showHideDivElem).find('input').val();
    var grid = jQuery(showHideDivElem).closest('div.DataGridDiv');

    var displayColumn = !getColumnIsVisible(grid, colpos);//toggling the column visible state here

    var table = grid.closest('td').find('table');
    var tableid = table.attr('id');

    var allCheckmarkImgs = jQuery(showHideDivElem).closest('td').find('img.labelCheckImg');
    //If all but 1 column are hidden disallow hiding more columns
    var hiddenCount = 0;
    for (var i = 0;i < allCheckmarkImgs.length;i++) {
        if (jQuery(allCheckmarkImgs.get(i)).css('visibility') == 'hidden')
            hiddenCount++;
    }

    allowHiding = !(allCheckmarkImgs.length - 1 == hiddenCount);

    if (!allowHiding && !displayColumn)
        return;

    setVisibleStateForColumn(grid, colpos, displayColumn);

    trackColumnVisibleState(jQuery(showHideDivElem), displayColumn, tableid, colpos);

    if (isInternetExplorer() || isSafari()) {
        HandleIEandSafariColumnWidths(grid.find('tbody').find('th'));
    }

    var frozenArea = jQuery(showHideDivElem).closest(".frozen-area");
    if (frozenArea.length == 1) {
        synchHeaderCellsOfDataGrid(frozenArea);
        updateTableHeaders(); //this will keep the headers in sync with the columns, but may make the dropdown move around
    }

    var frozenArea = jQuery(showHideDivElem).closest(".frozen-area");
    if (frozenArea.length == 1) {
        synchHeaderCellsOfDataGrid(frozenArea);
        updateTableHeaders(); //this will keep the headers in sync with the columns, but may make the dropdown move around
    }

}

function trackColumnVisibleState(showHideDivElem, displayColumn, tableid, colpos) {

    var displayValue = displayColumn == true ? 'visible' : 'hidden';

    // Keep track of everything in a giant div element; subdivs signifying table+pos of the
    // columns that we want to hide
    if (displayColumn) {
        HiddenColumnsManager.removeFromHiddenColsDiv(tableid, colpos);
    } else {
        HiddenColumnsManager.addToHiddenColsDiv(tableid, colpos);
    }
    showHideDivElem.find('img').css('visibility', displayValue);
}

function setVisibleStateForColumn(grid, colpos, displayColumn) {

    var tableid = grid.find('table').attr('id');

    var styledisplay = displayColumn == true ? '' : 'none';
    var rows = grid.find('tbody').children();
    for (var row = 0;row < rows.length;row++) {

        var curRow = jQuery(rows[row]);

        if (curRow.hasClass("DGHeaderRow") && !curRow.hasClass("frozenHeader")) {
            jQuery(curRow.children().get(colpos)).css('display', styledisplay);
            jQuery(jQuery(grid.find('colgroup')[0]).children()[colpos]).css('display', styledisplay);
        }
        else if (curRow.hasClass("_Section")) {

            toggleSectionVisibility(colpos, rows, row, displayColumn, tableid);
        }
        else {
            var cols = curRow.children();
            jQuery(cols[colpos]).css('display', styledisplay);
        }
    }
}

function toggleSectionVisibility(colpos, rows, row, displayColumn, tableid) {
    var hideSection = true;
    var cols = jQuery(rows[row]).children();

    for (col = 0;col < cols.length;col++) {
        var cell = jQuery(cols[col]);
        var showColumn = (col == colpos) ? displayColumn : HiddenColumnsManager.isTableColumnVisible(tableid, col);

        // hide section break if all cells are empty
        if (showColumn && !jQuery(cell).is(':empty')) {
            hideSection = false;
            break;
        }
    }

    for (col = 0;col < cols.length;col++) {
        cell = jQuery(cols[col]);

        if (hideSection) {
            cell.css('display', 'none');
        } else {
            showColumn = (col == colpos) ? displayColumn : HiddenColumnsManager.isTableColumnVisible(tableid, col);

            cell.css('display', showColumn ? '' : 'none');
        }
    }
}

function HandleIEandSafariColumnWidths(allColumnHeaders) {
    // The following code is necessary for IE and would be redundant in other browsers
    // has a problem in re-scaling column widths
    var widths = originalColumnWidths[tableid];

    // save original allColumnHeaders widths
    if (widths == null) {
        widths = new Array(allColumnHeaders.length);

        for (var i = 0;i < allColumnHeaders.length;i++) {
            widths[i] = parseFloat(allColumnHeaders[i].style.width);
        }

        originalColumnWidths[tableid] = widths;
    }

    var allChecmarkImgs = checkmarkImg.up('td').getElementsBySelector('img.labelCheckImg');
    var sum = 0;

    for (var i = 0;i < allChecmarkImgs.length;i++) {
        if (allChecmarkImgs[i].style.visibility != 'hidden') {
            sum += widths[i];
        }
    }

    if (sum != 0) {
        for (var i = 0;i < allColumnHeaders.length;i++) {
            allColumnHeaders[i].style.width = ((widths[i] / sum) * 100) + '%';
        }
    }

    if (8 == getIEVersionNumber())
        setShowHideContainer(table[0], allColumnHeaders);
}

//this encapsulates the manipulation of the hiddenCols div for show/hide functionality
var HiddenColumnsManager = function() {
    var hiddenColsDivId = "hiddenCols";
    var hiddenColsBatchDivId = "hiddenColsBatch";

    var hideColsDiv;
    var hideColsDivBatch;

    var pub = {};  //the functions exposed outside of this object
    pub.initialize = function() {

        hideColsDiv = document.getElementById(hiddenColsDivId);
        hideColsDivBatch = document.getElementById(hiddenColsBatchDivId);
        //ensure this div exists, for show/hide functionality to work
        if (!hideColsDiv) {
            var div = document.createElement("div");
            div.style.display = 'none';
            div.setAttribute("id", hiddenColsDivId);
            document.body.appendChild(div);
        }

        jQuery(".showHideColDDElement").each(function() {
            var showHideDivElem = $(this);
            var checkmarkImg = showHideDivElem.down('img');
            var isHidden = checkmarkImg.style.visibility == 'hidden';
            var table = showHideDivElem.up('td').down('table');
            var tableid = table.id;
            var colpos = showHideDivElem.down('input').value;

            updateHiddenColsDiv(tableid, colpos, isHidden);
        });
    }

    pub.isTableColumnVisible = function(tableid, col) {
        var id = getId(tableid, col);

        var hideColDiv = document.getElementById(id);
        return (hideColDiv == null);
    }

    pub.removeFromHiddenColsDiv = function(tableid, colpos) {
        updateHiddenColsDiv(tableid, colpos, false);
    }

    pub.addToHiddenColsDiv = function(tableid, colpos) {
        updateHiddenColsDiv(tableid, colpos, true);
    }

    function updateHiddenColsDiv(tableid, colpos, isHidden) {
        // Generate a unique id based on table and column position
        var id = getId(tableid, colpos);

        // Remove the element if it exists, in case we somehow manage to add it twice
        var hideColDiv = document.getElementById(id);
        if (hideColDiv != null)
            hideColsDiv.removeChild(hideColDiv);
        if (isHidden)
            hideColsDiv.appendChild(createHiddenColDiv(tableid, colpos));


        if (hideColsDivBatch != null) {
            var hideColDivBatch = document.getElementById(getBatchId(tableid, colpos));
            if (hideColDivBatch != null)
                hideColsDivBatch.removeChild(hideColDivBatch);
            if (isHidden)
                hideColsDivBatch.appendChild(createHiddenColDivBatch(tableid, colpos));
        }

    }

    function createHiddenColDiv(tableid, colpos) {
        var hideColDiv = document.createElement('div');

        hideColDiv.setAttribute("id", getId(tableid, colpos));
        hideColDiv.innerHTML = "<input type=\"hidden\" name=\"colsToHide[" + tableid + "][" + colpos + "]\" value=\"true\" />";

        return hideColDiv;
    }

    function createHiddenColDivBatch(tableid, colpos) {
        var hideColDiv = document.createElement('div');
        hideColDiv.setAttribute("id", getBatchId(tableid, colpos));
        hideColDiv.innerHTML = "<input type=\"hidden\" name=\"colsToHide[" + tableid + "][" + colpos + "]\" value=\"true\" />";
        return hideColDiv;
    }

    function getId(tableid, colpos) {
        return tableid + ";" + colpos;
    }

    function getBatchId(tableid, colpos) {
        return "Batch " + tableid + ";" + colpos;
    }

    return pub;
}();

// IE8 has issues trying to calculate column widths with a given percentage when hidden columns are involved.
// Tables may or may not extend to the full width of its container. This function forces the right-most column
// to extend all the way to the right.
function setShowHideContainer(table, allColumnHeaders) {
    if (8 != getIEVersionNumber())
        return;

    var showHideContainer = jQuery(table).parent('div').find('.showHideContainer');
    if (showHideContainer.length === 0)
        return;

    var lastVisibleColumn;
    for (var i = table.getElementsByTagName('th').length - 1;i >= 0;--i) {
        if (jQuery(allColumnHeaders[i]).is(':visible')) {
            lastVisibleColumn = allColumnHeaders[i];
            break;
        }
    }

    // use up all the remaining space
    lastVisibleColumn.style.width = '100%';
}

var columnIndex = null;
var evenRowSuffix = "_Even";
var oddRowSuffix = "_Odd";
var descending = true;
var suppressPartitionValues = false;
var sortcolumnContent = new Array();
var sortcolumnIndex = new Array();
var unsortcolumnIndex = new Array();
var columnTypes = new Array();

function sort(event) {
    event.preventDefault();
    var link = event.target;
    descending = link.hasClassName("reporting_sortingDesc");
    var tbody = link.up('tr').up('tbody');

    suppressPartitionValues = tbody.up('table').hasClassName("SuppressPartitionValues");

    var rows = tbody.childElements();
    var sectionRow = rows.detect(isSectionRow);

    var headerRow = tbody.immediateDescendants()[0];
    setHeaderColumnTypes(headerRow);
    setPartionInfo(headerRow);

    var sortedRows = undefined;
    updateColumnIndex(link);

    var isOddFirstRow = getIsOddFirstRow(rows);

    sortedRows = sortTable(rows);

    var firstRowProcessed = false;
    var isOddRow = true;

    sortedRows.each(function(element) {
        if (!isSectionRow(element) && !isHeaderRow(element) && !isInputRow(element) && !isComputedRow(element)) {

            var oldClassNames = element.className.split(" ");

            var nonSuffixClassName = getNonSuffixClassName(oldClassNames);

            element.removeClassName(element.className);

            if (oldClassNames.indexOf("pending") > -1)
                element.addClassName("pending");

            if (!firstRowProcessed) {
                isOddRow = isOddFirstRow;
                firstRowProcessed = true;
            }

            if (isOddRow) {
                element.addClassName(nonSuffixClassName + oddRowSuffix);
            }
            else {
                element.addClassName(nonSuffixClassName + evenRowSuffix);
            }

            isOddRow = !isOddRow;
        }
        else if (isHeaderRow(element)) {
            for (var i = 0;i < unsortcolumnIndex.length;i++) {
                var currentCell = element.immediateDescendants()[unsortcolumnIndex[i]].immediateDescendants()[0];

                if (!currentCell)
                    continue;

                if (unsortcolumnIndex[i] == columnIndex) {
                    if (currentCell.hasClassName("reporting_sortingNone")) {
                        currentCell.toggleClassName("reporting_sortingNone");
                        currentCell.toggleClassName("reporting_sortingDesc");
                    }
                    else {
                        currentCell.toggleClassName("reporting_sortingDesc");
                        currentCell.toggleClassName("reporting_sortingAsc");
                    }

                }
                else {
                    if (currentCell.hasClassName("reporting_sortingDesc")) {
                        currentCell.toggleClassName("reporting_sortingDesc");
                        currentCell.toggleClassName("reporting_sortingNone");

                    }
                    else if (currentCell.hasClassName("reporting_sortingAsc")) {
                        currentCell.toggleClassName("reporting_sortingAsc");
                        currentCell.toggleClassName("reporting_sortingNone");
                    }
                }
            }


        }

        tbody.insert(element);
    });
    sortcolumnContent = new Array();
    sortcolumnIndex = new Array();
    unsortcolumnIndex = new Array();

    updateTableHeaders();
    synchHeaderCells();
}

function getIsOddFirstRow(rows) {
    for (var i = 0;i < rows.length;++i) {
        if (rows[i].className.endsWith(evenRowSuffix))
            return false;

        if (rows[i].className.endsWith(oddRowSuffix))
            return true;
    }
}

function setHeaderColumnTypes(header) {
    for (var i = 0;i < header.childNodes.length;++i) {
        var columnNode = header.childNodes[i];
        var hiddenNode = columnNode.childNodes[columnNode.childNodes.length - 1]; // lastChild

        // copyInquiryColumn
        if (!hiddenNode)
            continue;

        var columnTypeNode = hiddenNode.childNodes[0];  // firstChild

        columnTypes[i] =
            columnTypeNode.innerText ? columnTypeNode.innerText :
                columnTypeNode.textContent ? columnTypeNode.textContent :
                    "";
    }
}

function setPartionInfo(row) {
    var length1 = 0;
    var length2 = 0;
    var rowArray = row.childElements();
    for (var i = 0;i < rowArray.length;i++) {
        if (isSortedColumn(rowArray[i])) {
            sortcolumnContent[length1] = cellValue(rowArray[i]);
            sortcolumnIndex[length1] = i;
            length1++;
        }
        else {
            unsortcolumnIndex[length2] = i;
            length2++;
        }
    }
}

function isSortedColumn(element) {
    return element.hasClassName("sorted");
}

function updateColumnIndex(link) {
    var allColumns = link.up('tr').childElements();
    var currentColumn = link.up('th');
    var index = 0;

    allColumns.detect(function(element) {
        if (element == currentColumn) {

            return true;
        } else {
            index++;
            return false;
        }
    });

    columnIndex = index;
}

function getNonSuffixClassName(classNames) {
    for (var i = 0;i < classNames.length;i++) {
        if (classNames[i].endsWith(evenRowSuffix))
            return classNames[i].substring(0, classNames[i].length - evenRowSuffix.length);
        else if (classNames[i].endsWith(oddRowSuffix))
            return classNames[i].substring(0, classNames[i].length - oddRowSuffix.length);
    }

    return "";
}

function sortTable(rows) {
    var allRows = new Array();
    var gridRows = new Array();
    var tempRows = new Array();
    var emptyRows = new Array();
    var inputRows = new Array();
    var length = 0;
    var inputTop = false;
    var computedRow;
    var headerRowCount = 0;

    rows.each(function(element, index) {
        if (isHeaderRow(element)) {
            headerRowCount++;
        }
        if (isInputRow(element)) {
            inputTop = index == headerRowCount;
            inputRows = inputRows.concat(new Array(element));
        }
        else if (isComputedRow(element)) {
            computedRow = element;
        }
        else if (isEmptyRow(element) && !isSectionRow(element)) {
            emptyRows = emptyRows.concat(new Array(element));
            element.remove();
        }
        else if (hasPartionChanged(element)) {
            gridRows = sortWithinRegion(gridRows);
            if (descending)
                gridRows = gridRows.concat(emptyRows);
            else
                gridRows = emptyRows.concat(gridRows);
            allRows = allRows.concat(gridRows);
            gridRows = new Array();
            emptyRows = new Array();
            length = 0;

            if (isSectionRow(element) || isHeaderRow(element)) {
                allRows.push(element);
            }
            else {
                gridRows[length] = element;
                length++;
            }
        }
        else {
            gridRows[length] = element;
            length++;
        }
    });

    gridRows = sortWithinRegion(gridRows);
    if (descending)
        gridRows = gridRows.concat(emptyRows);
    else
        gridRows = emptyRows.concat(gridRows);

    allRows = allRows.concat(gridRows);

    // Input Row must either be the last row or the first row (after the header) 
    // depending on the settings done by admin on the client side. 
    if (inputRows.length > 0) {
        if (inputTop) {
            if (isHeaderRow(allRows[0])) {
                var dataRows = allRows.splice(1, allRows.length - 1);
                allRows = allRows.concat(inputRows);
                allRows = allRows.concat(dataRows);
            } else {
                allRows = inputRows.concat(allRows);
            }
        } else {
            allRows = allRows.concat(inputRows);
        }
    }

    // Computed Row must always be the last row regardless of the values it has. 
    // It should always be after the input row if applicable. 
    if (computedRow !== undefined)
        allRows = allRows.concat(new Array(computedRow));

    return allRows;
}

function hasPartionChanged(row) {
    if (isSectionRow(row) || isHeaderRow(row)) {
        return true;
    }

    var partitionChanged = false;
    for (var i = 0;i < sortcolumnIndex.length;i++) {
        var current = sortcolumnIndex[i];

        var cellVal = cellValue(row.cells[current]);
        if (cellVal != "" && cellVal != sortcolumnContent[current]) {
            for (var j = 0;j < sortcolumnIndex.length;j++) {
                var future = sortcolumnIndex[j];
                sortcolumnContent[future] = cellValue(row.cells[future]);
            }
            partitionChanged = true;
        }
    }

    return partitionChanged;
}

function sortWithinRegion(rows) {
    if (rows.length <= 1)
        return rows;

    var sortedRows = null;

    sortedRows = rows.sort(function(a, b) {
        var valueA = sortByValue(a);
        var valueB = sortByValue(b);

        var result = valueA < valueB ? -1 : valueA > valueB ? 1 : 0;

        if (descending) {
            result = result * -1;
        }

        return result;
    });

    if (suppressPartitionValues)
        updateSuppressPartitionValues(sortedRows);

    rows.each(function(element) {
        element.remove();
    });
    return sortedRows;
}

function sortByValue(element) {
    var text = cellValue(element.childNodes[columnIndex]);
    return getValue(text, columnIndex);
}

function getValue(text, index) {
    if (!text)
        return text;

    if (columnTypes[index] == "NUMERIC") {
        var parsedFloatValue = parseFloat(text.replace(",", ""));
        if (!isNaN(parsedFloatValue)) {
            return parsedFloatValue;
        }
        else {
            return Number.MIN_VALUE;
        }
    }

    if (columnTypes[index] == "DATE") {
        var parsedFloatValue = parseFloat(text);
        if (!isNaN(parsedFloatValue)) {
            return parsedFloatValue;
        }
        else {
            return Number.MIN_VALUE;
        }
    }

    return text.toLowerCase();
}

function updateSuppressPartitionValues(sortedRows) {
    var newHeader = new Array();
    for (var row = 0;row < sortedRows.length;++row) {
        var rowElement = sortedRows[row];

        for (var col = 0;col < sortcolumnIndex.length;++col) {
            var sortColumn = sortcolumnIndex[col];

            if (newHeader[sortColumn] != null)
                continue;

            var columnNode = rowElement.childNodes[sortColumn];
            if (cellValue(columnNode) != "" && null == newHeader[sortColumn])
                newHeader[sortColumn] = columnNode;
        }
    }

    var currentHeader = sortedRows[0];
    for (var col = 0;col < sortcolumnIndex.length;++col) {
        var sortColumn = sortcolumnIndex[col];

        var headerColNode = currentHeader.childNodes[sortColumn];
        if (cellValue(headerColNode) != "" || null == newHeader[sortColumn])
            continue;

        // swap currentHeader with newHeader
        var firstChild = headerColNode.firstChild;
        while (headerColNode.firstChild) {
            newHeader[sortColumn].appendChild(headerColNode.removeChild(headerColNode.firstChild));

            //Swap the sortdata attribute 
            var newHeaderSortDataAttr = newHeader[sortColumn].getAttribute('sortdata');
            var headerColNodeSortDataAttr = headerColNode.getAttribute('sortdata');
            newHeader[sortColumn].setAttribute('sortdata', headerColNodeSortDataAttr);
            headerColNode.setAttribute('sortdata', newHeaderSortDataAttr);
        }
        while (newHeader[sortColumn].firstChild != firstChild) {
            headerColNode.appendChild(newHeader[sortColumn].removeChild(newHeader[sortColumn].firstChild));
        }
    }
}

function cellValue(element) {
    if (element == null)
        return "";

    var value =
        element.hasAttribute('sortData') ? element.getAttribute('sortData') :
            element.firstChild.innerText ? element.firstChild.innerText :
                element.firstChild.textContent ? element.firstChild.textContent :
                    "";

    return value;
}

function isInputRow(element) {
    return element.hasClassName('InputRow');
}

function isComputedRow(element) {
    return element.hasAttribute('id') && element.identify().search('computed_row_') > -1;
}

function isEmptyRow(row) {
    var concernedCell = row.immediateDescendants()[columnIndex];

    if (isHeaderRow(row) || isSectionRow(row))
        return concernedCell.innerHTML == "";
    else
        return concernedCell.innerHTML == "" || (!concernedCell.hasAttribute('sortdata'));
}

function isNumeric(text) {
    var numericRegex = /^(-)?(\d*)(\.?)(\d*)$/;
    return text.match(numericRegex);
}

function isHTML(value) {
    var opening = value.indexOf("<");
    return (opening != -1);
}

function isSectionRow(element) {
    return element.className.endsWith("_Section");
}

function isHeaderRow(element) {
    var reg = new RegExp("DisplayStyle[0-9]+_Header");
    return reg.exec(element.className) != null;
}

function initInquiryCopyForGrid(grid) {
    jQuery(grid).find('.copy').bind('click', function() {
        copyInquiryClick(this);
    });
}

function initInquiryCopy() {
    jQuery('.copy').bind('click', function() {
        copyInquiryClick(this);
    });
}

function copyInquiryClick(copyElement) {
    var selectionStart = document.getElementById('comment').selectionStart;
    var selectionEnd = document.getElementById('comment').selectionEnd;

    copyRowToInquiryComment(jQuery(copyElement).parent(), selectionStart, selectionEnd);
}

function copyRowToInquiryComment(parentElement, selectionStart, selectionEnd) {
    var copyingRowElement = parentElement.closest('tr');
    var headers = undefined;

    var grid = jQuery(parentElement).closest('div.DataGridDiv');
    headers = grid.find('.DGHeaderRow').first().find('th');

    var inquiryHeaders = [];

    // skip the first header since it's the empty one for the copy icon column
    for (i = 0;i < headers.length;i++) {
        inquiryHeaders[i] = undefined;
        if (getColumnIsVisible(grid, i)) {
            inquiryHeaders[i] = headers.eq(i).find('div').first().text();
        }
    }

    var inquiryComment = '[';
    var rowCells = jQuery(copyingRowElement).find('td');
    for (i = 0;i < inquiryHeaders.length;i++) {
        if (inquiryHeaders[i] != null) {
            var cellValue = null;
            if (rowCells.eq(i).children().length == 0) {
                cellValue = rowCells.eq(i).text();
            } else {
                var inputElement = rowCells.eq(i).find('input');
                var commentTextAreaElement = rowCells.eq(i).find('textarea');
                if (inputElement && inputElement.length > 0) {
                    if (inputElement.attr('name').startsWith("Edited_"))
                        cellValue = inputElement.attr('originalValue');
                    else
                        cellValue = inputElement.val();
                }
                else if (commentTextAreaElement && commentTextAreaElement.length > 0) {
                    cellValue = commentTextAreaElement.text();
                }
                else { // editable dropdown
                    var selectElement = rowCells.eq(i).find('select');
                    if (selectElement && selectElement.length > 0) {
                        if (selectElement.attr('name').startsWith("Edited_"))
                            cellValue = selectElement.attr('originalValue');
                        else
                            cellValue = selectElement.find('option[selected]').text();
                    } else { // editable dropdown
                        var anchorElement = rowCells.eq(i).find('a');
                        if (anchorElement && anchorElement.length > 0) {
                            cellValue = anchorElement.text();
                        }
                    }
                }
            }
            if (cellValue != null)
                inquiryComment += inquiryHeaders[i] + ': ' + cellValue + ' ';
        }
    }

    inquiryComment = inquiryComment.trim() + ']';

    // use the selectionStart and selectionEnd to insert the text in the start and end locations.
    var commentElement = jQuery('#comment');
    var commentValue = commentElement.val();

    if (commentValue.length > selectionEnd || selectionStart < selectionEnd) {
        // Replace the current selection/ caret position
        // If they are both one value the text get's inserted, if they are different the text will be replaced.
        var firstPart = commentValue.substring(0, selectionStart);
        var lastPart = commentValue.substring(selectionEnd, commentValue.length);
        commentValue = firstPart + inquiryComment + lastPart;
    }
    else {
        // Append to the end if the caret is in the end position and no highlighted text.
        commentValue = commentValue + ' ' + inquiryComment;
    }

    commentValue = commentValue.trim();
    commentElement.val(commentValue);
    jQuery('#inquiry_form').show();

    commentElement.scrollTop(commentElement[0].scrollHeight - commentElement.height());

    // If nothing was selected and the cursor hasn't moved after adding the text, then move it manually
    if (selectionStart === selectionEnd && commentElement[0].selectionStart === selectionStart) {
        var cursorPosition = selectionStart + inquiryComment.length;

        if (commentElement[0].setSelectionRange) {
            commentElement[0].setSelectionRange(cursorPosition, cursorPosition);
        }
        else if (commentElement[0].createTextRange) {
            var range = commentElement[0].createTextRange();
            range.moveEnd('character', cursorPosition);
            range.moveStart('character', cursorPosition);
        }
    }

    var inquireJQueryObject = jQuery("#inquire");
    if (!inquireJQueryObject.hasClass("selected"))
        inquireJQueryObject.addClass("selected");
}

function initTableHeaders() {
    /// Disable for IE7 and IE8
    var IEVersion = getIEVersionNumber();
    if (IEVersion == 7 || IEVersion == 8)
        return;

    var frozenHeaderRow;
    var templateHeaderRow;
    var showHideContainer;
    jQuery(".frozen-area").each(function() {

        templateHeaderRow = jQuery(".frozen-header:first", this);

        frozenHeaderRow = templateHeaderRow.clone();
        frozenHeaderRow.addClass("frozenHeader");
        frozenHeaderRow.css("width", templateHeaderRow.width())
        templateHeaderRow.after(frozenHeaderRow);
        templateHeaderRow.addClass("frozenTemplate");

        templateHeaderRow.resize(
            function() {
                synchCells(templateHeaderRow, frozenHeaderRow);
            }
        ).trigger("resize");
    });

    jQuery(window)
        .scroll(updateTableHeaders)
        .trigger("scroll");

    jQuery(window)
        .resize(updateTableHeaders)
        .resize(synchHeaderCells)
        .trigger("resize");
}

function updateTableHeaders() {
    jQuery(".frozen-area").each(function() {
        var el = jQuery(this),
            scrollTop = jQuery(window).scrollTop(),
            scrollLeft = jQuery(window).scrollLeft(),
            frozenTemplate = jQuery(".frozenTemplate", this),
            frozenHeader = jQuery(".frozenHeader", this),
            showHideContainer = jQuery(".showHideContainer", el),
            parentTable = frozenHeader.closest("table"),
            templateOffset = frozenTemplate.offset();

        if ((scrollTop > templateOffset.top) && (scrollTop < parentTable.offset().top + parentTable.outerHeight() - frozenHeader.outerHeight())) {
            frozenHeader.css("visibility", "visible");
            frozenTemplate.css("visibility", "hidden");
            frozenHeader.css("width", window.getComputedStyle(el[0]).width);

            var borderLeft = jQuery("th", frozenTemplate).css("border-left-width");
            if (borderLeft) {
                frozenHeader.css("left", templateOffset.left - scrollLeft);
            } else {
                frozenHeader.css("left", templateOffset.left - scrollLeft);
            }

            if (!showHideContainer.hasClass("frozenShowHideContainer")) {
                showHideContainer.addClass("frozenShowHideContainer");
            }
            showHideContainer.css("right", getRightOffset(el) + +getRightPadding(el));
        } else {
            frozenHeader.css("visibility", "hidden");
            frozenTemplate.css("visibility", "visible");

            if (showHideContainer.hasClass("frozenShowHideContainer")) {
                showHideContainer.removeClass("frozenShowHideContainer");
                showHideContainer.css("right", "");
            }
        };
    });
}

function getRightPadding(jQueryComponent) {
    var val = jQueryComponent.css("padding-right");
    if (val) {
        val = val.replace("px", "");
    }
    return val;

}

function getRightOffset(jQueryComponent) {
    return (jQuery(window).width() + jQuery(window).scrollLeft() - (jQueryComponent.offset().left + jQueryComponent.outerWidth()));
}

function synchHeaderCells() {
    jQuery(".frozen-area").each(function() {
        synchCells(jQuery(".frozenTemplate", this), jQuery(".frozenHeader", this));
    });
}

function synchHeaderCellsOfDataGrid(dataGrid) {
    synchCells(jQuery(".frozenTemplate", dataGrid), jQuery(".frozenHeader", dataGrid));
}

function synchCells(templateHeaderRow, frozenHeaderRow) {
    var frozenCells = jQuery("th", frozenHeaderRow);
    var templateCells = jQuery("th", templateHeaderRow);

    for (var i = 0;i < frozenCells.length;i++) {
        jQuery(frozenCells[i]).css("width", window.getComputedStyle(templateCells[i]).width);
        jQuery(frozenCells[i]).css("padding-right", jQuery(templateCells[i]).css("padding-right"));
    }
}

function isChrome() {
    var ua = navigator.userAgent.toLowerCase();
    return ua.indexOf("chrome") != -1;
}

function isSafari() {
    var ua = navigator.userAgent.toLowerCase();
    return ua.indexOf("chrome") == -1 && ua.indexOf("safari") != -1;
}

function isInternetExplorer() {
    return navigator.appName == "Microsoft Internet Explorer";
}

function showInvalidUrlWarning(url) {
    alert(jQuery('#invalidUrlMsg').val() + ": " + url);
}
