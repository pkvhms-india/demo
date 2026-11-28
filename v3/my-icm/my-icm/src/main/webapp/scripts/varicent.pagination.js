/*varicent.pagination.js
    dependancies:
        reporting.js
*/

jQuery.noConflict();

var maxVisiblePages = 10;//maximum amount of pages visible at any one time
var gridsToProcess;
var headerColumnsDictionary = {};
var gridHasInquiryCopyMap = {};
var allGridData;
var initialization = true;

jQuery(document).ready(function() {

    //get all the paginated div elements (Grids)
    //append the pagination elements dynamically to them
    initialization = true;
    if (identifyAllGrids())
        processGrids();
});

function identifyAllGrids() {

    var grids = jQuery('div.Paginated');
    gridsToProcess = new Array(grids.length);

    if (grids != null) {
        grids.each(function(index, value) {
            gridsToProcess[index] = value;
        });
    }

    return grids.length > 0;
}

function processGrids() {

    var reportID = -1;
    var gridToLayoutMap = new Array();
    for (i = 0;i < gridsToProcess.length;i++) {
        var grid = gridsToProcess[i];
        if (grid == null)
            continue;
        var paginatorDiv = jQuery('<div style="padding-top:10px;"></div>');
        paginatorDiv.addClass('pagination-holder');
        var innerPagDiv = jQuery('<div></div>');
        innerPagDiv.attr("id", "paginator");
        paginatorDiv.append(innerPagDiv);

        jQuery(grid).append(paginatorDiv);

        loadingimg = jQuery('<img class="paginatorloading" src="../images/spinner.gif"/>');
        paginatorDiv.append(loadingimg);

        reportID = jQuery(grid).data('reportid');
        var gridname = jQuery(grid).data('gridname');
        var host = jQuery(innerPagDiv);
        host.data('reportid', reportID);
        host.data('gridname', gridname);

        jQuery(grid).find('th').not('.sorted').on('click', function() {
            var dataGrid = jQuery(this).closest('.Paginated');
            var reportId = dataGrid.data('reportid');
            var gridname = dataGrid.data('gridname');
            var paginator = dataGrid.find('ul.paginator');
            var currentPage = paginator.data('current');
            var pageSize = paginator.data('pagesize');
            updateGrid(dataGrid, reportID, gridname, currentPage, pageSize);
        });

        var layout = jQuery(grid).closest('table.layoutTable[id]');
        if (layout.length == 0) {
            gridToLayoutMap[gridname] = "";
        } else {
            gridToLayoutMap[gridname] = layout.attr("id");
        }
    }

    getReportMetaData(reportID, gridToLayoutMap);
}

function getReportMetaData(reportID, gridToLayoutMap) {

    var requestUrl = '../web/api/V1/report/' + reportID;
    var parameters = gatherParameters();
    var gridNames = getGridNames();
    var bpmTokenId = jQuery('input[name=bpmTokenID]').val();

    var layoutIds = [];
    for (i = 0;i < gridNames.length;i++)
        layoutIds.push(gridToLayoutMap[gridNames[i]]);

    jQuery.ajax({
        url: requestUrl,
        type: 'GET',
        dataType: 'json',
        data: {
            'gridNames': gridNames, 'parameterNames': parameters.paramNames, 'parameterValues': parameters.paramValues, 'bpmTokenId': bpmTokenId, 'gridLayoutIds': layoutIds
        },
        traditional: true,
        retries: 3,
        success: function(result) {
            allGridData = result;
            addToDictionary(result);

            if (!initialization)
                identifyAllGrids();

            buildGridAndPagingStructures();
        },
        error: function(errorMsg) {
            handleErrors(errorMsg, this);
        }
    });
}

function handleErrors(errorMsg, callback) {
    switch (errorMsg.status) {
        case 401://session timed out
            window.location.href = window.location.href; //redirecting to itself will cause it to drop back to login page
            break;
        default:
            if (callback.retries > 0) {
                callback.retries--;
                jQuery.ajax(callback);
            }
            break;
    }
}

