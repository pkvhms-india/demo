/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  � Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
var numCharts = 0;
var numChartsRendered = 0;
var chartNames = new Array();
var numExportingCharts = 0;
var topValues = new Array();
var leftValues = new Array();
var numImageData = 0;
var PDFExportMessage = "";
var waitingForPDF = false;


function FC_Rendered(DOMId) {
    // some charts (e.g., Multi-Series 3D Combination) send rendered events
    // even though it hasn't actually finished rendering, check for this.
    if (getChartFromId(DOMId).hasRendered()) {
        numChartsRendered++;

        if (waitingForPDF && numCharts == numChartsRendered) {
            waitingForPDF = false;

            exportChartsToPDF();
        }
    }
}

function ImageDataCallBack(out) {
    numExportingCharts--;
    var stream = out.stream;
    var chartFileName = out.meta.DOMId;

    addExportDiv(chartFileName, stream);

    if (numExportingCharts == 0) {
        document.getElementById("pdfExportForm").submit();
        grayOut(false);
    }
}

function ExportCharts() {
    numCharts = jQuery(".fusionchart").length;
    chartNames = jQuery(".fusion-chart-name").map(function() { return jQuery(this).val(); });

    if (numCharts == 0) {
        document.getElementById("pdfExportForm").submit();
        return;
    }

    grayOut(true);

    //want to check for IE, only browser this is required.
    //spm-17554, we actually need this for Chrome, too.
    if (navigator.userAgent.indexOf("MSIE") != -1 || navigator.userAgent.toLowerCase().indexOf("chrome") > -1) {
        moveChartsForPDF();
    }

    if (numCharts != numChartsRendered) {
        waitingForPDF = true;
        return;
    }
    else {
        exportChartsToPDF();
    }
}

function exportChartsToPDF() {
    // var testChart = getChartFromId(chartNames[0]); //at least one chart to test

    // if(!testChart.getImageData){ //chart is rendered using HTML 5, not supported for PDF export yet.
    // 	if (navigator.userAgent.indexOf("MSIE") != -1  || navigator.userAgent.toLowerCase().indexOf("chrome") > -1){
    // 		moveChartsBack();
    // 	}
    // 	document.getElementById("pdfExportForm").submit();
    // 	grayOut(false);
    // 	return;
    // }

    var isFirefox = typeof window.InstallTrigger !== 'undefined';

    var callback = function() {
        if (numExportingCharts == 0) {
            document.getElementById("pdfExportForm").submit();
            grayOut(false);
        }
    }

    for (var i = 0;i < numCharts;i++) {
        if (numExportingCharts < numCharts) {
            var chartName = chartNames[i];
            var chart = getChartFromId(chartName);

            // check the chart type, FusionChart or D3
            if (chart && chart.getImageData) {
                chart.getImageData({ exportCallback: "ImageDataCallBack" });
                numExportingCharts++;
            } else {
                numExportingCharts++;
                if (isFirefox) {
                    getD3ImageDataWithoutCanvg(chartName, callback);
                }
                else {
                    var stream = getD3ImageData(chartName);
                    addExportDiv(chartName, stream);
                    numExportingCharts--;
                }
            }
        }
    }

    if (!isFirefox) {
        callback();
    }

}

// get the d3 svg and convert it to base64-encoded bmp data
function getD3ImageDataWithoutCanvg(chartName, callback) {
    var element = document.getElementById("Fusion_" + chartName);
    var svg = d3.select(element)[0][0].select("svg")[0];

    if (!svg) {
        return;
    }

    if (svg.getAttribute("cssIncluded") !== "true") {
        addCSSToSVG(svg);
    }

    var serializer = new XMLSerializer(),
        svgStr = serializer.serializeToString(svg),
        canvas = document.createElement("canvas");

    var img = new Image();
    img.src = 'data:image/svg+xml;base64,' + window.btoa(unescape(encodeURIComponent(svgStr)));
    var w = svg.getBoundingClientRect().width,
        h = svg.getBoundingClientRect().height;
    canvas.width = w;
    canvas.height = h;

    img.onload = function() {
        canvas.getContext("2d").drawImage(img, 0, 0, w, h);
        var stream = canvas.toDataURL().split(",")[1];
        addExportDiv(chartName, stream);
        numExportingCharts--;

        callback();
    }
}

// get the d3 svg and convert it to base64-encoded bmp data
function getD3ImageData(chartName) {
    var element = document.getElementById("Fusion_" + chartName);
    var svg = d3.select(element)[0][0].select("svg")[0];

    if (!svg) {
        return;
    }

    svg = getSVGWithUnderline(svg);

    if (svg.getAttribute("cssIncluded") !== "true") {
        addCSSToSVG(svg);
    }

    var serializer = new XMLSerializer(),
        svgStr = serializer.serializeToString(svg),
        canvas = document.createElement("canvas");

    canvas.width = svg.clientWidth;
    canvas.height = svg.clientHeight;

    canvg(canvas, svgStr);

    var stream = canvas.toDataURL().split(",")[1];

    // remove fake underline
    d3.select(svg).selectAll(".fakeUnderline").remove();

    return stream;
}

