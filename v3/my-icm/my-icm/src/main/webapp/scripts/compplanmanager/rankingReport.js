/*
 Licensed Materials - Property of IBM
 IBM Product Name: 5725I02
 (c) Copyright IBM Corp. 2005, 2015
 U.S. Government Users Restricted Rights: Use, duplication or disclosure
 restricted by GSA ADP Schedule Contract with IBM Corp.
 */



var rankingReport = function () {
    var value = {
        transformedData: [],
        selectedPayee: {},
        selectedReport: "Earnings",
        dummy_display_picture: "../images/compplanmanager/dummy_display_picture.png",
        availableReports: [
            {
                tableName: "Earnings",
                displayName: "Total Earnings",
                frontunit: "$",
                backunit: "",
                color: "#7CC7FF",
                icon: "../images/compplanmanager/icon_earnings_bar.png"
            }, {
                tableName: "Performance",
                displayName: "Average Performance",
                frontunit: "",
                backunit: "%",
                color: "#83C367",
                icon: "../images/compplanmanager/icon_attainment_pie.png"
            }, {
                tableName: "Actuals",
                displayName: "Total Actuals",
                frontunit: "$",
                backunit: "",
                color: "#0AC1B6",
                icon: "../images/compplanmanager/icon_txSIze_bar.png"
            }],

        heightPerPayee: 50,
        typeColorDecreaseStep: 5,
        greyDecreaseStep: 1,
        color: {
            Earnings: "#00B4E3",
            Performance: "#8CD211",
            Actuals: "#FBBA00",
            Grey: "#E2E2E2"
        },
        periodToDate: {},
        orderDates: [],
        selectedDate: [],
        selectedPieType: "",
        selectedPieSlice: false,
        svgHeightMargin: 50, // sometimes the last name gets cutoff without margin.
        yaxisMargin: 120
    }

    return value;
}
var renderRankingReport = function (data, calendarData) {

    var currentReport = new rankingReport();
    var sliderHandles = [];

    pulseProperties.width = (parseFloat(d3.select(".svg-container").style("width")));



    pulseProperties.svg = d3.select(".svg-container")
        .append("div")
        .attr("class", "svg-overflow-container")
        .append("svg")
        .style("width", pulseProperties.width + "px");



    var lowestLevel = getLowestLevel();
    currentReport.orderDates = getCalendarLevel(calendarData, lowestLevel);
    currentReport.periodToDate = getCalendarEndDates(calendarData, lowestLevel);

    var payeeIdToInfo = createPayeeIdToInfoMap(data.payees);
    currentReport.transformedData = TransformToChartData(data, payeeIdToInfo);

    renderRankingReportLevelPanel(currentReport.orderDates, payeeIdToInfo);
    renderAvailableReports(currentReport.transformedData, payeeIdToInfo);
    drawGraph(payeeIdToInfo);


    function TransformToChartData(data, payeeIdToInfo) {
        var transformedData = {};
        transformedData["names"] = ["Earnings", "Performance", "Actuals"];

        //map the indexes for each table returned
        var tableIdxMap = {};
        data.categories.forEach(function (d, i) {
            tableIdxMap[d.name] = i;
        });

        //processData in pulseGraphProperties.js
        var table = data.categories[tableIdxMap["Actuals"]];
        transformedData["Actuals"] = processData(table, payeeIdToInfo);

        table = data.categories[tableIdxMap["Earnings"]];
        transformedData["Earnings"] = processData(table, payeeIdToInfo);

        table = data.categories[tableIdxMap["Performance"]];
        transformedData["Performance"] = processData(table, payeeIdToInfo);

        return transformedData;
    }

    function changeSliderToSingle() {
        var ui_slider = jQuery(".ranking-level-slider");
        // Due to jQuery bug http://bugs.jqueryui.com/ticket/9355
        // Changing range on the fly doesn't work that well until v1.11.
        // Work around is to destroy and recreate.
        ui_slider.slider("destroy");
		
		// Recreate
		createSlider(true);
        // Update UI
        //double slider has extra step, -1 here.
        ui_slider.slider("option", "value", sliderHandles[1] - 1);
        d3.select("#slider-right-text").text(currentReport.orderDates[sliderHandles[1] - 1]);
        d3.select("#slider-left-text").style("opacity", 0);

    }

    function filterByDateRange(period) {
        var thisDate = currentReport.periodToDate[period];
        var lowerDate = currentReport.periodToDate[currentReport.orderDates[sliderHandles[0]]].startDate;
        var upperDate = currentReport.periodToDate[currentReport.orderDates[Math.min(sliderHandles[1] -1 , currentReport.orderDates.length - 1)]].endDate;
        if (thisDate.startDate >= lowerDate && thisDate.endDate <= upperDate)
            return true;
        return false;
    }

    function changeSliderToRange() {
        // Modify handles to be valid
        if (sliderHandles[1] == 0) {
            sliderHandles = [0, 1];
        }
        else if (sliderHandles[0] == sliderHandles[1]) {
            sliderHandles = [sliderHandles[0] - 1, sliderHandles[1]];
        }

        var ui_slider = jQuery(".ranking-level-slider");

        ui_slider.slider("destroy");
		
        // Recreate
        createSlider(false);
		
        // Left label visible
        d3.select("#slider-left-text").style("opacity", 1);
		
        // Update selected Dates
        currentReport.selectedDate = currentReport.orderDates.filter(filterByDateRange);
		
		
        //currentReport.selectedDate = currentReport.orderDates.slice(sliderHandles[ 0 ] , sliderHandles[ 1 ] + 1);
        d3.select("#slider-left-text").text(currentReport.periodToDate[currentReport.selectedDate[0]].displayStartDate);        
        
        if (currentReport.selectedReport === "Performance")
            d3.select("#slider-right-text").text(currentReport.orderDates[ui.value]);
        else
            d3.select("#slider-right-text").text(currentReport.periodToDate[currentReport.selectedDate[currentReport.selectedDate.length - 1]].displayEndDate);

    }

    function drawGraph(payeeIdToInfo) {


        pulseProperties.svg.selectAll(".ranking-report-yaxis").remove();
        pulseProperties.svg.selectAll(".ranking-report-bar-container").remove();


        //Calcualte height for over-flow container.
        var outerHeight = 0;
        outerHeight += jQuery('#masthead').outerHeight(true);
        outerHeight += jQuery('#subhead').outerHeight(true);
        outerHeight += jQuery('#menu').outerHeight(true);
        outerHeight += jQuery('.footer-container').outerHeight(true);

        var svgContainerHeight = jQuery(document).height() - outerHeight - 120;
        d3.select('.svg-overflow-container').style("height", svgContainerHeight + "px");



        //CALCULATE SUM OF TYPE IN SELECTED RANGE OF DATE
        var maxValue = 0;

        var processedData = currentReport.transformedData[currentReport.selectedReport];

        var selectedDate = [];

        if (currentReport.selectedReport == "Performance") {
            selectedDate = [currentReport.orderDates[Math.min(sliderHandles[1], currentReport.orderDates.length - 1)]];
        }
        else {
            selectedDate = currentReport.selectedDate;
        }

        var hasDateFilter = currentReport.selectedDate.length !== 0;

        processedData.forEach(function (payee) {
            var typeArray = [];
            var typeArrayIdxMap = {};

            payee.dateArray.forEach(function (entry) {
                //if ((!hasDateFilter) || (hasDateFilter && selectedDate.indexOf(entry.date) !== -1)) {
                if (selectedDate.indexOf(entry.date) !== -1) {
                    for (var type in entry.types) {
                        if (entry.types.hasOwnProperty(type)) {

                            if (!typeArrayIdxMap.hasOwnProperty(type)) {
                                typeArray.push({ x0: 0, x1: 0, name: type });
                                typeArrayIdxMap[type] = typeArray.length - 1;
                            }

                            if (entry.types[type] > 0)
                                typeArray[typeArrayIdxMap[type]].x1 += entry.types[type];
                        }
                    }
                }
            });

            //update x1.
            typeArray.forEach(function (d, i) {
                if (i !== 0) {
                    d.x0 += typeArray[i - 1].x1;
                    d.x1 += typeArray[i - 1].x1;
                }
            });
            payee.typeArray = typeArray;
        });

        processedData.sort(function (a, b) {
            if ((!a.typeArray.length) && (!b.typeArray.length))
                return 0;
            if (!a.typeArray.length)
                return -1;
            if (!b.typeArray.length)
                return 1;
            return a.typeArray[a.typeArray.length - 1].x1 - b.typeArray[b.typeArray.length - 1].x1
        });

        if (!processedData.length || !processedData[0].typeArray.length) {
            //no data erase right hand side panel..
            d3.select('.panel-container').selectAll('*').remove();
            return;
        }

        maxValue = processedData[processedData.length - 1].typeArray[processedData[0].typeArray.length - 1].x1

        if (!Object.keys(currentReport.selectedPayee).length)
            currentReport.selectedPayee = new Payee(processedData[processedData.length - 1].payeeID, processedData[processedData.length - 1].Name);

        var height = processedData.length * currentReport.heightPerPayee;

        d3.select(".svg-container").select("svg").style("height", height + "px")
        
        

        //PIE CHART
        var pieChartData;
        for (var i = 0; i < processedData.length; i++) {
            if (processedData[i].payeeID === currentReport.selectedPayee.PayeeID) {
                pieChartData = processedData[i].typeArray;
                break;
            }

            if (i === processedData.length - 1) {
                //Payee no longer available, select new one.
                currentReport.selectedPayee.PayeeID = processedData[i].payeeID;
                currentReport.selectedPayee.Name = processedData[i].Name;
                pieChartData = processedData[i].typeArray;
            }
        }

        //Finished processing data..
        /////////////////////////////////////////////////////////////////////////////////


        pulseProperties.y = d3.scale.ordinal()
            .domain(processedData.map(function (d, i) {
                return i;
            }))

        pulseProperties.y.rangeRoundBands([height, 0], 0.5, 0);


        var yAxis = d3.svg.axis();

        yAxis.orient('left').scale(pulseProperties.y);

        yAxis.tickFormat(function (d, i) {
            return processedData[i].Name;
        });

        var y_xis = pulseProperties.svg.append('g')
            .attr("class", "ranking-report-yaxis")
            .call(yAxis);

        y_xis.selectAll("path").remove();


        y_xis.selectAll('.tick')
            .each(function (d, index) {
                insertLinebreaks(this);
				var payeeID = processedData[index].payeeID;
				insertPayeeImage(this, payeeIdToInfo[payeeID].imageUrl, currentReport.dummy_display_picture, index)
			});


        y_xis.selectAll("text").style("font-size", "15px")
            .style("font-weight", "bold").style("font-family", "Arial")
            .style("fill", function (d, i) {

                if (d === currentReport.selectedPayee.Name) {
                    return currentReport.color[currentReport.selectedReport]
                }
                else {
                    return "#8e8e8e";
                }
            });

        y_xis.attr("transform", "translate(" + currentReport.yaxisMargin + ",0)");


        //BACK GROUND BAR

        var report = getCurrentReportObj();

        var barContainer = pulseProperties.svg.selectAll(".ranking-report-bar-container")
            .data(processedData);


        var barContainerEnter = barContainer.enter();

        var text = barContainerEnter.append("g")
            .attr("class", "ranking-report-bar-container")
            .append("text")
            .attr("class", "ranking-report-bar-value");

        pulseProperties.x = d3.scale.linear()
            .rangeRound([150,
                pulseProperties.width - pulseProperties.graphMargin.horizontal - 350]);

        pulseProperties.x.domain([0, maxValue]);




        text = barContainer.selectAll(".ranking-report-bar-value");


        text.text(function (d) {
            if (report.tableName === "Performance") {
                // Return current period value instead of aggregated.
                return report.frontunit + formatNumber(d.typeArray[d.typeArray.length - 1].x1 / d.typeArray.length) + report.backunit;
            }
            return report.frontunit + formatNumber(d.typeArray[d.typeArray.length - 1].x1) + report.backunit;
        })
            .attr("x", function (d) {
                return pulseProperties.x(maxValue) + 25
            })
            .attr("y", pulseProperties.y.rangeBand() / 2)
            .style("fill", function (d, i) {
                if (d.payeeID === currentReport.selectedPayee.PayeeID) {
                    return currentReport.color[currentReport.selectedReport]
                }
                else {
                    return "#5A5A5A";
                }
            });

        barContainer.attr("transform", function (d, i) {
            return "translate( " + currentReport.yaxisMargin + ", " + pulseProperties.y(i) + ")";
        })
            .attr("height", pulseProperties.y.rangeBand())
            .attr("width", function (d) {
                return pulseProperties.x(maxValue)
            });



        //BAR
        var bar = barContainer.selectAll(".ranking-report-bar")
            .data(function (d) {
                var typeArrayWithSpaceFiller = d.typeArray.slice(); // copy
                var x0 = d.typeArray[d.typeArray.length - 1].x1;
                var x1 = maxValue;
                typeArrayWithSpaceFiller.push({ x0: x0, x1: x1 });
                return typeArrayWithSpaceFiller;
            });

        //TYPE BAR
        bar.enter().append("rect")
            .attr("class", "ranking-report-bar");


        bar.attr("height", pulseProperties.y.rangeBand())
            .attr("width", function (d) {
                return pulseProperties.x(d.x1) - pulseProperties.x(d.x0)
            })
            .attr("x", function (d) {
                return pulseProperties.x(d.x0)
            })
            .attr("fill", function (d, i) {
                if (i === this.parentNode.__data__.typeArray.length)
                    return "#F8F8F8"; //space filler
                else
                    return getTypeColor(currentReport.color[currentReport.selectedReport], i, currentReport.typeColorDecreaseStep);
            })
            .on("click", function (d) {
                selectPayee(new Payee(this.parentNode.__data__.payeeID, this.parentNode.__data__.Name), payeeIdToInfo);
            });


        renderRightHandSidePanel(pieChartData);
        
        // add extra height to svg after graph is rendered, this is because sometimes the last name get cut off.
        // not using outer padding because outer padding scales with the length of the graph, it will create lots of empty space
        // at the top. 
        var fix_height = processedData.length * currentReport.heightPerPayee + currentReport.svgHeightMargin;
        d3.select(".svg-container").select("svg").style("height", fix_height + "px");
    }


    function renderRightHandSidePanel(pieChartData) {
        //we are assuming there's only three type now...
        var displayValue = pieChartData[pieChartData.length - 1].x1;
        if (currentReport.selectedReport === "Performance") {
        	displayValue = displayValue / pieChartData.length;
        }
        var sumOfAllTypes = pieChartData[pieChartData.length - 1].x1;
        
        var panelContainer = d3.select(".panel-container");
        panelContainer.style("margin-right", "80px")
        //TITLE
        var greycolorDict = {};
        var colorDict = {};
        pieChartData.forEach(function (d, i) {
            greycolorDict[d.name] = getTypeColor(currentReport.color.Grey, i, currentReport.greyDecreaseStep); //
            colorDict[d.name] = getTypeColor(currentReport.color[currentReport.selectedReport], i, currentReport.typeColorDecreaseStep);
        });

        var report = getCurrentReportObj();

        panelContainer.selectAll("*").remove();

        panelContainer.append("div")
            .attr("class", "panel-container-title")
            .text(report.displayName + " Details")
            .style("font-size", "20px")
            .style("color", "#4d4d49")
            .style("margin-bottom", "16px");

        panelContainer.append("div")
            .attr("class", "ranking-line-separator");

        var totalHeader = panelContainer.append("div")
            .attr("class", "panel-payee-earning")
        totalHeader.append("p")
            .text(currentReport.selectedPayee.Name)//+ "
            .style("font-size", "18px")
            .style("color", "#5d5d5d")
            .style("font-weight", "bold")
            .style("margin-bottom", "58px")
            .style("float", "left");

        totalHeader.append("p")
            .text(" " + report.frontunit + formatNumber(displayValue) + report.backunit)  //
            .style("font-size", "18px")
            .style("color", "#5d5d5d")
            .style("font-weight", "bold")
            .style("margin-bottom", "58px")
            .style("float", "right");


        ///PIES
        var width = parseFloat(panelContainer.style("width")),
            height = 172,
            radius = 86,
            innerRadius = 28,
            outerRadius = radius,
            outerRadiusStep = 3;

        var pie = d3.layout.pie().value(function (d) {
            return d.x1 - d.x0
        }).sort(d3.descending);


        var pieContainer = panelContainer.append("div")
            .attr("class", "pie-container")
            .style("margin-bottom", "50px")
            .append("svg:svg")
            .attr("width", width)
            .attr("height", height)
            .append("g")
            .attr("transform", "translate(" + width / 2 + "," + height / 2 + ")");

        var pieSlice = pieContainer.selectAll("path").data(pie(pieChartData))

        if (pieChartData[pieChartData.length - 1].x1 === 0)
            return;

        pieSlice.enter().append("svg:path");
        pieSlice.attr("d", d3.svg.arc()
            .padAngle(.02)
            .innerRadius(innerRadius)
            .outerRadius(function (r, i) {
                return outerRadius - (outerRadiusStep * i);
            }))
            .style("fill", function (d, i) {
                if (pieChartData[i].name === currentReport.selectedPieType) {
					showPieType(this, i);
					currentReport.selectedPieType = pieChartData[i].name;
					currentReport.selectedPieSlice = this;
					return colorDict[d.data.name];
				}
				return getTypeColor(currentReport.color.Grey, i, currentReport.greyDecreaseStep);
			})
			.on("click", function (d, i) {
				var name = pieChartData[i].name;
				hidePieType(this);
				if (currentReport.selectedPieType === name) {
					currentReport.selectedPieType = "";
					currentReport.selectedPieSlice = false;
				}
				else {
					currentReport.selectedPieType = name;
					currentReport.selectedPieSlice = this;
					showPieType(this, i);
				}
			})
			.each(function (d, i) {
				if (i === 0 && (currentReport.selectedPieType === "")) {
					showPieType(this, i);
					currentReport.selectedPieType = pieChartData[i].name;
					currentReport.selectedPieSlice = this;
				}
			});


function showPieType(pieSlice, i) {
    var value = 0;
    var color;
    d3.select(pieSlice).style("fill", function (d, i) {
        color = colorDict[d.data.name];
        value = d.data.x1 - d.data.x0;
        return color;
    });
    d3.select(pieSlice.parentNode).append("text")
        .attr("class", "earning-pie-center-text")
        .attr("transform", "translate(0, 7)")
        .text(function (d) {
			return (Math.round((value / sumOfAllTypes) * 100) + "%")
        })
        .style("fill", currentReport.color[currentReport.selectedReport])

    var name = pieChartData[i].name;
    var typeSum = pieChartData[i].x1 - pieChartData[i].x0;
    var detail = panelContainer.append("div")
        .attr("class", "earning-type-detail");

    detail.append("svg")
        .attr("height", 16)
        .attr("width", 25)
        .append("rect")
        .attr("height", 16)
        .attr("width", 16)
        .style("fill", color)


    detail.append("span").text(name).style("font-weight", "bold")
        .style("color", "#6d6d6d")
        .style("font-size", "16px")
        .append("span")
        .text(": " + report.frontunit + formatNumber(typeSum) + report.backunit)
        .style("color", "#a9a9aa");
}

function hidePieType(pieSlice) {
    d3.select(pieSlice).style("fill", function (d, i) {
        return greycolorDict[d.data.name];
    });
    d3.select(pieSlice.parentNode).select("text").remove();

    if (currentReport.selectedPieSlice) {
        d3.select(currentReport.selectedPieSlice).style("fill", function (d, i) {
            return greycolorDict[d.data.name];
        });

        d3.select(currentReport.selectedPieSlice.parentNode).select("text").remove();
    }
    panelContainer.selectAll(".earning-type-detail").remove();
}
    }


function renderRankingReportLevelPanel(orderDates, payeeIdToInfo) {

    var leftText = d3.select(".level-selection-container").append("div")
        .attr("class", "ranking-report-slider-text")
        .attr("id", "slider-left-text")
        .text(currentReport.periodToDate[currentReport.orderDates[0]].displayStartDate);
    d3.select(".level-selection-container").append("div")
        .attr("class", "ranking-level-slider");
    var rightText = d3.select(".level-selection-container").append("div")
        .attr("class", "ranking-report-slider-text")
        .attr("id", "slider-right-text")
        .text(currentReport.periodToDate[currentReport.orderDates[currentReport.orderDates.length - 1]].displayEndDate);


    var width = pulseProperties.width - pulseProperties.graphMargin.horizontal - 320 + "px"
    d3.select(".ranking-level-slider").style("width", width);


    sliderHandles = [0, currentReport.orderDates.length];

    currentReport.selectedDate = currentReport.orderDates.filter(filterByDateRange);
		
    //currentReport.selectedDate = currentReport.orderDates.slice(sliderHandles[ 0 ] , sliderHandles[ 1 ] + 1);
    createSlider(false);

    d3.select(".ui-widget-header").style("background", currentReport.color[currentReport.selectedReport]);
}

function createSlider(single) {
    if (single === true) {
        jQuery(".ranking-level-slider").slider({
            range: false,
            min: 0,
            max: currentReport.orderDates.length - 1,
            step: 1,
            value: 0
        });
    }
    else {
        jQuery(".ranking-level-slider").slider({
            range: true,
            min: 0,
            max: currentReport.orderDates.length,
            step: 1,
            values: sliderHandles
        });
    }

    jQuery(".ranking-level-slider").on("slide", function (event, ui) {

        if (jQuery(".ranking-level-slider").slider("option", "range") === false) {
            sliderHandles[1] = ui.value;
				
            // Reset lower handle
            if (ui.value < sliderHandles[0]) {
                sliderHandles[0] = 0;
            }
            //currentReport.selectedDate = [currentReport.orderDates[ui.value - 1]];
            d3.select("#slider-right-text").text(currentReport.orderDates[ui.value]);
        }
        else {
            if ((ui.values[0]) >= ui.values[1])
                return false;
            sliderHandles = ui.values;
        }

        if (sliderHandles[0] == sliderHandles[1]) {
            currentReport.selectedDate = [currentReport.orderDates[sliderHandles[0]]];
        }
        else {
            currentReport.selectedDate = currentReport.orderDates.filter(filterByDateRange);
            //currentReport.selectedDate = currentReport.orderDates.slice(sliderHandles[ 0 ] , sliderHandles[ 1 ] + 1);
        }


        d3.select("#slider-left-text").text(currentReport.periodToDate[currentReport.selectedDate[0]].displayStartDate);
        
        if (currentReport.selectedReport === "Performance")
            d3.select("#slider-right-text").text(currentReport.orderDates[ui.value]);
        else
            d3.select("#slider-right-text").text(currentReport.periodToDate[currentReport.selectedDate[currentReport.selectedDate.length - 1]].displayEndDate);

        updateSelectedTable();
        drawGraph(payeeIdToInfo);
    });

    d3.select(".ui-slider").style("height", "20px");
    d3.selectAll(".ui-slider-handle").style("height", "24px");

}

function renderAvailableReports(allProcessedData, payeeIdToInfo) {
    var buttonP = d3.select("body")
        .append("div")
        .attr("class", "footer-container")
        .selectAll(".available-report-button")
        .data(currentReport.availableReports)
        .enter()
        .append("button")
        .on("click", function (d) {
            selectReport(d.tableName, payeeIdToInfo)
        })
        .attr("class", "available-report-button").append("p").attr("class", "available-report-p");

    d3.select("body").style('height', '100vh');


    var top = buttonP.append("span");

    top.append("img").attr("src", function (d) { return d.icon; });

    top.append("span").attr("class", "available-report-value")
        .style("font-size", "34px").style("color", "#727272");

    buttonP.append("p").text((function (d) {
        return d.displayName
    }))
        .style("margin-left", "30px");

    updateSelectedTable();
}

function getTotalCount(table) {
    var payeeCount, numberOfPeriods, numberOfTypes = 0;
    if (table.length > 0) {
        payeeCount = table.length;
        numberOfPeriods = currentReport.selectedDate.length ? currentReport.selectedDate.length : currentReport.orderDates.length;
        numberOfTypes = Object.keys(table[0].dateArray[0].types).length
    }

    var totalCount = payeeCount * numberOfPeriods * numberOfTypes;
    if (totalCount == 0 || isNaN(totalCount)) {
        totalCount = 1;
    }
    return totalCount;	
            
}

    function selectReport(tableName, payeeIdToInfo) {
        
        if (currentReport.transformedData[tableName].length === 0)
            return;
        
        currentReport.selectedReport = tableName;
        currentReport.selectedPieType = "";
        currentReport.selectedPieSlice = false;
		
		// Change to single slider if Performance is selected
		if (currentReport.selectedReport === "Performance") {
			changeSliderToSingle();
		}
		else {
			changeSliderToRange();
		}
    
        updateSelectedTable();
        drawGraph(payeeIdToInfo);
}

function selectPayee(payee, payeeIdToInfo) {
    currentReport.selectedPayee = payee;
    drawGraph(payeeIdToInfo);
}


function updateSelectedTable() {
    d3.selectAll(".available-report-button")
        .style("font-weight", function (d) {
            if (d.tableName === currentReport.selectedReport) {
                return "bold";
            }
            else {
                return "normal";
            }
        });

    d3.select(".ui-widget-header").style("background", currentReport.color[currentReport.selectedReport]);
    //update value..
    var hasDateFilter = currentReport.selectedDate.length > 0;
    d3.selectAll(".available-report-value").text(function (d, i) {
        var data = currentReport.transformedData[d.tableName].dateSum;
        var sum = 0;

        if (d.tableName === "Performance") {
            // Find MIN/MAX in payees (data is already sorted)
            var processedData = currentReport.transformedData[d.tableName];
            
            if (processedData.length === 0)		
                return " - "	
            
            var min = processedData[0].total;
            var max = 0;
            processedData.forEach(function (payee) {
                var total = 0;
                var size = 0;
                var endIndex = Math.min(sliderHandles[1], payee.dateArray.length - 1);
                for (var key in payee.dateArray[endIndex].types) {
                    total += payee.dateArray[endIndex].types[key];
                    size++;
                }
                var averageTotalPerformance = total / size;
                if (min > averageTotalPerformance)
                    min = averageTotalPerformance;
                if (max < averageTotalPerformance)
                    max = averageTotalPerformance;
            });
            return " " + formatNumber(min, 0) + d.backunit + "- " + formatNumber(max, 0) + d.backunit;
        }
        else {
            Object.keys(data).map(function (key) {
                if (!hasDateFilter || (hasDateFilter && currentReport.selectedDate.indexOf(key) !== -1)) {
                    sum += data[key].value
                }
            });
            return " " + d.frontunit + formatNumber(sum, 1) + d.backunit;
        }
    });


}
function getCurrentReportObj() {
    return currentReport.availableReports.filter(function (d) {
        return d.tableName === currentReport.selectedReport;
    })[0];
}
function getTypeColor(baseColor, typeIdx, step) {
    //deduct step*i% from the base color for each new type.
    var num = parseInt(baseColor.slice(1), 16);
    var amt = Math.round(2.55 * typeIdx * (step));
    var r = (num >> 16) + amt, g = (num >> 8 & 0x00FF) + amt, b = (num & 0x0000FF) + amt;
    return "#" + (0x1000000 + (r < 255 ? r < 1 ? 0 : r : 255) * 0x10000 + (g < 255 ? g < 1 ? 0 : g : 255) * 0x100 + (b < 255 ? b < 1 ? 0 : b : 255)).toString(16).slice(1);
}
function getLowestLevel() {
    var levelIdx;
    calendarData.timelevel.columns.forEach(function (d, i) {
        if (d === "Level") {
            levelIdx = i;
        }
    });
    return calendarData['timelevel'].data[calendarData['timelevel'].data.length - 1][levelIdx];
}

function insertLinebreaks(tick) {
    var el = d3.select(tick).select("text");
    var fullName = el[0][0].textContent;
    var words = [fullName];
    if (fullName.length > 12) {
        words = fullName.split(' ');
    }

    el.text('');

    var needToolTip = false;
        
    // only show 2 lines. if more than 2, leave it to tool tip
    for (var i = 0; i < words.length; i++) {
        if (i < 2) {
            var nameString = words[i];
            // name too long to fit in one line
            if (nameString.length > 12) {

                nameString = nameString.substring(0, 10);
                nameString += '..';
                needToolTip = true;
            }


            var tspan = el.append('tspan').text(nameString);
            if (i > 0)
                tspan.attr('x', 120).attr('dy', '15');
        }
        else if (!needToolTip) {
            // append .. to second line so they know there are third line/ tool tip
            words[2] += '..';
            needToolTip = true;
            i = words.length; // end loop
            
        }
    }

    if (needToolTip)
        addToolTip(tick, fullName);


    el.attr("x", 120);
}

function addToolTip(tick, fullName) {

    var tip = d3.select(".report-tip");
    var tipLabel;
    if (!tip.node()) {
        tip = d3.select("body")
            .append('div')
            .attr("class", "report-tip")
            .style("position", "absolute");

        tip.append("text")
            .style("fill", pulseProperties.ColorEnum.LabelGray)
            .attr("class", "report-tip-title");
    }

    tipLabel = d3.select(".report-tip-title");

    d3.select(tick)
        .on('mouseenter', function (d) {
            var relativeRect = this.getBoundingClientRect();
            tip.style("display", "block")
                .style("left", (relativeRect.left + relativeRect.width / 2 - 60) + "px")
                .style("top", (relativeRect.top - relativeRect.height + jQuery(window).scrollTop()) + "px");

            tipLabel.text(fullName);
            var width = tipLabel.node().getBoundingClientRect().width;

            tip.style("width", width + 20 + "px");

        })
        .on('mouseout', function (d) {
            tip.style("display", "none");
        });

}
}