function getGridNames() {
    var gridNamesArr = [];
    for (i = 0;i < gridsToProcess.length;i++) {
        if (gridsToProcess[i] != null)
            gridNamesArr.push(jQuery(gridsToProcess[i]).data('gridname'));
    }
    return gridNamesArr;
}

function gatherParameters() {
    var paramControls = jQuery('[name^=P_],[name^=L_]');
    var paramNames = [];
    var paramValues = [];

    for (i = 0;i < paramControls.length;i++) {
        var name = jQuery(paramControls.get(i)).attr('name');
        paramNames.push(name.substring(2, name.length));
        paramValues.push(jQuery(paramControls.get(i)).val());
    }

    return { 'paramNames': paramNames, 'paramValues': paramValues };
}

function addToDictionary(result) {

    for (idx = 0;idx < result.length;idx++) {
        if (result[idx] == null)
            continue;

        var name = result[idx].name;
        gridHasInquiryCopyMap[name] = result[idx].inquiryCopyEnabled;
        if (name in headerColumnsDictionary) return;
        var columns = result[idx].columns;
        var datagrid = jQuery('[data-gridname="' + name + '"]')
        var headers = datagrid.find('th');
        for (var i = 0;i < columns.length;++i) {
            var cur_header = headers[i];
            var cur_column = columns[i];
        }
        headerColumnsDictionary[name] = columns;
    }
}

function buildGridAndPagingStructures() {

    var grid;

    for (i = 0;i < gridsToProcess.length;i++) {
        if (gridsToProcess[i] == null)
            continue;

        grid = jQuery(gridsToProcess[i]);
        break;
    }

    var gridMetaData = getMetaDataForGrid(grid.data('gridname'), allGridData);
    var currentPage = 1;
    var pageSize = gridMetaData.defaultPageSize;

    var grid = jQuery('div.Paginated').filter('[data-gridname="' + gridMetaData.name + '"]');
    var inputRow = grid.find('tr.InputRow').data('location', gridMetaData.inputRowLocation.toLowerCase());

    if (!initialization) {
        var stateArray = readGridState(gridMetaData.name, grid.data('reportid'));
        if (stateArray != null && stateArray.length == 2) {
            if (stateArray[0] != null)
                currentPage = stateArray[0];

            if (stateArray[1] != null)
                pageSize = stateArray[1];
        }
    }

    var oldList = grid.find('ul.paginator');
    if (!initialization) {
        currentPage = parseInt(oldList.data('current'));
        pageSize = parseInt(oldList.data('pageSize'));
    }

    /*embed various meta-data in the headers*/
    for (i = 0;i < gridMetaData.columns.length;i++) {
        var header = jQuery(grid.find('th')[i]);
        header.first('div').attr('data-editable', gridMetaData.columns[i].editable && gridMetaData.isEditable);
        header.attr('computed-column', gridMetaData.columns[i].isComputedColumn);
        header.data('editprefix', gridMetaData.editPrefixes[i]);
        header.data('visibleOnInit', gridMetaData.columns[i].visibleOnInit);
        header.data('verticalAlignment', gridMetaData.columns[i].verticalAlignment);
        var column = gridMetaData.columns[i];
        if (column.picklistOptions != null) {
            var selectElement = jQuery('<select autocomplete="off"><option></option></select>');
            for (optIdx = 0;optIdx < column.picklistOptions.length;optIdx++) {
                var text = "";
                if (column.hideDescription)
                    text = '(' + column.picklistOptions[optIdx].value + ')';
                else if (column.hideKey)
                    text = column.picklistOptions[optIdx].name;
                else
                    text = '(' + column.picklistOptions[optIdx].value + ') ' + column.picklistOptions[optIdx].name;
                var option = jQuery('<option value="' + column.picklistOptions[optIdx].value + '">' + text + '</option>');
                selectElement.append(option);
            }
            header.find('select').remove();
            header.find('div').eq(1).append(selectElement);
        }
    }

    var host = grid.find('div#paginator');

    var listElement = buildListElements(gridMetaData, currentPage, pageSize);
    host.empty();
    host.append(listElement);

    listElement.on('click', 'a', handlePageLinkClicked);

    var gridId = grid.find('table:first').attr('id');

    var pageSizeElement = host.parent().find(".pageSize");//look for the page size select element

    if (pageSizeElement.length == 0) {
        var thousand = 1000;
        var pageSizeLabel = jQuery('<span class="paginator">' + pageSizeMessage + '</span>');
        var pageSizeSelector = jQuery('<select class="paginator pageSize"><option class="paginator" value="10">10</option><option class="paginator" value="25">25</option><option class="paginator" value="50">50</option><option class="paginator" value="100">100</option><option class="paginator" value="1000">' + thousand.toLocaleString() + '</option></select>');
        pageSizeSelector.find('[value="' + pageSize + '"]').prop('selected', 'true');
        pageSizeSelector.attr("pagesize", pageSize);
        pageSizeSelector.change(pageSizeChanged);
        host.parent().append(pageSizeLabel);
        host.parent().append(pageSizeSelector);
    }

    var reportId = grid.data('reportid');
    var gridname = grid.data('gridname');

    updateGrid(grid, reportId, gridname, currentPage, pageSize);
}