function getSVGWithUnderline(element) {
    var svg = d3.select(element);
    var allText = svg.selectAll("text");

    var addUnderline = function(textElement, parent, textParent) {
        // temporaryly remove font-style to get the precise bounding box
        // add the font-style after
        var element = textParent || textElement;
        var fontStyle = element.style("font-style");
        element.style("font-style", null);
        var box = element.node().getBBox();
        element.style("font-style", fontStyle);
        if (box.width === 0)
            return;

        if (textParent) {
            var textHeight = box.height / textParent.node().childElementCount,
                x1 = parseFloat(textElement.attr("x")) + parseFloat(textElement.attr("dx") || 0),
                x2 = x1 + textElement.node().getComputedTextLength(),
                y1 = y2 = parseFloat(textElement.attr("y")) + textHeight * 0.1,
                stroke = textElement.style("fill") || textParent.style("fill") || "black",
                transform = (textElement.attr("transform") || "") + (textParent.attr("transform") || ""),
                opacity = textElement.attr("opacity") || textParent.attr("opacity"),
                visibility = textElement.attr("visibility") || textParent.attr("visibility"),
                display = textElement.attr("display") || textParent.attr("display");
        }
        else {
            var textHeight = box.height,
                x1 = box.x,
                x2 = box.x + box.width,
                y1 = y2 = box.y + box.height * 0.9,
                stroke = textElement.style("fill") || "black",
                transform = textElement.attr("transform"),
                opacity = textElement.attr("opacity"),
                visibility = textElement.attr("visibility"),
                display = textElement.attr("display");
        }

        var strokeWidth = 1 + Math.floor(textHeight / 36);

        var line = parent.append("line").attr("class", "fakeUnderline").attr("x1", x1).attr("y1", y1).attr("x2", x2).attr("y2", y2)
            .attr("stroke", stroke).attr("stroke-width", strokeWidth);
        if (transform)
            line.attr("transform", transform);
        if (opacity)
            line.attr("opacity", opacity);
        if (visibility)
            line.attr("visibility", visibility);
        if (display)
            line.attr("display", display);
    };

    allText.filter(function(d, i) {
        if (this.style.textDecoration === "underline")
            return true;
        else if (this.childElementCount > 0) {
            if (this.childNodes[0].style.textDecoration === "underline")
                return true;
        }
        return false;
    }).each(function(d, i) {
        var parent = d3.select(this.parentNode);
        if (this.childElementCount === 0) {
            addUnderline(d3.select(this), parent);
        } else {
            for (var i = 0;i < this.childElementCount;i++) {
                var tspan = this.childNodes[i];
                addUnderline(d3.select(tspan), parent, d3.select(this));
            }
        }
    });

    return svg.node();
}

// add chart data into form element for export submission
function addExportDiv(chartName, stream) {
    var exportDiv = document.getElementById("chartInfo");

    var newFileDiv = document.createElement('div');
    var newStreamDiv = document.createElement('div');

    newFileDiv.setAttribute("id", "FusionChartDiv_" + chartName);
    newStreamDiv.setAttribute("id", "FusionChartDiv_" + chartName + "stream");

    newFileDiv.innerHTML = "<input type=\"hidden\" name=\"chartFileNames[" + numImageData + "]\" value=\"" + chartName + "\">";
    newStreamDiv.innerHTML = "<input type=\"hidden\" name=\"chartStreams[" + numImageData + "]\" value=\"" + stream + "\">";

    numImageData++;

    exportDiv.appendChild(newFileDiv);
    exportDiv.appendChild(newStreamDiv);

    if (navigator.userAgent.indexOf("MSIE") != -1 || navigator.userAgent.toLowerCase().indexOf("chrome") > -1) {
        moveChartBack(chartName);
    }
}

//All this function does is ensure that all charts are moved to allow rendering/image data gathering
//In IE this takes the form of moving charts so they are "visible" so that they receive processor time to finish rendering
//With other browsers we don't need to do anything
function moveChartsForPDF() {
    for (var i = 0;i < numCharts;i++) {
        var chartName = chartNames[i];
        var chart = getChartFromId(chartName);
        var curDiv = "Fusion_" + chartName;
        var currentChartDiv = document.getElementById(curDiv);

        currentChartDiv.style.position = "fixed";

        topValues[curDiv] = currentChartDiv.style.top;
        leftValues[curDiv] = currentChartDiv.style.left;
        currentChartDiv.style.top = "1px";

        var width = (-1 * currentChartDiv.offsetWidth) + 1;
        currentChartDiv.style.left = width + "px";
    }
}

