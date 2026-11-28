/*
 Licensed Materials - Property of IBM
 IBM Product Name: 5725I02
 (c) Copyright IBM Corp. 2005, 2015
 U.S. Government Users Restricted Rights: Use, duplication or disclosure
 restricted by GSA ADP Schedule Contract with IBM Corp.
 */

var transactionReport = function() {
    var value =
    {
        selectedLevel: "",
        availableLevels: {},
        rightPanelValues: [
            {
                name: "totalTransactionValue",
                value: 0,
                text: "Total Transaction Value",
                icon: "../images/compplanmanager/transaction_icon_bar_1.png"
            },
            {
                name: "totalCreditValue",
                value: 0,
                text: "Total Allocated Credit",
                icon: "../images/compplanmanager/transaction_icon_bar_2.png"
            },
            {
                name: "totalTransactionCount",
                value: 0,
                text: "Total Transactions",
                icon: "../images/compplanmanager/transaction_icon_line.png"
            },
        ]

    }
    return value;
}

var renderTransactionReport = function(data, calendar) {
    var currentReport = new transactionReport();

    //pulseGraphProperties.js
    initGraph();
    var transformedData = TransformToChartData(data, currentReport.rightPanelValues);

    currentReport.availableLevels = getLevels(transformedData, calendar);

    var dataForTable = data.categories[0].data;

    renderLevelPanel();

    loadTable(dataForTable);


    function TransformToChartData(data, rightPanelValues) {

        var dataForChart = [];

        var dateIndexMap = {};

        dataForChart.totalTransactionValue = 0;
        dataForChart.totalCreditValue = 0;

        var columns = data.categories[0].columns;
        var dateIdx = columns.indexOf("Time");
        var typeIdx = columns.indexOf("TransactionType");
        var transactionValueIdx = columns.indexOf("Value");
        var creditValueIdx = columns.indexOf("CreditValue");


        data.categories[0].data.forEach(function(d, idx) {
            var date = d[dateIdx];
            var transactionType = d[typeIdx];
            var transactionValue = parseFloat(d[transactionValueIdx]),
                creditValue = parseFloat(d[creditValueIdx]);

            var values = [{ name: "TransactionValue", y0: 0, y1: transactionValue },
            { name: "CreditValue", y0: 0, y1: creditValue }];

            dataForChart.totalTransactionValue += transactionValue;
            dataForChart.totalCreditValue += creditValue;

            rightPanelValues[0].value += transactionValue;
            rightPanelValues[1].value += creditValue;
            rightPanelValues[2].value++;

            if (!dateIndexMap.hasOwnProperty(date)) {

                var newDateItem = dataForChart.push({
                    Date: d[1],
                    TransactionCount: 1,
                    values: values,
                });
                dateIndexMap[date] = dataForChart.length - 1;
            }
            else {
                var thisDate = dataForChart[dateIndexMap[d[dateIdx]]];

                thisDate.TransactionCount++;
                thisDate["values"][0].y1 += transactionValue;
                thisDate["values"][1].y1 += creditValue;
            }

        });


        dataForChart.sort(function(a, b) {
            return new Date(a.Date) - new Date(b.Date);
        });


        return dataForChart;
    }

    function drawGraph() {

        pulseProperties.svg.selectAll("rect").remove();
        pulseProperties.svg.selectAll("path.line").remove();
        pulseProperties.svg.selectAll(".dot").remove();
        pulseProperties.svg.selectAll(".x.axis").remove();
        pulseProperties.svg.selectAll(".y.axis").remove();
        d3.selectAll(".panel-container").selectAll("*").remove();

        var width = pulseProperties.width;
        var height = pulseProperties.height;

        var x = d3.scale.ordinal()
            .rangeRoundBands([80, width - 80], 0.5);

        var barY = d3.scale.linear()
            .rangeRound([height, 0]);

        var dotY = d3.scale.linear()
            .rangeRound([height, 0]);

        var color = d3.scale.ordinal()
            .range(["#AFD8F8", "#1EA7E1"]);

        var level = currentReport.availableLevels[currentReport.selectedLevel];
        var levelData = Object.keys(level).map(function(key) { return level[key] });

        //Load start/end date
        currentReport.startDate = levelData[0].Date;
        currentReport.endDate = levelData[levelData.length - 1].Date;

        d3.selectAll(".panel-container").style("margin-left", "50px");
        d3.selectAll(".panel-container").style("margin-top", "60px");

        var rightPanelItem = d3.selectAll(".panel-container")
            .selectAll("div")
            .data(currentReport.rightPanelValues).enter();
        var rightPanelP = rightPanelItem.append("div").attr("class", "transaction-report-right-panel-item").append("p");
        rightPanelP.style("margin-top", "20px");
        rightPanelP.append("img")
            .attr("src", function(d) {
                return d.icon
            });
        rightPanelP.append("text")
            .text(function(d, i) {
                if (i < 2)
                    return (" $" + formatNumber(d.value));
                else
                    return (" " + formatNumber(d.value));
            })
            .style("font-weight", "bold")
            .style("font-family", "Arial")
            .style("font-size", "34px")
            .style("color", "#727272");
        rightPanelP.append("br");
        rightPanelP.append("text")
            .text(function(d) {
                return (" " + d.text)
            })
            .style("margin-left", "45px")
            .style("font-weight", "bold")
            .style("font-family", "Arial")
            .style("font-size", "15px")
            .style("color", "#a8a8a8");

        color.domain(["TransactionValue", "CreditValue"]);

        x.domain(levelData.map(function(d, i) {
            return d.Date;
        }));
        barY.domain([0, d3.max(levelData, function(d) {
            return Math.max(d["values"][1].y1, d["values"][0].y1) * 1.4;
        })]);
        dotY.domain([0, d3.max(levelData, function(d) {
            return d["TransactionCount"] * 1.4;
        })]);

        //pulseGraphProperties.js
        applyXAxis(x);
        applyYaxis(barY, 4, -width + 50);

        var yAxisRight = d3.svg.axis()
            .scale(dotY)
            .ticks(4)// we want about 4 ticks for y axis.
            .tickSize(0)
            .orient("left");


        pulseProperties.svg.append("g")
            .attr("class", "y axis")
            .attr("transform", "translate(" + (width) + " ,0)")
            .call(yAxisRight)
            .selectAll("text")
            .attr("fill", "#bababa");



        var barContainer = pulseProperties.svg.selectAll(".barConatiner")
            .data(levelData);

        barContainer.enter().append("g");
        barContainer.attr("class", "g")
            .attr("transform", function(d) {
                return "translate(" + x(d.Date) + ",0)"; // x(d.date) get the scaled x position.
            })
            .selectAll("rect")
            .data(levelData)
            .attr("y", function(d) {
                return barY(d.TransactionValue); // invert position for y1?
            })

        var bars = barContainer.selectAll("rect")
            .data(function(d) {
                return d.values; //!!! DATA BINDS TO d.values, aka array of Transaction, and Credit.
            });
        bars.enter().append("rect");
        bars.attr("width", x.rangeBand())
            .attr("y", function(d) {
                return barY(d.y1); // invert position for y1
            })
            .attr("height", function(d) {
                return pulseProperties.height - barY(d.y1); //Draw each bar separately
            })
            .style("fill", function(d) {
                return color(d.name); // Pick different color for Transaction and Credit
            });


        var lineGen = d3.svg.line()
            .x(function(d) {
                return x(d.Date) + (x.rangeBand() / 2);
            })
            .y(function(d) {
                return dotY(d.TransactionCount);
            });

        var path = pulseProperties.svg.append("path")
            .attr("class", "line")
            .attr('stroke', 'grey')
            .attr('stroke-width', 0.5)
            .attr('fill', 'none')
            .attr("d", lineGen(levelData));


        var dot = pulseProperties.svg.selectAll(".dot")
            .data(levelData);
        dot.enter().append("circle");
        dot.attr("class", "dot")
            .attr("r", 3.5)
            .attr("cy", function(d) {
                return dotY(d.TransactionCount);
            })
            .attr("cx", function(d) {
                return x(d.Date) + (x.rangeBand() / 2);
            })
            .style("fill", "#70CA7D")
            .style("stroke-width", "0");



        d3.select(".level-date-range-text").text(function() {
            if (currentReport.startDate === currentReport.endDate)
                return currentReport.startDate;
            else
                return currentReport.startDate + " - " + currentReport.endDate;
        });
    }

    function renderLevelPanel() {

        var levelsNameArrays = Object.keys(currentReport.availableLevels).map(function(key) { return key });
        levelsNameArrays.reverse();

        d3.select(".level-selection-buttons-container")
            .selectAll(".level-selection-button")
            .data(levelsNameArrays)
            .enter()
            .append("button")
            .text(function(d) {
                return d
            })
            .attr("class", "level-selection-button")
            .on("click", function(d) {
                selectLevel(d);
            });


        if (currentReport.selectedLevel === "") {
            selectLevel(levelsNameArrays[0]);
        }
    }

    function selectLevel(level) {
        currentReport.selectedLevel = level;
        updateLevelButtonHighlight(level);
        drawGraph();
    }

    function getLevels(processedData, calendarData) {

        var levelIdx = calendarData.calendar.columns.indexOf("Level_");
        var nameIdx = calendarData.calendar.columns.indexOf("Name_");
        var startingIdx = calendarData.calendar.columns.indexOf("Starting_");
        var endingIdx = calendarData.calendar.columns.indexOf("Ending_");
        var calendar = calendarData.calendar.data;

        //init levels dictionary
        var levels = {};
        calendarData["timelevel"].data.forEach(function(levelName) {
            levels[levelName[1]] = {};
        });

        calendar.forEach(function(date) {
            var level = date[levelIdx];
            var dateName = date[nameIdx];

            if (!levels.hasOwnProperty(level)) {
                levels[level] = {};
            }
            if (!levels[level].hasOwnProperty(dateName)) {
                levels[level][dateName] = {
                    Date: date[nameIdx],
                    TransactionCount: 0,
                    values: [{ name: "TransactionValue", y0: 0, y1: 0 }, { name: "CreditValue", y0: 0, y1: 0 }]
                }
            }

        })
        //for each date, find it's value for each level, append its value in levels dictionary
        for (var i = 0;i < processedData.length;i++) {
            var rawData = processedData[i];
            for (var calIdx = 0;calIdx < calendar.length;calIdx++) {
                var date = calendar[calIdx];
                if (new Date(rawData.Date) >= new Date(date[startingIdx]) && new Date(rawData.Date) <= new Date(date[endingIdx])) {

                    var level = levels[date[levelIdx]];
                    var dateName = date[nameIdx];
                    level[dateName].TransactionCount += rawData.TransactionCount;
                    level[dateName]["values"][0].y1 += rawData.values[0].y1;
                    level[dateName]["values"][1].y1 += rawData.values[1].y1;
                }
            }
        }

        //remove empty level property
        calendarData["timelevel"].data.forEach(function(levelName) {
            if (levels[levelName[1]] === {})
                delete levels[levelName[1]];
        });

        return levels;
    }

    function loadTable(dataForTable) {

        dataForTable.forEach(function(d) {
            d.shift(); //dont want id.
            d[3] = "$" + formatNumber(parseFloat(d[3]));
            var transactionValue = ("$" + formatNumber(parseFloat(d[2])));
            d.splice(2, 1);
            d.unshift(transactionValue);

        });

        d3.select(".table-container")
            .append("table")
            .style("cellpadding", "0")
            .style("cellspacing", "0")
            .style("border", "0")
            .attr("class", "display")
            .attr("id", "data_grid")
            .style('margin-bottom', '30px')
            .style('border', '1px solid #ccccca')


        jQuery('#data_grid').dataTable({
            "data": dataForTable,
            "bFilter": false,
            "bLengthChange": false,
            "iDisplayLength": 13,
            "columns": [
                { "title": "Transaction" },
                { "title": "Transaction Date" },
                { "title": "Product Name" },
                { "title": "Credit Allocated", }
            ]
        });

    }

}