function getMetaDataForGrid(gridName, gridMetaDataArr) {
    for (i = 0;i < gridMetaDataArr.length;i++) {
        if (gridMetaDataArr[i].name == gridName)
            return gridMetaDataArr[i];
    }
    return null;
}

function disable(btn) {
    btn.css("color", "grey");
    btn.css("cursor", "default");
}

function enable(btn) {
    btn.css("color", "black");
    btn.css("cursor", "pointer");
}

function updatePageButtonStyle(grid) {
    var paginator = jQuery(grid).find('ul.paginator');

    //take care of the 'first', 'last', 'prev', 'next' buttons 
    var current = parseInt(paginator.data('current'));
    var total = parseInt(paginator.data('total'));
    var prev = paginator.find('a[data-page="prev"]');
    var next = paginator.find('a[data-page="next"]');
    var first = paginator.find('a[data-page="first"]');
    var last = paginator.find('a[data-page="last"]');
    if (current == 1) {
        disable(prev);
        disable(first);
    } else {
        enable(prev);
        enable(first);
    }
    if (current == total) {
        disable(next);
        disable(last);
    } else {
        enable(next);
        enable(last);
    }

    //take care of the '<' and '>' buttons in page set
    var numRows = parseInt(paginator.data('rows'), 10);
    var requestedPageSet = parseInt(paginator.data('pageSet'));
    var pageSize = paginator.data('pagesize');
    var ps_plus = paginator.find('a[data-page="PS+"]');
    var ps_minus = paginator.find('a[data-page="PS-"]');
    if (requestedPageSet * (pageSize * 10) >= numRows) {
        disable(ps_plus);
    } else {
        enable(ps_minus);
    }
    if (requestedPageSet == 1) {
        disable(ps_minus);
    } else {
        enable(ps_minus);
    }
}

function buildListElements(GridInfoJson, currentPage, pageSize) {

    var listElement = jQuery('<ul class="paginator"></ul>');

    setListMetadata(listElement, GridInfoJson.rowCount, pageSize, currentPage, -1);

    addPageLinks(listElement, currentPage);

    return listElement;
}

