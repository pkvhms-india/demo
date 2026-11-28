jQuery(document).ready(function($) {
    
    if(!String.prototype.startsWith){
        String.prototype.startsWith = function (str) {
            return !this.indexOf(str);
        }
    }

    var mailBodyWithLinks = jQuery("#message_body").html().replace(/(https?:\/\/[^\s]+)/igm, "<a href=\"$1\">$1</a>");
    
    if(mailBodyWithLinks.length > 0)
        jQuery("#message_body").html(mailBodyWithLinks);  

	var mailBodyWithLinks1 = jQuery("#message_body").html().replace(/(\s~BURLttp)/igm, "~BURLttp");
    
    var mailBodyWithLinks2 = mailBodyWithLinks1.replace(/(~BURLttp)/igm, "<a href=\"http");
       
    var mailBodyWithLinks3 = mailBodyWithLinks2.replace(/(~BRNAME)/igm, "\">");
    
    var mailBodyWithLinks4 = mailBodyWithLinks3.replace(/(~BRNEND)/igm, "</a>");
    
    if(mailBodyWithLinks4.length > 0)
        jQuery("#message_body").html(mailBodyWithLinks4);
      
});