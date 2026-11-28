/*
    Licensed Materials - Property of IBM
    IBM Product Name: 5725I02
    (c) Copyright IBM Corp. 2005, 2015
    U.S. Government Users Restricted Rights: Use, duplication or disclosure
    restricted by GSA ADP Schedule Contract with IBM Corp.
*/
var pulseProperties = {
    margin: {top: 10, right: 30, bottom: 55, left: 100},
    width: 80,
    height: 425,
    xAxisTextMargin: 10,
    yAxisTextMargin: 10,
    graphMargin: {horizontal: 30, vertical: 0},
    svg : {},
    timeLevels:  [],
    payeeImageHeight: 30,
    payeeImageWidth: 30,
    ColorEnum: Object.freeze({
		CommissionColor : "#51d0d0",
		BonusColor : "#c0f0e7",
		AdjustmentPostive : "#19afa7", 
		AdjustmentNegative : "#ff7d87",
		OtherPositive : "#ABA16A",
		OtherNegative : "#EFEDA1",
		TextGray : "#8e8e93",
		LabelGray : "#9e9e9e",
		CommissionHighlight : "#26c4c4",
		BonusHighlight : "#81e2cf",
		PieChartText : "#9e9e9e"
	})
};

function initGraph(){

    var svgContainerWidth = (parseFloat(d3.select(".svg-container").style("width")));


    pulseProperties.svg = d3.select(".svg-container")
        .append("svg")
        .attr("width", svgContainerWidth)
        .attr("height", pulseProperties.height + pulseProperties.margin.top + pulseProperties.margin.bottom)
        .append("g")
        .attr("transform", "translate(" + pulseProperties.margin.left + "," + pulseProperties.margin.top + ")");

    pulseProperties.width = svgContainerWidth - pulseProperties.margin.left - pulseProperties.margin.right;

    d3.select('#content').style("max-height",null);

}



function createPayeeIdToInfoMap(rawPayeeInfoSet) {
	var PayeeInfoJSONKeys = {
			ID : "PayeeID",
			NAME : "Name",
			IMAGE_URL : "ImageUrl"
	};
	
	var payeeIdToInfo = {};
	
	rawPayeeInfoSet.forEach(function(payeeInfo, index){
		var id = payeeInfo[PayeeInfoJSONKeys.ID];
		var name = payeeInfo[PayeeInfoJSONKeys.NAME];
		var imageUrl = payeeInfo[PayeeInfoJSONKeys.IMAGE_URL];
		
		payeeIdToInfo[id] = { payeeId: id, name: name, imageUrl: imageUrl };
	});
	
	return payeeIdToInfo;
}