function updateGrid(grid, reportID, gridname, pageNumber, pageSize) {

    var requestUrl = '../web/api/V1/report/' + reportID + '/datagrid/' + gridname + '/data';
    var sortColumn = getSortColumn(jQuery(grid));
    var sortColumnName = null;
    if (sortColumn != null && sortColumn.length > 0) {
        if (checkDirty(jQuery(grid), pageDirtyForSortMessage)) {
            showBusy(grid, false);
            return;
        }
        sortColumnName = getColumnName(gridname, jQuery(sortColumn.get(0)).text());
    }

    var sortDirection = getSortDirection(sortColumn);

    var bpmTokenId = jQuery('input[name=bpmTokenID]').val();
    var bpmWorkflowId = jQuery('input[name=workflowID]').val();
    var parameters = gatherParameters();

    jQuery.ajax({
        url: requestUrl,
        type: 'GET',
        dataType: 'json',
        data: {
            pageNumber: pageNumber, pageSize: pageSize, sortcolumn: sortColumnName, sortdirection: sortDirection,
            bpmTokenId: bpmTokenId, bpmWorkflowId: bpmWorkflowId, parameterNames: parameters.paramNames, parameterValues: parameters.paramValues
        },
        traditional: true,
        retries: 3,
        success: function(result) {

            var grid = jQuery('div.Paginated').filter('[data-gridname="' + result.gridName + '"]');
            if (result['error'] != null) {
                showErrorMsg(grid, result['error']);
                return;
            }

            buildGridRowsFromJSON(grid, result.rows, result.gridName);

            grid.find('.showHideColDDElement').each(function(index) {
                if (initialization) {
                    var header = jQuery(grid.find('th').get(index));
                    var visibility = 'visible';
                    if (!header.data('visibleOnInit'))
                        visibility = 'hidden';
                    setColumnIsVisible(grid, index, visibility);
                }
                /*reporting.js*/
                setVisibleStateForColumn(grid, index, getColumnIsVisible(grid, index));
            });

            //mark this grid as processed by removing it from the collection
            for (i = 0;i < gridsToProcess.length;i++) {
                if (gridsToProcess[i] == null)
                    continue;
                if (jQuery(gridsToProcess[i]).data('gridname') == result.gridName) {
                    gridsToProcess[i] = null;
                    break;
                }
            }

            showBusy(jQuery(grid), false);
            synchHeaderCells();

            if (getActualGridCount() > 0)
                buildGridAndPagingStructures();
            else
                initialization = false;

        },
        error: function(errorMsg) {
            handleErrors(errorMsg, this);
        }
    });
    updatePageButtonStyle(grid);
}

function getColumnName(gridName, displayName) {
    var headerColumns = headerColumnsDictionary[gridName];
    for (i = 0;i < headerColumns.length;i++) {
        if (headerColumns[i].displayName == displayName) {
            return headerColumns[i].name;
        }
    }
    return displayName;
}

function showErrorMsg(grid, errorMsg) {
    grid.empty();
    grid.append('<p class="error">' + errorMsg + '</p>');
}

function getSortColumn(grid) {
    var sortColumn = null;
    sortColumn = jQuery(grid).find('div.reporting_sortingAsc');
    if (sortColumn.length == 0) {
        //no ascending
        sortColumn = jQuery(grid).find('div.reporting_sortingDesc');

        if (sortColumn.length == 0) {
            //no descending
            return null;
        }
    }
    return sortColumn;
}

function getSortDirection(sortColumn) {
    if (sortColumn == null || sortColumn.length == 0)
        return null;

    //sorting cycles through none -> desc <-> asc
    var classAttr = sortColumn.attr('class');

    var classTokens = classAttr.split(' ');
    var sortToken = null;

    for (i = 0;i < classTokens.length;i++) {
        var foundIdx = classTokens[i].indexOf('reporting_sorting');
        if (foundIdx >= 0) {
            switch (classTokens[i]) {
                case "reporting_sortingAsc":
                    return "asc";
                case "reporting_sortingDesc":
                    return "desc";
                default:
                    return null;
            }
        }
    }

    return null;
}

function buildGridRowsFromJSON(grid, data, gridName) {

    var gridClass = grid.attr("class");
    var classTokens = gridClass.split(" ");
    var displayStyleToken = classTokens[1];
    var inputRow = grid.find('tr.InputRow');
    var inputRowLocation = "top";//default to appending rows for non rowformsources
    if (inputRow.length > 0)
        inputRowLocation = inputRow.data('location');

    var table = grid.find("table");

    //remove every row except the header and input rows
    table.find("tr:gt(0)").each(function(index, value) {
        var row = jQuery(value);
        if (!row.hasClass('InputRow') && !row.hasClass('frozen-header')) {
            row.remove();
        }
    });

    for (var i = 0;i < data.length;i++) {
        var row = buildRowFromJSON(table, data, i);
        var displayStyle = displayStyleToken + '_Odd';
        var evenTest = (i + 1) % 2;
        if (evenTest == 0) {
            displayStyle = displayStyleToken + '_Even';
        }
        row.addClass(displayStyle);

        switch (inputRowLocation) {
            case "top":
                table.append(row);
                break;
            case "bottom":
                inputRow.before(row);
                break;
        }
    }

    //These functions reside in reporting.js
    addDataEditObservers(grid);
    addValidateUpdateObservers(doQuerySelectorAll('.DataGridDiv[data-gridname="' + gridName + '"] table')[0]);
    initInquiryCopyForGrid(grid);
}

