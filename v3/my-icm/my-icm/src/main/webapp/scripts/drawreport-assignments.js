/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
var columnVisibilities = [true,true,true,true,true];
var columnWidths = [20.0,20.0,20.0,20.0,20.0];
var selectedPage;
var sortingCol;
var desc;

jQuery(document).ready( function($) {
	$('#assignmentsTab').addClass('selected');
	
	$('#filterOptions').attr("action","assignments.do");
	
	selectedPage = $('#pageNumberId').val();
	sortingCol = jQuery('#sortColumnId').val();
	desc = jQuery('#descendingId').val();
	
	var totalPages = $("#totalPagesId").val();
	for (var i = 1; i <= totalPages; i++) {
		$('#page_' + i.toString()).children('a').bind("click", {page: i}, function(event){
			
			changePage(event.data.page);
			
		});
	}
	
	$('.sortingLink').each( function(i) {
		jQuery(this).click( function() {
			
			sortingCol = jQuery(this).children('input').val()
			
			//first click will make it descending
			desc = (jQuery(this).hasClass('sortingDesc')) != true;
			
			jQuery('.sortingLink').removeClass('sortingAsc sortingDesc');
			
			changePage(selectedPage);
			
			if( desc )
				jQuery(this).addClass('sortingDesc');
			else
				jQuery(this).addClass('sortingAsc');
		});
	});
});

setupExportOptions = function () {
	var html = "";
	for(var i = 0; i < columnVisibilities.length; i++)
	{
		html += "<input type=\"hidden\" name=\"columnVisibilities["+i+"]\" value=\"" + columnVisibilities[i] + "\"/>";
	}
	
	jQuery('#columnVisibilities').html(html);
	
	jQuery('#exportSortColumn').html('<input type="hidden" name="sortColumn" value="' + sortingCol + '" />');
	jQuery('#exportSortDirection').html('<input type="hidden" name="descending" value="' + desc + '" />');
}

function fixEmptyCells(){
	if(getIEVersionNumber() != 7)
		return;
	
	jQuery('table.drawreport_table td').each(function(){
		var cell = jQuery(this);
		if(cell.text() == '')
			cell.text(' ');
	});
}

function changePage(page) {
	
	jQuery.getJSON("assignments/getData.do", 

			{ id: jQuery('#drawId').val(), workflowObjectId: 0, 
			  selectedPayeeId: jQuery('#selectedPayeeId').val(), selectedGroupId: jQuery('#selectedGroupId').val(), 
			  selectedTemplate: jQuery('#selectedTemplate').val(), selectedPeriod: jQuery('#selectedPeriod').val(),
			  selectedPeriodLevel: jQuery('#oldSelectedPeriodLevel').val(),
			  pageNumber: page, rowsPerPage: jQuery('#rowsPerPageId').val(),
			  sortColumn: sortingCol, descending: desc}

	  	,
		function( datarows )
		{
			var dataTable = jQuery('#dataTable');
			dataTable.children('tbody').children('tr').remove();
			for(var i = 0; i < datarows.length; i++)
			{
				var newRow = document.createElement('tr');
				if(i%2 == 0)
				{
					jQuery(newRow).addClass('drawreport_table_row_even');
				}
				else
				{
					jQuery(newRow).addClass('drawreport_table_row_odd');
				}
				
				for(var j = 0; j < columnVisibilities.length ; j++)
				{
					var newCell = document.createElement('td');
					if(!columnVisibilities[j])
					{
						newCell.style.display = 'none';
					}
					
					jQuery(newCell).text(datarows[i].values[j]);
					
					jQuery(newRow).append(newCell);
				}
				dataTable.append( jQuery(newRow) );
			}
			jQuery("#pageNumberText").text(page);
			
			setSelectedPage(page,selectedPage);
			selectedPage = page;
			
			fixEmptyCells();
		} );
}
