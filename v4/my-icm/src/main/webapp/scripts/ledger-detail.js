/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
document.observe('click', function(e) {
    var activator = e.element();
    var cells;

    document.pressed = activator.id;

    if (activator.tagName !== 'IMG')
        return;

    if (activator.hasClassName('info')) {
        activator.up('tr').next('.source_row').toggle();
    } else if (activator.hasClassName('copy')) {
        var selectionStart = document.getElementById('comment').selectionStart;
        var selectionEnd = document.getElementById('comment').selectionEnd;
        cells = activator.up('td').adjacent('.rowValue');
        var newCommentSection = '[' + cells.pluck('innerHTML').invoke('stripTags').invoke('strip').join(' ') + ']';

        // use the selectionStart and selectionEnd to insert the text in the start and end locations.
        var commentValue = $('comment').value;

        if (commentValue.length > selectionEnd || selectionStart < selectionEnd) {
            // Replace the current selection/ caret position
            // If they are both one value the text get's inserted, if they are different the text will be replaced.
            var firstPart = commentValue.substring(0, selectionStart);
            var lastPart = commentValue.substring(selectionEnd, commentValue.length);
            commentValue = firstPart + newCommentSection + lastPart;
        }
        else {
            // Append to the end if the caret is in the end position and no highlighted text.
            commentValue = commentValue + ' ' + newCommentSection;
        }


        $('comment').value = commentValue.trim();
        $('inquiry_form').show();

        var inquireJQueryObject = jQuery("#inquire");
        if (!inquireJQueryObject.hasClass("selected"))
            inquireJQueryObject.addClass("selected");
    }
});

function onSubmitForm() {
    var form = document.selector;

    // doRetrieveRows only has an affect when manual submit = true
    form.doRetrieveRows.value = false;

    if (document.pressed == 'button_export_XLS') {
        form.isXLSXExport.value = false;
        form.action = "detail/export.do";
    } else if (document.pressed == 'button_export_XLSX') {
        form.isXLSXExport.value = true;
        form.action = "detail/export.do";
    } else if (document.pressed == 'button_apply') {
        form.doRetrieveRows.value = true;
        form.action = "detail.html";
    } else {
        // Default to returning the view
        form.action = "detail.html";
    }
}

// Just calling submit() does not seem to trigger form.onsubmit event
function submitForm() {
    onSubmitForm();
    document.selector.submit();
}