function buildRowFromJSON(table, jsonData, idx) {
    var row = jQuery("<tr></tr>");

    if (jsonData[idx].pending == "1") {
        row.addClass("pending");
    }

    var name = jQuery(table).closest('div.DataGridDiv').attr('data-gridname');
    var headerColumns = headerColumnsDictionary[name];
    for (var i = 0;i < headerColumns.length;++i) {
        prop = headerColumns[i].displayName;
        if (prop == 'GUID' || prop == 'RAW') {
            continue;
        }

        var item = getColumnDataForHeader(jsonData[idx].columnData, prop);

        var header = jQuery(table.find('th')[i]);
        var pickList = header.find('div').eq(1).find('select');
        var isVisible = (header.length > 0);
        var editable = Boolean(header.data('editable'));

        //if (!item.hasOwnProperty(prop) && item.hasOwnProperty(prop + "_"))
        //	prop += "_";

        var cell;

        if (item != null) {
            cell = jQuery('<td style="white-space:pre-wrap;"></td>');

            if (!headerColumns[i].useRowTextAlignment && (item.format == "" || item.format == "null" || item.format === null))
                cell.css("text-align", headerColumns[i].textAlignment);

            cell.css("vertical-align", headerColumns[i].verticalAlignment);

            if (item.format != null && item.format != "")
                cell.addClass(item.format);

            if (editable) {
                var columnType = getColumnType(header);
                var editName = header.data('editprefix') + table.attr("id") + '_' + jsonData[idx].guid;
                switch (columnType) {
                    case "VARCHAR":
                        if (pickList.length == 0) {
                            var div = jQuery('<div class="outerTextBoxContainer"></div>');
                            cell.append(div);
                            var innerDiv = jQuery('<div class="innerTextBoxContainer"></div>');
                            div.append(innerDiv);
                            var input = jQuery('<input value="' + item.value + '" name="' + editName + '" style="text-align:inherit;"></input>');
                            innerDiv.append(input);
                        } else {
                            var newSelect = pickList.clone();
                            cell.append(newSelect);
                            newSelect.attr('name', editName);
                            var selected = newSelect.find('option[value="' + item.value + '"]');
                            if (selected.length > 0) {
                                newSelect.find('option[value="' + item.value + '"]').prop('selected', 'selected');
                            }
                            else if (item.value.length > 0) {
                                var opt = document.createElement('option');
                                opt.value = item.value;
                                opt.name = item.value;
                                opt.innerHTML = item.picklistDisplayValue;
                                opt.selected = 'selected';
                                newSelect[0].add(opt, newSelect[0][1]);
                            }
                        }
                        break;
                    case "DATE":
                        var input = jQuery('<input id="dp' + Date.now() + '" class="datepickerInput" autocomplete="off" type="text" value="' + item.value + '" name="' + editName + '" style="text-align:inherit;"></input>');
                        cell.append(input);

                        originalDate = input.val();
                        input.datepicker('option', 'dateFormat', jQuery("#clientLocale").val().toLowerCase());
                        input.val(originalDate);
                        break;
                    case "NUMERIC":
                        var input = jQuery('<input value="' + item.value + '" name="' + editName + '" style="text-align:inherit;"></input>');
                        cell.append(input);
                        break;
                    case "COMMENT":
                        var div = jQuery('<div class="outerTextBoxContainer"></div>');
                        cell.append(div);
                        var innerDiv = jQuery('<div class="innerTextBoxContainer"></div>');
                        div.append(innerDiv);
                        var input = '<textarea rows="3" name="' + editName + '" style="text-align:inherit;">' + item.value + '</textarea>'
                        innerDiv.append(input);
                        break;
                }

                if (!isVisible) {
                    cell.css('display:none');
                }

            } else {
                if (item.link != null && item.link != "null") {
                    var str = [8];
                    str[0] = '<a href="';
                    str[1] = decodeURIComponent(item.link);
                    str[2] = '" ';
                    str[3] = 'target="'
                    str[4] = item.linkTarget;
                    str[5] = '" style="text-align:inherit;">';
                    str[6] = item.value;
                    str[7] = '</a>"';
                    cell.append(jQuery(str.join("")));
                } else
                    cell.append(item.value);
            }

            if (!isVisible) {
                cell.css('display', 'none');
            }
        } else {
            //Computed Column
            cell = jQuery('<td style="white-space:pre-wrap;text-align:right;"></td>');
        }

        if (header.hasClass('wrapText')) {
            cell.addClass('wrapText');
            cell.css('max-width', header.css('max-width'));
        }

        //fill in blank cells with something so that they don't collapse
        if (cell.html().trim() == "")
            cell.append('<span style="display: inline-block;">&nbsp;</span>');

        row.append(cell);
    }

    if (gridHasInquiryCopyMap[name]) {
        var tooltip = jQuery('#copyInquiryTooltip').val();
        var cell = jQuery('<td style="white-space:pre-wrap;"><img class="copy" src="../images/copy.png" title="' + tooltip + '"></td>');
        row.append(cell);
    }
    return row;
}

