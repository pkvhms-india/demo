/*
 Licensed Materials - Property of IBM
 IBM Product Name: 5725I02
 (c) Copyright IBM Corp. 2005, 2015
 U.S. Government Users Restricted Rights: Use, duplication or disclosure
 restricted by GSA ADP Schedule Contract with IBM Corp.
 */

var performanceReport = function(){
    var value = {
    selectedPayeeArray: [],
    selectedLevel: "",
    color:  ["#79c447", "#4DBAC0","#3A99D8","#F0C330","#F19B2C"],

     availableReports: [{
         tableName: "QuotaTargets",
         displayName: "Total Quota",
         frontunit: "$",
         backunit: "",
         color: "#7CC7FF",
         icon: "../images/compplanmanager/report3_icon01.png"
     }, {
         tableName: "Actuals",
         displayName: "Total Actuals",
         frontunit: "$",
         backunit: "",
         color: "#0AC1B6",
         icon: "../images/compplanmanager/report3_icon02.png"
     }, {
         tableName: "Performance",
         displayName: "Average Performance",
         frontunit: "",
         backunit: "%",
         color: "#83C367",
         icon: "../images/compplanmanager/report3_icon03.png"
     }, {
         tableName: "Transactions",
         displayName: "Total Transaction",
         frontunit: "",
         backunit: "",
         color: "#FFA573",
         icon: "../images/compplanmanager/report3_icon04.png"
     }],


     tableColor:  {
            Actuals: "#0AC1B6",
            Transactions: "#FFA573",
            QuotaTargets : "#7CC7FF",
            Attainment: "#83C367"
    },
    selectedReport: "",
    dummy_display_picture: "../images/compplanmanager/dummy_display_picture.png",
    processedData: {}
    }
    return value;
}