// Parse Team Rankings/Performance report data
function processData(rawTable, payeeIdToInfo){
    
    var colummsIdxMap = {};
    var hasTimeLevel = false, hasType = false;
	var isValuePercentage = rawTable.name === "Performance";

    rawTable.columns.forEach(function(d,i){
        var columnName = d;
        if (d === "Level")
            hasTimeLevel = true;
        if (d ==="EarningType" || d === "ActualsType" || d === "PerformanceType" || d ==="QuotaType") {
            hasType = true;
            columnName = "Type";
        }

        if (d === "Percentage"){
            columnName = "Value";
        }

        colummsIdxMap[columnName] = i;
    });

    var payeeDateIdxMap = {};

    var dateSum = {}; // {date: Month 01, value: 123121 level: Month} Sum of all payee in that date. used when no payee in selected in performance report.
    var processedData = [];

    rawTable.data.forEach(function (entry){
        var date = entry[colummsIdxMap["Time"]];
        var payee = entry[colummsIdxMap["Payee"]];
        var payeeName = payeeIdToInfo[payee].name;
        var value = parseFloat(entry[colummsIdxMap["Value"]]);
		if (isValuePercentage) {
			value = value * 100;
		}

        //optional columns
        var type = entry[colummsIdxMap["Type"]];
        var level = entry[colummsIdxMap["Level"]];

        if (!dateSum.hasOwnProperty(date)){
            dateSum[date] = {level: level, value: 0};
        }
        dateSum[date].value += value;


        if (hasTimeLevel && pulseProperties.timeLevels.indexOf(level) === -1){
            pulseProperties.timeLevels.push(level)
        }

        if (!payeeDateIdxMap.hasOwnProperty(payee)){ //new payee.
            processedData.push({payeeID: payee, dateArray: [], total: 0, Name: payeeName});
            payeeDateIdxMap[payee] = {payeeIdx: processedData.length - 1};
        }

        var thisDateArray = processedData[payeeDateIdxMap[payee].payeeIdx].dateArray;

        if (!payeeDateIdxMap[payee].hasOwnProperty(date)){ // this payee's new date.
            var newDateEntry = {date: date};

            if (hasTimeLevel){
                newDateEntry.level = level;
                newDateEntry.value = 0;
            }

            if(hasType){
                newDateEntry.types = {};
            }

            thisDateArray.push(newDateEntry);
            payeeDateIdxMap[payee][date] = thisDateArray.length -1;
        }

        var thisDateIdx = payeeDateIdxMap[payee][date]; //get this payee's this date's index

        if (hasTimeLevel){
            thisDateArray[thisDateIdx].value += value;
        }


        if(hasType){
            if (!thisDateArray[thisDateIdx].hasOwnProperty(type))
                thisDateArray[thisDateIdx]["types"][type] = value
            else
                thisDateArray[thisDateIdx]["types"][type] +=value;
        }
        //only add total once, for one time level.
        if (hasType || (hasTimeLevel && level === pulseProperties.timeLevels[0]))
            processedData[payeeDateIdxMap[payee]["payeeIdx"]].total += value;
    });

    processedData.name = rawTable.name;
    if (hasTimeLevel) {
        performanceReport.selectedLevel = pulseProperties.timeLevels[0];
        processedData.timeLevels = pulseProperties.timeLevels;
    }

    processedData.dateSum = dateSum;
    processedData.sort(function(a, b) {return a.total >= b.total ? 1 : 0;})
    return processedData;
}


function getCalendarLevel(calendarData, level){
    var returnArray = []
    var levelIdx = calendarData.calendar.columns.indexOf("Level_");
    var nameIdx = calendarData.calendar.columns.indexOf("Name_");

    var data = calendarData.calendar.data;
    for (var i = 0; i < calendarData.calendar.data.length; i++){
        if (data[i][levelIdx] === level){
            returnArray.push(data[i][nameIdx]);
        }
    }
    return returnArray;
}

function getCalendarEndDates(calendarData, level){
	var returnMap = {};
    var levelIdx = calendarData.calendar.columns.indexOf("Level_");
	var nameIdx = calendarData.calendar.columns.indexOf("Name_");
    var endIdx = calendarData.calendar.columns.indexOf("Ending_");
    var startIdx = calendarData.calendar.columns.indexOf("Starting_");

    var data = calendarData.calendar.data;
    for (var i = 0; i < calendarData.calendar.data.length; i++){
        if (data[i][levelIdx] === level){
            returnMap[data[i][nameIdx]] = {};
            var endDate = new Date(data[i][endIdx]);
            var startDate = new Date(data[i][startIdx]);
            var displayEndDate = data[i][endIdx];
            var displayStartDate = data[i][startIdx];
			returnMap[data[i][nameIdx]]['endDate'] = endDate;
			returnMap[data[i][nameIdx]]['startDate'] = startDate;
			returnMap[data[i][nameIdx]]['displayEndDate'] = displayEndDate;
			returnMap[data[i][nameIdx]]['displayStartDate'] = displayStartDate;
        }
    }
    return returnMap;
}


function updateLevelButtonHighlight(selectedLevel){
    d3.select(".level-selection-container").selectAll("button")
        .attr("class",function(d){
            if (d === selectedLevel){
                return "level-selection-selected-button";
            }
            else{
                return "level-selection-button";
            }
        })
}