function getColumnDataForHeader(jsonColumnDataArr, name) {
    for (i = 0;i < jsonColumnDataArr.length;i++) {
        if (jsonColumnDataArr[i].displayName == name)
            return jsonColumnDataArr[i];
    }
    return null;
}

function getColumnType(header) {
    return header.find('span').first().text();
}

function handlePageLinkClicked(event) {

    var link = jQuery(event.target);
    var paginator = link.closest('ul.paginator');
    var grid = paginator.closest('.Paginated');

    var isBusy = getIsBusy(grid);
    if (isBusy)
        return;

    var upperPageBound = paginator.data('upper');
    var lowerPageBound = paginator.data('lower');
    var total = parseInt(paginator.data('total'));
    var pages = parseInt(paginator.data('pages'));
    var pageSize = paginator.closest('.pagination-holder').find('select').val();
    var isPageSetChange = false;
    showBusy(grid, true);

    var selection = link.data('page');
    var numericSelection = 0;
    var currentpage = parseInt(paginator.data('current'));
    switch (selection) {
        case "first":
            if (currentpage == 1 || !numberSelection(1, grid, paginator, pageSize, event)) {
                showBusy(grid, false);
                return;
            }
            numericSelection = 1;
            break;
        case "last":
            if (currentpage == total || !numberSelection(total, grid, paginator, pageSize, event)) {
                showBusy(grid, false);
                return;
            }
            numericSelection = total;
            break;
        case "next":
            if ((currentpage + 1) > total || !numberSelection(currentpage + 1, grid, paginator, pageSize, event)) {
                showBusy(grid, false);
                return;
            }
            numericSelection = currentpage + 1;
            break;
        case "prev":
            if (currentpage == 1 || !numberSelection(currentpage - 1, grid, paginator, pageSize, event)) {
                showBusy(grid, false);
                return;
            }
            numericSelection = currentpage - 1;
            break;
        case "PS+":
            numericSelection = parseInt(paginator.data('current'));
            isPageSetChange = true;
            showBusy(grid, false);
            break;
        case "PS-":
            numericSelection = parseInt(paginator.data('current'));
            isPageSetChange = true;
            showBusy(grid, false);
            break;
        default:
            if (!numberSelection(selection, grid, paginator, pageSize, event))
                return;
            numericSelection = parseInt(selection);
            break;
    }

    if (!isPageSetChange) {
        //decide which pages to display in the paginator
        var pageSet = calcPageSet(numericSelection, pages);
        var currPageSet = parseInt(paginator.data('pageSet'));
        paginator.find('a').removeClass('selected');
        paginator.data('pageSize', pageSize);
        paginator.find("[data-page='" + numericSelection + "']").addClass("selected");

        persistGridState(grid.data('gridname'), grid.data('reportid'), numericSelection, pageSize);

        if (pageSet > 0 && pageSet != currPageSet) {
            gridsToProcess = new Array(1);
            gridsToProcess[0] = grid[0];
            buildGridAndPagingStructures(allGridData);
        }
    } else {

        var numRows = parseInt(paginator.data('rows'), 10);
        var visiblePages = parseInt(paginator.data('upper'), 10) - parseInt(paginator.data('lower'), 10);

        var requestedPageSet = parseInt(paginator.data('pageSet'));
        switch (selection) {
            case "PS+":
                if (visiblePages < maxVisiblePages)
                    return;
                requestedPageSet += 1;
                break;
            case "PS-":
                var lower = parseInt(paginator.data('lower'), 10)
                if (lower == 0)
                    return;
                requestedPageSet -= 1;
                break;
        }
        paginator.empty();
        setListMetadata(paginator, numRows, pageSize, numericSelection, requestedPageSet);
        addPageLinks(paginator, numericSelection);
        updatePageButtonStyle(grid);
    }
}

