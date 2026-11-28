/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  � Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
function CapsLockCheck(e) {
    var keyCode = e.keyCode ? e.keyCode : e.which;
    var shiftKeyDown = e.shiftKey ? e.shiftKey : ((keyCode == 16) ? true : false);

    if (((keyCode >= 65 && keyCode <= 90) && !shiftKeyDown) || ((keyCode >= 97 && keyCode <= 122) && shiftKeyDown))
        document.getElementById('capsLockAlert').style.visibility = 'visible';

    if (((keyCode >= 65 && keyCode <= 90) && shiftKeyDown) || ((keyCode >= 97 && keyCode <= 122) && !shiftKeyDown))
        document.getElementById('capsLockAlert').style.visibility = 'hidden';
}