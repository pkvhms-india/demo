/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
var columnVisibilities = [true,true,true,true,true,true,true,true];
var columnWidths = [12.5,12.5,12.5,12.5,12.5,12.5,12.5,12.5];
var selectedPage;
var sortingCol;
var desc;

jQuery(document).ready( function($) {
	$('#periodpayoutTab').addClass('selected');
	$('#filterOptions').attr("action","periodpayout.do");
	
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
};

function changePage(page) {
	jQuery.getJSON("periodpayout/getData.do", 
	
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
			
			var lastVisibleRow = null;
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
				
				var visibleText ="";
				for(var j = 0; j < columnVisibilities.length ; j++)
				{
					var newSpan = document.createElement('span');
					var newCell = document.createElement('td');
					if(!columnVisibilities[j])
					{
						newCell.style.display = 'none';
					}
					
					//suppress repeated Payee IDs and names.
					if(i > 0 && j < 2 && datarows[i].values[j] == datarows[i-1].values[j])
					{
						newSpan.style.display = 'none';
					}
					
					jQuery(newSpan).text(datarows[i].values[j]);
					if(newSpan.style.display != 'none' && newCell.style.display != 'none')
					{
						visibleText += jQuery.trim(datarows[i].values[j]);
					}
					
					jQuery(newCell).append(newSpan);
					jQuery(newRow).append(newCell);
				}
				
				//row may have ended up empty
				if(visibleText == "")
				{
					newRow.style.display = 'none';
				}
				else
				{
					if(lastVisibleRow != null)
					{
						if(jQuery(lastVisibleRow).hasClass('drawreport_table_row_even'))
						{
							jQuery(newRow).addClass('drawreport_table_row_odd');
							jQuery(newRow).removeClass('drawreport_table_row_even');
						}
						else
						{
							jQuery(newRow).addClass('drawreport_table_row_even');
							jQuery(newRow).removeClass('drawreport_table_row_odd');
						}
					}
					lastVisibleRow = newRow;
				}
				
				dataTable.append( jQuery(newRow) );
			}
			jQuery("#pageNumberText").text(page);
			
			setSelectedPage(page,selectedPage);
			selectedPage = page;
		} );  
}