function numberSelection(selection, grid, paginator, pageSize, event) {
    if (isNumber(selection)) {
        var pageNum = parseInt(selection);

        if (pageNum != parseInt(paginator.data('current'))) {
            if (checkDirty(grid, pageDirtyMessage)) {
                showBusy(grid, false);
                return false;
            }
            paginator.data('current', pageNum);
            pageSelection(pageNum, event, pageSize);
            numericSelection = pageNum;
        } else {
            showBusy(grid, false);
        }
    }
    return true;
}

function showBusy(grid, show) {

    if (show)
        grid.find('.pagination-holder').find('img.paginatorloading').css('display', 'inline');
    else
        grid.find('.pagination-holder').find('img.paginatorloading').css('display', 'none');
}

function getIsBusy(grid) {
    return grid.find('.pagination-holder').find('img.paginatorloading').css('display') == 'inline';
}

function checkDirty(grid, msg) {

    var isDirty = grid.find("[name*='Edited_']").length > 0;

    if (isDirty) {
        if (confirm(msg)) {
            //we want to navigate away
            return false;
        } else {
            //we don't want to navigate away return true, there are dirty values and we don't want to lose them
            return true;
        }
    }

    return false;
}

function pageSelection(pageNumber, event, pageSize) {
    var link = jQuery(event.target);
    var parentGrid = link.closest('.Paginated');
    var reportID = parentGrid.data('reportid');
    var gridname = parentGrid.data('gridname');

    updateGrid(parentGrid, reportID, gridname, pageNumber, pageSize);
}

function setListMetadata(listElement, numRows, pageSize, currentPage, forcedPageSet) {

    var overflow = numRows % pageSize;
    var visiblePages = parseInt(numRows / pageSize, 10);
    if (overflow > 0)
        visiblePages += 1;

    visiblePages = Math.min(visiblePages, maxVisiblePages);

    //decide which pages to display in the paginator
    var pageSet = calcPageSet(currentPage, visiblePages);

    if (forcedPageSet > 0)
        pageSet = forcedPageSet;

    var lowerPageBound = (visiblePages * pageSet) - (visiblePages);
    var totalPages = parseInt(numRows / pageSize, 10);//truncate remainder

    if (overflow > 0)
        totalPages += 1;

    var upperPageBound = Math.min(lowerPageBound + visiblePages, totalPages);
    listElement.data('current', currentPage);
    listElement.data('upper', upperPageBound);
    listElement.data('lower', lowerPageBound);
    listElement.data('total', totalPages);
    listElement.data('pageSet', pageSet);
    listElement.data('pages', visiblePages);
    listElement.data('pagesize', pageSize);
    listElement.data('rows', numRows);
}