var renderPerformanceReport = function(data) {

    var currentReport = new performanceReport();

    //pulseGraphProperties.js
    initGraph();

    var payeeIdToInfo = createPayeeIdToInfoMap(data.payees);
    var allProcessedData = TransformToChartData(data, payeeIdToInfo);
    currentReport.processedData = allProcessedData;
    currentReport.selectedReport = currentReport.availableReports[0];

    renderAvailableReports(allProcessedData, payeeIdToInfo);

    renderLevelPanel(allProcessedData[currentReport.availableReports[0].tableName]);

    selectReport(currentReport.availableReports[0], allProcessedData, payeeIdToInfo);


    d3.select("body").style('height','100vh');

    function TransformToChartData(data, payeeIdToInfo) {
        var transformedData = {};

        //map the indexes for each table returned
        var tableIdxMap = {};
        data.categories.forEach(function (d, i) {
            tableIdxMap[d.name] = i;
        });

        //processData in pulseGraphProperties.js
        var table = data.categories[tableIdxMap["Actuals"]];
        transformedData["Actuals"] = processData(table, payeeIdToInfo);

        table = data.categories[tableIdxMap["Transactions"]];
        transformedData["Transactions"] = processData(table, payeeIdToInfo);

        table = data.categories[tableIdxMap["QuotaTargets"]];
        transformedData["QuotaTargets"] = processData(table, payeeIdToInfo);

        table = data.categories[tableIdxMap["Performance"]];
        transformedData["Performance"] = processData(table, payeeIdToInfo);

        return transformedData;
    }

    function drawGraph() {

        var processedData = allProcessedData[currentReport.selectedReport];
        pulseProperties.svg.select(".x.axis").remove();
        pulseProperties.svg.select(".y.axis").remove();
        pulseProperties.svg.selectAll("rect").remove();
        pulseProperties.svg.selectAll(".dot").remove();
        pulseProperties.svg.selectAll("path").remove();


        var margin = pulseProperties.margin,
            width = pulseProperties.width,
            height = pulseProperties.height;



        pulseProperties.x = d3.scale.ordinal()
            .rangeRoundBands([0 , width  - 20], 0.5);

        pulseProperties.y = d3.scale.linear()
            .rangeRound([pulseProperties.height, 0])

        var payeeCount = currentReport.selectedPayeeArray.length;

        if (payeeCount === 0){
            drawTotalGraph(processedData)
        }

        else{
            drawPayeeGraph(processedData);
        }


        d3.select(".level-date-range-text").text(function(){
            if (currentReport.startDate === currentReport.endDate)
                return currentReport.startDate;
            else
                return currentReport.startDate +" - "+ currentReport.endDate;
        });

    }

    function drawPayeeGraph(processedData){
        var level = currentReport.selectedLevel;
        var tableData = processedData;
        var graphData = [];
        var maxValue = 0;
        var dateDict = {};
        var payeeCount = currentReport.selectedPayeeArray.length;

        //graphdata order must preserve selectedPayeeArray's order.
        for (var i = 0; i < currentReport.selectedPayeeArray.length; i++) {
            var selectedPayee = tableData.find(function(d){
                return d.payeeID === currentReport.selectedPayeeArray[i]
            });
            selectedPayee.correctLevelArray = [];
            selectedPayee.dateArray.forEach(function (dateItem) {
                if (dateItem.level === level) {
                    dateDict[dateItem.date] = true;
                    maxValue = Math.max(maxValue, dateItem.value);
                    selectedPayee.correctLevelArray.push(dateItem);
                }
            });
            graphData.push(selectedPayee);

        }

        var dateArray = [];
        for (var date in dateDict) {
            if (dateDict[date])
                dateArray.push(date);
        }


        pulseProperties.x.domain(dateArray);
        pulseProperties.y.domain([0, maxValue]);


        //Load start/end date
        currentReport.startDate = dateArray[0];
        currentReport.endDate = dateArray[dateArray.length - 1];

        //AXIS
        //pulseGraphProperties.js
        applyXAxis(pulseProperties.x);
        applyYaxis(pulseProperties.y, 4, 0);
        if (processedData.name === "Performance"){
            var payeeContainer = pulseProperties.svg.selectAll(".line-container").data(graphData);

            payeeContainer.exit().remove();
            var payeeContainerEnter = payeeContainer.enter();

            //LINE
            payeeContainerEnter.append("path")
                .attr("class", "line-container");

            var lineGen = d3.svg.line()
                .x(function (d, i) {
                    return pulseProperties.x(dateArray[i]) + (pulseProperties.x.rangeBand() / 2 );})
                .y(function (d) {
                    return pulseProperties.y(d.value);
                });

            pulseProperties.svg.selectAll(".line-container")
                .attr('stroke-width', 3)
                .attr('fill', 'none')
                .attr('stroke', function(d){
                    var payeeID = d.payeeID;
                    var indexOfPayeeID = currentReport.selectedPayeeArray.indexOf(payeeID);
                    return currentReport.color[indexOfPayeeID]
                    })
                .attr("d", function(d, i){
                    return lineGen(d.correctLevelArray);
                });

            //AREA
            payeeContainerEnter.append("path")
                .attr("class", "area-container");

            var area = d3.svg.area()
                .x(function(d, i) { return pulseProperties.x(dateArray[i]) + (pulseProperties.x.rangeBand() / 2 ) })
                .y0(pulseProperties.height)
                .y1(function(d) { return pulseProperties.y(d.value); });

            pulseProperties.svg.selectAll(".area-container")
                .attr("d",function(d, i){
                    return area(d.correctLevelArray);
                })
                .style("stroke-width", 0)
                .style('opacity', 0.2)
                .style('fill', function(d){
                    var payeeID = d.payeeID;
                    var indexOfPayeeID = currentReport.selectedPayeeArray.indexOf(payeeID);
                    return currentReport.color[indexOfPayeeID]
                });


        }
        else {
            var payeeContainer = pulseProperties.svg.selectAll(".payee-container").data(graphData);

            payeeContainer.enter().append("g")
                .attr("class", "payee-container");


            var payeeDateContainer = payeeContainer.selectAll(".payee-date-container")
                .data(function (d) {
                    return d.correctLevelArray;
                });

            payeeDateContainer.exit().remove();
            payeeContainer.exit().remove();

            payeeDateContainer.enter()
                .append("rect")
                .attr("class", "payee-date-container");

            payeeDateContainer
                .attr("x", function (d, i) {
                    var payeeID = this.parentNode.__data__.payeeID;
                    var indexOfPayeeID = currentReport.selectedPayeeArray.indexOf(payeeID);
                    return pulseProperties.x(d.date) + ((indexOfPayeeID) * pulseProperties.x.rangeBand() / payeeCount);
                })
                .attr("width", function (d){
                        return Math.max((pulseProperties.x.rangeBand() / payeeCount) - 3, 0.5)
                })
                .attr("y", function (d) {
                    var payeeID = this.parentNode.__data__.payeeID;
                    return pulseProperties.y(d.value);
                })
                .attr("height", function (d) {
                    return pulseProperties.height - pulseProperties.y(d.value);
                })
                .attr("fill", function (d, i) {
                    var payeeID = this.parentNode.__data__.payeeID;
                    var indexOfPayeeID = currentReport.selectedPayeeArray.indexOf(payeeID);
                    return currentReport.color[indexOfPayeeID]
                });
        }

    }

    function drawTotalGraph(processedData){

        pulseProperties.svg.selectAll(".payee-container").remove();

        var width = pulseProperties.width;

        var level = currentReport.selectedLevel;
        var dateArray = Object.keys(processedData.dateSum).filter(function (key) {
            if (processedData.dateSum[key].level === level)
                return key
        });


        var valueArray = [];

        dateArray.forEach(function(key) {
            valueArray.push(processedData.dateSum[key].value);
        });

        if (valueArray.length > 0) {

            var payeeCount = processedData.length;
            
            // avg values
            if (processedData.name === "Performance")
                valueArray = valueArray.map(function(d){return d/payeeCount});
                
            pulseProperties.x.domain(dateArray);

            //Load start/end date
            currentReport.startDate = dateArray[0];
            currentReport.endDate = dateArray[dateArray.length - 1];

            var max = Math.max.apply(Math, valueArray);
            pulseProperties.y.domain([0, max]);

            applyXAxis(pulseProperties.x);
            applyYaxis(pulseProperties.y, 4, -width + 50);

            if (processedData.name === "Performance"){
                //line graphs..
                var lineGen = d3.svg.line()
                    .x(function (d, i) {
                        return pulseProperties.x(dateArray[i]) + (pulseProperties.x.rangeBand() / 2 );
                    })
                    .y(function (d) {
                        return pulseProperties.y(d);
                    });

                var path = pulseProperties.svg.append("path")
                    .attr("class", "total-line")
                    .attr('stroke', '#83C367')
                    .attr('stroke-width', 3)
                    .attr('fill', 'none')
                    .attr("d", lineGen(valueArray));

                pulseProperties.svg.append("path")
                    .attr("class", "area-container");

                var area = d3.svg.area()
                    .x(function(d, i) { return pulseProperties.x(dateArray[i]) + (pulseProperties.x.rangeBand() / 2 ) })
                    .y0(pulseProperties.height)
                    .y1(function(d) { return pulseProperties.y(d); });

                pulseProperties.svg.selectAll(".area-container")
                    .attr("d", area(valueArray))
                    .style("stroke-width", 0)
                    .style('opacity', 0.2);

            }
            else{
                //bar graphs
                var bar = pulseProperties.svg.selectAll(".bar")
                    .data(valueArray);

                bar.enter().append("rect");
                bar.attr("transform", function (d, i) {
                    return "translate(" + pulseProperties.x(dateArray[i]) + ",0)";
                })
                    .attr("y", function (d) {
                        return pulseProperties.y(d);
                    })
                    .attr("height", function (d) {
                        return pulseProperties.height - pulseProperties.y(d);
                    })
                    .attr("width", function (d) {
                        return pulseProperties.x.rangeBand();
                    })
                    .style("fill", function (d) {
                        return currentReport.tableColor[currentReport.selectedReport];
                    });
            }
        }
    }

    function renderLevelPanel(processedData) {
        var level = processedData.timeLevels;
        d3.select(".level-selection-buttons-container").selectAll("button").remove();

        if (level !== undefined) {
            var levelItems = d3.select(".level-selection-buttons-container")
                .selectAll(".level-selection-button")
                .data(level);

            levelItems.enter()
                .append("button")
                .attr("class", "level-selection-button")
                .text(function (d) {
                    return d
                })
                .on("click", function (d) {
                    selectLevel(d)
                });

            updateLevelButtonHighlight(currentReport.selectedLevel);
        }


    }

    function renderPayeePanel(processedTable, payeeIdToInfo) {
        var payeeArray = [];

        var valueDict = {};

        var tableName = processedTable.name;
        var report = currentReport.availableReports.filter(function(d){return d.tableName === tableName})[0]


        var panelContainer = d3.select(".panel-container");
        panelContainer.selectAll("*").remove();

        var header = panelContainer.append("div").attr("class", "performance-report-panel-header");
        header.append("text").text(processedTable.length + "  ").attr("class","performance-report-panel-number-text");
        header.append("text").text("Team Members").attr("class","performance-report-panel-text");
        header.append("text").text("Total Quota")
            .attr("class","performance-report-panel-text")
            .style("margin-left","auto")
            .style("margin-right","40px");

        panelContainer.append("div").attr("class", "performance-payee-container");


        panelContainer.style("margin-right", "30px").style("height","75vh");
        var payeesPanel = d3.select(".performance-payee-container")
            .selectAll(".performance-payee-panel")
            .data(processedTable);

        var enterPayee = payeesPanel.enter()
            .append("div")
            .attr("class", "performance-payee-panel");

        payeesPanel.exit().remove();

        payeesPanel.on("click", function (d) {
            selectPayee(processedTable, d.payeeID)
            updateSelectedPayeeHighLight();
        })
            .style("background", function (d, i) {
                if (!(i % 2)) {
                    return "#F9F9F9";
                }
            });

        enterPayee.append("div")
            .attr("class","performance-payee-panel-heightlight");

        
        enterPayee.each(function(processedTableRow, index) {
        	var payeeID = processedTableRow.payeeID;
        	var imageUrl = payeeIdToInfo[payeeID].imageUrl;
        	
			insertPayeeImage(this, imageUrl, currentReport.dummy_display_picture, index)			
        });

        enterPayee.append("p")
            .attr("class", "performance-payee-panel-name")
            .text(function (d) {
                return d.Name;
            });


        enterPayee.append("p")
            .attr("class", "performance-payee-panel-quota")
            .text(function(d, i){
                var text = d.total;
				
				if (tableName === "Performance") {
					text = d.dateArray[d.dateArray.length - 1].value;
				}
                return report.frontunit + formatNumber(text, 1) + report.backunit;
            });
    }

    function renderAvailableReports(allProcessedData, payeeIdToInfo) {

        var buttonP = d3.select(".svg-container").append("div").attr("class", "performance-line-separator");

        var buttonP = d3.select(".svg-container")
            .append("div")
            .attr("class","footer-container")
            .selectAll(".performance-available-report-button")
            .data(currentReport.availableReports)
            .enter()
            .append("button")
            .on("click", function (d) {
                selectReport(d, allProcessedData, payeeIdToInfo)
            })
            .attr("class", "performance-available-report-button").append("p").style("text-align","left");


        buttonP.append("img").attr("src", function(d){return d.icon;});

        buttonP.append("text").text(function(d){

            var data = allProcessedData[d.tableName].dateSum;
            var sum = 0;
            var table = allProcessedData[d.tableName];

            if (table.hasOwnProperty("timeLevels")){
                var level = currentReport.selectedLevel ? currentReport.selectedLevel : table.timeLevels[0];
                var dateArray = Object.keys(data).filter(function (key) {
                    if (data[key].level === level)
                        sum += data[key].value;
                    return data[key].level === level;
                });
                if (d.tableName === "Performance"){
                    var payeeCount = table.length;
					if (dateArray.length == 0)
						return " " + d.frontunit + 0 + d.backunit;
					
					return " " + d.frontunit + formatNumber(data[dateArray[dateArray.length - 1]].value/payeeCount, 0) + d.backunit;
                }
                else{
                    return " " + d.frontunit + formatNumber(sum, 1) + d.backunit;
                }
            }

            else{
                return "N/A";
            }

        }).style("font-size","25px").style("color","#727272")

        buttonP.append("br")
        buttonP.append("text").text((function (d) {
            return d.displayName
        }))
            .style("margin-left","30px");
    }

    function selectPayee(processedTable, selectedPayee) {
        var index = currentReport.selectedPayeeArray.indexOf(selectedPayee);
        if (index !== -1) {
            //in array, remove it.
            currentReport.selectedPayeeArray.splice(index, 1);
        }
        else {

            if (currentReport.selectedPayeeArray.length === 5)
                currentReport.selectedPayeeArray.shift();

            currentReport.selectedPayeeArray.push(selectedPayee);
        }
        drawGraph();
    }

    function selectLevel(level) {
        currentReport.selectedLevel = level;
        updateLevelButtonHighlight(level);
        drawGraph();
    }

    function selectReport(report, allProcessedData, payeeIdToInfo) {

        var name = report.tableName;

        var processedTable = allProcessedData[name];

        if (processedTable.length > 0) {
            currentReport.selectedReport = name;
            var availablePayee = [];
            processedTable.forEach(function (d) {
                availablePayee.push(d.payeeID);
            });

            var toRemove = []; // last in first out
            currentReport.selectedPayeeArray.forEach(function (d, i) {
                var index = availablePayee.indexOf(d);
                if (index === -1) {
                    toRemove.push(i);
                }
            });

            while (toRemove.length) {
                currentReport.selectedPayeeArray.splice(toRemove.pop(), 1);
            }

            if (!currentReport.selectedLevel)
                currentReport.selectedLevel = processedTable.timeLevels[0];
            renderPayeePanel(allProcessedData[name], payeeIdToInfo);
            renderLevelPanel(allProcessedData[name]);
            drawGraph();
            updateSelectedPayeeHighLight();
            updateSelectedTable();
        }
    }

    function updateSelectedPayeeHighLight() {
        d3.selectAll(".performance-payee-panel-heightlight")
            .style("background", function (d) {
                var index = currentReport.selectedPayeeArray.indexOf(d.payeeID)
                if (index !== -1) {
                    return currentReport.color[index];
                }
                else {
                    return d3.select(this.parentNode).style("background");
                }
            });
    }

    function updateSelectedTable(){
        d3.selectAll(".performance-available-report-button")
            .style("font-weight", function (d) {
                if (d.tableName === currentReport.selectedReport) {
                    return "bold";
                }
                else {
                    return "normal";
                }
            });

    }
}
