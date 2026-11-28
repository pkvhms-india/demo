function setupReportSizeAccommodation(divReportingContent){
	if(!divReportingContent){
		return;
	}
	var expandedUtilSize = getExpandedUtilSize(); 
	var divUtilities = jQuery("#utilities");
	var divSubhead = jQuery("#subhead");
	
	jQuery(window).resize(function(){
		accommodateReportSize(expandedUtilSize, divReportingContent, divUtilities, divSubhead);
	});
		
	accommodateReportSize(expandedUtilSize, divReportingContent, divUtilities, divSubhead);
}

function accommodateReportSize(expandedUtilSize, divReportingContent, divUtilities, divSubhead){
	
	var reportWidth = getReportWidth(divReportingContent);
	var utilitiesMinLeft = reportWidth - expandedUtilSize;
	
	divUtilities.css("left", Math.max(utilitiesMinLeft, divUtilities.position().left));
	divSubhead.width(Math.max(divSubhead.width(), reportWidth));
}

function getReportWidth(divReportingContent){
	return divReportingContent.width() + divReportingContent.offset().left;
}