//this function will take all the charts that have been moved for PDF and return them to their original location
//only call this after moving the charts
function moveChartsBack() {

    if (navigator.userAgent.indexOf("MSIE") == -1 && navigator.userAgent.toLowerCase().indexOf("chrome") == -1)
        return;

    for (var i = 0;i < numCharts;i++) {
        var chartName = chartNames[i];
        moveChartBack(chartName);
    }
}

function moveChartBack(chartName) {
    var curDiv = "Fusion_" + chartName;
    var currentChartDiv = document.getElementById(curDiv);

    if (currentChartDiv) {
        currentChartDiv.style.position = "absolute";
        currentChartDiv.style.top = topValues[curDiv];
        currentChartDiv.style.left = leftValues[curDiv];
        currentChartDiv.style.position = "static";
    }
}

function grayOut(vis) {
    var zindex = 50;
    var opacity = 70;
    var opaque = (opacity / 100);
    var bgcolor = '#000000';
    var dark = document.getElementById('darkenScreenObject');
    var message = document.getElementById('pdfExportMessage');

    if (!dark) {
        var tbody = document.getElementsByTagName("body")[0];
        var tnode = document.createElement('div');			// Create the layer.
        tnode.style.position = 'fixed';					    // Fixed position
        tnode.style.top = '0px';								// In the top
        tnode.style.left = '1px';								// Left corner of the page
        tnode.style.overflow = 'hidden';						// Try to avoid making scroll bars            
        tnode.style.display = 'none';							// Start out Hidden
        tnode.id = 'darkenScreenObject';						// Name it so we can find it later
        tbody.appendChild(tnode);							// Add it to the web page
        dark = document.getElementById('darkenScreenObject');	// Get the object.
    }

    if (!message) {
        var tbody = document.getElementsByTagName("body")[0];
        var tnode = document.createElement('div');
        tnode.style.position = 'fixed';
        tnode.style.overflow = 'hidden';
        tnode.style.display = 'none';
        tnode.id = 'pdfExportMessage';
        tbody.appendChild(tnode);
        message = document.getElementById('pdfExportMessage');
    }
    var pageWidth;
    var pageHeight;

    if (vis) {
        // Calculate the page width and height 
        if (document.body && (document.body.scrollWidth || document.body.scrollHeight)) {
            if (this.outerWidth) { //Chrome, Firefox, and IE 9
                pageWidth = (this.outerWidth > document.body.scrollWidth ? this.outerWidth : document.body.scrollWidth) + "px";
                pageHeight = (this.outerHeight > document.body.scrollHeight ? this.outerHeight : document.body.scrollHeight) + "px";
            }
            else if (this.screen.width) { //IE 8
                pageWidth = (this.screen.width > document.body.scrollWidth ? this.screen.width : document.body.scrollWidth) + "px";
                pageHeight = (this.screen.height > document.body.scrollHeight ? this.screen.height : document.body.scrollHeight) + "px";
            }
        } else if (document.body.offsetWidth) {
            pageWidth = document.body.offsetWidth + 'px';
            pageHeight = document.body.offsetHeight + 'px';
        } else {
            pageWidth = '100%';
            pageHeight = '100%';
        }
        //set the shader to cover the entire page and make it visible.
        dark.style.opacity = opaque;
        dark.style.MozOpacity = opaque;
        dark.style.filter = 'alpha(opacity=' + opacity + ')';
        dark.style.zIndex = zindex;
        dark.style.backgroundColor = bgcolor;
        dark.style.width = pageWidth;
        dark.style.height = pageHeight;
        dark.style.display = 'block';

        message.style.zIndex = zindex + 5;
        message.innerHTML = PDFExportMessage;
        message.style.width = 600;
        message.style.height = 25;
        message.style.color = "#FFFFFF";

        var topPt = (screen.height - 50) / 2;
        var leftPt = (screen.width - 275) / 2;

        message.style.top = topPt + "px";
        message.style.left = leftPt + "px";
        message.style.display = 'block';
    } else {
        dark.style.display = 'none';
        message.style.display = "none";
    }
}

// add external css as inline style for svg
function addCSSToSVG(svg) {
    var used = "";
    var sheets = document.styleSheets;
    for (var i = 0;i < sheets.length;i++) {
        if (sheets[i].title === 'embed') {
            continue;
        }
        var rules = sheets[i].cssRules;
        for (var j = 0;j < rules.length;j++) {
            var rule = rules[j];
            if (typeof (rule.style) != "undefined") {
                var elems = svg.querySelectorAll(rule.selectorText);
                if (elems.length > 0 && rule.selectorText !== 'svg') {
                    used += rule.selectorText + " { " + rule.style.cssText + " }\n";
                }
            }
        }
    }

    var s = document.createElement('style');
    s.setAttribute('type', 'text/css');
    s.setAttribute('title', 'embed');
    s.innerHTML = "/*<![CDATA[*/\n" + used + "\n/*]]>*/";

    var defs = document.createElement('defs');
    defs.appendChild(s);
    svg.insertBefore(defs, svg.firstChild);
    svg.setAttribute("cssIncluded", true);
}