/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */

document.observe('dom:loaded', function() {
	var form = $('inquiry_form');
	
	if (form) {
		var inquiryAction = $('inquire');
			if (inquiryAction) {
				inquiryAction.observe('click', function() { 
				form.toggle()

				var inquireJQueryObject = jQuery("#inquire"); 
				if (inquireJQueryObject.hasClass("selected"))
					inquireJQueryObject.removeClass("selected");
				else
					inquireJQueryObject.addClass("selected");

				if (!isEmpty($('errorMsg')))
					jQuery('#errorMsg').fadeOut();
			});
		}
	}
	
	//Fix messed up margins only on IE7
	var version = getInternetExplorerVersion()
	if(version == 7){
		jQuery('#return_button3').css("margin-right", "-14px");
		jQuery('#escalate_button3').css("margin-right", "-14px");
		jQuery('#close_button3').css("margin-right", "-14px");
		jQuery('#resubmit_button2').css("margin-right", "-14px");
		jQuery('#close_button2').css("margin-right", "-14px");
	}

	jQuery(document).on('change', "#input_file", function (e) {
	    jQuery("#attach_name").text(jQuery(this).val());
	    jQuery("#attach_del").css("display", "inline");
	});
	jQuery("#attach_del").click(function(e) {
	    jQuery("#input_file").remove();
	    jQuery("#attach_label").append("<input id=\"input_file\" type=\"file\" name=\"attachment\" />");
	    jQuery("#attach_name").text("");
	    jQuery("#attach_del").css("display", "none");
	});
});

function ValidateFileLength(){
	var inputName; 
	if ($("input_file") != null)
		inputName = $("input_file");
	else
		inputName = $("attachment");
	
	//this check will compare file name + extension length
	if($(inputName).value.split('\\').pop().length >100)
	{
		$("fileNameError").style.visibility = "visible";
		return false;					
	}
	else
	{
	return true;
	}
}

function ValidateCommentLength(){
	var inputName = $("comment");
	
	//this check will compare file name + extension length
	if($(inputName).value.length >1000)
	{
		$("commentLengthError").style.visibility = "visible";
		return false;					
	}
	else
	{
	return true;
	}
}

function ValidateInquiryInputs(){
	return ValidateFileLength() && ValidateCommentLength();
}

function getInternetExplorerVersion()
{
	var rv = -1; // Return value assumes failure.
	if (navigator.appName == 'Microsoft Internet Explorer')
	{
		 var ua = navigator.userAgent;
		 var re  = new RegExp("MSIE ([0-9]{1,}[\.0-9]{0,})");
		 if (re.exec(ua) != null)
			 rv = parseFloat( RegExp.$1 );
	}
	return rv;
}

function attachFile(e) {
	var key = e.keyCode? e.keyCode : e.charCode;
	// If SPACE or ENTER pressed.
	if (key == 32 || key == 13)
		$("input_file").click();
}
