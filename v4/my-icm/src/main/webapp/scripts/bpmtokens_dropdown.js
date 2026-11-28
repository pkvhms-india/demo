jQuery.noConflict();

jQuery(document).ready(function($) {

	$(".bpm_tokens_downarrow").click(function(e) {
		$("ul#tokens_dropdown").toggle();
	});

	$("ul#tokens_dropdown").mouseup(function() {
		return false;
	});

	$(document).mouseup(function(e) {
		if($(e.target).parent("div.bpm_tokens_downarrow").length==0) {
			$("ul#tokens_dropdown").hide();
		}
	});
});