function formatNumber(number, decimal){
    if (decimal === undefined)
        decimal = 1;

    var number = abbreviateNumber(number, decimal).toLocaleString();

    //IE has .00
    number = number.replace(/\.00$/,'');

    return number;
}

function abbreviateNumber(number, decPlaces) {
	if (number < 1000) {
		return number.toFixed(decPlaces);
	}
	
    decPlaces = Math.pow(10,decPlaces);
    var abbrev = [ "K", "M", "B"];
	
    for (var i=abbrev.length-1; i>=0; i--) {

        var size = Math.pow(10,(i+1)*3);

        if(size <= number) {
             number = Math.round(number*decPlaces/size)/decPlaces;

             if((number == 1000) && (i < abbrev.length - 1)) {
                 number = 1;
                 i++;
             }
             number += abbrev[i];
             break;
        }
    }

    return number;
}

function applyXAxis(xscale){

    pulseProperties.svg.append("g")
        .attr("class", "x axis")
        .attr("transform", "translate(0," + (pulseProperties.height + pulseProperties.xAxisTextMargin) + ")");

    var xAxis = d3.svg.axis()
        .scale(xscale)
        .tickSize(0)
        .orient("bottom");

    var texts = pulseProperties.svg.selectAll('.x.axis')
        .call(xAxis)
        .selectAll("text")
        .attr("fill", "#707070");

    var hasOverlappedText = false;
    var prevtext;
    texts[0].forEach(function(d, i){
        if (!prevtext){
            prevtext = d;
        }
        else{
            //determine if texts are overlapping.
            var prevRight = prevtext.getBoundingClientRect().right;
            var thisLeft = d.getBoundingClientRect().left;
            prevtext = d;
            if (prevRight >  thisLeft){
                hasOverlappedText = true;
            }
        }
    })
    if (hasOverlappedText){
        texts.style("text-anchor", "end")
            .attr("transform", function(d) {
            return "rotate(-25)"
        });
    }
}

function applyYaxis(yscale, ticks, ticksize){

    pulseProperties.svg.append("g")
        .attr("class", "y axis")
        .attr("transform", "translate("+ pulseProperties.yAxisTextMargin +", 0)");

    var yAxis = d3.svg.axis()
        .scale(yscale)
        .ticks(ticks)// we want about 4 ticks for y axis.
        .tickSize(ticksize)// horizontal lines that go through the whole graph.
        .orient("left");

    var yaxisnode = pulseProperties.svg.selectAll(".y.axis")
        .call(yAxis)
        .classed("minor", true);

    yaxisnode.selectAll("text")
        .attr("fill", "#bababa");

}

function Payee(payeeID, payeeName){
    return {PayeeID: payeeID, Name: payeeName }
}


function insertPayeeImage(element, url, dummy_display_picture, index) {
	var imageUrl = url ? url : dummy_display_picture;
	
	insertImage(element, imageUrl, index);
}

function insertImage(parentElement, url, index) {
	
	var svg = d3.select(parentElement).append("svg")
		.attr('x',-20)
		.attr('y',-15)
		.attr("width", pulseProperties.payeeImageWidth + "px")
		.attr("height", pulseProperties.payeeImageHeight + "px")
		.append("g");
	var defs = svg.append("defs").attr("id", "imgdefs");
	var circlePattern = defs.append("pattern")
		.attr("id", "circlePattern" + index)
		.attr("height", 1)
		.attr("width", 1)
		.attr("x", "0")
		.attr("y", "0");
	circlePattern.append("image")
		.attr("x", 0)
		.attr("y", 0)
		.attr("height", pulseProperties.payeeImageWidth + "px")
		.attr("width", pulseProperties.payeeImageHeight + "px")
		.attr("xlink:href", url);
	svg.append("circle")
		.attr("r", pulseProperties.payeeImageWidth / 2 + "px")
		.attr("cx", pulseProperties.payeeImageWidth / 2)
		.attr("cy", pulseProperties.payeeImageWidth / 2)
		.attr("fill", "url(#circlePattern" + index + ")")
	
}
	
