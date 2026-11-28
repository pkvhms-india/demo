/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  © Copyright IBM Corp. 2014
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *
 *
 */
;
(function () {
    if (isConcertMode()) {
        var currentURL = window.location.href;

        //If xdm params exist in the URL and are not the ones already written to the current cookie/the cookie does not exist, create cookie with xdm params.
        if (currentURL.indexOf("xdm_e") != -1){
            if(document.cookie.indexOf(currentURL.substring(currentURL.indexOf("xdm_e"))) == -1){
                document.cookie = "easyxdm=" + currentURL.substring(currentURL.indexOf("xdm_e")) + "; path=/";
            }
			// to fix CRT-4655
			window.history.replaceState(null, 'concert icm', currentURL);
        }else{
            var cookies = document.cookie;
            var cookieValue = "";
            
            //Find cookie value
            cookies = cookies.split("; ");
            for (var i = 0; i < cookies.length; i++){
                if (cookies[i].indexOf("easyxdm") != -1){
                    var cookieValue = cookies[i].substring(cookies[i].indexOf("=") + 1);
                }
            }

            //Make sure correct ending is on url before appending xdm stuff
            if (currentURL.indexOf('?') != -1){
                if(currentURL.indexOf('&') != currentURL.length - 1){
                    currentURL += "&";
                }
            }
            else{
                currentURL += "?";
            }

            window.history.replaceState(null, 'concert icm', currentURL + "concertMode=true&" + cookieValue);
        }

        applyStyleChanges();
    }
}());

jQuery(window).load(function () {
    if (isConcertMode()) {
        var concert = new easyXDM.Rpc({
            remote: "",
            onReady: function(){
                
            }
        }, {
            remote: {
                AddMetric: {}
            },
            local: {}
        });

        var addMetric = function (cellType, sourceName, formattedValue, rawValue, reportID) {

            var data = {
                valueType: 'ICM',
                cellType: cellType,
                sourceName: sourceName,
                formattedValue: formattedValue,
                rawValue: rawValue,
                reportId: reportID
            };

            concert.AddMetric(data);
        }

        // Enable createMetricButton
        jQuery('.concertBtnContainer').show();

        jQuery(document).on('click', '.concertMetric', function () {
            var curSelection = jQuery('.concertMetric.concertSelectedMetric');
            var _this = jQuery(this);

            // If we click same item ignore it.
            if (curSelection == _this)
                return;

            if (curSelection.length > 0)
                curSelection.removeClass('concertSelectedMetric');

            _this.addClass('concertSelectedMetric');
        });

        jQuery(document).on('click', '.concertBtnContainer', function () {
            var curSelection = jQuery('.concertMetric.concertSelectedMetric').eq(0);

            if (curSelection.length == 0)
                return;

            // Grab the reportid
            var reportID = jQuery('#mainContent').children('[name$=id]').val();

            // Grab the source name and type
            var cellType = curSelection.siblings('[name$=cellType]').eq(0).val();
            if (cellType == 'numericScalar') {
                var sourceName = curSelection.siblings('[name$=numericScalarSource]').eq(0).val();
                //Grab text value of cell contents
                var formattedValue = curSelection.text();
                var rawValue = curSelection.siblings('[name$=rawValue]').eq(0).val();

                addMetric(cellType, sourceName, formattedValue, rawValue, reportID);
            }
        });
    }
});


function isConcertMode() {
    //Checks if in iFrame, then if cookie present.
    if (window.self !== window.top && checkAddConcertCookie()){
        return true;
    }
}

//If cookie present, returns true. If cookie not present, checks if it should be based on the URL and adds it.
function checkAddConcertCookie(){
    var documentCookies = document.cookie;
    if (documentCookies.indexOf('concertMode=true') != -1){
        return true;
    }
    else if (window.location.search.indexOf('concertMode=true') != -1){
        document.cookie = "concertMode=true; path=/";   
        return true;                
    }
    return false;
}

function applyStyleChanges(){
    //Not using jQuery to change element attributes because the elements have not been created yet.
    
    // Hide toolbar
    var style = document.createElement('style');
    style.type = 'text/css';
    style.innerHTML = '#masthead, #subhead { display: none; }';
    document.getElementsByTagName('head')[0].appendChild(style);

    //Expand main div to width of iframe
    var mainDivStyle = document.createElement('style');
    mainDivStyle.type = 'text/css';
    mainDivStyle.innerHTML = '#globalDiv { width: 100%; }';
    document.getElementsByTagName('head')[0].appendChild(mainDivStyle);
    
    //Make concert toolbar visible
    var concertToolbarStyle = document.createElement('style');
    concertToolbarStyle.type = 'text/css';
    concertToolbarStyle.innerHTML = '.concertToolbar { display: inherit; }';
    document.getElementsByTagName('head')[0].appendChild(concertToolbarStyle);
    
}