function addPageLinks(listElement, currentPage) {

    var upperPageBound = parseInt(listElement.data('upper'), 10);
    var lowerPageBound = parseInt(listElement.data('lower'), 10);
    var totalPages = parseInt(listElement.data('total'), 10);

    var first = jQuery('<li class="paginator" ><a class="paginator" data-page="first">' + pageFirstMessage + '</a></li>');
    var prev = jQuery('<li class="paginator" ><a class="paginator" data-page="prev">' + pagePrevMessage + '</a></li>');
    var prevPS = jQuery('<li class="paginator" ><a class="paginator" data-page="PS-">&#60;</a></li>');
    listElement.append(first);
    listElement.append(prev);
    listElement.append(prevPS);

    /*add the pages*/
    for (i = lowerPageBound;i < upperPageBound;i++) {

        var page = jQuery('<li class="paginator" ></li>');
        var pageLink = jQuery('<a class="paginator" data-page="' + (i + 1) + '">' + (i + 1) + '</a>');
        if ((i + 1) == currentPage) {
            pageLink.addClass('selected');
        }
        page.append(pageLink);
        listElement.append(page);
    }

    var nextPS = jQuery('<li class="paginator" ><a class="paginator" data-page="PS+">&#62;</a></li>');
    var next = jQuery('<li class="paginator" ><a class="paginator" data-page="next">' + pageNextMessage + '</a></li>');
    var last = jQuery('<li class="paginator" ><a class="paginator" data-page="last">' + pageLastMessage + '</a></li>');
    listElement.append(nextPS);
    listElement.append(next);
    listElement.append(last);
}

function pageSizeChanged() {
    var selectElement = jQuery(this);
    var previousPageSize = selectElement.attr("pagesize");
    var paginator = selectElement.parent().find('ul.paginator');
    var pageNumber = 1;//go back to page 1 since the user changed the page size on us
    var grid = selectElement.closest('.Paginated');
    if (checkDirty(grid, pageDirtyMessage)) {
        showBusy(grid, false);
        selectElement.val(previousPageSize);
        return false;
    }
    var reportID = grid.data('reportid');
    var gridname = grid.data('gridname');
    var selectedPageSize = selectElement.val();
    selectElement.attr("pagesize", selectedPageSize);
    var numrows = parseInt(paginator.data('rows'), 10);

    persistGridState(gridname, grid.data('reportid'), pageNumber, selectedPageSize);

    setListMetadata(paginator, numrows, selectedPageSize, pageNumber, -1);

    paginator.empty();//clear existing pages	

    addPageLinks(paginator, pageNumber);//go back to page 1 since, we don't have the correct page anymore

    updateGrid(grid, reportID, gridname, pageNumber, selectedPageSize);
}

function isNumber(test) {
    return !isNaN(test)
}

function calcPageSet(currentPage, visiblePages) {
    var pageSet = currentPage / visiblePages;
    var overflow = currentPage % visiblePages;
    if (overflow > 0)
        pageSet++;

    return parseInt(pageSet, 10);//parse to base 10
}

function getActualGridCount() {
    var count = 0;
    for (i = 0;i < gridsToProcess.length;i++) {
        if (gridsToProcess[i] != null)
            count++;
    }
    return count;
}

function readGridState(gridName, reportId) {
    var cookie = getCookie(gridName + reportId);
    if (cookie == null || cookie == "")
        return null;

    var cookieTokens = cookie.split(',');
    var stateArray = new Array(2);
    for (i = 0;i < cookieTokens.length;i++) {
        stateArray[i] = parseInt(cookieTokens[i]);
    }
    return stateArray;
}

function persistGridState(gridName, reportId, pageNum, pageSize) {
    var gridState = pageNum + ',' + pageSize + ';'
    setCookie(gridName + reportId, gridState, 1/*expire days*/);
}

function getCookie(cookieName) {
    var name = cookieName + "=";
    var ca = document.cookie.split(';');
    for (var i = 0;i < ca.length;i++) {
        var c = ca[i];
        while (c.charAt(0) == ' ') c = c.substring(1);
        if (c.indexOf(name) == 0) return c.substring(name.length, c.length);
    }
    return "";
}

function setCookie(cookieName, cookieValue, expireDays) {
    //var d = new Date();
    //d.setTime(d.getTime() + (expireDays*24*60*60*1000));
    //var expires = "expires="+d.toUTCString();
    document.cookie = cookieName + "=" + cookieValue + "; ";// + expires;
}