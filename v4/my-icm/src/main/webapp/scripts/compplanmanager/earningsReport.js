/*
 Licensed Materials - Property of IBM
 IBM Product Name: 5725I02
 (c) Copyright IBM Corp. 2005, 2015
 U.S. Government Users Restricted Rights: Use, duplication or disclosure
 restricted by GSA ADP Schedule Contract with IBM Corp.
 */
var earningReport = function(){
    var value = {
    processedData: [],
    selectedLevel: "",
    availableLevels: [],
    bonusPieSelectedType: false,
    commissionPieSelectedType: false,
    bonusIconURL:  "../images/compplanmanager/earning_icon_1.png",
    commissionIconURL:  "../images/compplanmanager/earning_icon_2.png"
    }
    return value;
}



var renderEarningReport = function (data) {
	// Constants
	var OTHER_INDEX = 0;
	var ADJUSTMENT_INDEX = 1;
	var COMMISSION_INDEX = 2;
	var BONUS_INDEX = 3;
	var ColorEnum = pulseProperties.ColorEnum;

    var currentReport = new earningReport();

    //pulseGraphProperties.js
    initGraph();

    currentReport.processedData = TransformToChartData(data);
    renderLevelPanel();
    renderHorizontalBar(currentReport.processedData);
    renderRightHandSidePanel(currentReport.processedData);


    loadTable(data);

    function TransformToChartData(data) {
		
        var dataForChart = [];
        var bonusSum = 0;
        var adjustmentSum = 0;
        var commissionSum = 0;
		var otherSum = 0;
		var earningSum = 0;
        var dateIndexMap = {};


        var tableNames = ["Commission", "ManualPayoutAdjustments", "Bonus", "Earnings"];

        var commissionTypeValueArray = [];
        var bonusTypeValueArray = [];
        var commissionTypeIdxMap = {};
        var bonusTypeIdxMap = {};

        ///LOAD IN ALL TABLES
        tableNames.forEach(function (table) {
            var tableIdx, tableType, tableValue, tableTime, tableName, tableLevel;
            tableName = table;
            data.categories.forEach(function (d, idx) {
                if (d.name === tableName) {
                    tableIdx = idx;
                }
            });
            for (var i = 0; i < data.categories[tableIdx].columns.length; i++) {
                switch (data.categories[tableIdx].columns[i]) {
                    case "Type":
                        tableType = i;
                        break;
                    case "Value":
                        tableValue = i;
                        break;
                    case "Time":
                        tableTime = i;
                        break;
                    case "Level":
                        tableLevel = i;
                        break;
                }
            }
            data.categories[tableIdx].data.forEach(function (d, idx) {
                var date = d[tableTime];
                var earningType = d[tableType];
                var level = d[tableLevel];

                if (currentReport.availableLevels.indexOf(level) === -1)
                    currentReport.availableLevels.push(level);

                var earningValue = parseFloat(d[tableValue]);

                var adjustment = tableName === "ManualPayoutAdjustments" ? earningValue : 0;
                var commission = tableName === "Commission" ? earningValue : 0;
                var bonus = tableName === "Bonus" ? earningValue : 0;
				var earnings = tableName === "Earnings" ? earningValue : 0;

                if (level === currentReport.availableLevels[0]) {
                    // only need to sum once for the one level
                    bonusSum += bonus;
                    commissionSum += commission;
                    adjustmentSum += adjustment;
					earningSum += earnings;

                    //this is the lowest level, the start and end date.
                    if (idx === 0)
                        currentReport.startDate = date;
                    currentReport.endDate = date;
                }

                if (!dateIndexMap.hasOwnProperty(date)) {

                    var verticalChartValues = [
						{name: "OtherValue", y0: 0, y1: 0},
						{name: "AdjustmentValue", y0: 0, y1: 0},
                        {name: "CommissionValue", y0: 0, y1: 0},
                        {name: "BonusValue", y0: 0, y1: 0},
						];

                    var newDateItem = dataForChart.push({
                        Date: date,
                        verticalChartValues: verticalChartValues,
                        verticalChartHeight: Math.max(0, adjustment) + commission + bonus,
                        level: level
                    });

                    dateIndexMap[date] = dataForChart.length - 1;
                }

                var thisDate = dataForChart[dateIndexMap[date]];
				
				// Add earnings value for later calculation
				thisDate["verticalChartValues"][OTHER_INDEX].y1 += earnings;
				
                thisDate["verticalChartValues"][ADJUSTMENT_INDEX].y1 += adjustment;
                thisDate["verticalChartValues"][COMMISSION_INDEX].y1 += commission;
                thisDate["verticalChartValues"][BONUS_INDEX].y1 += bonus;
				
                var tablesToLoad = [
                    {table: "Commission", earningValue: commission, typeIdxMap: commissionTypeIdxMap, typeArray: commissionTypeValueArray},
                    {table: "Bonus", earningValue: bonus, typeIdxMap: bonusTypeIdxMap, typeArray: bonusTypeValueArray}
                ]

                tablesToLoad.forEach(function(d){
                    if (tableName === d.table && level === currentReport.availableLevels[0]){
                        if (!d.typeIdxMap.hasOwnProperty(earningType)) {
                            d.typeArray.push({earningName: tableName, type: earningType, value: parseFloat(d.earningValue)});
                            d.typeIdxMap[earningType] = d.typeArray.length -1;
                        }
                        else {
                            d.typeArray[d.typeIdxMap[earningType]].value += parseFloat(d.earningValue);
                        }
                    }
                })
            });
			
			
			
        });
		
		// Loop through all bars to add "Other" because it's calculated from values of all other three types.
		/*
		dataForChart.forEach(function(d) {
			var otherValue = d["verticalChartValues"][OTHER_INDEX].y1 - (d["verticalChartValues"][ADJUSTMENT_INDEX].y1 + d["verticalChartValues"][COMMISSION_INDEX].y1 + d["verticalChartValues"][BONUS_INDEX].y1);
			d["verticalChartValues"][OTHER_INDEX].y1 = otherValue;
			d.verticalChartHeight += otherValue;
			otherSum += otherValue;
		});
		*/

        
			
        //stack the bars on top of each other, this is done separately due to adjustment can be negative
        //thisDate.verticalChartHeight = thisDate["verticalChartValues"][2].y1
        dataForChart.forEach(function(d){
			var otherValue = d["verticalChartValues"][OTHER_INDEX].y1 - (d["verticalChartValues"][ADJUSTMENT_INDEX].y1 + d["verticalChartValues"][COMMISSION_INDEX].y1 + d["verticalChartValues"][BONUS_INDEX].y1);
			d["verticalChartValues"][OTHER_INDEX].y1 = otherValue;
			d.verticalChartHeight += otherValue;
			
			var isOtherPositive = d["verticalChartValues"][OTHER_INDEX].y1 > 0;
			var isAdjustmentPositive = d["verticalChartValues"][ADJUSTMENT_INDEX].y1 > 0;
			
			var positiveOther = Math.max(0, d["verticalChartValues"][OTHER_INDEX].y1);
            var positiveAdjustment = Math.max(0, d["verticalChartValues"][ADJUSTMENT_INDEX].y1);
			
			if (isOtherPositive == isAdjustmentPositive || isAdjustmentPositive) {
				d["verticalChartValues"][ADJUSTMENT_INDEX].y0 += positiveOther;
				d["verticalChartValues"][ADJUSTMENT_INDEX].y1 += positiveOther;
			}
			else {
				d["verticalChartValues"][OTHER_INDEX].y0 += positiveAdjustment;
				d["verticalChartValues"][OTHER_INDEX].y1 += positiveAdjustment;
			}
			
            d["verticalChartValues"][COMMISSION_INDEX].y0 += positiveAdjustment;
            d["verticalChartValues"][COMMISSION_INDEX].y1 += positiveAdjustment;
			
			d["verticalChartValues"][COMMISSION_INDEX].y0 += positiveOther;
            d["verticalChartValues"][COMMISSION_INDEX].y1 += positiveOther;
			
            d["verticalChartValues"][BONUS_INDEX].y0 +=  d["verticalChartValues"][COMMISSION_INDEX].y1;
            d["verticalChartValues"][BONUS_INDEX].y1 +=  d["verticalChartValues"][COMMISSION_INDEX].y1;
			
            d.verticalChartHeight = d["verticalChartValues"][BONUS_INDEX].y1
        });
		
		
		// Horizontal bar chart
        dataForChart.horizontalChartValues = [];
		otherSum = earningSum - adjustmentSum - commissionSum - bonusSum;
		var isOtherSumNegative = otherSum < 0;
		var isAdjustmentSumNegative = adjustmentSum < 0;
		var postiveOther = isOtherSumNegative ? 0 : otherSum;
		var positiveAdjustment = isAdjustmentSumNegative ? 0 : adjustmentSum;
		
		// Negative
		if (isOtherSumNegative && isAdjustmentSumNegative) {
			dataForChart.horizontalChartValues.push({name: "TotalOtherValue", x0: adjustmentSum, x1: otherSum + adjustmentSum, barIdx: 1});
			dataForChart.horizontalChartValues.push({name: "TotalAdjustmentValue", x0: 0, x1: adjustmentSum, barIdx: 1});
		}
		else if (isOtherSumNegative){
			dataForChart.horizontalChartValues.push({name: "TotalOtherValue", x0: 0, x1: otherSum, barIdx: 1});
			dataForChart.horizontalChartValues.push({name: "TotalAdjustmentValue", x0: 0, x1: adjustmentSum, barIdx: 0});
		}
		else if (isAdjustmentSumNegative) {
			dataForChart.horizontalChartValues.push({name: "TotalOtherValue", x0: 0, x1: otherSum, barIdx: 0});
			dataForChart.horizontalChartValues.push({name: "TotalAdjustmentValue", x0: 0, x1: adjustmentSum, barIdx: 1});
		}
		else {
			dataForChart.horizontalChartValues.push({name: "TotalOtherValue", x0: 0, x1: otherSum, barIdx: 0});
			dataForChart.horizontalChartValues.push({name: "TotalAdjustmentValue", x0: otherSum, x1: otherSum + adjustmentSum, barIdx: 0});
		}
		
		dataForChart.horizontalChartValues.push(
            {name: "TotalCommissionValue", x0: positiveAdjustment + postiveOther, x1: positiveAdjustment + postiveOther + commissionSum, barIdx: 0},
            {name: "TotalBonusValue", x0: positiveAdjustment + postiveOther + commissionSum, x1: positiveAdjustment+ postiveOther + bonusSum + commissionSum, barIdx: 0});


        //load rhs panel data:
        //
        // [commissionTypeValueArray: [{type:commissionType earningValue:200}, {commissionType2 300}]
        // bonusTypeValueArray:[{"bonusType1 200}, {bonusType2 300"}]]
        //
        dataForChart.rightPanelValues = [bonusTypeValueArray,commissionTypeValueArray];

        return dataForChart;
    }

    function drawGraph(){
        var verticalBarSvg = pulseProperties.svg;


        var margin = pulseProperties.margin,
            width = pulseProperties.width,
            height = pulseProperties.height;

        var graphMargin = {horizontal: 80, vertical: 0};

        var x = d3.scale.ordinal()
            .rangeRoundBands([0 + graphMargin.horizontal, width - graphMargin.horizontal - 20], 0.5);

        var barY = d3.scale.linear()
            .rangeRound([height, 0 + graphMargin.vertical]);

        var color = d3.scale.ordinal()
            .range([ColorEnum.CommissionColor, ColorEnum.BonusColor]);




        verticalBarSvg.selectAll("rect").remove();
        verticalBarSvg.selectAll(".barConatiner").remove();
        verticalBarSvg.select(".x.axis").remove();
        verticalBarSvg.select(".y.axis").remove();

        var levelData = [];

        currentReport.processedData.forEach(function(d){
            if (d.level === currentReport.selectedLevel){
                levelData.push(d);
            }
        });


        currentReport.startDate = levelData[0].Date;
        currentReport.endDate = levelData[levelData.length - 1].Date;


        color.domain(["CommissionValue", "BonusValue"]);

        var minAdjustment = Math.min(d3.min(levelData, function (d) {
            return d["verticalChartValues"][ADJUSTMENT_INDEX].y1;
        }), 0);
		
		var minNegative = Math.min(d3.min(levelData, function (d) {
			return Math.min(d["verticalChartValues"][ADJUSTMENT_INDEX].y1, d["verticalChartValues"][OTHER_INDEX].y1);
        }), 0);

        x.domain(levelData.map(function (d, i) {
            return d.Date;
        }));
        barY.domain([minNegative, d3.max(levelData, function (d) {
            return d["verticalChartHeight"];
        })]);


        //pulseGraphProperties.js
        applyXAxis(x);
        applyYaxis(barY, 4 ,-width + 50);

        var barContainer = verticalBarSvg.selectAll(".barConatiner")
            .data(levelData);

        barContainer.enter().append("g");
        barContainer.attr("class", "g")
            .attr("transform", function (d) {
                return "translate(" + x(d.Date) + ",0)"; // x(d.date) get the scaled x position.
            })
            .selectAll("rect")
            .data(levelData)
            .attr("y", function (d) {
                return barY(d.verticalChartHeight);
            });

        var bars = barContainer.selectAll("rect")
            .data(function (d) {
                return d.verticalChartValues; //!!! DATA BINDS TO d.values
            });
        bars.enter().append("rect");
        bars.attr("width", x.rangeBand())
            .attr("y", function (d) {
                return barY(Math.max(0, d.y1));
            })
            .attr("height", function (d) {
                return Math.abs(barY(d.y0) - barY(d.y1)); //Draw each bar separately return Math.abs(x(d.value) - x(0));
            })
            .style("fill", function (d) {

                if (d.name === "AdjustmentValue") {
                    if (d.y1 > 0)
                        return ColorEnum.AdjustmentPostive;
                    if (d.y1 <= 0)
                        return ColorEnum.AdjustmentNegative;
                }
				else if (d.name === "OtherValue") {
                    if (d.y1 > 0)
                        return ColorEnum.OtherPositive;
                    if (d.y1 <= 0)
                        return ColorEnum.OtherNegative;
                }
                return color(d.name); // Pick different color for Transaction and Credit
            });

        //update xaxis position
        pulseProperties.svg
            .select(".x.axis")
            .attr("transform", "translate(0," + (pulseProperties.xAxisTextMargin + barY(minNegative)) + ")");



        d3.select(".level-date-range-text").text(function(){
            if (currentReport.startDate === currentReport.endDate)
                return currentReport.startDate;
            else
                return currentReport.startDate +" - "+ currentReport.endDate;
        });
    }


    function renderHorizontalBar(data) {

        d3.select(".svg-container").append("div")
            .style("margin-top", "20px")
            .style("margin-left", "80px")
            .append("text")
            .text("Total Compensation")
            .style("font-size", "18px")
            .style("color", ColorEnum.TextGray);

        var margin = {top: 40, right: 20, bottom: 50, left: 150}, //{top: 60, right: 100, bottom: 36, left: 100},
            width = pulseProperties.width - 130,
            height = 20;

        var graphMargin = {horizontal: 0, vertical: 0};

        var x = d3.scale.linear()
            .range([0, width - graphMargin.horizontal ]);


        var y = d3.scale.ordinal()
            .rangeRoundBands([0, height], .2);

        var color = d3.scale.ordinal()
            .range([ColorEnum.CommissionColor, ColorEnum.BonusColor]);

		var tip = d3.select(".report-tip");
		var tipTitle = d3.select(".report-tip-title");
		var tipValue = d3.select(".report-tip-value");
        var tipLabel;
		if (!tip.node()) {
			tip = d3.select("body")
				.append('div')
				.attr("class", "report-tip")
				.style("position", "absolute");
			
			
			tipLabel = tip.append("text")
				.style("fill", ColorEnum.LabelGray)
				.attr("class","report-tip-title");
		}

		var barParentSvg = d3.select(".svg-container")
            .append("svg")
            .attr("width", width + margin.left + margin.right)
            .attr("height", height + margin.top + margin.bottom);
			
		var horizontalBarSvg = barParentSvg
			.append("g")
            .attr("transform", "translate(" + margin.left + "," + margin.top + ")");
		
        horizontalBarSvg.selectAll("rect").remove();

        var values = data.horizontalChartValues;

        var minAdjustment = Math.min(d3.min(values, function (d) {
            return d.x1;
        }), 0);

        x.domain([minAdjustment, d3.max(values, function (d) {
            return d.x1;
        })]);


        y.domain(values.map(function (d) {
            return d.barIdx;
        }));
        color.domain(["CommissionValue", "BonusValue"]);

        var horizontalBar = horizontalBarSvg.selectAll(".bar")
            .data(values)
            .enter();
        horizontalBar.append("rect")
            .attr("x", function (d) {
                if (d.x1 <= 0)
                    return x(d.x1);
                else
                    return x(d.x0);
            })
            .attr("y", function (d) {
                return y(d.barIdx);
            })
            .attr("width", function (d) {
                return Math.abs(x(d.x0) - x(d.x1));
            })
            .attr("height", y.rangeBand())
            .style("fill", function (d) {

                if (d.name === "TotalAdjustmentValue") {
                    if (d.x1 > 0)
                        return ColorEnum.AdjustmentPostive;
                    if (d.x1 <= 0)
                        return ColorEnum.AdjustmentNegative;
                }
				else if (d.name === "TotalOtherValue") {
                    if (d.x1 > 0)
                        return ColorEnum.OtherPositive;
                    if (d.x1 <= 0)
                        return ColorEnum.OtherNegative;
                }
                return color(d.name);})
			.on('mouseenter', function(d) {
				mouseHoverShowToolTip(tip, tipLabel, this, d);
			})
			.on('mouseout', function(d) {
				tip.style("display", "none");
			});

    }
	
	function mouseHoverShowToolTip(tip, title, current, barElement) {
		var relativeRect = current.getBoundingClientRect();
		tip.style("display", "block")
			.style("left", (relativeRect.left + relativeRect.width / 2 - 60) + "px")
			.style("top", (relativeRect.top - relativeRect.height - 37 + jQuery(window).scrollTop()) + "px");
		
		// Title label
		var text = "";
		switch (barElement.name){
			case "TotalAdjustmentValue":
				text = "Total Adjustment";
				break;
			case "TotalCommissionValue":
				text = "Total Commission";
				break;
			case "TotalBonusValue":
				text = "Total Bonus";
				break;
			case "TotalOtherValue":
				text = "Other";
				break;
		}
		
		var valueText = "";
		var value = barElement.x1 - barElement.x0;
		if (value < 0)
			valueText = "($" + formatNumber(Math.abs(value)) + ")";
		else
			valueText = "$"+ formatNumber(value)
		
		title.html(text + "<br />" + valueText);
	}

    function renderRightHandSidePanel(data){
        var totalCommission, totalBonus, totalEarning, totalAdjustment, totalOther;
		totalOther = data.horizontalChartValues[OTHER_INDEX].x1 - data.horizontalChartValues[OTHER_INDEX].x0;
        totalCommission = data.horizontalChartValues[COMMISSION_INDEX].x1 - data.horizontalChartValues[COMMISSION_INDEX].x0;
        totalBonus = data.horizontalChartValues[BONUS_INDEX].x1 - data.horizontalChartValues[BONUS_INDEX].x0;
        totalAdjustment = data.horizontalChartValues[ADJUSTMENT_INDEX].x1 - data.horizontalChartValues[ADJUSTMENT_INDEX].x0;
        totalEarning = totalBonus + totalCommission + totalAdjustment + totalOther;


        var earning_types = d3.scale.ordinal()
            .range(["Total Bonus", "Total Commission"]);

        var earning_values = [totalBonus, totalCommission];

        var highLightColor ={"Commission":ColorEnum.CommissionHighlight, "Bonus": ColorEnum.BonusHighlight};

		// All shades of gray
        var color = d3.scale.ordinal()
            .range(["#ededed", "#eaeaea", "#e5e5e5", "#e2e2e2", "#dddddd", "#dddddd", "#dddddd"]);


        var earningDiv = d3.selectAll(".panel-container")
            .style("margin-top","10px")
            .append("div").style("margin-bottom","16px");

        var earningP = earningDiv.append("p");
        earningP.append("span")
                .attr("class", "earning-report-panel-item-left-text")
                .text("Total Earning")
        earningP.append("line");
        earningP.append("span")
                .attr("class", "earning-report-panel-item-right-text")
                .text("$" +formatNumber(totalEarning)).style("margin-right", "75px");

        ///PIES

        var rightPanelItem = d3.selectAll(".panel-container").selectAll(".pie").data(data.rightPanelValues).enter()
            .append("div");

        var width = parseFloat(d3.select(".panel-container").style("width")),
            height = 180,
            radius = 80,
            innerRadius = 28,
            outerRadius = radius,
            outerRadiusStep = 4,
            translateX = (width / 2) - 30;

        earningP = rightPanelItem.append("p");
        earningP.append("span")
            .attr("class", "earning-report-panel-item-left-text")
            .text(function(d,i){return earning_types(i)});
        earningP.append("span")
            .attr("class", "earning-report-panel-item-right-text")
            .text(function(d,i){return "$"+ formatNumber(earning_values[i])}).style("margin-right", "75px");

        rightPanelItem.append("div").attr("class","earning-line-separator")
		
        var pieContainer = rightPanelItem.append("div")
            .attr("class","earning-pie-container")
            .append("svg:svg")
                .attr("width", width)
                .attr("height", height)
            .append("g")
                .attr("transform", "translate(" + (translateX) + "," + height / 2 + ")");

        var pieSlice = pieContainer.selectAll("path")
            .data(d3.layout.pie().value(function(d){return d.value})).sort(d3.descending).enter().append("svg:path");


        var textdiv = d3.selectAll(".earning-pie-container").append("div")
            .attr("class", "earning-pie-bottom-div")
            .style("text-align", "center")
            .style("margin-top", "12px")
            .style("margin-right","75px")
            .style("min-height","36px");


        pieSlice.attr("d", d3.svg.arc()
                            .padAngle(.02)
                            .innerRadius(innerRadius)
                            .outerRadius(function (r, i) {
                return outerRadius - (outerRadiusStep*i);
            }))
                .style("fill", function(d, i) {return color(i); })
                .each(function(d, i){
                    if (i === 0){
                        selectPie(this, d);
                    }
                })
                .on("click",function(d){
                    selectPie(this, d);
                })
                .on("mouseenter", function(d) {
                    if ((d.data.earningName === "Bonus" && !currentReport.bonusPieSelectedType)
                        ||(d.data.earningName === "Commission" && !currentReport.commissionPieSelectedType))

                        showPieType(this,d);
                     })

                .on("mouseout", function(d) {
                    if ((d.data.earningName === "Bonus" && !currentReport.bonusPieSelectedType && this)
                        ||(d.data.earningName === "Commission" && !currentReport.commissionPieSelectedType))

                        hidePieType(d.data.earningName, this);
                });
				
				
		// Add Other
		var rightPanelEnd = d3.selectAll(".panel-container");
		earningP = rightPanelEnd.append("p");
		
		//var earningP = earningDiv.append("p");
		var formattedOtherText = formatNumber(Math.abs(totalOther));
		formattedOtherText = totalOther < 0 ? 
			"($" + formattedOtherText + ")" : "$" + formattedOtherText;
        earningP.append("span")
                .attr("class", "earning-report-panel-item-left-text")
                .text("Other")
        earningP.append("line");
        earningP.append("span")
                .attr("class", "earning-report-panel-item-right-text")
                .text(formattedOtherText).style("margin-right", "75px");
				
        function selectPie(pieSlice, d)
        {
            var name = d.data.type;
            hidePieType(d.data.earningName, pieSlice);

            if (d.data.earningName === "Commission"){
                if (this === currentReport.commissionPieSelectedType){
                    currentReport.commissionPieSelectedType = false;
                }
                else{
                    currentReport.commissionPieSelectedType = pieSlice;
                    showPieType(pieSlice, d);
                }
            }

            if (d.data.earningName === "Bonus"){
                if (this === currentReport.bonusPieSelectedType){
                    currentReport.bonusPieSelectedType = false;
                }
                else{
                    currentReport.bonusPieSelectedType = pieSlice;
                    showPieType(pieSlice, d);
                }
            }
        }

        function showPieType(pieSlice, d){
            var partial = d.data.value;
            var earningName = d.data.earningName;
            var total = earningName === "Commission" ? totalCommission : totalBonus;
            d3.select(pieSlice).style("fill", highLightColor[earningName]);
            d3.select(pieSlice.parentNode).append("text")
                .attr("class", "earning-pie-center-text")
                .attr("transform", "translate(0,7)")
                .text(function(d, i){
                	if (total == 0)
                		return "";
                	
                	return (Math.floor((partial / total) * 100)+"%")
                })
                .style("fill", highLightColor[earningName]);

            var bottomDiv = d3.select(pieSlice.ownerSVGElement.parentNode).select(".earning-pie-bottom-div");
            var pTag = bottomDiv.append("p");
            pTag.append("img")
                .attr("src", function(d){
                    return earningName === "Commission" ? currentReport.commissionIconURL : currentReport.bonusIconURL;
                });

            pTag.append("text").text(" $" + formatNumber(partial)).style("font-size","14px").style("font-family","Arial")
                .append("span").text(" " + d.data.type).style("font-size", "12px").style("font-color",ColorEnum.PieChartText).style("font-family","Arial");
        }




        function hidePieType(earningName, pieSlice){
            if (currentReport.commissionPieSelectedType && earningName === "Commission") {
                d3.select(currentReport.commissionPieSelectedType).style("fill", function (d, i) {
                    return color(i);
                })
                d3.select(currentReport.commissionPieSelectedType.parentNode).selectAll("text").remove();
                d3.select(currentReport.commissionPieSelectedType.ownerSVGElement.parentNode).select(".earning-pie-bottom-div").selectAll("*").remove();
            }

            if (currentReport.bonusPieSelectedType && earningName === "Bonus") {
                d3.select(currentReport.bonusPieSelectedType).style("fill", function (d, i) {
                    return color(i);
                })
                d3.select(currentReport.bonusPieSelectedType.parentNode).selectAll("text").remove();
                d3.select(currentReport.bonusPieSelectedType.ownerSVGElement.parentNode).select(".earning-pie-bottom-div").selectAll("*").remove();
            }

            d3.select(pieSlice).style("fill", function(d, i) { return color(i); })
            d3.select(pieSlice.parentNode).selectAll("text").remove();
            d3.select(pieSlice.ownerSVGElement.parentNode).select(".earning-pie-bottom-div").selectAll("*").remove();
        }

    }

    function renderLevelPanel(){

        d3.select(".level-selection-buttons-container")
            .selectAll(".level-selection-button")
            .data(currentReport.availableLevels)
            .enter()
            .append("button")
            .attr("class", "level-selection-button")
            .text(function (d) {
                return d
            })
            .on("click", function (d) {
                selectLevel(d);
            });


        if (currentReport.selectedLevel === ""){
            selectLevel(currentReport.availableLevels[0]);
        }
    }

    function selectLevel(level){
        currentReport.selectedLevel = level;
        updateLevelButtonHighlight(level);
        drawGraph();
    }

    function loadTable(data) {

        var valueIdx, dateIdx, adjusterIdx, commentIdx;

        var table =  data.categories.filter(
            function(d){
                return d.name === "AdjustmentsDetails"
            })[0]

        table.columns.forEach(function(d, i){
            if (d === "Value")
                valueIdx = i;
            if (d === "Comment")
                commentIdx = i;
            if (d === "Time")
                dateIdx = i;
            if (d === "Adjuster")
                adjusterIdx = i;
        });


        var displayColumns = [];
        table.data.forEach(function (d) {
            var row = [];
            row.push(parseFloat(d[valueIdx]));
            row.push(d[dateIdx]);
            row.push(d[adjusterIdx]);
            row.push(d[commentIdx]);
            displayColumns.push(row);
        });

        d3.select(".table-container")
            .append("table")
            .style("cellpadding","0")
            .style("cellspacing","0")
            .style("border","0")
            .attr("class","display")
            .attr("id","data_grid")
            .style('margin-bottom', '30px')
            .style('border', '1px solid #ccccca');


        jQuery('#data_grid').dataTable({
            "data": displayColumns,
            "bFilter": false,
            "bLengthChange": false,
            "iDisplayLength": 13,
            "columns": [
                {"title": "Adjustment Value"},
                {"title": "Adjustment Date"},
                {"title": "Approved By"},
                {"title": "Comment",}
            ]
        });

    }


};
