var cursorInPopup = false;
var popupActive = false;
var CELL_HEIGHT = 55;
var HEADER_HEIGHT = 55;
var BUTTON_LEFT = 12;
var BUTTON_TOP = 24;	
var MAX_ROWS = 9;
var POPUP_LEFT = 300;
var POPUP_TOP = 50;

jQuery(document).ready(function() {
	
		jQuery("body").mouseup(function(){ 
			if(cursorInPopup) return;

		if (!popupActive) return;

		jQuery(".popup").hide();
			popupActive = false;

			jQuery(".overlay").hide();
	});
	
	jQuery("#openButton").click(function(){
		if (popupActive) return;

		var contentRows = jQuery("#uniquetable > tbody > tr").length;
		if(contentRows >= 9){
			var contentHeight = MAX_ROWS * CELL_HEIGHT;
		}else{
			var contentHeight = contentRows * CELL_HEIGHT;
		}
		
		var totalHeight =  contentHeight + 2*HEADER_HEIGHT;
		
		var buttonTopposition = totalHeight - HEADER_HEIGHT +BUTTON_TOP;
		var buttonLeftposition = BUTTON_LEFT;
		
		jQuery(".popupx").css({  
			"top" : POPUP_TOP,
			"left" : POPUP_LEFT,
			"height" : totalHeight
		});
		
		jQuery(".bpm_historytable_body").css({  
			"overflow-x" : "hidden",
			"overflow-y" : "auto",
			"width" : "97%",
			"border-top": "1px solid #cacac8",
			"border-bottom": "1px solid #cacac8",
			"height" : contentHeight
		});
		
		if(contentRows <= 9){
			jQuery(".bpm_historytable_body").css({  
				"border-top" : "none", 
				"overflow-y" : "hidden"
			});
		}
			
		jQuery(".bpm_historytable_body_button").css({  
			"top" : buttonTopposition,
			"left" : buttonLeftposition
		});
		jQuery(".popup").show();
		jQuery(".popup").css({"visibility": "visible"});
		popupActive = true;
		jQuery(".overlay").show();
		});
	
	jQuery("#history_close_button").click(function(){
		if (!popupActive) return;
		jQuery(".popup").hide();
		popupActive = false;

		jQuery(".overlay").hide();
	});
	
	jQuery('.popup').hover(function(){ cursorInPopup=true; }, function(){ cursorInPopup=false;});
});

