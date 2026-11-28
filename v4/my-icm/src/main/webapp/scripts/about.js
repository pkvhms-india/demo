/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  � Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
jQuery(document).ready(function($) {
    $(".about").click(function(e) {
        $(".modalPopup").css("display", "block");
        $(".modalPopupContent #version").text($("a.about #version").attr("data"));
        $(".modalPopupWrapper").css("display", "block");
    });

    $(".okBtn").click(function(e) {
        $(".modalPopup").css("display", "none");
        $(".modalPopupWrapper").css("display", "none");
    });
});
