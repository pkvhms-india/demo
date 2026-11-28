/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  � Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
function doFormSubmit(e) {
    if (!canSubmit)
        return;

    // IE8 and older does not pass the event, and so must be retrieved as a global property.
    // e.preventDefault was added in SPM-21259.
    var form;
    if (e == null) {
        form = window.event.srcElement;
        window.event.returnValue = false;
    }
    else {
        form = e.target;
        e.preventDefault();
    }

    unescapeHtmlCharsSelectElement(form.elements);

    form.submit();
}

function unescapeHtmlCharsSelectElement(elements) {
    for (var i = 0;i < elements.length;++i) {
        if (elements[i].nodeName != "SELECT")
            continue;

        var options = elements[i].options;

        for (var j = 0;j < options.length;++j)
            options[j].value = unescapeHtmlChars(options[j].value);

        elements[i].value = unescapeHtmlChars(elements[i].value);
    }
}

function unescapeHtmlChars(input) {
    return input.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'");
}