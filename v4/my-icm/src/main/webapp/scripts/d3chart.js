!function() {
	var D3Chart = function(path, name, width, height, xml, callback) {
		// Unescape HTML encoding and &/% for xml parsing
		var unescapeXML = function(xml) {
			return xml.replace(/%26lt;/g, "&lt;").replace(/%26gt;/g, "&gt;").replace(/%26quot;/g, "&quot;").replace(/%26apos;/g, "&apos;").replace(/%26amp;/g, "&amp;").replace(/%26/g, "&amp;")
				.replace(/%25/g, "%");
		};

		var getStringResources = function(chartDocument) {
			var data = {};
			data["legendTitleLabel"] = chartDocument.getAttribute("legendTitleLabel");
			data["totalLabel"] = chartDocument.getAttribute("totalLabel");
			data["noDataLabel"] = chartDocument.getAttribute("noDataLabel");
			return data;
		};

		var path = path;
		var name = name;
		var width = width;
		var height = height;

		var chartDoc;
		try {
			chartDoc = jQuery.parseXML(unescapeXML(xml)).getElementsByTagName('chart')[0];
		}
		catch (ex) {
			chartDoc = jQuery.parseXML(xml).getElementsByTagName('chart')[0];
		}
		var strResources = getStringResources(chartDoc);
		var onChartsRendered = callback;
		var selectedItem = null;
		var scatterClickedItem = null;
		var DEFAULT_TRANSITION = 150;
		var TRANSPARENT_LIGHT = 0.7;
		var TRANSPARENT_HEAVY = 0.3;
		var MAXNUMLABELSWRAPPING = 40;

		var headersFontsLines = [
			'#323C3C',
			'#DFE9E9'
		];

		// 3 or less Data Sets
		var colorCategories3 = d3.scale.ordinal().range([
			'#325C80',
			'#00B4A0',
			'#FF7832'
		]);

		// 6 or less Data Sets
		var colorCategories6 = d3.scale.ordinal().range([
			'#325C80',
			'#E71D32',
			'#FF7832',
			'#FDE876',
			'#B4E051',
			'#00B4A0'
		]);

		// 7 or more Data Sets
		var colorCategories12 = d3.scale.ordinal().range([
			'#325C80',
			'#E71D32',
			'#FF5050',
			'#FF7832',
			'#FFA573',
			'#FDD600',
			'#FDE876',
			'#8CD211',
			'#B4E051',
			'#00B4A0',
			'#41D6C3',
			'#5596E6'
		]);
		var styles = {
			axisLineDark: {
				weight: '1px',
				color: '#323C3C'
			},
			axisLineLight: {
				weight: '1px',
				color: '#DFE9E9'
			},
			//TODO: remove label and labelEmph once the styles on all charts have been converted to use the other styles.
			label: {
				'font-size': '9.75px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			label2: {
				'font-size': '9.75px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			xlabel: {
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			ylabel: {
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			sYlabel: {
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			xAxisName: {
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			yAxisName: {
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			sYAxisName: {
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			title: {
				'font-size': '18px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			legend: {
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			legendTitle: {
				'font-size': '14px',
				'font-weight': 'bold',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			gaugeRangeDefault: {
				'fill': '#5e92cd',
				'stroke': '#5e92cd'
			},
			gaugeRangeLabel: {
				'font-family': 'Roboto',
				'font-size': '14px',
				'fill': '#323C3C'
			},
			gaugeRangeLabelLine: {
				'stroke': '#DFE9E9',
				'stroke-width': '1px',
			},
			gaugeTrendpointText: {
				'font-family': 'Roboto',
				'font-size': '14px',
				'fill': 'white'
			},
			gaugeTrendpointBox: {
				'fill': '#3c4646',
				'stroke': '#3c4646'
			},
			gaugeTrendpointLine: {
				'stroke': '#3c4646',
				'stroke-width': '3px',
				"stroke-dasharray": ("3, 3")
			},
			gaugeValue: {
				'font-size': '48px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			},
			gaugeTooltip: {
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#ffffff'
			},
			angularGaugeLimitLabel: {
				'font-family': 'Roboto',
				'font-size': '14px',
				'fill': 'white'
			},
			gaugeLimitLabel: {
				'font-family': 'Roboto',
				'font-size': '14px',
				'fill': 'black'
			},
			gaugeLimitBox: {
				'fill': '#808080',
				'stroke': '#808080'
			},
			pointerOrFillFont: {
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#3c4646'
			},
			gaugeTrendpointTipBubble: {
				'fill': '#ffffff',
				'stroke': '#3c4646'
			},
			tooltipDiv: {
				"background-color": "#3c4646",
				"padding": "3px 5px",
				"text-align": "center",
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#3c4646',
				'color': '#ffffff'
			},
			tooltipTail: {
				'display': 'block',
				'position': 'absolute',
				'left': '-4px',
				'top': '7px',
				'width': '8px',
				'height': '8px',
				'background-color': '#3c4646',
				'transform': 'rotate(45deg)',
				'-webkit-transform': 'rotate(45deg)',
				'-moz-transform': 'rotate(45deg)'
			},
			emptyDataLabel: {
				'font-size': '14px',
				'font-weight': 'normal',
				'font-family': 'Roboto',
				'stroke-width': '0.1',
				'stroke': 'none',
				'fill': '#323C3C'
			}

		};

		var loadFontStyles = function(ctx) {
			var loadFont = function(styleName, fontStyle) {
				var xmlStyle = ctx.styles[styleName];

				if (xmlStyle) {
					if (xmlStyle['font-family'])
						fontStyle['font-family'] = xmlStyle['font-family'];
					if (xmlStyle['font-size']) {
						var size = parseFloat(xmlStyle['font-size']);
						if (!isNaN(size)) {
							fontStyle['font-size'] = size + 'px';
						}
					}
					if (xmlStyle['color'])
						fontStyle['fill'] = xmlStyle['color'];
					if (xmlStyle['font-weight'])
						fontStyle['font-weight'] = xmlStyle['font-weight'];
					if (xmlStyle['font-style'])
						fontStyle['font-style'] = xmlStyle['font-style'];
					if (xmlStyle['text-decoration'])
						fontStyle['text-decoration'] = xmlStyle['text-decoration'];
				}
			};

			// label use y-axis font, copy font styles except for weight
			if (ctx.styles['yAxisValuesFont']) {
				var weight = styles.label['font-weight'];
				loadFont('yAxisValuesFont', styles.label);
				styles.label['font-weight'] = weight;
			}

			// label2 use z-axis font, copy font styles except for weight
			if (ctx.styles['sYAxisValuesFont']) {
				var weight = styles.label2['font-weight'];
				loadFont('sYAxisValuesFont', styles.label2);
				styles.label2['font-weight'] = weight;
				loadFont('sYAxisValuesFont', styles.sYlabel);
			}
			else {
				// default label2 to label
				styles.label2 = styles.label;
				loadFont('yAxisValuesFont', styles.sYlabel);
			}

			// legendTitle use legend font
			if (ctx.styles['legendFont']) {
				var xmlStyle = ctx.styles['legendFont'];
				styles.legendTitle['font-family'] = xmlStyle['font-family'];
			}

			loadFont('titleFont', styles.title);
			loadFont('xAxisNameFont', styles.xAxisName);
			loadFont('yAxisNameFont', styles.yAxisName);
			loadFont('sYAxisNameFont', styles.sYAxisName);
			loadFont('xAxisValuesFont', styles.xlabel);
			loadFont('yAxisValuesFont', styles.ylabel);
			loadFont('legendFont', styles.legend);
			loadFont('gaugeValueFont', styles.gaugeValue);
			loadFont('gaugeTooltipFont', styles.gaugeTooltip);
			loadFont('labelFont', styles.gaugeLimitLabel);
			loadFont('labelFont', styles.angularGaugeLimitLabel);
			loadFont('tickValuesFont', styles.gaugeRangeLabel);
			loadFont('pointerOrFillFont', styles.pointerOrFillFont);
			loadFont('trendpointFont', styles.gaugeTrendpointText);
		};
		// Help draw shapes, the shape is centered at te given position (dx, dy)
		var drawShape = {
			circle: function(drawArea, color, dx, dy, radius) {
				radius = radius ? radius : 10;
				return drawArea.append('circle').attr('transform', 'translate(' + dx + ',' + dy + ')').attr('cx', 0).attr('cy', 0).attr('r', radius).attr('fill', color);
			},

			triangle: function(drawArea, color, dx, dy, size) {
				size = size ? size : 150;
				return drawArea.append('path').attr('transform', function(d, i) {
					return 'translate(' + dx + ',' + dy + ')'
				}).attr('d', d3.svg.symbol().type("triangle-up").size(size)).attr('fill', color);
			},

			rect: function(drawArea, color, dx, dy, width, height) {
				width = width ? width : 18;
				height = height ? height : 18;
				return drawArea.append('rect').attr('transform', 'translate(' + dx + ',' + dy + ')').attr('x', -width / 2.0).attr('y', -height / 2.0).attr('width', width).attr('height', height).attr(
					'fill', color);
			},

			line: function(drawArea, color, dx, dy, length, strokeWidth) {
				length = length ? length : 20;
				strokeWidth = strokeWidth ? strokeWidth : 6;
				return drawArea.append('line').attr('transform', 'translate(' + dx + ',' + dy + ')').attr('x1', -length / 2.0).attr('y1', 0).attr('x2', length / 2.0).attr('y2', 0).attr(
					'stroke-width', strokeWidth).attr('stroke', color);
			}
		};

		var hoverObjs = [];
		var addHoverGroup = function(d3elementGroup, defaultOpacity, hoverOpacity, duration, iposSelectedOpacity, mouseoverFunction, mouseoutFunction) {
			hoverObjs.push({
				d3elementGroup: d3elementGroup,
				defaultOpacity: defaultOpacity,
				hoverOpacity: hoverOpacity,
				duration: duration == null ? 0 : duration,
				iposSelectedOpacity: iposSelectedOpacity,
				mouseover: mouseoverFunction,
				mouseout: mouseoutFunction
			});
		};

		// not sure why is there a 3rd argument in some cases
		// unknownArg is not used
		var applyMouseClickFX = function(d, i, unknownArg, applyTransition) {
			// applyTransition = applyTransition == undefined ? true : applyTransition;
			if (scatterClickedItem)
				return; // only apply to scatter chart
			d = d || {};
			if (d.link && (typeof d.link == "string")) {
				navigateTo(d.link);
			}
			if (selectedItem) {
				if (selectedItem.index == i) {
					selectedItem = null;
					return;
				}
				else {
					var obj = selectedItem.obj;
					var index = selectedItem.index;
					selectedItem = null;
					applyMouseOutHoverFX(obj, index, unknownArg, false);
				}
			}
			selectedItem = {
				obj: d,
				index: i
			};
			applyMouseOverHoverFX(selectedItem.obj, selectedItem.index, unknownArg, false);
		};

		// not sure why is there a 3rd argument in some cases
		// unknownArg is not used
		var applyMouseOverHoverFX = function(data, ipos, unknownArg, applyTransition) {
			// applyTransition = applyTransition == undefined ? true : applyTransition;
			if (scatterClickedItem)
				return; // only apply to scatter chart
			for (var i = 0; i < hoverObjs.length; i++) {
				var hoverObj = hoverObjs[i];
				var elementGroup = hoverObj.d3elementGroup;
				// This is mostly to prevent the object we're hovering from transitioning and overwriting the
				// special opacity changes we do in the mouseover function.
				if (applyTransition) {
					elementGroup = elementGroup.transition().duration(hoverObj.duration);
				}
				elementGroup.attr("opacity", function(d, a) {
					if (hoverObj.iposSelectedOpacity != null && a == ipos)
						return hoverObj.iposSelectedOpacity;

					return hoverObj.hoverOpacity
				});

				if (hoverObj.mouseover)
					hoverObj.mouseover(data, ipos, elementGroup);
			}
		};

		// not sure why is there a 3rd argument in some cases
		// unknownArg is not used
		var applyMouseOutHoverFX = function(data, ipos, unknownArg, applyTransition) {
			// applyTransition = applyTransition == undefined ? true : applyTransition;
			if (scatterClickedItem)
				return; // only apply to scatter chart
			for (var i = 0; i < hoverObjs.length; i++) {
				var hoverObj = hoverObjs[i];
				var elementGroup = hoverObj.d3elementGroup;
				if (applyTransition) {
					elementGroup = elementGroup.transition().duration(hoverObj.duration);
				}
				elementGroup.attr("opacity", hoverObj.defaultOpacity);
				if (hoverObj.mouseout)
					hoverObj.mouseout(data, ipos, elementGroup);
			}
			if (selectedItem) {
				applyMouseOverHoverFX(selectedItem.obj, selectedItem.index, unknownArg, applyTransition);
			}
		};

		var getTickCount = function(length, rangeBand) {
			rangeBand = rangeBand || 50;
			var min = 4;
			var count = d3.round(length / rangeBand);
			return count > min ? count : min;
		};

		var getNiceLinearTicks = function(scale, count) {
			var oldDomain = [
				scale.domain()[0],
				scale.domain()[1]
			];
			// SPM-32830
			// The ticks generated by scale.ticks() is guaranteed to be within
			// the extent of the domain. Only need to extend the lower/upper
			// bound of ticks by one range band if they don't cover the old 
			// domain.
			var ticks = scale.nice().ticks(count);
			if (ticks.length > 0) {
				var rangeBand = ticks.length < 2 ? oldDomain[1] - oldDomain[0] : ticks[1] - ticks[0];
				var shouldExtend = rangeBand >= 0 ? ticks[0] > oldDomain[0] : ticks[0] < oldDomain[0];
				if (shouldExtend) {
					ticks.unshift(ticks[0] - rangeBand);
				}
				shouldExtend = rangeBand >= 0 ? ticks[ticks.length - 1] < oldDomain[1] : ticks[ticks.length - 1] > oldDomain[1];
				if (shouldExtend) {
					ticks.push(ticks[ticks.length - 1] + rangeBand);
				}
				scale.domain([
					ticks[0],
					ticks[ticks.length - 1]
				]);
			}
			else {
				ticks = [
					0
				];
			}
			return ticks;
		};

		var getNiceLogTicks = function(scale, size) {
			scale.nice();
			if (!size || size < 0)
				size = 0;
			var numTicks = Math.log(scale.domain()[1] / scale.domain()[0]) / Math.LN10;
			var numSubTicks = Math.floor(size / numTicks);

			numSubTicks = Math.min(numSubTicks, 9);
			numSubTicks = Math.max(numSubTicks, 1);
			if (numSubTicks > 4 && numSubTicks < 9) {
				numSubTicks = 4;
			}

			var ticks = [];
			for (var i = 0; i < numTicks; i++) {
				var tick = scale.domain()[0] * Math.pow(10, i);
				var subTick = 1;
				for (var j = 0; j < numSubTicks; j++) {
					ticks.push(tick * subTick);
					subTick += Math.floor(9.0 / numSubTicks);
				}
			}
			ticks.push(scale.domain()[1]);
			return ticks;
		};

		// Returns ticks with exact bounds
		var getNiceExactTicks = function(scale, tickCount) {
			// Scale fractions to avoid rounding errors; returns [min, max, multiplier, exponent]
			var upscale = function(min, max) {
				// Get digit to round to
				var largest = Math.max(Math.abs(min), Math.abs(max));
				var exp = Math.round(largest).toString().length - 2;
				var multiplier = 1;
				if (exp < 2) {
					if (largest >= 1) {
						exp += 2;
						multiplier = 100;
						min *= multiplier;
						max *= multiplier;
					}
					else {
						var arr = largest.toString().split('').slice(2);
						var exp = 3;
						while (arr.shift() == 0) {
							exp++;
						}
						multiplier = Math.pow(10, exp);
						min *= multiplier;
						max *= multiplier;
						exp = upscale(min, max)[3] - 2;
					}
				}
				return [
					min,
					max,
					multiplier,
					exp
				];
			};

			// Calculate domain, with nice rounded numbers
			var domain = function(min, max, exp, parts) {
				// Parts represent the amount of precision used in rounding (e.g. 4 parts for 1 => 1, 1.25, 1.5, 1.75)
				parts = parts || 4;
				var divisor = Math.pow(10, exp);
				// Calculates rounded value
				var calc = function(n) {
					var n1 = (n > 0 ? Math.floor(n / divisor) : Math.ceil(n / divisor)) * divisor;
					var n2 = Math.round(n % divisor / divisor * parts) / parts * divisor;
					return n1 + n2;
				};
				min = calc(min);
				max = calc(max);
				return [
					min,
					max
				];
			};

			// Get ticks by splitting each interval in half
			var midPoints = function(niceTicks, numTicks) {
				while (niceTicks.length + (niceTicks.length - 1) <= numTicks) {
					var length = niceTicks.length;
					for (var i = 0; i < length - 1; i++) {
						var index = i * 2;
						var mid = (niceTicks[index + 1] + niceTicks[index]) / 2.0;
						niceTicks.splice(index + 1, 0, mid);
					}
				}
				return niceTicks;
			};

			// Num ticks >= 2
			tickCount = Math.max(Math.round(tickCount), 2);

			// Try to find numbers that evenly divide the domain with the number of ticks (+- 1)
			var minValue = scale.domain()[0];
			var maxValue = scale.domain()[1];
			var scaledValues = upscale(minValue, maxValue);
			minValue = scaledValues[0];
			maxValue = scaledValues[1];
			var multiplier = scaledValues[2];
			var exp = scaledValues[3];
			var niceTicks = domain(minValue, maxValue, exp);
			var parts = [
				1,
				2,
				4,
				5,
				10
			];
			var step;
			var valid = false;
			var ticks = [
				tickCount,
				tickCount + 1,
				tickCount - 1
			];
			for (var i = 0; i < parts.length && !valid; i++) {
				var d = domain(minValue, maxValue, exp, parts[i]);
				var range = Math.abs(d[1] - d[0]);
				// Skip numbers that deviate too far from original values
				var deviation = 0.01;
				if (Math.abs(d[0] - minValue) > range * deviation || Math.abs(d[1] - maxValue) > range * deviation) {
					continue;
				}
				// Check if domain can be split evenly
				for (var j = 0; j < ticks.length; j++) {
					var count = ticks[j];
					step = Math.abs(d[1] - d[0]) / (count - 1);
					var rounding = Math.pow(10, exp - 2);
					if (Math.round(step / rounding) * rounding == step) {
						niceTicks = d;
						tickCount = count;
						valid = true;
						break;
					}
				}
			}
			if (valid) {
				// Use steps for ticks
				var niceTicks = [
					niceTicks[0]
				];
				for (var i = 0; i < tickCount - 1; i++) {
					niceTicks.push(niceTicks[i] + step);
				}
			}
			else {
				// Use midpoints for ticks
				niceTicks = midPoints(niceTicks, tickCount);
			}

			// Set min/max to original values
			niceTicks[0] = minValue;
			niceTicks[niceTicks.length - 1] = maxValue;
			niceTicks = niceTicks.map(function(n) {
				return n / multiplier;
			});
			return niceTicks;
		};

		// Create a set to store objects keyed on arguments
		var Set = function() {
			var keys = Array.prototype.slice.call(arguments);
			var cache = d3.set();

			var getHash = function(obj) {
				return keys.map(function(k) {
					return obj[k];
				}).join(',');
			};

			return {
				add: function(obj) {
					cache.add(getHash(obj));
				},

				contains: function(obj) {
					return cache.has(getHash(obj));
				}
			};
		};

		// Show all points in series[top] and hide duplicated points in other series
		var hideDuplicatedPoints = function(series, top, isSameScale) {
			var sets = [
				Set('x', 'y'),
				Set('x', 'y')
			];
			top = top === undefined ? 0 : top;

			for (var i = 0; i < series.length; i++) {
				var selection = d3.select(series[(top + i) % series.length]);
				var set = sets[0];
				if (!isSameScale && selection.data() && selection.data()[0].yAxis === 2)
					set = sets[1];

				selection.selectAll('text').each(function(point) {
					if (set.contains(point)) {
						d3.select(this).attr('opacity', 0);
					}
					else {
						d3.select(this).attr('opacity', 1);
						set.add(point);
					}
				});
			}
		};

		// Check if chart data is empty
		var isDataEmpty = function(data) {
			return data.length == 0 || (data.length > 0 && data.every(function(d, i) {
				return d.values ? d.values.length == 0 : false;
			}));
		};

		// Draw empty text
		var drawEmptyText = function(svg, width, height) {
			var EMPTY_DATA_TEXT = strResources.noDataLabel;
			var g = svg.append("g").append("text").text(EMPTY_DATA_TEXT).style(styles['emptyDataLabel']).attr("x", width / 2.0).attr("y", height / 2.0).attr("dy", "-0.4em").attr("text-anchor",
				"middle");
		}

		var getLegendWidth = function(legend) {
			return legend ? legend.node().getBBox().width : 0;
		};

		var init = function(ctx, svg, legendData, isBubble) {
			var margin = {
				top: 10,
				left: 10,
				right: 10,
				bottom: 10
			};

			var returnObj = {
				margin: margin,
				xAxisTitle: null,
				yAxisTitle: null,
				chartTitle: null,
				legendArea: null
			};
			var titles = svg.append("g").attr("class", "titles");
			if (ctx.title) {
				var spacing = 30;
				var chartTitle = titles.append("text").attr("class", "chartTitle").attr("dy", "0.4em").attr("text-anchor", "middle").style(styles.title).text(ctx.title);
				var titleBox = chartTitle.node().getBBox();
				margin.top = titleBox.height + spacing;
				returnObj.chartTitle = chartTitle;
			}

			// If data is empty, show title, don't show label/axes
			if (isDataEmpty(ctx.data)) {
				if (returnObj.chartTitle) {
					var chartWidth = width - margin.left - margin.right;
					returnObj.chartTitle.attr("transform", "translate(" + (margin.left + chartWidth / 2.0) + "," + margin.top / 2.0 + ")");
				}
				drawEmptyText(svg, width, height);
				return null;
			}

			if (chartDoc.getAttribute("showLegend") === '1') {
				var legendDim = {
					width: 125,
					margin: {
						left: 25
					},
					symbolWidth: 20,
					symbolMargin: {
						right: 10
					}
				};

				// adjust legend width
				var measureText = svg.append("text").style(styles.legend).text("");
				var textMaxWidth = 0;
				legendData.forEach(function(d, i) {
					measureText.text(d.text);
					var box = measureText.node().getBBox();
					textMaxWidth = Math.max(textMaxWidth, box.width);
				});
				measureText.remove();
				var legendMaxWidth = textMaxWidth + legendDim.margin.left + legendDim.symbolWidth + legendDim.symbolMargin.right;
				legendDim.width = Math.min(Math.max(legendMaxWidth, legendDim.width), width * 0.25);
				legendDim.height = height - margin.top - (isBubble ? legendDim.width - legendDim.margin.left : 0);

				margin.right += legendDim.width;
				returnObj.legendArea = svg.append("g").attr("class", "legend").attr("transform", "translate(" + (width - margin.right + legendDim.margin.left) + "," + margin.top + ")");
				var colorPicker = getColorPicker(legendData.length);
				drawLegend(returnObj.legendArea.append("g"), legendData, colorPicker, legendDim);
				returnObj.legendDim = legendDim;
			}

			var yAxisName = chartDoc.getAttribute("yAxisName") || chartDoc.getAttribute("PYAxisName");
			if (yAxisName) {
				var yAxisTitle = titles.append("text").attr("class", "yTitle").attr("dy", "0.4em").attr("text-anchor", "middle").style(styles.yAxisName).text(yAxisName);
				var yTitleBox = yAxisTitle.node().getBBox();
				if (ctx.isBar) {
					var spacing = 10;
					margin.bottom = yTitleBox.height + spacing;
					yAxisTitle.attr("transform", "translate(0," + (height - margin.bottom / 2.0) + ")");
					returnObj.yAxisTitle = yAxisTitle;
				}
				else {
					var spacing = 0;
					margin.left = yTitleBox.height + spacing;
					yAxisTitle.attr("transform", "rotate(-90,0,0)translate(0," + margin.left / 2.0 + ")");
					returnObj.yAxisTitle = yAxisTitle;
				}
			}

			var sYAxisName = chartDoc.getAttribute("SYAxisName");
			if (sYAxisName) {
				var sYAxisTitle = titles.append("text").attr("class", "sYTitle").attr("dy", "0.4em").attr("text-anchor", "middle").style(styles.sYAxisName).text(sYAxisName);
				var sYTitleBox = sYAxisTitle.node().getBBox();
				var spacing = 0;
				var sYAxisNameWidth = sYTitleBox.height + spacing;
				margin.right += sYAxisNameWidth;
				sYAxisTitle.attr("transform", "rotate(90,0,0)translate(0," + -(width - margin.right + sYAxisNameWidth / 2.0) + ")");
				returnObj.sYAxisTitle = sYAxisTitle;
			}

			if (chartDoc.getAttribute("xAxisName")) {
				var xAxisTitle = titles.append("text").attr("class", "xTitle").attr("dy", "0.4em").attr("text-anchor", "middle").style(styles.xAxisName).text(chartDoc.getAttribute("xAxisName"));
				var xTitleBox = xAxisTitle.node().getBBox();
				if (ctx.isBar) {
					var spacing = 0;
					margin.left = xTitleBox.height + spacing;
					xAxisTitle.attr("transform", "rotate(-90,0,0)translate(0," + margin.left / 2.0 + ")");
					returnObj.xAxisTitle = xAxisTitle;
				}
				else {
					var spacing = 10;
					margin.bottom = xTitleBox.height + spacing;
					xAxisTitle.attr("transform", "translate(0," + (height - margin.bottom / 2.0) + ")");
					returnObj.xAxisTitle = xAxisTitle;
				}
			}

			// Translate horizontal axis to align with title
			if (returnObj.yAxisTitle && ctx.isBar) {
				var transform = returnObj.yAxisTitle.attr("transform") || "";
				returnObj.yAxisTitle.attr("transform", transform + "translate(" + (margin.left + (width - margin.left - margin.right) / 2.0) + ",0)");
			}

			if (returnObj.xAxisTitle && !ctx.isBar) {
				var transform = returnObj.xAxisTitle.attr("transform") || "";
				returnObj.xAxisTitle.attr("transform", transform + "translate(" + (margin.left + (width - margin.left - margin.right) / 2.0) + ",0)");
			}

			if (returnObj.chartTitle) {
				var chartWidth = width - margin.left - margin.right;
				returnObj.chartTitle.attr("transform", "translate(" + (margin.left + chartWidth / 2.0) + "," + margin.top / 2.0 + ")");
			}

			var type = "horizontal", horizontalMaxHeight = 100, verticalMaxWidth = 100;
			if (chartDoc.getAttribute("labelDisplay") == "rotate") {
				if (chartDoc.getAttribute('slantLabels') == '1') {
					type = "slant";
				}
				else {
					type = "vertical";
				}
				horizontalMaxHeight = 125;
			}

			returnObj.dimensions = getFullDimensions(verticalMaxWidth, ctx.hasSecondaryVerticalAxis ? verticalMaxWidth : 0, horizontalMaxHeight, margin, ctx.isBar);
			returnObj.xAxisDisplay = type;

			return returnObj;
		};

		// Return all components' dimensions, including secondary vertical axis on right
		var getFullDimensions = function(verticalAxisWidth, secondaryVerticalAxisWidth, horizontalAxisHeight, margin, isBar) {
			var dimensions = new Object();
			var verticalAxisHeight = height - margin.top - margin.bottom - horizontalAxisHeight;
			var horizontalAxisWidth = width - margin.left - margin.right - verticalAxisWidth - secondaryVerticalAxisWidth;
			dimensions.yAxisDim = {
				width: isBar ? horizontalAxisWidth : verticalAxisWidth,
				height: isBar ? horizontalAxisHeight : verticalAxisHeight,
				margin: {
					top: isBar ? 25 : 0,
					bottom: isBar ? 5 : 0,
					left: isBar ? 0 : 5,
					right: isBar ? 0 : 10
				}
			};

			dimensions.y2AxisDim = {
				width: isBar ? horizontalAxisWidth : secondaryVerticalAxisWidth,
				height: isBar ? horizontalAxisHeight : verticalAxisHeight,
				margin: {
					top: isBar ? 0 : 0,
					bottom: isBar ? 5 : 0,
					left: isBar ? 0 : 10,
					right: isBar ? 0 : 5
				}
			};

			dimensions.xAxisDim = {
				width: isBar ? verticalAxisWidth : horizontalAxisWidth,
				height: isBar ? verticalAxisHeight : horizontalAxisHeight,
				margin: {
					top: isBar ? 0 : 25,
					bottom: isBar ? 0 : 5,
					left: isBar ? 10 : 0,
					right: isBar ? 10 : 0
				}
			};
			dimensions.chartDim = {
				width: isBar ? dimensions.yAxisDim.width : dimensions.xAxisDim.width,
				height: isBar ? dimensions.xAxisDim.height : dimensions.yAxisDim.height
			};

			return dimensions;
		}

		var getDimensions = function(verticalAxisWidth, horizontalAxisHeight, margin, isBar) {
			return getFullDimensions(verticalAxisWidth, 0, horizontalAxisHeight, margin, isBar);
		};

		var adjustVerticalAxisWidth = function(svg, verticalDim, verticalTicks, isLabel, isSecondaryValue) {
			isSecondaryValue = isSecondaryValue == undefined ? false : isSecondaryValue;
			var verticalMeasureText = svg.append("text").style(styles.ylabel).text("");
			var length = 0;
			verticalTicks.forEach(function(tick, i) {
				verticalMeasureText.text(isLabel ? tick : valFormatter(tick, false, isSecondaryValue));
				length = Math.max(length, verticalMeasureText.node().getComputedTextLength());
			});
			length += verticalDim.margin.right + verticalDim.margin.left;
			verticalMeasureText.remove();
			return Math.min(verticalDim.width, length);
		};

		var valFormatter = function(val, skipShortening, isSecondaryValue) {
			var shorten = chartDoc.getAttribute("formatNumberScale");
			var decPlaces = chartDoc.getAttribute("decimals");
			var decimalSeparator = chartDoc.getAttribute("decimalSeparator");
			var thousandSeparator = chartDoc.getAttribute("thousandSeparator");
			var numberPrefix = chartDoc.getAttribute('numberPrefix') || '';
			var numberSuffix = chartDoc.getAttribute('numberSuffix') || '';

			if (isSecondaryValue) {
				shorten = chartDoc.getAttribute("sFormatNumberScale") || shorten;
				decPlaces = chartDoc.getAttribute("sDecimals") || decPlaces;
				decimalSeparator = chartDoc.getAttribute("sDecimalSeparator") || decimalSeparator;
				thousandSeparator = chartDoc.getAttribute("sThousandSeparator") || thousandSeparator;
				numberPrefix = chartDoc.getAttribute('sNumberPrefix') === null ? numberPrefix : chartDoc.getAttribute('sNumberPrefix') || '';
				numberSuffix = chartDoc.getAttribute('sNumberSuffix') === null ? numberSuffix : chartDoc.getAttribute('sNumberSuffix') || '';
			}

			shorten = parseInt(shorten);
			decPlaces = parseInt(decPlaces);
			// allow at most 3 digits, and 2 decimals.
			var suffix = '';
			if (shorten === 1 && !skipShortening) {
				suffix = getValAbbr(val);
				val = get1eValue(val);
			}

			// create custom locale so we can use custom separators
			var locale = d3.locale({
				"decimal": decimalSeparator,
				"thousands": thousandSeparator,
				"grouping": [
					3
				],
				"currency": [
					"$",
					""
				],
				"dateTime": "%a %b %e %X %Y",
				"date": "%m/%d/%Y",
				"time": "%H:%M:%S",
				"periods": [
					"AM",
					"PM"
				],
				"days": [
					"Sunday",
					"Monday",
					"Tuesday",
					"Wednesday",
					"Thursday",
					"Friday",
					"Saturday"
				],
				"shortDays": [
					"Sun",
					"Mon",
					"Tue",
					"Wed",
					"Thu",
					"Fri",
					"Sat"
				],
				"months": [
					"January",
					"February",
					"March",
					"April",
					"May",
					"June",
					"July",
					"August",
					"September",
					"October",
					"November",
					"December"
				],
				"shortMonths": [
					"Jan",
					"Feb",
					"Mar",
					"Apr",
					"May",
					"Jun",
					"Jul",
					"Aug",
					"Sep",
					"Oct",
					"Nov",
					"Dec"
				]
			});
			var f = locale.numberFormat(",");

			// SPM-32824 floating point precision
			// sample test cases: 1.805, 1.285, and 1.066, all take 2 decimals.
			var formatNum = val;
			var valParts = (val + "").split(".");
			if (decPlaces === 0) {
				formatNum = Math.round(formatNum);
			}
			else if (valParts.length === 2 && decPlaces > 0) {
				var intPart = valParts[0];
				var decPart = valParts[1];
				var roundDecPart;

				if (decPart[0] === "0") {
					decPart = "1" + decPart;
					roundDecPart = +parseInt(decPart).toPrecision(decPlaces + 1) + "";
					roundDecPart = roundDecPart.substring(1);
				}
				else {
					roundDecPart = +parseInt(decPart).toPrecision(decPlaces) + "";
					if (decPart[0] === "9" && roundDecPart.length > decPart.length) {
						intPart = parseInt(intPart) + 1;
						roundDecPart = 0;
					}
				}

				formatNum = parseFloat(intPart + "." + roundDecPart);
			}

			formatNum = f(formatNum);
			return numberPrefix + formatNum + suffix + numberSuffix;
		};

		var getValAbbr = function(val) {
			var abbr;
			var number = Math.abs(val);

			if (number >= 1e12) {
				abbr = 'T'
			}
			else if (number >= 1e9) {
				abbr = 'B'
			}
			else if (number >= 1e6) {
				abbr = 'M'
			}
			else if (number >= 1e3) {
				abbr = 'K'
			}
			else {
				abbr = ''
			}
			return abbr;
		};

		// don't use math - you get floating point errors that mess up the calculation
		var getNumIntDigits = function(val) {
			return ('' + Math.floor(val)).length;
		}

		var get1eValue = function(val) {
			// Trims all but the first 3 values and returns it in thousand/million/billion format
			var negMult = val >= 0 ? 1 : -1;
			var baseVal = Math.abs(val);
			var decimalVal = val - baseVal;

			if (baseVal >= 1e2) {
				// Only let 3 digits be left of decimal.
				var tens = getNumIntDigits(baseVal);
				var mod3 = tens % 3;
				mod3 = mod3 == 0 ? 3 : mod3;

				// Put everything > 3 digits behind decimal.  Don't go past 1e12 since we don't have items past T
				return baseVal / Math.min(1e12, Math.pow(10, tens - mod3)) * negMult;
			}
			else {
				return val;
			}
		};

		var buildSVG = function(ctx, containerID) {
			var svg = d3.select('#' + containerID + ' svg').attr({
				'width': width,
				'height': height
			});
			// cannot set style width & height with d3.select('#id').style({'width': width, 'height': height}) in IE
			// have to use jQeury selector to set css
			jQuery('#' + containerID + ' svg').css({
				'width': width,
				'height': height,
				'display': 'inline',
				'overflow': 'hidden',
				'background': chartDoc.getAttribute('bgColor')
			});

			loadFontStyles(ctx);

			return svg;
		};

		var centerAlignYAxis = function(yAxisTitle, yAxis, margin, isBar) {
			if (!yAxisTitle.empty()) {
				var box = yAxis.node().getBBox();
				var transform = yAxisTitle.attr("transform") || "";
				yAxisTitle.attr("transform", transform + "translate(" + (-margin.top - box.height / 2.0 - (isBar ? 0 : box.y)) + ",0)");
			}
		};

		var drawYAxisWithLines = function(svg, margin, scale, ticks, strokeCallback, style, limitLabelStyle) {
			var lastTick = ticks.length - 1;
			var innerStyle = style || styles.ylabel;
			var yAxis = svg.append("g").attr("class", "yAxis").attr("transform", "translate(0," + margin.top + ")");
			var ticks = yAxis.append("g").selectAll("text").data(ticks).enter().append("g");

			var strokFn = function(d, i) {
				return d == 0 ? "#323C3C" : "#DFE9E9";
			};

			ticks.append("text").attr('class', 'tick').style(innerStyle).attr("text-anchor", "end").attr("transform", function(d, i) {
				return "translate(" + (margin.left - 5) + "," + (scale(d) + 5) + ")";
			}).text(function(d, i) {
				return valFormatter(d);
			});

			if (limitLabelStyle) {
				ticks.selectAll('text.tick').each(function(d, i, j) {
					if (j == 0 || j == lastTick) {
						d3.select(this).style(limitLabelStyle);
					}
				});
			}

			ticks.append("line").attr("x1", margin.left).attr("y1", 0).attr("x2", width - margin.right).attr("y2", 0).attr("transform", function(d, i) {
				return "translate(0," + scale(d) + ")";
			}).style("stroke", strokeCallback ? strokeCallback : strokFn);

			centerAlignYAxis(svg.select(".yTitle"), yAxis, margin, false);

			return yAxis;
		};

		var findAxisLabelDisplay = function() {
			var type = "horizontal", height = 60;
			if (chartDoc.getAttribute("labelDisplay") == "rotate") {
				if (chartDoc.getAttribute('slantLabels') == '1') {
					type = "slant";
				}
				else {
					type = "vertical";
				}
				height = 80;
			}
			return {
				type: type,
				height: height
			};
		}

		var drawAxisLabel = function(g, box, margin, text, type, skipMultiLines, style) {
			style = style ? style : styles.xlabel;
			text = text === null ? '' : text.toString();
			var length = text.length;

			if (length == 0)
				return 0;

			var measureText = g.append("text").style(style).text(text);
			var boxDrawableWidth = box.width - margin.left - margin.right;
			var boxDrawableHeight = box.height - margin.top - margin.bottom;
			boxDrawableWidth = boxDrawableWidth < 0 ? 0 : boxDrawableWidth;
			boxDrawableHeight = boxDrawableHeight < 0 ? 0 : boxDrawableHeight;
			var textAnchor = "start";
			if (type == "vertical" || type == "slant") {
				var tempHeight = boxDrawableHeight;
				boxDrawableHeight = boxDrawableWidth;
				boxDrawableWidth = tempHeight;
				textAnchor = "end";
				if (type == "slant") {
					boxDrawableHeight *= 0.9;
				}
			}
			else if (type == "align-right") {
				textAnchor = "end";
			}
			else if (type == "center") {
				textAnchor = "middle";
			}
			var textArea = g.append("text").attr("text-anchor", textAnchor).style(style);
			var lineBox = measureText.node().getBBox();
			var ratio = 1.0 * boxDrawableWidth / lineBox.width;
			var lineHeight = lineBox.height * 0.9;
			var indexEOL = length;
			var startIndex = 0;
			var sin = Math.sin(Math.PI / 11.5);
			var cos = Math.cos(Math.PI / 11.5);
			var x = 0;
			var restTextLength = length;
			var textAreaWidth = 0;
			var textAreaHeight = 0;
			var tries = 0;
			var noNextLine = false;
			while (ratio < 1.0 && !skipMultiLines) {
				var atLeastOne = false;
				indexEOL = startIndex + Math.floor(restTextLength * ratio);
				if (indexEOL == startIndex) {
					indexEOL += 1;
					atLeastOne = true;
				}
				measureText.text(text.substring(startIndex, indexEOL));
				lineBox = measureText.node().getBBox();
				tries++;
				if (!atLeastOne && lineBox.width > boxDrawableWidth) {
					ratio *= Math.pow(0.9, tries);
				}
				else {
					tries = 0;
					while (lineBox.width < boxDrawableWidth) {
						indexEOL++;
						measureText.text(text.substring(startIndex, indexEOL));
						lineBox = measureText.node().getBBox();
					}

					noNextLine = false;
					if (textAreaHeight + 2 * lineHeight > boxDrawableHeight) {
						noNextLine = true;
					}

					if (!atLeastOne && lineBox.width > boxDrawableWidth) {
						indexEOL--;
					}

					if (noNextLine) {
						indexEOL -= atLeastOne ? 1 : 2;
					}

					// Move next word to new line
					var makeNewLine = false;
					var nextChar = text[indexEOL];
					if (nextChar !== ' ') {
						var index = indexEOL;
						while (index > startIndex && nextChar !== ' ') {
							nextChar = text[--index];
						}
						if (index > startIndex) {
							indexEOL = index;
							makeNewLine = true;
						}
					}

					lineBox = measureText.node().getBBox();
					textAreaWidth = Math.max(textAreaWidth, lineBox.width);

					var tspan = textArea.append("tspan").attr("x", x).attr("y", textAreaHeight).text(text.substring(startIndex, indexEOL) + (noNextLine ? "..." : ""));
					textAreaHeight += lineHeight;

					// Center align current tspan
					if (textAnchor == "start") {
						measureText.text(tspan.text());
						tspan.attr("dx", (boxDrawableWidth - measureText.node().getBBox().width) / 2.0);
					}
					if (noNextLine) {
						break;
					}
					if (type == "slant") {
						x += lineHeight * sin;
					}

					// Skip leading spaces
					if (makeNewLine) {
						while (text[indexEOL] === ' ') {
							indexEOL++;
						}
					}

					startIndex = indexEOL;
					measureText.text(text.substring(startIndex, length));
					lineBox = measureText.node().getBBox();
					restTextLength = length - indexEOL;
					ratio = 1.0 * boxDrawableWidth / lineBox.width;
				}
			}

			if (!noNextLine) {
				var tspan = textArea.append("tspan").attr("x", x).attr("y", textAreaHeight).text(text.substring(startIndex, length));
				textAreaHeight += lineHeight;

				// Center align current tspan
				if (textAreaWidth != 0 && textAnchor == "start") {
					measureText.text(tspan.text());
					tspan.attr("dx", (boxDrawableWidth - measureText.node().getBBox().width) / 2.0);
				}
			}
			textAreaWidth = Math.max(textAreaWidth, lineBox.width);
			measureText.remove();
			if (type == "vertical") {
				var dy = box.x + box.width / 2.0 + lineHeight - textAreaHeight / 2.0;
				textArea.attr("transform", "rotate(-90,0,0)" + "translate(" + -margin.top + "," + dy + ")");
				// Underline vertical labels manually, to prevent blurry/invisible lines
				if (styles.xlabel['text-decoration'] == 'underline') {
					textArea.attr("style", textArea.attr("style").replace("text-decoration: underline", "text-decoration: none;"));
					var tspans = textArea.selectAll("tspan");
					var textBox = textArea.node().getBBox();
					tspans[0].forEach(function(tspan, i) {
						var x = dy + i * (textBox.height / tspans[0].length);
						var underline = g.append("line").attr("x1", x).attr("y1", margin.top).attr("x2", x).attr("y2", margin.top + tspan.getComputedTextLength()).attr("stroke", styles.xlabel.fill)
							.attr("stroke-width", styles.xlabel['font-weight'] == 'bold' ? 1.5 : 1).attr("fill", "none").attr("transform", "translate(1.5,0)");
					});
				}
				return textAreaWidth;
			}
			else if (type == "slant") {
				var dy = (box.x + box.width / 2.0 + lineHeight - textAreaHeight / 2.0) * cos;
				var dx = dy * sin - margin.top * cos;
				textArea.attr("transform", "rotate(-75,0,0)")
				textArea.attr("transform", textArea.attr("transform") + "translate(" + dx + "," + dy + ")");
				return textAreaWidth;
			}
			else if (type == "align-right") {
				textArea.attr("transform", "translate(" + (box.x - margin.right) + "," + (box.y + margin.top + box.height / 2.0 + lineHeight - textAreaHeight / 2.0) + ")");
				return textAreaHeight;
			}
			else if (type == "center") {
				textArea.attr("transform", "translate(" + (box.x + margin.left + (box.width - margin.left - margin.right) / 2) + ","
					+ (box.y + margin.top + (box.height - margin.top - margin.bottom) / 2.0 + lineHeight - textAreaHeight / 2.0) + ")");
			}
			else {
				textAreaWidth = textAreaWidth == 0 ? lineBox.width : textAreaWidth;
				textArea.attr("transform", "translate(" + (box.x + box.width / 2.0 - textAreaWidth / 2.0) + "," + (margin.top + lineHeight) + ")");
				return textAreaHeight;
			}
		};

		var drawTitles = function(ctx, svg, marginOffset) {
			if (!marginOffset) {
				marginOffset = {};
			}
			var margin = {
				top: 10 + (marginOffset.top || 0),
				left: 10 + (marginOffset.left || 0),
				right: 10 + (marginOffset.right || 0),
				bottom: 10 + (marginOffset.bottom || 0)
			};
			var titles = svg.append("g").attr("class", "titles");
			if (ctx.title) {
				margin.top = 50;
				var chartWidth = width - margin.left - margin.right;
				titles.append("text").attr("class", "chartTitle").attr("text-anchor", "middle").style(styles.title).attr("transform",
					"translate(" + (margin.left + chartWidth / 2.0) + "," + (margin.top / 2.0 + 5) + ")").text(ctx.title);
			}

			if (chartDoc.getAttribute("xAxisName")) {
				margin.bottom = 25;
				titles.append("text").attr("class", "xTitle").attr("text-anchor", "middle").style(styles.xAxisName).attr("transform",
					"translate(" + width / 2.0 + "," + (height - margin.bottom / 2.0 + 5) + ")").text(chartDoc.getAttribute("xAxisName"));
			}

			if (chartDoc.getAttribute("yAxisName")) {
				margin.left = 25;
				titles.append("text").attr("class", "yTitle").attr("text-anchor", "middle").style(styles.yAxisName).attr("transform",
					"rotate(-90,0,0)translate(" + -height / 2.0 + "," + (margin.left / 2.0 + 5) + ")").text(chartDoc.getAttribute("yAxisName"));
			}

			return margin;
		};

		var drawNiceTitle = function(ctx, svg) {
			var titleHeight = 50;
			var titleBox = svg.append("g").append("text").attr("text-anchor", "middle").style(styles.title).attr("transform", "translate(" + width / 2 + "," + (titleHeight / 2 + 5) + ")").text(
				ctx.title);

			return {
				height: titleHeight,
				width: width
			};
		};

		var drawTitle = function(ctx, svg) {
			if (!ctx.styles['titleFont']) {
				// return empty box
				svg.append("text").attr("class", "title");
				return svg.select('.title').node().getBBox();
			}

			// Draw Chart Title
			svg.append("text").attr("class", "title").attr("text-anchor", "middle").style(styles.title).attr("alignment-baseline", "middle").text(ctx.title);
			var titleElement = svg.select('.title');
			var titleBox = titleElement.node().getBBox();

			titleElement.attr({
				x: width / 2 - titleBox.width / 2 - titleBox.x,
				y: -titleBox.y
			});
			return titleBox;
		};

		var toolTipGenerator = function(d) {
			if (d === null) {
				return '';
			}

			var table = d3.select(document.createElement("table"));

			var tbodyEnter = table.selectAll("tbody").data([
				d
			]).enter().append("tbody");

			var trowEnter = tbodyEnter.selectAll("tr").data(function(p) {
				return p.series
			}).enter().append("tr").classed("highlight", function(p) {
				return p.highlight
			});

			trowEnter.append("td").classed("legend-color-guide", true).append("div").style("background-color", function(p) {
				return p.color
			});

			trowEnter.append("td").classed("key", true).html(function(p, i) {
				return p.key
			});

			trowEnter.append("td").classed("value", true).html(function(p, i) {
				return valFormatter(p.value)
			});

			trowEnter.selectAll("td").each(function(p) {
				if (p.highlight) {
					var opacityScale = d3.scale.linear().domain([
						0,
						1
					]).range([
						"#fff",
						p.color
					]);
					var opacity = 0.6;
					d3.select(this).style("border-bottom-color", opacityScale(opacity)).style("border-top-color", opacityScale(opacity));
				}
			});

			var html = table.node().outerHTML;
			if (d.footer !== undefined)
				html += "<div class='footer'>" + d.footer + "</div>";
			return html;
		};

		var wordWrap = function(text, width) {
			text.each(function() {
				var text = d3.select(this), words = text.text().split(/\s+/).reverse(), word, line = [], lineNumber = 0, lineHeight = 1.1, // ems
				y = text.attr("y"), dy = parseFloat(text.attr("dy")), tspan = text.text(null).append("tspan").attr("x", 0).attr("y", y).attr("dy", dy + "em");
				while (word = words.pop()) {
					line.push(word);
					tspan.text(line.join(" "));
					if (tspan.node().getComputedTextLength() > width) {
						line.pop();
						tspan.text(line.join(" "));
						line = [
							word
						];
						tspan = text.append("tspan").attr("x", 0).attr("y", y).attr("dy", ++lineNumber * lineHeight + dy + "em").text(word);
					}
				}
			});
		};

		var getColorPicker = function(size) {
			var customColors = getCustomColors();
			if (customColors != null) {
				return customColors;
			}
			var colorPicker = null;
			if (size <= 3) {
				colorPicker = colorCategories3;
			}
			else if (size <= 6) {
				colorPicker = colorCategories6;
			}
			else {
				colorPicker = colorCategories12;
			}
			return colorPicker;
		};

		var getStyles = function(chartDoc) {
			var styles = new Object();
			Array.prototype.slice.call(chartDoc.getElementsByTagName('style')).forEach(function(style, i) {
				var styleObj = {
					"font-family": style.getAttribute('font'),
					"font-size": style.getAttribute('size'),
					"color": "#" + style.getAttribute('color')
				};
				if (style.getAttribute('bold') == '1') {
					styleObj['font-weight'] = 'bold';
				}

				if (style.getAttribute('italic') == '1') {
					styleObj['font-style'] = 'italic';
				}

				if (style.getAttribute('underline') == '1') {
					styleObj['text-decoration'] = 'underline';
				}
				styles[style.getAttribute('name')] = styleObj;
			});
			return styles;
		};

		var getCustomColors = function() {
			var colors = [];
			Array.prototype.slice.call(chartDoc.getElementsByTagName('customColor')).forEach(function(color) {
				colors.push("#" + color.getAttribute('color'));
			});
			if (colors.length) {
				return d3.scale.ordinal().range(colors);
			}
			return null;
		};

		var getDrawingContext = function(chartDoc) {
			var styles = getStyles(chartDoc);
			var dataSet = chartDoc.getElementsByTagName('set');
			var showValues = chartDoc.getAttribute("showValues") == 1;
			var data = new Array();
			var colors = new Array();
			var yAxisDomain = [
				null,
				null
			];
			var colorPicker = getColorPicker(dataSet.length);

			for (var i = 0; i < dataSet.length; i++) {
				var set = dataSet[i];
				var val = parseFloat(set.getAttribute('value'));
				data.push({
					"label": set.getAttribute('name'),
					"value": val,
					"link": set.getAttribute('link')
				});
				if (yAxisDomain[0] == null) {
					yAxisDomain[0] = yAxisDomain[1] = val;
				}

				if (yAxisDomain[0] > val) {
					yAxisDomain[0] = val;
				}

				if (yAxisDomain[1] < val) {
					yAxisDomain[1] = val;
				}
				var color = set.getAttribute('color') ? ('#' + set.getAttribute('color')) : colorPicker(i);
				colors.push(color);
			}

			//if attribute not available, show title by default
			var showTitleValue = chartDoc.getAttribute('showTitle');
			var showTitle = showTitleValue == null || showTitleValue == '1';

			var ctx = {
				data: data,
				colors: colors,
				yAxisDomain: yAxisDomain,
				styles: styles,
				showValues: showValues,
				showLegend: chartDoc.getAttribute('showLegend') == 1,
				title: showTitle ? chartDoc.getAttribute('caption') : ''
			};

			var YMin = chartDoc.getAttribute('YMin');
			var YMax = chartDoc.getAttribute('YMax');
			if (YMin)
				ctx.YMin = parseFloat(YMin);
			if (YMax)
				ctx.YMax = parseFloat(YMax);

			return ctx;
		};

		// get drawing context for multi-series chart
		var getMSDrawingContext = function(chartDoc) {
			var styles = getStyles(chartDoc);
			var dataSet = chartDoc.getElementsByTagName('dataset');
			var labels = chartDoc.getElementsByTagName('category');
			var showValues = chartDoc.getAttribute("showValues") == 1;
			var showSYValues = showValues;
			if (chartDoc.getAttribute("showSYValues"))
				var showSYValues = chartDoc.getAttribute("showSYValues") == 1;

			var data = new Array();
			var colorPicker = getColorPicker(dataSet.length);
			for (var i = 0; i < dataSet.length; i++) {
				var sets = dataSet[i].getElementsByTagName('set');
				var seriesName = dataSet[i].getAttribute('seriesName');
				var type = dataSet[i].getAttribute('renderAs') || dataSet[i].getAttribute('parentYAxis');
				var yAxis = 1;
				if (type) {
					if (type === 'P') {
						type = 'bar';
					}
					else if (type === 'S') {
						type = 'line';
						yAxis = 2;
					}
					else if (type === 'Column') {
						type = 'bar';
					}
					type = type.toLowerCase();
				}
				var values = new Array();
				for (var j = 0; j < sets.length; j++) {
					var value = parseFloat(sets[j].getAttribute('value'));
					var link = sets[j].getAttribute('link');
					values.push({
						"label": labels[j].getAttribute('label'),
						"value": value,
						"x": j,
						"y": value,
						"link": link
					});
				}
				data.push({
					"key": seriesName,
					"index": i,
					"color": colorPicker(i),
					"values": values,
					"type": type,
					"yAxis": yAxis,
					"showValues": yAxis === 1 ? showValues : showSYValues
				});
			}

			//if attribute not available, show title by default
			var showTitleValue = chartDoc.getAttribute('showTitle');
			var showTitle = showTitleValue == null || showTitleValue == '1';

			var ctx = {
				data: data,
				styles: styles,
				showValues: showValues,
				showSYValues: showSYValues,
				title: showTitle ? chartDoc.getAttribute('caption') : ''
			};

			var YMin = chartDoc.getAttribute('YMin');
			var YMax = chartDoc.getAttribute('YMax');
			var ZMin = chartDoc.getAttribute('ZMin');
			var ZMax = chartDoc.getAttribute('ZMax');
			if (YMin)
				ctx.YMin = parseFloat(YMin);
			if (YMax)
				ctx.YMax = parseFloat(YMax);
			if (ZMin)
				ctx.ZMin = parseFloat(ZMin);
			if (ZMax)
				ctx.ZMax = parseFloat(ZMax);

			return ctx;
		};

		// get drawing context for multi-series scatter chart
		var getMSScatterContext = function(chartDoc) {
			var styles = getStyles(chartDoc);
			var dataSet = chartDoc.getElementsByTagName('dataset');
			var labels = chartDoc.getElementsByTagName('category');
			var showValues = chartDoc.getAttribute("showValues") == 1;
			var xAxisTicks = new Array();
			var colorPicker = getColorPicker(dataSet.length);
			for (var i = 0; i < labels.length; i++) {
				var label = labels[i];
				xAxisTicks.push({
					'label': label.getAttribute('label'),
					'value': parseFloat(label.getAttribute('x'))
				});
			}
			var xAxisDomain = [
				null,
				null
			];
			var yAxisDomain = [
				null,
				null
			];

			var zAxisDomain = [
				null,
				null
			];
			var data = new Array();
			for (var i = 0; i < dataSet.length; i++) {

				var sets = dataSet[i].getElementsByTagName('set');
				var seriesName = dataSet[i].getAttribute('seriesName');
				var values = new Array();
				for (var j = 0; j < sets.length; j++) {
					var val = {
						'x': parseFloat(sets[j].getAttribute('x')),
						'y': parseFloat(sets[j].getAttribute('y')),
						'z': sets[j].getAttribute('z') ? parseFloat(sets[j].getAttribute('z')) : null,
						'link': sets[j].getAttribute('link')
					};
					if (xAxisDomain[0] == null) {
						xAxisDomain[0] = xAxisDomain[1] = val.x;
					}
					if (yAxisDomain[0] == null) {
						yAxisDomain[0] = yAxisDomain[1] = val.y;
					}

					if (val.z !== null) {
						var z = Math.abs(val.z);
						if (zAxisDomain[0] == null) {
							zAxisDomain[0] = zAxisDomain[1] = z;
						}
						if (z < zAxisDomain[0]) {
							zAxisDomain[0] = z;
						}

						if (z > zAxisDomain[1]) {
							zAxisDomain[1] = z;
						}
					}

					if (val.x < xAxisDomain[0]) {
						xAxisDomain[0] = val.x;
					}

					if (val.x > xAxisDomain[1]) {
						xAxisDomain[1] = val.x;
					}

					if (val.y < yAxisDomain[0]) {
						yAxisDomain[0] = val.y;
					}

					if (val.y > yAxisDomain[1]) {
						yAxisDomain[1] = val.y;
					}

					values.push(val);
				}
				data.push({
					"key": seriesName,
					"color": colorPicker(i),
					"values": values
				});
			}
			//if attribute not available, show title by default
			var showTitleValue = chartDoc.getAttribute('showTitle');
			var showTitle = showTitleValue == null || showTitleValue == '1';

			var ctx = {
				data: data,
				xAxisTicks: xAxisTicks,
				xAxisDomain: xAxisDomain,
				yAxisDomain: yAxisDomain,
				zAxisDomain: zAxisDomain,
				styles: styles,
				showValues: showValues,
				title: showTitle ? chartDoc.getAttribute('caption') : ''
			};

			var YMin = chartDoc.getAttribute('YMin');
			var YMax = chartDoc.getAttribute('YMax');
			var ZMin = chartDoc.getAttribute('ZMin');
			var ZMax = chartDoc.getAttribute('ZMax');
			if (YMin)
				ctx.YMin = parseFloat(YMin);
			if (YMax)
				ctx.YMax = parseFloat(YMax);
			if (ZMin)
				ctx.ZMin = parseFloat(ZMin);
			if (ZMax)
				ctx.ZMax = parseFloat(ZMax);

			return ctx;
		};

		var getAngularDrawingContext = function(containerID) {
			var customStyles = getStyles(chartDoc);
			var dial = chartDoc.getElementsByTagName('dial')[0];
			var colorRange = chartDoc.getElementsByTagName('color');
			var lowerLimit = parseFloat(chartDoc.getAttribute('lowerLimit'));
			var upperLimit = parseFloat(chartDoc.getAttribute('upperLimit'));

			var lowerLimitLabel = chartDoc.getAttribute('lowerLimitDisplay');
			var upperLimitLabel = chartDoc.getAttribute('upperLimitDisplay');
			var limitLabelFillColor = chartDoc.getAttribute('limitLabelFillColor');

			var value = parseFloat(dial.getAttribute('value'));
			var valueTooltipText = dial.getAttribute('toolText');
			var link = dial.getAttribute('link');
			var showValues = chartDoc.getAttribute("showValues") == 1;

			if (lowerLimit == upperLimit) {
				upperLimit += 1;
			}
			//extend limits if necessary
			if (value < lowerLimit) {
				lowerLimit = value - 0.1 * Math.abs(upperLimit - lowerLimit);
			}
			if (value > upperLimit) {
				upperLimit = value + 0.1 * Math.abs(upperLimit - lowerLimit);
			}

			if (limitLabelFillColor) {
				styles.gaugeLimitBox.fill = limitLabelFillColor;
				styles.gaugeLimitBox.stroke = limitLabelFillColor;
			}
			//get color ranges
			var colors = new Array();
			if (colorRange.length == 0) {
				colors.push({
					minVal: lowerLimit,
					maxVal: upperLimit,
					color: styles.gaugeRangeDefault.fill
				});
			}
			else {
				for (var i = 0; i < colorRange.length; i++) {
					var c = colorRange[i];
					var minVal = parseFloat(c.getAttribute('minValue'));
					var maxVal = parseFloat(c.getAttribute('maxValue'));
					var color = '#' + c.getAttribute('code');

					colors.push({
						minVal: minVal,
						maxVal: maxVal,
						color: color
					});
					// Update lower/upper limits
					lowerLimit = Math.min(minVal, lowerLimit);
					upperLimit = Math.max(maxVal, upperLimit);
				}
			}

			//get trendpoint info
			var trendpoints = chartDoc.getElementsByTagName('trendpoints');
			var trendpointValue, trendDisplayValue, trendColor;

			if (trendpoints && trendpoints.length) {
				var point = trendpoints[0].getElementsByTagName('point');

				if (point && point.length) {
					trendpointValue = parseFloat(point[0].getAttribute('value'));
					trendDisplayValue = point[0].getAttribute('displayValue');

					var trendColor = point[0].getAttribute('color');

					if (trendColor) {
						if (trendColor.indexOf('#') != 0) {
							trendColor = '#' + trendColor;
						}
						styles.gaugeTrendpointBox['fill'] = trendColor;
						styles.gaugeTrendpointBox['stroke'] = trendColor;
						styles.gaugeTrendpointLine['stroke'] = trendColor;
					}
				}
			}

			return {
				data: {
					lowerLimit: {
						value: lowerLimit,
						label: lowerLimitLabel
					},
					upperLimit: {
						value: upperLimit,
						label: upperLimitLabel
					},
					dial: {
						value: value,
						label: valueTooltipText,
						link: link
					},
					trendpoint: {
						value: trendpointValue,
						label: trendDisplayValue
					}
				},
				colors: colors,
				styles: customStyles,
				showValues: showValues
			};
		};

		var checkTooManyLabels = function(num) {
			return num > MAXNUMLABELSWRAPPING;
		};

		var navigateTo = function(link) {
			if (link) {
				if (link.indexOf("N-") == 0) {
					window.open(decodeURIComponent(link.substring(2, link.length)), '_blank');
				}
				else {
					window.location.href = decodeURIComponent(link);
				}
			}
		};

		var tooltip = d3.select(".tooltip");
		if (!tooltip.node()) {
			tooltip = d3.select("body").append("div").attr("class", "tooltip").style(styles.tooltipDiv).style("position", "absolute").style("z-index", "10").style("opacity", 0);
			tooltip.append("div").attr("class", "tail").style(styles.tooltipTail);
			tooltip.append("div").attr("class", "content");
		}

		var pages = {};
		var pageIndex = 0;
		var drawLegend = function(container, data, colorScale, legendDim) {
			// Constants
			var TITLE_TEXT = strResources.legendTitleLabel;
			var ITEMS_TOP_MARGIN = 20;
			var ITEM_HEIGHT = 25;
			var SYMBOL_WIDTH = legendDim.symbolWidth;
			var TEXT_LEFT_MARGIN = legendDim.symbolMargin.right;
			var TEXT_MAX_WIDTH = legendDim.width - legendDim.margin.left - SYMBOL_WIDTH - TEXT_LEFT_MARGIN;
			var LEGEND_HEIGHT = legendDim.height;

			// tooltip
			var textTruncated = false;
			var mouseOverTooltip = function(d) {
				tooltip.select(".content").html(d.text);
				return tooltip.transition().duration(50).style("opacity", textTruncated ? 0.9 : 0).style("z-index", "10");
			};
			var mouseOutTooltip = function(d) {
				return tooltip.transition().duration(50).style("opacity", 0).style("top", 0).style("left", 0).style("z-index", -1);
			};
			var mouseMoveTooltip = function(d) {
				return tooltip.style("top", (d3.event.pageY - 10) + "px").style("left", (d3.event.pageX + 15) + "px");
			};

			// Draw title	
			var title = container.append('text').text(TITLE_TEXT).attr('class', 'legendTitle').style(styles.legendTitle);
			var titleBB = title.node().getBBox();
			title.attr('transform', 'translate(0,' + Math.abs(titleBB.y) + ')');

			// draw pagination
			var updateBtnStates = function(pagination) {
				var hasPrevious = true;
				var hasNext = false;
				try {
					hasNext = pages[pageIndex] ? true : false;
				}
				catch (e) {
				}
				if (pageIndex == 0) {
					hasPrevious = false;
				}
				var prev = pagination.select('.previous').attr('enabled', hasPrevious ? '1' : '0').style('cursor', hasPrevious ? 'pointer' : 'default');
				var next = pagination.select('.next').attr('enabled', hasNext ? '1' : '0').style('cursor', hasNext ? 'pointer' : 'default');
				prev.select('path').attr('stroke', hasPrevious ? '#4178BE' : '#C8D2D2');
				prev.select('rect').attr('fill', '#FFFFFF');
				next.select('path').attr('stroke', hasNext ? '#4178BE' : '#C8D2D2');
				next.select('rect').attr('fill', '#FFFFFF');
			};
			var g = container.append('g').attr('class', 'legendItems').attr('transform', 'translate(' + (SYMBOL_WIDTH / 2) + ',' + (titleBB.height + ITEM_HEIGHT) + ')');
			var pagination = g.append('g').attr('class', 'pagination');
			var btnSize = SYMBOL_WIDTH;
			var previousBtn = pagination.append('g').attr('class', 'previous').style('cursor', 'pointer').on('click', function(d, i) {
				if (pageIndex > 0) {
					var index = pages[pageIndex - 1][0]
					pageIndex--;
					goTo(container, g, SYMBOL_WIDTH, ITEM_HEIGHT, index);
				}
			}).on('mouseover', function() {
				var btn = d3.select(this);
				if (btn.attr('enabled') == '1') {
					btn.select('rect').attr('fill', '#4178BE');
					btn.select('path').attr('stroke', '#FFFFFF');
				}
			}).on('mouseout', function() {
				var btn = d3.select(this);
				btn.select('rect').attr('fill', '#FFFFFF');
				btn.select('path').attr('stroke', btn.attr('enabled') == '1' ? '#4178BE' : '#C8D2D2');
			});
			var nextBtn = pagination.append('g').attr('class', 'next').attr('transform', 'translate(' + btnSize + ',0)').style("cursor", "pointer").on('click', function(d, i) {
				try {
					var index = pages[pageIndex][1] + 1;
					pageIndex++;
					goTo(container, g, SYMBOL_WIDTH, ITEM_HEIGHT, index);
				}
				catch (e) {
				}
			}).on('mouseover', function() {
				var btn = d3.select(this);
				if (btn.attr('enabled') == '1') {
					btn.select('rect').attr('fill', '#4178BE');
					btn.select('path').attr('stroke', '#FFFFFF');
				}
			}).on('mouseout', function() {
				var btn = d3.select(this);
				btn.select('rect').attr('fill', '#FFFFFF');
				btn.select('path').attr('stroke', btn.attr('enabled') == '1' ? '#4178BE' : '#C8D2D2');
			});
			previousBtn.append('rect').attr('width', btnSize).attr('height', btnSize).attr('fill', '#FFFFFF').attr('stroke-width', '1px').attr('stroke', '#C8D2D2');
			nextBtn.append('rect').attr('width', btnSize).attr('height', btnSize).attr('fill', '#FFFFFF').attr('stroke-width', '1px').attr('stroke', '#C8D2D2');
			var leftArrowData = [
				{
					'x': 2.0 * btnSize / 3.0,
					'y': btnSize / 4.0
				},
				{
					'x': btnSize / 3.0,
					'y': btnSize / 2.0
				},
				{
					'x': 2.0 * btnSize / 3.0,
					'y': 3.0 * btnSize / 4.0
				}
			];
			var rightArrowData = [
				{
					'x': btnSize / 3.0,
					'y': btnSize / 4.0
				},
				{
					'x': 2.0 * btnSize / 3.0,
					'y': btnSize / 2.0
				},
				{
					'x': btnSize / 3.0,
					'y': 3.0 * btnSize / 4.0
				}
			];
			var lineFn = d3.svg.line().x(function(d) {
				return d.x;
			}).y(function(d) {
				return d.y;
			}).interpolate('linear');

			previousBtn.append('path').attr('d', lineFn(leftArrowData)).attr('stroke', '#4178BE').attr('stroke-width', 2).attr('fill', 'none');
			nextBtn.append('path').attr('d', lineFn(rightArrowData)).attr('stroke', '#4178BE').attr('stroke-width', 2).attr('fill', 'none');

			// Draw items
			var items = g.selectAll('.legendItem').data(data).enter().append('g').attr('class', 'legendItem')[0];
			items.forEach(function(item, i) {
				// Draw symbol
				var shape = data[i].shape || 'rect';
				item = d3.select(item);
				var symbol = drawShape[shape](item, colorScale(i), 0, 0).attr('class', 'legendSymbol')[0][0];

				// Draw text
				var text = item.append('text').attr('class', 'legendText').style(styles.legend).attr('transform', 'translate(' + (symbol.getBBox().width / 2 + TEXT_LEFT_MARGIN) + ',0)').attr('dy',
					'.3em').text(function(d) {
					return d.text || d;
				})
				// Truncate text
				.each(function truncate(d) {
					var t = d3.select(this);
					var text = d.text;
					while (t.node().getComputedTextLength() > TEXT_MAX_WIDTH && text.length > 0) {
						textTruncated = true;
						text = text.slice(0, -1);
						t.text(text + '...');
					}
				}).on("mouseover", mouseOverTooltip).on("mousemove", mouseMoveTooltip).on("mouseout", mouseOutTooltip);
			});

			items = container.selectAll('.legendItem');
			items.on('mouseover', applyMouseOverHoverFX).on('mouseout', applyMouseOutHoverFX).on('click', applyMouseClickFX).style("cursor", "pointer");
			addHoverGroup(items, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0);

			var goTo = function(legendContainer, g, SYMBOL_WIDTH, ITEM_HEIGHT, startIndex) {
				var items = g.selectAll('.legendItem')[0];
				var finished = false;
				var pagination = g.select('.pagination').attr('display', 'none');
				var dy;
				var showPage = pageIndex > 0 ? true : false;
				items.forEach(function(item, i) {
					item = d3.select(item);
					item.attr('display', '');
					if (i < startIndex || finished) {
						item.attr('display', 'none');
						return false;
					}

					dy = (i - startIndex) * ITEM_HEIGHT;
					item.attr('transform', 'translate(0,' + dy + ')');
					var legendBox = legendContainer.node().getBBox();
					if (legendBox.height + ITEM_HEIGHT > LEGEND_HEIGHT) {
						item.attr('display', 'none');
						pages[pageIndex] = [
							startIndex,
							i - 1
						];
						finished = true;
						showPage = true;
						dy -= ITEM_HEIGHT / 2.0;
					}
					else {
						dy += ITEM_HEIGHT / 2.0;
					}
				});

				if (showPage) {
					pagination.attr('transform', 'translate(' + -(SYMBOL_WIDTH / 2) + ',' + dy + ')').attr('display', '');
					updateBtnStates(pagination);
				}
			};
			goTo(container, g, SYMBOL_WIDTH, ITEM_HEIGHT, 0);
			return {
				g: container.selectAll('.legendItems'),
				symbol: container.selectAll('.legendItems').select('.legendSymbol'),
				text: container.selectAll('.legendItems').select('.legendText')
			};
		};

		var drawDataPoints = function(container, data, xCol, yCol, xScale, yScale, textFormatter) {
			container.selectAll('.point').data(data).enter().append('text').attr('class', 'point').text(function(d) {
				return textFormatter(d[yCol]);
			}).attr('x', function(d) {
				return xScale(d[xCol]) - jQuery(this).width() / 2;
			}).attr('y', function(d) {
				return yScale(d[yCol]) - 8;
			});
		};

		var removeDataPoints = function(container) {
			container.selectAll('text').remove();
		};

		var drawXAxis = function(xScale, container, height, topMargin, orientation) {
			var maxHeight = 0;
			var skipMultiLines = checkTooManyLabels(xScale.domain().length);
			xScale.domain().forEach(function(d) {
				var box = {
					x: xScale(d) - xScale.rangeBand() / 2,
					y: 0,
					width: xScale.rangeBand(),
					height: height
				};
				var margin = {
					top: topMargin,
					left: 2,
					right: 2,
					bottom: 0
				};
				maxHeight = Math.max(drawAxisLabel(container, box, margin, d, orientation, skipMultiLines), maxHeight);
			});
			return maxHeight;
		};

		// Draw Y-Axis Labels for SS/MS Bar Chart, y contains value/function for vertical positioning of label
		var drawBarYAxisLabels = function(svg, dimensions, yAxisLabels, y) {
			var yAxis = svg.append("g").attr("class", "xAxis");
			var yLabels = yAxis.append("g");
			yLabels.attr("transform", "translate(-5,0)");
			yLabels.selectAll("g").data(yAxisLabels).enter().append("text").text(function(d, i) {
				return d;
			}).attr("x", 0).attr("y", y).style(styles.xlabel).attr("text-anchor", "end").each(function wrap() {
				// Handle text overflow
				var textNode = d3.select(this);
				var text = textNode.text();
				var width = this.getComputedTextLength();
				while (width > dimensions.xAxisDim.width - dimensions.xAxisDim.margin.left && text.length > 0) {
					text = text.slice(0, -1);
					textNode.text(text + "...");
					width = this.getComputedTextLength();
				}
			});
			return yAxis;
		};

		var getBarTextAnchorPoint = function(val, measureText, drawPosition, chartWidth) {
			// default draw position: starting from bar end, or draw ending at barend
			var showStart = val >= 0;

			// gotta make sure that on hover, the text isn't cut off.
			measureText.text(valFormatter(val, true));
			var width = measureText.node().getBBox().width;
			var pastBounds;

			if (showStart)
				pastBounds = drawPosition + width > chartWidth;
			else
				pastBounds = drawPosition - width < 0;

			// flip starting point
			showStart = pastBounds ? !showStart : showStart;

			return showStart ? "start" : "end";
		};

		var fullText = function(value, label, showLegend, skipShorten) {
			return valFormatter(value, skipShorten) + (showLegend ? '' : ' ' + label);
		};

		// =========================== COLUMN 2D ================================
		var renderColumn2D = function(containerID) {
			var ctx = getDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			var legendData = ctx.data.map(function(d) {
				return {
					text: d.key
				};
			});
			var initData = init(ctx, svg, legendData);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			var dimensions = initData.dimensions;
			var colorPicker = getColorPicker(ctx.data.length);

			if (ctx.YMin)
				ctx.yAxisDomain[0] = Math.min(ctx.yAxisDomain[0], ctx.YMin);
			if (ctx.YMax)
				ctx.yAxisDomain[1] = Math.max(ctx.yAxisDomain[1], ctx.YMax);

			if (ctx.yAxisDomain[0] > 0) {
				ctx.yAxisDomain[0] = 0;
			}
			if (ctx.yAxisDomain[1] < 0) {
				ctx.yAxisDomain[1] = 0;
			}

			var yScale = d3.scale.linear().domain(ctx.yAxisDomain);
			var yNiceTicks = getNiceLinearTicks(yScale, getTickCount(dimensions.chartDim.height));

			var yAxisWidth = adjustVerticalAxisWidth(svg, dimensions.yAxisDim, yNiceTicks); // adjust yAxisWidth
			dimensions = getDimensions(yAxisWidth, dimensions.xAxisDim.height, margin); // recalculate dimensions

			var xRangeBand = 1.0 * dimensions.chartDim.width / (ctx.data.length + 1);
			var xScale = d3.scale.linear().domain([
				0,
				ctx.data.length
			]).range([
				xRangeBand / 2.0,
				dimensions.chartDim.width - xRangeBand / 2.0
			]);

			// Draw x-axis
			var xAxis = svg.append("g").attr('class', 'xAxis');
			var maxHeight = 0;
			var skipMultiLines = checkTooManyLabels(ctx.data.length);
			ctx.data.forEach(function(d, i) {
				var box = {
					x: xScale(i),
					y: 0,
					width: xRangeBand,
					height: dimensions.xAxisDim.height
				};
				var margin = {
					top: dimensions.xAxisDim.margin.top,
					left: 2,
					right: 2,
					bottom: 0
				};
				maxHeight = Math.max(maxHeight, drawAxisLabel(xAxis, box, margin, d.label, initData.xAxisDisplay, skipMultiLines));
			});
			maxHeight = maxHeight + dimensions.xAxisDim.margin.top + dimensions.xAxisDim.margin.bottom;
			dimensions = getDimensions(dimensions.yAxisDim.width, maxHeight, margin); // recalculate 
			xAxis.attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + (margin.top + dimensions.chartDim.height) + ")");

			// Draw y-axis
			yScale.range([
				dimensions.chartDim.height,
				0
			]);
			var yAxis = drawYAxisWithLines(svg, {
				top: margin.top,
				left: margin.left + dimensions.yAxisDim.width,
				right: margin.right
			}, yScale, yNiceTicks);

			// The main graph area
			var body = svg.append("g").attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + margin.top + ")").attr("class", "gMainGraphArea");
			var bars = body.selectAll("g").data(ctx.data).enter().append("g");

			var rects = bars.append("rect").attr("x", function(d, i) {
				return xScale(i) + xRangeBand * .1;
			}).attr("y", function(d, i) {
				return yScale(0);
			}).attr("width", xRangeBand * .8).attr("height", function(d, i) {
				return Math.abs(yScale(d.value) - yScale(0));
			}).attr("transform", function(d, i) {
				var dy = Math.abs(yScale(d.value) - yScale(0));
				dy = d.value > 0 ? -dy : 0;
				return "translate(0," + dy + ")";
			}).attr("fill", function(d, i) {
				return colorPicker(i);
			}).style("cursor", "pointer").on("click", applyMouseClickFX);

			var texts = bars.append("text").text(function(d, i) {
				return valFormatter(d.value);
			}).attr("x", function(d, i) {
				return xScale(i) + xRangeBand / 2.0;
			}).attr("y", function(d, i) {
				var y = yScale(d.value);

				// Check if label goes above top of chart
				var text = d3.select(this);
				var box = text.node().getBBox();
				var height = box.height;
				if (d.value > 0 && y - height < 0) {
					y += height + 5;
				}
				else if (d.value < 0 && y + height > dimensions.chartDim.height) {
					y -= height * 2.0 - 5;
				}

				return y;
			}).style(styles.label).attr("text-anchor", "middle").attr("transform", function(d, i) {
				var dy = d.value > 0 ? -5 : 15;
				return "translate(0," + dy + ")"
			}).style("pointer-events", "none").attr("opacity", ctx.showValues ? 1.0 : 0.0);

			// Draw main y-axis
			var yAxisMain = svg.append("g").attr('class', 'yAxis');
			yAxisMain.attr("transform", yAxis.attr("transform"));
			var yAxisLine = yAxis.select("line");
			yAxisMain.append("line").attr("x1", yAxisLine.attr("x1")).attr("x2", yAxisLine.attr("x2")).attr("y1", yAxisLine.attr("y1")).attr("y2", yAxisLine.attr("y2")).attr("transform",
				"translate(0," + yScale(0) + ")").attr("stroke", "#323C3C");

			rects.on('mouseover', applyMouseOverHoverFX).on('mouseout', applyMouseOutHoverFX)
			addHoverGroup(bars, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0, function(d, i, bars) {
				d3.select(bars[0][i].getElementsByTagName("text")[0]).style("font-weight", "bold").attr("opacity", 1.0).text(valFormatter(d.value, true));
				d3.select(xAxis.selectAll("text")[0][i]).style("font-weight", "bold");
			}, function(d, i, bars) {
				d3.select(bars[0][i].getElementsByTagName("text")[0]).style("font-weight", "normal").attr("opacity", ctx.showValues ? 1.0 : 0.0).text(valFormatter(d.value));
				d3.select(xAxis.selectAll("text")[0][i]).style("font-weight", styles.xlabel['font-weight']);
			});
		};

		// =========================== PIE 2D ================================
		var renderPie2D = function(containerID, isDoughnut) {
			var ctx = getDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			var legendData = ctx.data.map(function(d) {
				return {
					text: d.label
				};
			});
			var initData = init(ctx, svg, legendData);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			var labelVerticalSpacing = 50;
			var labelHorizontalSapcing = 100;
			var n = ctx.data.length, color = getColorPicker(n);
			var r = Math.min((width - margin.right - margin.left - labelHorizontalSapcing) / 2.0, (height - margin.top - margin.bottom - labelVerticalSpacing) / 2.0);

			var spacing = 18, moveAgain;

			var chart = svg.append('g').attr('class', 'pie-chart');
			var arc = d3.svg.arc().outerRadius(r).innerRadius(isDoughnut ? r * 0.5 : 0);
			var pie = d3.layout.pie().sort(null).value(function(d) {
				return Math.abs(d.value);
			});

			var is0 = true;
			ctx.data.forEach(function(d) {
				d.value = +d.value;
				if (d.value != 0)
					is0 = false;
			});

			var g = chart.selectAll('.arc').data(pie(ctx.data)).enter().append('g').attr('class', 'arc');

			var getLabelText = function(value, label, showLabel) {
				return value + (showLabel ? ' ' + label : '');
			};

			// If no non0 values, do nothing
			if (!is0) {
				var path = g.append('path').attr('d', arc).style('fill', function(d, i) {
					return color(i);
				}).on('mouseover', applyMouseOverHoverFX).on('mouseout', applyMouseOutHoverFX).style("cursor", "pointer").on("click", applyMouseClickFX);

				var labelText = g.append('text').text(function(d) {
					// Show label after value when legend is disabled
					return fullText(d.data.value, d.data.label, ctx.showLegend);
				}).style(styles.label).style('fill', headersFontsLines[0]).attr('dy', function(d) {
					var cent = arc.centroid(d);
					var x = cent[0], y = cent[1];
					if (y > 0 && Math.abs(y / x) > 1) {
						return '1em';
					}
					else if (y < 0 && Math.abs(y / x) > 1) {
						return 0;
					}
					else {
						return '.35em';
					}
				}).each(function(d) {
					var cent = arc.centroid(d);
					var x = cent[0], y = cent[1];
					var hyp = Math.sqrt(x * x + y * y);
					var ratio = (r + 12) / hyp;
					d3.select(this).attr('x', x * ratio).attr('y', y * ratio);
				}).attr('text-anchor', function(d) {
					return arc.centroid(d)[0] < 0 ? 'end' : 'start';
				}).attr("opacity", ctx.showValues ? 1.0 : 0.0).attr("pointer-events", "none");

				// Source: https://www.safaribooksonline.com/blog/2014/03/11/solving-d3-label-placement-constraint-relaxing/
				var move = function() {
					var emToPx = function(em) {
						if (em === '0')
							return 0;
						else
							return 14 * (+em.slice(0, -2));
					}
					moveAgain = false;
					labelText.each(function(d) {
						var a = this;
						var da = d3.select(a);
						var x1 = +da.attr('x'), y1 = +da.attr('y'), ydy1 = y1 + emToPx(da.attr('dy'));
						var w1 = a.getBBox().width;
						labelText.each(function(d) {
							var b = this;
							if (a === b)
								return; // pick same label twice

							var db = d3.select(b);
							// they are on opposite sides of the chart
							if (da.attr('text-anchor') !== db.attr('text-anchor'))
								return;

							var y2 = +db.attr('y'), ydy2 = y2 + (emToPx(db.attr('dy')));
							var deltaY = ydy1 - ydy2;
							if (Math.abs(deltaY) > spacing)
								return; // far apart in the y-direction

							var x2 = +db.attr('x'), w2 = b.getBBox().width;
							if (Math.abs(x1) > Math.abs(x2) + w2 + 5 || Math.abs(x2) > Math.abs(x1) + w1 + 5)
								return; // they are far enough in the x-direction

							moveAgain = true;
							if (Math.abs(ydy1) > Math.abs(ydy2)) {
								var adjust = y1 > 0 ? 0.5 : -0.5;
								da.attr('y', y1 + adjust);
							}
							else {
								var adjust = y2 > 0 ? 0.5 : -0.5;
								db.attr('y', y2 + adjust);
							}
						});
					});
					if (moveAgain) {
						move();
					}
				};

				if (n <= 20) {
					move();
				}
				var polyline = g.append('polyline').attr('points', function(d, i) {
					var cent = arc.centroid(d);
					var x = cent[0], y = cent[1];
					var endpoint = d3.select(labelText[0][i]);
					var hyp = Math.sqrt(x * x + y * y), ratio1 = (r + 5) / hyp, ratio2 = (r + 12) / hyp;
					return x * ratio1 + ',' + y * ratio1 + ' ' + x * ratio2 + ',' + y * ratio2 + ' ' + endpoint.attr('x') + ',' + endpoint.attr('y');
				}).attr({
					'stroke': headersFontsLines[1],
					'stroke-width': 1,
					'fill': 'none',
					'opacity': ctx.showValues ? 1.0 : 0.0
				});

				addHoverGroup(path, 1, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1);
				addHoverGroup(labelText, ctx.showValues ? 1.0 : 0.0, ctx.showValues ? TRANSPARENT_HEAVY : 0.0, DEFAULT_TRANSITION, 1, function(d, i, labelText) {
					d3.select(labelText[0][i]).style('font-weight', 'bold').attr("opacity", 1.0).text(function(d) {
						return fullText(d.data.value, d.data.label, ctx.showLegend, true);
					});
				}, function(d, i, labelText) {
					d3.select(labelText[0][i]).style('font-weight', 'normal').attr("opacity", ctx.showValues ? 1.0 : 0.0).text(function(d) {
						return fullText(d.data.value, d.data.label, ctx.showLegend);
					});
				});

				addHoverGroup(polyline, ctx.showValues ? 1 : 0, 0, DEFAULT_TRANSITION, 0);
				chart.attr('transform', 'translate(' + (width - margin.right) / 2.0 + ',' + (margin.top + (height - margin.top - margin.bottom) / 2.0) + ')');
			}
		}

		// ============================ WATERFALL 2D ==============================
		var renderWaterfall2D = function(containerID) {
			var ctx = getDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			var initData = init(ctx, svg);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			var dimensions = initData.dimensions;

			var cumulative = 0;
			var minVal = 0;
			var maxVal = 0;
			var values = ctx.data.map(function(d, i) {
				var result = {
					name: d.label,
					start: cumulative,
					end: cumulative + d.value,
					val: d.value,
					link: d.link
				};
				cumulative = result.end;
				minVal = cumulative < minVal ? cumulative : minVal;
				maxVal = cumulative > maxVal ? cumulative : maxVal;
				return result;
			});
			values.push({
				name: strResources.totalLabel,
				start: 0,
				end: cumulative,
				val: cumulative,
				link: null
			});
			var colorScale = getColorPicker(values.length);
			if (ctx.YMin)
				minVal = Math.min(minVal, ctx.YMin);
			if (ctx.YMax)
				maxVal = Math.max(maxVal, ctx.YMax);

			// Set the y-axis scale
			var y = d3.scale.linear().domain([
				Math.min(0, minVal),
				Math.max(0, maxVal)
			]);
			var niceTicks = getNiceLinearTicks(y, getTickCount(dimensions.chartDim.height));
			var yAxisWidth = adjustVerticalAxisWidth(svg, dimensions.yAxisDim, niceTicks); // adjust yAxisWidth
			dimensions = getDimensions(yAxisWidth, dimensions.xAxisDim.height, margin); // recalculate dimensions

			var rectPaddingRatio = 0.8;
			var totalValueSet = values.length;
			// 50 for 25 spacing on each side.
			var widthPerDataPoint = 1.0 * dimensions.chartDim.width / (1 - rectPaddingRatio + totalValueSet);
			var rectWidth = widthPerDataPoint * rectPaddingRatio;
			var rectPadding = widthPerDataPoint - rectWidth;
			// Set the x-axis scale
			var x = d3.scale.linear().domain([
				0,
				values.length
			]).range([
				rectPadding,
				dimensions.chartDim.width
			]);

			// Draw x-axis
			var xAxis = svg.append("g").attr('class', 'xAxis');
			var maxHeight = 0;
			var skipMultiLines = checkTooManyLabels(ctx.data.length);
			values.forEach(function(v, i) {
				var box = {
					x: x(i) - rectPadding / 2.0,
					y: 0,
					width: widthPerDataPoint,
					height: dimensions.xAxisDim.height
				};
				var margin = {
					top: dimensions.xAxisDim.margin.top,
					left: 2,
					right: 2,
					bottom: 0
				};
				maxHeight = Math.max(maxHeight, drawAxisLabel(xAxis.append("g"), box, margin, v.name, initData.xAxisDisplay, skipMultiLines));
			});
			maxHeight = maxHeight + dimensions.xAxisDim.margin.top + dimensions.xAxisDim.margin.bottom;
			dimensions = getDimensions(dimensions.yAxisDim.width, maxHeight, margin); // recalculate 
			xAxis.attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + (dimensions.chartDim.height + margin.top) + ")");

			// draw Y-axis
			y.range([
				dimensions.chartDim.height,
				0
			]);
			drawYAxisWithLines(svg, {
				left: margin.left + dimensions.yAxisDim.width,
				top: margin.top,
				right: margin.right
			}, y, niceTicks);

			// The main graph area
			var body = svg.append("g").attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + margin.top + ")").attr("class", "gMainGraphArea");

			// Draw Bars
			// 1) Create the bar rectangles, and place their points at the right places.
			var bars = body.append("g").selectAll("rect").data(values).enter().append("g").attr("transform", function(d, i) {
				var dx = x(i)
				// Everything draws downwards, so choose the point that is closer to the top.
				var dy = d3.min([
					y(d.end),
					y(d.start)
				]);
				return "translate(" + dx + "," + dy + ")";
			});

			// 2) Set the height for the bars
			var basebars = bars.append("rect").attr("class", "rectWF").style("fill", function(d, i) {
				return colorScale(i);
			}).attr("y", function(d, i) {
				// Shift bar up when value is 0 to align with x-axis
				return d.val == 0 ? -0.5 : 0;
			}).attr("height", function(d, i) {
				return Math.max(1, Math.abs(y(d.start) - y(d.end)));
			}).attr("width", rectWidth).attr("opacity", TRANSPARENT_LIGHT).on("mouseover", function(d, a) {
				applyMouseOverHoverFX(d, a);
			}).style("cursor", function(d, i) {
				return d.link ? "pointer" : "default";
			}).on("mouseout", function(d, a) {
				applyMouseOutHoverFX(d, a);
			}).on("click", function(d, i) {
				navigateTo(d.link);
			}).on('click', applyMouseClickFX).style("cursor", "pointer");

			// Draw the solid 4px bar for the rectangle.  Translate them if we need to draw it at the bottom of the bar
			var solidBars = bars.append("rect").attr("class", "rectWF2").style("fill", function(d, i) {
				return colorScale(i);
			}).attr("height", function(d, i) {
				return Math.min(4, Math.abs(y(d.start) - y(d.end)));
			}).attr("y", function(d, i) {
				return d.val >= 0 ? 0 : y(d.end) - y(d.start) - 4;
			}).attr("width", rectWidth).attr("opacity", "1.0").attr("pointer-events", "none");

			var barText = bars.append("text").attr("class", "barText").style(styles.label).attr("text-anchor", "middle").attr("x", function(d, i) {
				return rectWidth / 2;
			}).text(function(d, i) {
				return valFormatter(d.val);
			}).attr("y", function(d, i) {
				var yEnd = y(d.end);
				var yStart = y(d.start);
				var yMin = d3.min([
					yStart,
					yEnd
				]);
				var yMax = d3.max([
					yStart,
					yEnd
				]);
				var yCoord = d.val > 0 ? 0 : y(d.end) - y(d.start);

				var text = d3.select(this);
				var box = text.node().getBBox();
				var height = box.height;
				if (d.val > 0 && (yMin - height - 5) < 0) {
					yCoord += height + 5;
				}
				else if (d.val < 0 && (yMax + height + 5) > dimensions.chartDim.height) {
					yCoord -= height;
				}
				else {
					yCoord += d.val > 0 ? -4 : 13;
				}
				return yCoord;
			}).attr("pointer-events", "none").attr("opacity", ctx.showValues ? 1.0 : 0.0);

			var xLabels = xAxis.selectAll("text");
			addHoverGroup(basebars, TRANSPARENT_LIGHT, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0);
			addHoverGroup(solidBars, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION);
			addHoverGroup(barText, ctx.showValues ? 1.0 : 0.0, ctx.showValues ? TRANSPARENT_HEAVY : 0.0, DEFAULT_TRANSITION, 1.0, function(d, i, barText) {
				d3.select(barText[0][i]).style("font-weight", "bold").text(valFormatter(d.val, true));
			}, function(d, i, barText) {
				d3.select(barText[0][i]).style("font-weight", "normal").text(valFormatter(d.val));
			});
			addHoverGroup(xLabels, 1.0, 1.0, 0, null, function(d, i, xLabels) {
				d3.select(xLabels[0][i]).style("font-weight", "bold");
			}, function(d, i, xLabels) {
				d3.select(xLabels[0][i]).style("font-weight", styles.xlabel['font-weight']);
			});
		};

		// =========================== BAR 2D ================================
		var renderBar2D = function(containerID) {
			var ctx = getDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			ctx.isBar = true;
			var keys = ctx.data.map(function(d) {
				return {
					text: d.label
				};
			});
			var initData = init(ctx, svg, keys);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			// Add padding to right
			margin.right += 25;
			var dimensions = initData.dimensions;
			var colorPicker = getColorPicker(ctx.data.length);

			if (ctx.YMin)
				ctx.yAxisDomain[0] = Math.min(ctx.yAxisDomain[0], ctx.YMin);
			if (ctx.YMax)
				ctx.yAxisDomain[1] = Math.max(ctx.yAxisDomain[1], ctx.YMax);

			if (ctx.yAxisDomain[0] > 0) {
				ctx.yAxisDomain[0] = 0;
			}
			if (ctx.yAxisDomain[1] < 0) {
				ctx.yAxisDomain[1] = 0;
			}

			var verticalAxisWidth = adjustVerticalAxisWidth(svg, dimensions.xAxisDim, keys.map(function(k) {
				return k.text;
			}), true);
			dimensions = getDimensions(verticalAxisWidth, dimensions.yAxisDim.height, margin, true); // recalculate dimensions

			var yScale = d3.scale.linear().domain(ctx.yAxisDomain).range([
				0,
				dimensions.yAxisDim.width
			]);
			yTicks = getNiceLinearTicks(yScale, getTickCount(dimensions.chartDim.height));
			yRangeBand = 1.0 * dimensions.yAxisDim.width / yTicks.length;
			// Draw y-axis
			var yAxis = svg.append("g").attr('class', 'yAxis');
			var yLabels = yAxis.append("g");
			var yLines = yAxis.append("g");
			var maxHeight = 0;
			var skipMultiLines = checkTooManyLabels(yTicks.length);
			yTicks.forEach(function(tick, i) {
				var centerX = yScale(tick);
				var box = {
					x: centerX - yRangeBand / 2.0,
					y: 0,
					width: yRangeBand,
					height: dimensions.yAxisDim.height
				};
				var margin = {
					top: dimensions.yAxisDim.margin.top,
					left: 2,
					right: 2,
					bottom: 0
				};
				maxHeight = Math.max(maxHeight, drawAxisLabel(yLabels, box, margin, valFormatter(tick), "horizontal", skipMultiLines, styles.ylabel));
			});
			maxHeight = maxHeight + dimensions.yAxisDim.margin.top + dimensions.yAxisDim.margin.bottom;
			dimensions = getDimensions(dimensions.xAxisDim.width, maxHeight, margin, true); // recalculate 
			yAxis.attr("transform", "translate(" + (margin.left + dimensions.xAxisDim.width) + "," + (margin.top + dimensions.chartDim.height) + ")");
			yTicks.forEach(function(tick, i) {
				if (tick == 0)
					return;
				var centerX = yScale(tick);
				yLines.append("line").attr("x1", 0).attr("y1", 0).attr("x2", 0).attr("y2", -dimensions.chartDim.height).attr("transform", "translate(" + centerX + ",0)").style("stroke",
					(tick == 0 ? "#323C3C" : "#DFE9E9"));
			});

			// Draw x - axis
			var xRangeBand = dimensions.xAxisDim.height / (keys.length + 1);
			var xScale = d3.scale.linear().domain([
				0,
				keys.length
			]).range([
				xRangeBand / 2.0,
				dimensions.xAxisDim.height - xRangeBand / 2.0
			]);

			// Draw axis labels
			var measureText = svg.append("text").style(styles.label).text("A");
			var box = measureText.node().getBBox();
			var xLabels = keys.map(function(k) {
				return k.text;
			});
			var xAxis = drawBarYAxisLabels(svg, dimensions, xLabels, function(d, i) {
				// Center label vertically between bars
				return xScale(i) + xRangeBand / 2.0;
			}).attr("transform", "translate(" + (margin.left + dimensions.xAxisDim.width) + "," + (margin.top + box.height * 0.25) + ")");

			// Draw bars
			var main = svg.append("g").attr("class", "main").attr("transform", "translate(" + (margin.left + dimensions.xAxisDim.width) + "," + margin.top + ")");
			var bars = main.selectAll("g").data(ctx.data).enter().append("g");
			var rects = bars.append("rect").attr("x", function(d, i) {
				return yScale(0);
			}).attr("y", function(d, i) {
				return xScale(i) + xRangeBand * .1;
			}).attr("width", function(d, i) {
				return Math.abs(yScale(Math.abs(d.value)) - yScale(0));
			}).attr("height", xRangeBand * .8).attr("fill", function(d, i) {
				return colorPicker(i);
			}).attr("transform", function(d, i) {
				var dx = d.value > 0 ? 0 : -Math.abs(yScale(Math.abs(d.value)) - yScale(0));
				return "translate(" + dx + ",0)";
			}).style("cursor", function(d, i) {
				return d.link ? "pointer" : "default";
			}).on("click", function(d, i) {
				navigateTo(d.link);
			});

			// Center value labels vertically
			var texts = bars.append("text").attr("x", function(d, i) {
				return yScale(d.value);
			}).attr("y", function(d, i) {
				measureText.text(valFormatter(d.value));
				var box = measureText.node().getBBox();
				var height = box.height * 0.25;
				return xScale(i) + height;
			}).style(styles.label).attr("text-anchor", function(d, i) {
				return getBarTextAnchorPoint(d.value, measureText, yScale(d.value), dimensions.chartDim.width);
			}).attr("transform", function(d, i) {
				var dx = d3.select(this).attr("text-anchor") === "start" ? 5 : -5;
				return "translate(" + dx + "," + xRangeBand / 2.0 + ")";
			}).text(function(d, i) {
				return valFormatter(d.value);
			}).attr("opacity", ctx.showValues ? 1.0 : 0.0);

			measureText.remove();

			// Draw main y-axis
			var yAxisMain = svg.append("g").attr('class', 'yAxis');
			yAxisMain.attr("transform", yAxis.attr("transform"));
			var centerX = yScale(0);
			yAxisMain.append("line").attr("x1", 0).attr("y1", 0).attr("x2", 0).attr("y2", -dimensions.chartDim.height).attr("transform", "translate(" + centerX + ",0)").style("stroke", "#323C3C");

			// Center align x-axis (vertical axis)
			centerAlignYAxis(svg.select(".xTitle"), yAxisMain, margin, true);

			rects.on('mouseover', applyMouseOverHoverFX).on('mouseout', applyMouseOutHoverFX).on('click', applyMouseClickFX).style("cursor", "pointer");
			addHoverGroup(bars, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0, function(d, i, bars) {
				d3.select(bars[0][i].getElementsByTagName("text")[0]).style("font-weight", "bold").attr("opacity", 1.0).text(valFormatter(d.value, true));
				d3.select(xAxis.selectAll("text")[0][i]).style("font-weight", "bold");
			}, function(d, i, bars) {
				d3.select(bars[0][i].getElementsByTagName("text")[0]).style("font-weight", "normal").attr("opacity", ctx.showValues ? 1.0 : 0.0).text(valFormatter(d.value));
				d3.select(xAxis.selectAll("text")[0][i]).style("font-weight", styles.xlabel['font-weight']);
			});
		};

		// =========================== MSBAR 2D ================================
		var renderMSBar2D = function(containerID, stacked) {
			var ctx = getMSDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			ctx.isBar = true;
			var keys = ctx.data.map(function(d) {
				return {
					text: d.key
				};
			});
			var initData = init(ctx, svg, keys);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			// Add padding to right
			margin.right += 25;
			var dimensions = initData.dimensions;
			var colorPicker = getColorPicker(ctx.data.length);
			var xAxisLabels = ctx.data[0].values.map(function(val) {
				return val.label;
			});
			var minVal = 0;
			var maxVal = 0;
			if (stacked) {
				for (var i = 0; i < ctx.data[0].values.length; i++) {
					var minTemp = maxTemp = 0;
					for (var j = 0; j < ctx.data.length; j++) {
						var value = ctx.data[j].values[i].value;
						if (value > 0) {
							maxTemp += value;
						}
						if (value < 0) {
							minTemp += value;
						}
					}
					if (minTemp < minVal) {
						minVal = minTemp;
					}
					if (maxTemp > maxVal) {
						maxVal = maxTemp;
					}
				}
			}
			else {
				ctx.data.forEach(function(d, i) {
					d.values.forEach(function(obj, j) {
						if (obj.value < minVal) {
							minVal = obj.value;
						}
						if (obj.value > maxVal) {
							maxVal = obj.value;
						}
					});
				});
			}

			if (ctx.YMin)
				minVal = Math.min(minVal, ctx.YMin);
			if (ctx.YMax)
				maxVal = Math.max(maxVal, ctx.YMax);

			if (minVal > 0) {
				minVal = 0;
			}

			if (maxVal < 0) {
				maxVal = 0;
			}

			var verticalAxisWidth = adjustVerticalAxisWidth(svg, dimensions.xAxisDim, xAxisLabels, true);
			dimensions = getDimensions(verticalAxisWidth, dimensions.yAxisDim.height, margin, true); // recalculate dimensions

			var yScale = d3.scale.linear().domain([
				minVal,
				maxVal
			]).range([
				0,
				dimensions.yAxisDim.width
			]);
			yTicks = getNiceLinearTicks(yScale, getTickCount(dimensions.chartDim.height));
			yRangeBand = 1.0 * dimensions.yAxisDim.width / yTicks.length;
			// Draw y-axis
			var yAxis = svg.append("g").attr('class', 'yAxis');
			var yLabels = yAxis.append("g");
			var yLines = yAxis.append("g");
			var maxHeight = 0;
			var skipMultiLines = checkTooManyLabels(yTicks.length);
			yTicks.forEach(function(tick, i) {
				var centerX = yScale(tick);
				var box = {
					x: centerX - yRangeBand / 2.0,
					y: 0,
					width: yRangeBand,
					height: dimensions.yAxisDim.height
				};
				var margin = {
					top: dimensions.yAxisDim.margin.top,
					left: 2,
					right: 2,
					bottom: 0
				};
				maxHeight = Math.max(maxHeight, drawAxisLabel(yLabels, box, margin, valFormatter(tick), "horizontal", skipMultiLines, styles.ylabel));
			});
			maxHeight = maxHeight + dimensions.yAxisDim.margin.top + dimensions.yAxisDim.margin.bottom;
			dimensions = getDimensions(dimensions.xAxisDim.width, maxHeight, margin, true); // recalculate 
			yAxis.attr("transform", "translate(" + (margin.left + dimensions.xAxisDim.width) + "," + (margin.top + dimensions.chartDim.height) + ")");
			yTicks.forEach(function(tick, i) {
				if (tick == 0)
					return;
				var centerX = yScale(tick);
				yLines.append("line").attr("x1", 0).attr("y1", 0).attr("x2", 0).attr("y2", -dimensions.chartDim.height).attr("transform", "translate(" + centerX + ",0)").style("stroke",
					(tick == 0 ? "#323C3C" : "#DFE9E9"));
			});

			// Draw x - axis
			var groupSpacings = 1.0; // one bar width per gap
			var outerSpacings = 0.5 // half bar width per side
			var numBars = ctx.data.length;
			var numCategories = ctx.data[0].values.length;
			if (stacked) {
				groupSpacings = 0.5;
				numBars = 1;
			}
			var totalBars = numBars * numCategories;
			var barWidth = dimensions.chartDim.height / (totalBars + outerSpacings * 2 + groupSpacings * (numCategories - 1));
			var xRangeBand = (numBars + groupSpacings) * barWidth;

			// Draw axis labels
			var measureText = svg.append("text").style(styles.label).text("A");
			var box = measureText.node().getBBox();
			var xAxis = drawBarYAxisLabels(svg, dimensions, xAxisLabels, function(d, i) {
				// Center label vertically between bars
				return (numBars + groupSpacings) * i * barWidth + (barWidth * numBars) / 2.0 + box.height * 0.3;
			}).attr("transform", "translate(" + (margin.left + dimensions.xAxisDim.width) + "," + (margin.top + outerSpacings * barWidth) + ")");

			// The main graph area
			var mainGraph = svg.append("g").attr("class", "gMainGraphArea").attr("transform",
				"translate(" + (margin.left + dimensions.xAxisDim.width) + "," + (margin.top + outerSpacings * barWidth) + ")");
			var drawingGroups = new Array();
			for (var i = 0; i < ctx.data.length; i++) {
				var groups = mainGraph.append("g").attr("class", "groups");
				groups.append("g").attr("class", "bar");
				groups.append("g").attr("class", "label");
				drawingGroups.push(groups);
			}
			for (var i = 0; i < numCategories; i++) {
				var base = yScale(0);
				var xMinVal = xMaxVal = base;
				for (var j = 0; j < ctx.data.length; j++) {
					var drawingGroup = drawingGroups[j];
					var dataSrc = ctx.data[j];
					var obj = dataSrc.values[i];
					var val = obj.value;
					if (isNaN(val)) {
						continue;
					}
					var y = stacked ? (i * (numBars + groupSpacings) * barWidth) : (j * barWidth + i * (numBars + groupSpacings) * barWidth);
					var volume = Math.abs(base - yScale(val));

					drawingGroup.select(".bar").append("rect").attr("x", val > 0 ? xMaxVal : (xMinVal - volume)).attr("y", y).attr("width", volume).attr("height", barWidth)
						.attr("fill", dataSrc.color).on("click", function() {
							navigateTo(this.link);
						}.bind(obj));

					var drawPos = val >= 0 ? (xMaxVal + Math.max(volume, 2)) : (xMinVal - volume);
					var textArea = drawingGroup.select(".label").append("text").attr("class", "barlabels").attr("x", drawPos).attr("y", y + barWidth / 2.0).style(styles.label).attr("dy", "0.4em")
						.attr("text-anchor", "start").attr("opacity", ctx.showValues ? 1.0 : 0.0).attr("pointer-events", "none").text(valFormatter(val));

					if (val != 0) {
						var anchor = null;
						var dx = 0;
						if (stacked) {
							anchor = val < 0 ? "start" : "end";
							dx = val < 0 ? 5 : -5;
						}
						else {
							anchor = getBarTextAnchorPoint(val, measureText, drawPos, dimensions.chartDim.width);
							dx = anchor === "end" ? -5 : 5;
						}
						textArea.attr("text-anchor", anchor).attr("transform", "translate(" + dx + ",0)");
					}

					if (stacked) {
						if (val > 0) {
							xMaxVal += volume;
						}
						else {
							xMinVal -= volume;
						}
					}
				}
			}
			measureText.remove();

			// Draw main y-axis
			var yAxisMain = svg.append("g").attr('class', 'yAxis');
			yAxisMain.attr("transform", yAxis.attr("transform"));
			var centerX = yScale(0);
			yAxisMain.append("line").attr("x1", 0).attr("y1", 0).attr("x2", 0).attr("y2", -dimensions.chartDim.height).attr("transform", "translate(" + centerX + ",0)").style("stroke", "#323C3C");

			// Center align x-axis (vertical axis)
			centerAlignYAxis(svg.select(".xTitle"), yAxisMain, margin, true);

			var groups = mainGraph.selectAll(".groups");
			groups.on('mouseover', applyMouseOverHoverFX).on('mouseout', applyMouseOutHoverFX).on('click', applyMouseClickFX).style("cursor", "pointer");
			addHoverGroup(groups, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0, function(d, i, groups) {
				var text = d3.select(groups[0][i]).selectAll("text");
				text.style("font-weight", "bold").attr("opacity", 1.0);

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(ctx.data[i].values[ind].value, true));
				}
			}, function(d, i, groups) {
				var text = d3.select(groups[0][i]).selectAll("text");
				text.style("font-weight", "normal").attr("opacity", ctx.showValues ? 1.0 : 0.0);

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(ctx.data[i].values[ind].value));
				}
			});
		};

		// =============================== PYRAMID ===========================================
		var renderPyramid = function(containerID, isFunnel) {
			var ctx = getDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			var legendData = ctx.data.map(function(d) {
				return {
					text: d.label
				};
			});
			var initData = init(ctx, svg, legendData);
			if (!initData) {
				return;
			}
			var margin = initData.margin;

			if (isDataEmpty(ctx.data)) {
				drawEmptyText(svg, width, height);
				return;
			}

			var textLabelShiftDist = 30;
			var textMaxWidth = 0;
			var measureText = svg.append("text").style(styles.label).text("");
			ctx.data.forEach(function(d) {
				var textLabel = fullText(d.value, d.label, ctx.showLegend);
				measureText.text(textLabel);
				var box = measureText.node().getBBox();
				textMaxWidth = Math.max(textMaxWidth, box.width);
			});
			measureText.remove();
			textMaxWidth = Math.min(textMaxWidth, 200);
			margin.right += (textMaxWidth + textLabelShiftDist) + 20;

			// Recalculate legend width
			if (initData.legendArea) {
				var legendWidth = initData.legendDim.width - getLegendWidth(initData.legendArea);
				margin.right -= legendWidth;
			}

			// reposition title
			if (initData.chartTitle) {
				var transform = d3.transform(initData.chartTitle.attr('transform'));
				initData.chartTitle.attr('transform', 'translate(' + (width + margin.left - margin.right) / 2.0 + ',' + transform.translate[1] + ')');
			}

			var colorScale = getColorPicker(ctx.data.length);
			var pyramidHeight = (height - margin.top - margin.bottom) * 0.9;
			var pyramidWidth = (width - margin.left - margin.right);
			if (ctx.showLegend) {
				pyramidWidth *= 0.8;
			}
			var totalValue = 0;
			ctx.data.forEach(function(d) {
				totalValue += Math.abs(d.value);
			});

			var yScale = d3.scale.linear().domain([
				0,
				totalValue
			]).range([
				0,
				pyramidHeight
			]);

			// Sort by value
			var data = ctx.data;
			data.sort(function(a, b) {
				return a.value - b.value;
			});

			var endPoints = null;
			if (isFunnel) {
				endPoints = {
					leftTop: {
						x: -pyramidWidth / 2.0,
						y: 0
					},
					rightTop: {
						x: pyramidWidth / 2.0,
						y: 0
					},
					leftBottom: {
						x: -pyramidWidth / 8.0,
						y: pyramidHeight
					},
					rightBottom: {
						x: pyramidWidth / 8.0,
						y: pyramidHeight
					}
				};
			}
			else {
				endPoints = {
					leftTop: {
						x: 0,
						y: 0
					},
					rightTop: {
						x: 0,
						y: 0
					},
					leftBottom: {
						x: -pyramidWidth / 2.0,
						y: pyramidHeight
					},
					rightBottom: {
						x: pyramidWidth / 2.0,
						y: pyramidHeight
					}
				};
			}

			var k = 1.0 * (endPoints.leftBottom.y - endPoints.leftTop.y) / (endPoints.leftBottom.x - endPoints.leftTop.x);
			var b = endPoints.leftBottom.y - k * endPoints.leftBottom.x;

			var tempTopPoints = {
				left: {
					x: endPoints.leftBottom.x,
					y: endPoints.leftBottom.y
				},
				right: {
					x: endPoints.rightBottom.x,
					y: endPoints.rightBottom.y
				}
			};
			var h = pyramidHeight;
			var values = data.map(function(d) {
				h -= yScale(Math.abs(d.value));
				var w = (h - b) / k;
				var obj = {
					label: d.label,
					value: d.value,
					path: [
						tempTopPoints.left,
						{
							x: w,
							y: h
						},
						{
							x: -w,
							y: h
						},
						tempTopPoints.right
					],
					mid: {
						x: (tempTopPoints.right.x + -w) / 2.0,
						y: (tempTopPoints.right.y + h) / 2.0
					},
					link: d.link
				};

				tempTopPoints.left = {
					x: w,
					y: h
				};
				tempTopPoints.right = {
					x: -w,
					y: h
				};
				return obj;
			});

			// The main graph area
			var body = svg.append("g").attr("transform", "translate(" + margin.left + "," + margin.top + ")").attr("class", "gMainGraphArea");

			// Draw Bars
			var pyramid = body.append("g").attr("transform", "translate(" + (width - margin.left - margin.right) / 2 + ",0)");
			var nextY = pyramidHeight;
			var padding = 5;
			var xShiftDist = textLabelShiftDist; // y = k(x-xShiftDist) + b
			var halfTextBoxHeight = 0;

			var truncateText = function(elem) {
				var textg = d3.select(elem);
				var t = textg.text();
				var xVal = parseInt(textg.node().getAttribute("x"));
				var textMaxSpace = pyramidWidth / 2.0 + textMaxWidth + textLabelShiftDist - xVal;
				while (textg.node().getComputedTextLength() > textMaxSpace && t.length > 0) {
					t = t.slice(0, -1);
					textg.text(t + '...');
				}
			};

			var showLines = ctx.showValues || !ctx.showLegend;

			values.forEach(function(val, i) {
				var g = pyramid.append("g");

				var points = "";
				val.path.forEach(function(p) {
					points += p.x + "," + p.y + " ";
				});
				g.append("polygon").attr("points", points).attr("fill", colorScale(i)).on("mouseover", function() {
					applyMouseOverHoverFX(val, i);
				}).on("mouseout", function() {
					applyMouseOutHoverFX(val, i);
				}).style("cursor", "pointer").on("click", function() {
					applyMouseClickFX(val, i);
				});
				var x = null, y = null;
				if (val.mid.y < nextY) {
					y = val.mid.y;
					x = val.mid.x + xShiftDist;
				}
				else {
					y = nextY;
					x = -(y - b) / k + xShiftDist;
				}

				g.append("line").attr("x1", val.mid.x + padding).attr("y1", val.mid.y).attr("x2", x).attr("y2", y).style("stroke", "#323C3C").style("stroke-width", "0.5px").attr("opacity",
					showLines ? 1 : 0);

				var text = g.append("text").attr("x", x + padding).attr("y", y + 5).datum(val).text(function(d) {
					return fullText(d.value, d.label, ctx.showLegend);
				}).style(styles.label).each(function() {
					truncateText(this);
				});
				var textBox = text[0][0].getBBox();
				halfTextBoxHeight = text[0][0].getBBox().height / 2.0;
				nextY = y - halfTextBoxHeight * 2.0;
			});
			addHoverGroup(pyramid.selectAll("polygon"), 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0);
			addHoverGroup(pyramid.selectAll("line"), showLines ? 1.0 : 0, showLines ? TRANSPARENT_HEAVY : 0, 0, 1.0);
			addHoverGroup(pyramid.selectAll("text"), 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0, function onMouseOver(d, i, text) {
				d3.select(text[0][i]).style("font-weight", "bold").text(function(d) {
					return fullText(d.value, d.label, true, ctx.showLegend, true);
				});
			}, function onMouseOut(d, i, text) {
				d3.select(text[0][i]).style("font-weight", "normal").text(function(d) {
					return fullText(d.value, d.label, ctx.showLegend);
				}).each(function() {
					truncateText(this);
				});
			});
		};

		var renderLine = function(containerID, type, isArea) {
			var ctx = getDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);

			var initData = init(ctx, svg);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			var dimensions = initData.dimensions;
			var colorScale = getColorPicker(3);
			var interpolate = null;

			if (ctx.YMin)
				ctx.yAxisDomain[0] = Math.min(ctx.yAxisDomain[0], ctx.YMin);
			if (ctx.YMax)
				ctx.yAxisDomain[1] = Math.max(ctx.yAxisDomain[1], ctx.YMax);

			ctx.yAxisDomain[0] = Math.min(ctx.yAxisDomain[0], 0);
			ctx.yAxisDomain[1] = Math.max(ctx.yAxisDomain[1], 0);

			var strokeWidth = 2;
			var circleRadius = 7.5;

			var y = d3.scale.linear().domain([
				ctx.yAxisDomain[0],
				ctx.yAxisDomain[1]
			]);
			var niceTicks = getNiceLinearTicks(y, getTickCount(dimensions.chartDim.height));

			var yAxisWidth = adjustVerticalAxisWidth(svg, dimensions.yAxisDim, niceTicks); // adjust yAxisWidth
			dimensions = getDimensions(yAxisWidth, dimensions.xAxisDim.height, margin); // recalculate dimensions

			var xRangeBand = 1.0 * dimensions.chartDim.width / ctx.data.length;
			var x = d3.scale.linear().domain([
				0,
				ctx.data.length - 1
			]).range([
				xRangeBand / 2.0,
				dimensions.chartDim.width - xRangeBand / 2.0
			]);

			// Draw x-axis
			var xAxis = svg.append("g").attr('class', 'xAxis');
			var maxHeight = 0;
			var skipMultiLines = checkTooManyLabels(ctx.data.length);
			ctx.data.forEach(function(d, i) {
				var centerX = x(i);
				var labelGraph = xAxis.append("g");
				var box = {
					x: centerX - xRangeBand / 2.0,
					y: 0,
					width: xRangeBand,
					height: dimensions.xAxisDim.height
				};
				var margin = {
					top: dimensions.xAxisDim.margin.top,
					left: 2,
					right: 2,
					bottom: 0
				};
				maxHeight = Math.max(maxHeight, drawAxisLabel(labelGraph, box, margin, d.label, initData.xAxisDisplay, skipMultiLines));
			});
			maxHeight = maxHeight + dimensions.xAxisDim.margin.top + dimensions.xAxisDim.margin.bottom;
			dimensions = getDimensions(dimensions.yAxisDim.width, maxHeight, margin); // recalculate 
			xAxis.attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + (margin.top + dimensions.chartDim.height) + ")");
			// Draw y-axis
			y.range([
				dimensions.chartDim.height,
				0
			]);
			drawYAxisWithLines(svg, {
				top: margin.top,
				left: margin.left + dimensions.yAxisDim.width,
				right: margin.right
			}, y, niceTicks);

			// The main graph area
			var points = ctx.data.map(function(d, i) {
				return [
					x(i),
					y(d.value)
				];
			});

			if (isArea) {
				interpolate = d3.svg.area().x(function(d) {
					return d[0];
				}).y0(y(0)).y1(function(d) {
					return d[1];
				});
				;
			}
			else {
				interpolate = d3.svg.line();
			}

			if (type === 'kagi') {
				interpolate.interpolate('step-after');
			}
			else if (type === 'spline') {
				interpolate.interpolate('cardinal');
			}
			var body = svg.append("g").attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + margin.top + ")").attr("class", "gMainGraphArea");
			var lines = body.append("g").selectAll("path").data([
				points
			]).enter().append("g").append("path").attr("d", interpolate).attr("stroke", isArea ? "none" : colorScale(0)).attr('stroke-width', strokeWidth)
				.attr("fill", isArea ? colorScale(0) : "none");

			var circles = body.append("g").selectAll("g").data(ctx.data).enter().append("g")

			circles.append("circle").attr("cx", function(d, i) {
				return x(i);
			}).attr("cy", function(d, i) {
				return y(d.value);
			}).attr("r", circleRadius).attr("opacity", isArea ? 0.0 : 1.0).attr("fill", colorScale(0)).on("mouseover", applyMouseOverHoverFX).on("mouseout", applyMouseOutHoverFX).style("cursor",
				"pointer").on("click", applyMouseClickFX);

			circles.append("text").style(styles.label).attr("text-anchor", "middle").attr("x", function(d, i) {
				return x(i);
			}).attr("y", function(d, i) {
				var dy = y(d.value);
				if (d.value > 0) {
					return dy - 10;
				}
				else {
					return dy + 20;
				}
			}).text(function(d, i) {
				return valFormatter(d.value);
			}).attr("opacity", ctx.showValues ? 1.0 : 0.0);

			addHoverGroup(circles, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0, function(d, i, circles) {
				lines.transition().duration(DEFAULT_TRANSITION).attr("opacity", TRANSPARENT_HEAVY);
				d3.select(circles[0][i]).select("text").style("font-weight", "bold").attr("opacity", 1.0).text(valFormatter(d.value, true));
			}, function(d, i, circles) {
				lines.transition().duration(DEFAULT_TRANSITION).attr("opacity", 1.0);
				d3.select(circles[0][i]).select("text").style("font-weight", "normal").attr("opacity", ctx.showValues ? 1.0 : 0.0).text(valFormatter(d.value));
			});
			addHoverGroup(xAxis.selectAll("text"), 1.0, 1.0, 0, null, function(d, i, xLabels) {
				d3.select(xLabels[0][i]).style("font-weight", "bold");
			}, function(d, i, xLabels) {
				d3.select(xLabels[0][i]).style("font-weight", styles.xlabel['font-weight']);
			});
		};

		var renderScatter = function(containerID, isBubble) {
			var ctx = getMSScatterContext(chartDoc);
			var svg = buildSVG(ctx, containerID);

			var drawables = [
				drawShape.circle,
				drawShape.triangle,
				drawShape.rect
			];
			var showZValues = chartDoc.getAttribute('showSYValues') == '1' ? true : false;
			ctx.showValues = isBubble ? showZValues : ctx.showValues;
			var legendData = ctx.data.map(function(d, i) {
				var shape = 'circle';
				if (!isBubble) {
					if (i % drawables.length === 1) {
						shape = 'triangle';
					}
					if (i % drawables.length === 2) {
						shape = 'rect';
					}
				}
				return {
					text: d.key,
					shape: shape
				};
			})

			var initData = init(ctx, svg, legendData, isBubble);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			var chartMargin = {
				left: 25,
				right: 25
			};
			var legendDim = initData.legendDim;
			var dimensions = initData.dimensions;

			if (ctx.xAxisDomain[0] === ctx.xAxisDomain[1]) {
				ctx.xAxisDomain[0] -= 10;
				ctx.xAxisDomain[1] += 10;
			}
			if (ctx.yAxisDomain[0] === ctx.yAxisDomain[1]) {
				ctx.yAxisDomain[0] -= 10;
				ctx.yAxisDomain[1] += 10;
			}
			var xDiff = ctx.xAxisDomain[1] - ctx.xAxisDomain[0];
			var yDiff = ctx.yAxisDomain[1] - ctx.yAxisDomain[0];
			ctx.xAxisDomain[0] -= xDiff * 0.1;
			ctx.xAxisDomain[1] += xDiff * 0.1;
			ctx.yAxisDomain[0] -= yDiff * 0.1;
			ctx.yAxisDomain[1] += yDiff * 0.1;
			if (ctx.YMin)
				ctx.yAxisDomain[0] = Math.min(ctx.yAxisDomain[0], ctx.YMin);
			if (ctx.YMax)
				ctx.yAxisDomain[1] = Math.max(ctx.yAxisDomain[1], ctx.YMax);

			if (ctx.ZMin)
				ctx.zAxisDomain[0] = Math.min(ctx.zAxisDomain[0], ctx.ZMin);
			if (ctx.ZMax)
				ctx.zAxisDomain[1] = Math.max(ctx.zAxisDomain[1], ctx.ZMax);

			if (ctx.zAxisDomain[0] < 0) {
				var zminAbs = Math.abs(ctx.zAxisDomain[0]), zmaxAbs = Math.abs(ctx.zAxisDomain[1]);
				if (ctx.zAxisDomain[1] < 0) {
					ctx.zAxisDomain[1] = zminAbs;
					ctx.zAxisDomain[0] = zmaxAbs;
				}
				else {
					ctx.zAxisDomain[1] = Math.max(zminAbs, zmaxAbs);
					ctx.zAxisDomain[0] = 0;
				}
			}

			// Check if all x/y axis values are integers
			var isInt = function(v) {
				return v == Math.floor(v);
			}
			var isKeyInt = function(k, v) {
				return isInt(v[k]);
			}
			var isXInt = true, isYInt = true;
			ctx.data.forEach(function(d, i) {
				isXInt = isXInt && d.values.every(isKeyInt.bind(null, 'x'));
				isYInt = isYInt && d.values.every(isKeyInt.bind(null, 'y'));
			});

			// Increase x/y domains
			if (isXInt) {
				ctx.xAxisDomain[0] = Math.floor(ctx.xAxisDomain[0]);
				ctx.xAxisDomain[1] = Math.ceil(ctx.xAxisDomain[1]);
			}
			if (isYInt) {
				ctx.yAxisDomain[0] = Math.floor(ctx.yAxisDomain[0]);
				ctx.yAxisDomain[1] = Math.ceil(ctx.yAxisDomain[1]);
			}

			var numOfXTicks = getTickCount(dimensions.xAxisDim.width);
			var numOfYTicks = getTickCount(dimensions.yAxisDim.height);
			var yAxisScale = d3.scale.linear().domain(ctx.yAxisDomain);
			var yNiceTicks = getNiceLinearTicks(yAxisScale, numOfYTicks);
			var xAxisScale = d3.scale.linear().domain(ctx.xAxisDomain);
			var xNiceTicks = getNiceLinearTicks(xAxisScale, numOfXTicks);

			// Filter out ticks that aren't integers
			if (isXInt) {
				xNiceTicks = xNiceTicks.filter(isInt);
			}
			if (isYInt) {
				yNiceTicks = yNiceTicks.filter(isInt);
			}

			var yAxisWidth = adjustVerticalAxisWidth(svg, dimensions.yAxisDim, yNiceTicks); // adjust yAxisWidth
			dimensions = getDimensions(yAxisWidth, dimensions.xAxisDim.height, margin); // recalculate dimensions
			xAxisScale.range([
				chartMargin.left,
				dimensions.chartDim.width - chartMargin.right
			]);

			// X-AXIS
			var xAxis = svg.append("g").attr('class', 'xAxis');
			var xAxisLinesGraph = xAxis.append("g").attr("class", "lines");
			var xAxisLabelsGraph = xAxis.append("g").attr("class", "xlabels");
			var tickSpacing = xAxisScale(xNiceTicks[1]) - xAxisScale(xNiceTicks[0]);
			var maxHeight = 0;
			var skipMultiLines = checkTooManyLabels(xNiceTicks.length);
			xNiceTicks.forEach(function(tick, i) {
				var centerX = xAxisScale(tick);
				var box = {
					x: centerX - tickSpacing / 2.0,
					y: 0,
					width: tickSpacing,
					height: dimensions.xAxisDim.height
				};
				var margin = {
					top: dimensions.xAxisDim.margin.top,
					left: 2,
					right: 2,
					bottom: 0
				};
				maxHeight = Math.max(maxHeight, drawAxisLabel(xAxisLabelsGraph, box, margin, tick, initData.xAxisDisplay, skipMultiLines));
			});
			maxHeight = maxHeight + dimensions.xAxisDim.margin.top + dimensions.xAxisDim.margin.bottom;
			dimensions = getDimensions(dimensions.yAxisDim.width, maxHeight, margin); // recalculate 

			// draw vertical lines
			xNiceTicks.forEach(function(tick, i) {
				var centerX = xAxisScale(tick);
				xAxisLinesGraph.append("line").attr("x1", 0).attr("y1", 0).attr("x2", 0).attr("y2", -dimensions.chartDim.height).attr("transform", "translate(" + centerX + "," + 0 + ")").style(
					"stroke", "#DFE9E9");
			});
			xAxisLinesGraph.append("line").attr("x1", 0).attr("y1", 0).attr("x2", 0).attr("y2", -dimensions.chartDim.height).style("stroke", "#DFE9E9");
			xAxisLinesGraph.append("line").attr("x1", 0).attr("y1", 0).attr("x2", 0).attr("y2", -dimensions.chartDim.height)
				.attr("transform", "translate(" + dimensions.chartDim.width + "," + 0 + ")").style("stroke", "#DFE9E9");
			xAxis.attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + (dimensions.yAxisDim.height + margin.top) + ")");

			// Y-AXIS
			yAxisScale.range([
				dimensions.chartDim.height,
				0
			]);
			// Recalculate y axis scale for bubble charts to make sure circles within bounds
			var maxBubbleRadius, minBubbleRadius, zScale;
			if (isBubble) {
				// Z-Axis scale
				var defaultRadius = Math.min(100, dimensions.chartDim.width * 0.2);
				var maxBubbleRadius = (legendDim ? (legendDim.width - legendDim.margin.left) : defaultRadius) / 2.0;
				var minBubbleRadius = ctx.zAxisDomain[0] == ctx.zAxisDomain[1] ? maxBubbleRadius : maxBubbleRadius / 3.0;
				var zScale = d3.scale.linear().domain(ctx.zAxisDomain).range([
					minBubbleRadius,
					maxBubbleRadius
				]).nice();

				// Get new y axis domain with z circle radius values mapped to y range
				var domain = null;
				for (var i = 0; i < ctx.data.length; i++) {
					var data = ctx.data[i].values;
					var values = null;
					for (var j = 0; j < data.length; j++) {
						var current = data[j];
						var y = yAxisScale(current.y);
						var z = zScale(Math.abs(current.z));
						var minY = yAxisScale.invert(y + z);
						var maxY = yAxisScale.invert(y - z);
						if (values == null) {
							values = {
								min: minY,
								max: maxY
							};
						}
						else {
							values.min = Math.min(values.min, minY);
							values.max = Math.max(values.max, maxY);
						}
					}
					if (domain == null) {
						domain = values;
					}
					else {
						domain.min = Math.min(domain.min, values.min);
						domain.max = Math.max(domain.max, values.max);
					}
				}
				ctx.yAxisDomain[0] = Math.min(ctx.yAxisDomain[0], Math.floor(domain.min));
				ctx.yAxisDomain[1] = Math.max(ctx.yAxisDomain[1], Math.ceil(domain.max * 1.1));
				yAxisScale.domain(ctx.yAxisDomain);
				yNiceTicks = getNiceLinearTicks(yAxisScale, numOfYTicks);
			}
			drawYAxisWithLines(svg, {
				top: margin.top,
				left: margin.left + dimensions.yAxisDim.width,
				right: margin.right
			}, yAxisScale, yNiceTicks)

			// Main Graph
			var graph = svg.append("svg").attr("class", "graph").attr("height", dimensions.chartDim.height).attr("width", dimensions.chartDim.width).attr("x", margin.left + dimensions.yAxisDim.width)
				.attr("y", margin.top);
			var lines = graph.append("g").attr("class", "lines");
			var symbols = graph.append("g").attr("class", "symbols");
			var texts = graph.append("g").attr("class", "texts");

			var indicatorGraph = svg.append("g").attr("class", "indicators").attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + margin.top + ")");
			var lineFunction = d3.svg.line().x(function(d) {
				return d.x;
			}).y(function(d) {
				return d.y;
			}).interpolate("linear");

			// draw cross lines
			for (var i = 0; i < ctx.data.length; i++) {
				var dataSrc = ctx.data[i];
				var crossLine = lines.append("g").selectAll("g").data(function(d, j) {
					return dataSrc.values
				}).enter().append("g").attr("opacity", 0.0).attr("class", "corssline");
				crossLine.append("line").attr("x1", 0).attr("y1", function(d, j) {
					return yAxisScale(d.y);
				}).attr("x2", dimensions.chartDim.width).attr("y2", function(d, j) {
					return yAxisScale(d.y);
				}).style("stroke-dasharray", ("5, 5")).attr("stroke", "#323C3C").attr("stroke-width", "1px");

				crossLine.append("line").attr("x1", function(d, j) {
					return xAxisScale(d.x);
				}).attr("y1", 0).attr("x2", function(d, j) {
					return xAxisScale(d.x);
				}).attr("y2", dimensions.chartDim.height).style("stroke-dasharray", ("5, 5")).attr("stroke", "#323C3C").attr("stroke-width", "1px");
			}

			// draw indicators

			for (var i = 0; i < ctx.data.length; i++) {
				var dataValues = ctx.data[i].values;
				for (var j = 0; j < dataValues.length; j++) {
					var value = dataValues[j];
					var x = xAxisScale(value.x);
					var y = yAxisScale(value.y);
					var g = indicatorGraph.append("g").attr("class", "indicator").attr("opacity", 0);
					var yIndicator = g.append("g").attr("class", "yIndicator");
					var margin = {
						left: 5,
						right: 5,
						bottom: 2,
						top: 2
					};

					var path = yIndicator.append("path");
					var text = yIndicator.append("text").style(styles.ylabel).attr("text-anchor", "end").attr("dy", "0.4em").style("fill", "#FFFFFF").attr("pointer-events", "none").text(
						valFormatter(value.y));
					var textBox = text.node().getBBox();
					var boxWidth = textBox.width + margin.left + margin.right;
					var boxHeight = textBox.height + margin.top + margin.bottom;
					var lineData = [
						{
							x: 0,
							y: y
						},
						{
							x: -5,
							y: y + boxHeight / 2.0
						},
						{
							x: -5 - boxWidth,
							y: y + boxHeight / 2.0
						},
						{
							x: -5 - boxWidth,
							y: y - boxHeight / 2.0
						},
						{
							x: -5,
							y: y - boxHeight / 2.0
						},
						{
							x: 0,
							y: y
						}
					];
					path.attr("d", lineFunction(lineData)).attr("fill", "#323C3C");
					text.attr("transform", "translate(" + (-5 - margin.left) + "," + y + ")");

					var xIndicator = g.append("g").attr("transform", "translate(0," + dimensions.chartDim.height + ")").attr("class", "xIndicator");
					path = xIndicator.append("path");
					text = xIndicator.append("text").style(styles.ylabel).attr("text-anchor", "middle").attr("dy", "0.4em").style("fill", "#FFFFFF").attr("pointer-events", "none").text(value.x);
					textBox = text.node().getBBox();
					boxWidth = textBox.width + margin.left + margin.right;
					boxHeight = textBox.height + margin.top + margin.bottom;
					var lineData = [
						{
							x: x,
							y: 0
						},
						{
							x: x - 5,
							y: 5
						},
						{
							x: x - boxWidth / 2.0,
							y: 5
						},
						{
							x: x - boxWidth / 2.0,
							y: 5 + boxHeight
						},
						{
							x: x + boxWidth / 2.0,
							y: 5 + boxHeight
						},
						{
							x: x + boxWidth / 2.0,
							y: 5
						},
						{
							x: x + 5,
							y: 5
						},
						{
							x: x,
							y: 0
						}
					];
					path.attr("d", lineFunction(lineData)).attr("fill", "#323C3C");
					text.attr("transform", "translate(" + x + "," + (5 + boxHeight / 2.0) + ")")

				}
			}

			if (isBubble) {
				for (var i = 0; i < ctx.data.length; i++) {
					var dataSrc = ctx.data[i];
					symbols.append("g").attr("class", "dotGroup").attr("index", i).selectAll("circle").data(function(d, j) {
						return dataSrc.values
					}).enter().append("circle").attr("cx", function(d, j) {
						return xAxisScale(d.x);
					}).attr("cy", function(d, j) {
						return yAxisScale(d.y);
					}).attr("r", function(d, j) {
						return zScale(Math.abs(d.z));
					}).attr("class", "dot").attr("fill", dataSrc.color);

					texts.append("g").attr("class", "labelGroup").attr("opacity", ctx.showValues ? 1.0 : 0.0).selectAll("text").data(dataSrc.values).enter().append("text").style(styles.label2).attr(
						"pointer-events", "none").attr("text-anchor", "middle").attr("x", function(d, j) {
						return xAxisScale(d.x);
					}).attr("y", function(d, j) {
						return yAxisScale(d.y) - zScale(Math.abs(d.z)) - 2;
					}).text(function(d, j) {
						return valFormatter(d.z, false, true);
					});
				}
				// draw bubble scale
				if (chartDoc.getAttribute("showLegend") == 1) {
					var zNiceDomains = zScale.domain();
					var bubbleSize = null;
					if (zNiceDomains[0] == zNiceDomains[1]) {
						bubbleSize = [
							zNiceDomains[0]
						];
					}
					else {
						bubbleSize = [
							zNiceDomains[0],
							zNiceDomains[0] + (zNiceDomains[1] - zNiceDomains[0]) / 2,
							zNiceDomains[1]
						];
					}
					var legendDy = initData.legendArea.node().getBBox().height;
					var bubbleScale = initData.legendArea.append("g").attr("class", "bubble-scale").attr("transform", "translate(0," + (legendDy + maxBubbleRadius + 10) + ")");

					bubbleScale.append("g").selectAll("circle").data(bubbleSize).enter().append("circle").attr("transform", function(d, j) {
						return "translate(0," + (maxBubbleRadius - zScale(d)) + ")";
					}).attr("cx", (legendDim.width - legendDim.margin.left) / 2.0).attr("r", function(d, j) {
						return zScale(d);
					}).attr("fill", "none").attr("stroke", "#323c3c").attr("stroke-width", "1px");

					bubbleScale.append("g").selectAll("text").data(bubbleSize).enter().append("text").style(styles.legend).attr("dy", "1em").attr("text-anchor", "middle").attr("transform",
						function(d, j) {
							return "translate(" + maxBubbleRadius + "," + (maxBubbleRadius - 2 * zScale(d)) + ")"
						}).text(function(d, j) {
						return valFormatter(d, false, true);
					});
				}
			}
			else {
				for (var i = 0; i < ctx.data.length; i++) {
					var dataSrc = ctx.data[i];
					var dots = symbols.append("g").attr("class", "dotGroup").attr("index", i);
					var textAreas = texts.append("g").attr("class", "labelGroup").attr("opacity", ctx.showValues ? 1.0 : 0.0);
					for (var j = 0; j < dataSrc.values.length; j++) {
						var val = dataSrc.values[j];
						var x = xAxisScale(val.x);
						var y = yAxisScale(val.y);
						var symbol = drawables[i % drawables.length](dots, dataSrc.color, x, y);
						symbol.attr("class", "dot");

						textAreas.append("text").style(styles.label).attr("pointer-events", "none").attr("text-anchor", "middle").attr("x", x).attr("y", y - 12).text(valFormatter(val.y));
					}
				}
			}

			var dotGroups = graph.selectAll(".dotGroup").on("mouseover", applyMouseOverHoverFX).on("mouseout", applyMouseOutHoverFX).style("cursor", "pointer");
			var textGroups = graph.selectAll(".labelGroup");
			var lines = lines.selectAll(".corssline");
			var texts = graph.selectAll("text");
			var dots = graph.selectAll(".dot");
			dots.attr("opacity", TRANSPARENT_LIGHT);
			var dotsData = [];
			ctx.data.forEach(function(ds, i) {
				dotsData = dotsData.concat(ds.values);
			});
			var indicators = indicatorGraph.selectAll(".indicator");
			var legendItems = initData.legendArea == null ? null : initData.legendArea.selectAll(".legendItem");

			addHoverGroup(dotGroups, 1.0, 1.0, DEFAULT_TRANSITION, 1, function(d, i, dotGroups) {
				dots.attr("opacity", TRANSPARENT_HEAVY);
				d3.select(dotGroups[0][i]).selectAll(".dot").attr("opacity", 1.0);
			}, function(d, i, dotGroups) {
				dots.attr("opacity", TRANSPARENT_LIGHT);
			});
			addHoverGroup(textGroups, ctx.showValues ? 1.0 : 0.0, ctx.showValues ? TRANSPARENT_HEAVY : 0.0, DEFAULT_TRANSITION, 1, function(d, i, textGroups) {
				d3.select(textGroups[0][i]).selectAll("text").style("font-weight", "bold");
			}, function(d, i, textGroups) {
				d3.select(textGroups[0][i]).selectAll("text").style("font-weight", "normal");
			});

			dots.on("click", function(d, i) {
				d = dotsData[i];
				navigateTo(d.link);
				var groupIndex = parseInt(dots[0][i].parentNode.getAttribute("index"));
				if (scatterClickedItem && scatterClickedItem.index == i) {
					scatterClickedItem = null;
					dots.attr("opacity", TRANSPARENT_LIGHT);
					texts.attr("opacity", 1.0).style("font-weight", "normal");
					d3.select(lines[0][i]).attr("opacity", 0);
					applyMouseOverHoverFX(ctx.data[groupIndex], groupIndex, null, false);
					d3.select(indicators[0][i]).attr("opacity", 0);
					if (legendItems) {
						legendItems.style("cursor", "pointer");
					}
				}
				else {
					applyMouseOutHoverFX(ctx.data[groupIndex], groupIndex, null, false);
					if (selectedItem) {
						var tempSelectedItem = selectedItem;
						selectedItem = null;
						applyMouseOutHoverFX(tempSelectedItem.obj, tempSelectedItem.index, null, false);
					}
					if (scatterClickedItem) {
						d3.select(lines[0][scatterClickedItem.index]).attr("opacity", 0);
						d3.select(indicators[0][scatterClickedItem.index]).attr("opacity", 0);
					}
					scatterClickedItem = {
						obj: d,
						index: i
					};
					dots.attr("opacity", TRANSPARENT_HEAVY);
					textGroups.attr("opacity", 1.0);
					texts.attr("opacity", ctx.showValues ? TRANSPARENT_HEAVY : 0.0).style("font-weight", "normal");
					d3.select(dots[0][i]).attr("opacity", 1.0);
					d3.select(texts[0][i]).attr("opacity", 1.0).style("font-weight", "bold");
					d3.select(lines[0][i]).attr("opacity", 1.0);
					d3.select(indicators[0][i]).attr("opacity", 1.0);
					if (legendItems) {
						legendItems.style("cursor", "default");
					}
				}
			});
		};

		var renderRadar = function(containerID) {
			var ctx = getMSDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			var legendData = ctx.data.map(function(d, i) {
				return {
					text: d.key
				};
			});
			var initData = init(ctx, svg, legendData, false);
			if (!initData) {
				return;
			}
			var margin = initData.margin;

			var allAxis = ctx.data[0].values.map(function(d, i) {
				return d.label;
			});

			var labelTextMargin = 15;
			var labelTextMaxWidth = 0;
			var labelTextMaxHeight = 0;
			var verticalMeasureText = svg.append("text").style(styles.ylabel).text("");
			allAxis.forEach(function(d, i) {
				verticalMeasureText.text(d);
				var box = verticalMeasureText.node().getBBox();
				labelTextMaxWidth = Math.max(labelTextMaxWidth, box.width);
				labelTextMaxHeight = Math.max(labelTextMaxHeight, box.height);
			});
			verticalMeasureText.remove();
			margin.left += labelTextMaxWidth + labelTextMargin; // add 'labelTextMargin' margin between text and circle
			margin.right += labelTextMaxWidth + labelTextMargin; // add 'labelTextMargin' margin between text and circle
			margin.top += labelTextMaxHeight + labelTextMargin; // add 'labelTextMargin' margin between text and circle
			margin.bottom += labelTextMaxHeight + labelTextMargin; // add 'labelTextMargin' margin between text and circle

			var dimensions = getDimensions(0, 0, margin);
			var chartWidth = dimensions.chartDim.width;
			var chartHeight = dimensions.chartDim.height;
			var total = allAxis.length;
			var radius = Math.min(chartWidth / 2, chartHeight / 2);
			var radians = 2 * Math.PI;

			var translateCenterX = margin.left + chartWidth / 2;
			var translateCenterY = margin.top + chartHeight / 2;

			// draw axis
			var axis = svg.append("g").attr("class", "axis").selectAll(".axis").data(allAxis).enter().append("g");

			axis.append("line").attr("x1", translateCenterX).attr("y1", translateCenterY).attr("x2", function(d, i) {
				return translateCenterX - radius * Math.sin(i * radians / total);
			}).attr("y2", function(d, i) {
				return translateCenterY - radius * Math.cos(i * radians / total);
			}).attr("class", "line").style("stroke", styles.axisLineLight.color);

			var axisText = axis.append("text").attr("class", "axisText").text(function(d) {
				return d
			}).style(styles.label).attr("x", function(d, i) {
				return translateCenterX - (radius + labelTextMargin) * Math.sin(i * radians / total);
			}).attr("y", function(d, i) {
				return translateCenterY - (radius + labelTextMargin) * Math.cos(i * radians / total);
			}).attr("text-anchor", function(d, i) {
				var offset = Math.sin(i * radians / total);
				if (offset === 0) {
					return "middle";
				}
				if (offset < 0) {
					return "start";
				}
				if (offset > 0) {
					return "end";
				}
			}).attr("dy", function(d, i) {
				var offset = Math.cos(i * radians / total);
				if (offset === 0) {
					return "0.4em";
				}
				if (offset < 0) {
					return "0.9em";
				}
				if (offset > 0) {
					return "-0.1em";
				}
			});

			var axisDomain = [
				null,
				null
			];
			ctx.data.forEach(function(set, i) {
				set.values.forEach(function(v, j) {
					if (axisDomain[0] == null) {
						axisDomain[0] = axisDomain[1] = v.value;
					}
					if (axisDomain[0] > v.value) {
						axisDomain[0] = v.value;
					}
					if (axisDomain[1] < v.value) {
						axisDomain[1] = v.value;
					}
				});
			});
			if (axisDomain[0] === axisDomain[1]) {
				axisDomain[0]--;
				axisDomain[1]++;
			}
			if (ctx.YMin)
				axisDomain[0] = Math.min(axisDomain[0], ctx.YMin);
			if (ctx.YMax)
				axisDomain[1] = Math.max(axisDomain[1], ctx.YMax);
			var valScale = d3.scale.linear().domain(axisDomain).range([
				0,
				radius
			]);
			var ticks = getNiceLinearTicks(valScale, Math.min(radius / 50, 4));
			var level = ticks.length - 1;

			// draw "net"
			var net = svg.append("g").attr("class", "net");
			for (var i = 0; i < level; i++) {
				var levelFactor = radius * (level - i) / level;
				var strokeWidth = styles.axisLineLight.weight;
				var stroke = (i === 0) ? styles.axisLineDark.color : styles.axisLineLight.color;
				net.append("g").attr("class", "level").append('circle').attr('transform', 'translate(' + translateCenterX + ',' + translateCenterY + ')').attr('cx', 0).attr('cy', 0).attr('r',
					levelFactor).attr("fill", "none").attr("stroke-width", strokeWidth).attr("stroke", stroke);
			}

			// draw scale
			var scale = svg.append("g").attr("class", "scale").selectAll(".levels").data(ticks).enter().append("text").attr("x", translateCenterX).attr("y", function(d, i) {
				return translateCenterY - radius * i / (level);
			}).attr("class", "ticks").attr("text-anchor", "middle").style(styles.label).text(function(d) {
				return valFormatter(d);
			}).attr("dy", "-0.2em");

			// draw main graph
			var main = svg.append("g").attr("class", "main");

			var labelsOpacity = ctx.showValues ? 1 : 0;
			for (var index = 0; index < ctx.data.length; index++) {
				var dataSource = ctx.data[index];
				var dataValues = dataSource.values.map(function(n, i) {
					return [
						translateCenterX - valScale(n.value) * Math.sin(i * radians / total),
						translateCenterY - valScale(n.value) * Math.cos(i * radians / total)
					];
				});
				dataValues.push(dataValues[0]);
				var dataset = main.append("g").attr("class", "dataset");

				dataset.append("g").attr("class", "dots").selectAll("circle").data(dataSource.values).enter().append("circle").attr("cx", function(d, i) {
					return translateCenterX - valScale(d.value) * Math.sin(i * radians / total);
				}).attr("cy", function(d, i) {
					return translateCenterY - valScale(d.value) * Math.cos(i * radians / total);
				}).attr("r", 10).attr("fill", "black").on("click", function(d) {
					navigateTo(d.link);
				}).style("cursor", "pointer").attr("opacity", 0);

				dataset.append("g").attr("class", "graph").selectAll(".area").data([
					dataValues
				]).enter().append("polygon").style("stroke-width", 2).style("stroke", dataSource.color).attr("points", function(d) {
					var str = "";
					for (var pti = 0; pti < d.length; pti++) {
						str = str + d[pti][0] + "," + d[pti][1] + " ";
					}
					return str;
				}).style("fill", dataSource.color).style("fill-opacity", 0.1);

				dataset.append("g").attr("class", "labels").attr("opacity", labelsOpacity).selectAll(".label").data(dataSource.values).enter().append("text").style(styles.label).text(function(d) {
					return valFormatter(d.value);
				}).attr("x", function(d, i) {
					return translateCenterX - (valScale(d.value)) * Math.sin(i * radians / total);
				}).attr("y", function(d, i) {
					return translateCenterY - (valScale(d.value)) * Math.cos(i * radians / total);
				}).attr("text-anchor", function(d, i) {
					var offset = Math.sin(i * radians / total);
					if (offset === 0) {
						return "middle";
					}
					if (offset < 0) {
						return "start";
					}
					if (offset > 0) {
						return "end";
					}
				}).attr("dy", function(d, i) {
					var offset = Math.cos(i * radians / total);
					if (offset === 0) {
						return "0.4em";
					}
					if (offset < 0) {
						return "0.9em";
					}
					if (offset > 0) {
						return "-0.1em";
					}
				}).attr("pointer-events", "none");
			}

			var graphs = main.selectAll(".graph");
			var labels = main.selectAll(".labels");
			var dots = main.selectAll(".dots");

			var radarAreaClickFn = function(d, i) {
				applyMouseClickFX(d, i);
				if (selectedItem) {
					graphs.attr("pointer-events", "none");
					dots.attr("pointer-events", "none");
					d3.select(graphs[0][selectedItem.index]).attr("pointer-events", "");
					d3.select(dots[0][selectedItem.index]).attr("pointer-events", "");
				}
				else {
					graphs.attr("pointer-events", "");
					dots.attr("pointer-events", "none");
				}
			};
			// overwrite click event in legendItems
			initData.legendArea.selectAll('.legendItem').on('click', radarAreaClickFn);
			graphs.on('mouseover', applyMouseOverHoverFX).on('mouseout', applyMouseOutHoverFX).on('click', radarAreaClickFn).style("cursor", "pointer");
			addHoverGroup(graphs, 1, 0, DEFAULT_TRANSITION, 1);
			addHoverGroup(labels, labelsOpacity, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1, function(d, i, labels) {
				var text = d3.select(labels[0][i]).selectAll("text");
				text.style("font-weight", "bold").attr("opacity", 1.0);

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(ctx.data[i].values[ind].value, true));
				}
			}, function(d, i, labels) {
				var text = d3.select(labels[0][i]).selectAll("text");
				text.style("font-weight", "normal").attr("opacity", ctx.showValues ? 1.0 : 0.0);

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(ctx.data[i].values[ind].value));
				}
			});
		};

		// =============================== MSColumn2D ===============================
		// type: null, stacked, inverse, logarithmic
		var renderMSColumn2D = function(containerID, type) {
			var ctx = getMSDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			var legendData = ctx.data.map(function(d) {
				return {
					text: d.key
				};
			});
			var initData = init(ctx, svg, legendData);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			var dimensions = initData.dimensions;
			var colorPicker = getColorPicker(ctx.data.length);

			var yAxisDomain = [
				null,
				null
			];

			if (type === 'stacked') {
				yAxisDomain[0] = yAxisDomain[1] = 0;
				for (var i = 0; i < ctx.data[0].values.length; i++) {
					var minTemp = maxTemp = 0;
					for (var j = 0; j < ctx.data.length; j++) {
						var value = ctx.data[j].values[i].value;
						if (value < 0) {
							minTemp += value;
						}
						else {
							maxTemp += value;
						}
					}

					if (yAxisDomain[0] > minTemp) {
						yAxisDomain[0] = minTemp;
					}

					if (yAxisDomain[1] < maxTemp) {
						yAxisDomain[1] = maxTemp;
					}
				}
			}
			else {
				ctx.data.forEach(function(set, i) {
					set.values.forEach(function(v, j) {
						if (type === 'logarithmic') {
							v.value = isNaN(v.value) ? NaN : Math.abs(v.value);
						}

						if (yAxisDomain[0] == null) {
							yAxisDomain[0] = yAxisDomain[1] = v.value;
						}

						if (yAxisDomain[0] > v.value) {
							yAxisDomain[0] = v.value;
						}

						if (yAxisDomain[1] < v.value) {
							yAxisDomain[1] = v.value;
						}
					});
				});
			}
			if (ctx.YMin)
				yAxisDomain[0] = Math.min(yAxisDomain[0], ctx.YMin);
			if (ctx.YMax)
				yAxisDomain[1] = Math.max(yAxisDomain[1], ctx.YMax);

			if (type === 'logarithmic') {
				if (yAxisDomain[0] > 0) {
					yAxisDomain[0] = 1;
				}
				else if (yAxisDomain[1] < 0) {
					yAxisDomain[1] = 1;
				}
			}
			else {
				if (yAxisDomain[0] > 0) {
					yAxisDomain[0] = 0;
				}
				else if (yAxisDomain[1] < 0) {
					yAxisDomain[1] = 0;
				}
			}

			var yScale = d3.scale.linear().domain(yAxisDomain);
			var yNiceTicks = getNiceLinearTicks(yScale, getTickCount(dimensions.chartDim.height));

			if (type === 'logarithmic') {
				yScale = d3.scale.log().base(10).domain(yAxisDomain).nice();
				yNiceTicks = getNiceLogTicks(yScale);
			}
			var yAxisWidth = adjustVerticalAxisWidth(svg, dimensions.yAxisDim, yNiceTicks); // adjust yAxisWidth
			dimensions = getDimensions(yAxisWidth, dimensions.xAxisDim.height, margin); // recalculate dimensions

			var groupSpacings = 1.0; // one bar width per gap
			var outerSpacings = 0.5 // half bar width per side
			var numBars = ctx.data.length;
			var numCategories = ctx.data[0].values.length;
			if (type === 'stacked') {
				groupSpacings = 0.5;
				numBars = 1;
			}
			var totalBars = numBars * numCategories;
			var barWidth = dimensions.chartDim.width / (totalBars + outerSpacings * 2 + groupSpacings * (numCategories - 1));

			// draw x-axis
			var xAxis = svg.append("g").attr('class', 'xAxis');
			var xRangeBand = (numBars + groupSpacings) * barWidth;
			var maxHeight = 0;
			var skipMultiLines = checkTooManyLabels(ctx.data[0].values.length);
			ctx.data[0].values.forEach(function(d, i) {
				var centerX = ((numBars + groupSpacings) * i + numBars / 2.0) * barWidth;

				var labelGraph = xAxis.append("g");
				var box = {
					x: centerX - xRangeBand / 2.0,
					y: 0,
					width: xRangeBand,
					height: dimensions.xAxisDim.height
				};
				var margin = {
					top: dimensions.xAxisDim.margin.top,
					left: 2,
					right: 2,
					bottom: 0
				};
				maxHeight = Math.max(maxHeight, drawAxisLabel(labelGraph, box, margin, d.label, initData.xAxisDisplay, skipMultiLines));
			});
			maxHeight = maxHeight + dimensions.xAxisDim.margin.top + dimensions.xAxisDim.margin.bottom;
			dimensions = getDimensions(dimensions.yAxisDim.width, maxHeight, margin); // recalculate 
			xAxis.attr("transform", "translate(" + (dimensions.yAxisDim.width + margin.left + (outerSpacings * barWidth)) + "," + (margin.top + dimensions.chartDim.height) + ")");

			// Draw y-axis
			var yRange = [
				dimensions.chartDim.height,
				0
			];
			if (type == "inverse") {
				yRange = [
					0,
					dimensions.chartDim.height
				];
			}
			yScale.range(yRange);
			var yAxis = drawYAxisWithLines(svg, {
				top: margin.top,
				left: margin.left + dimensions.yAxisDim.width,
				right: margin.right
			}, yScale, yNiceTicks, function(d, i) {
				if (type === 'logarithmic') {
					return d == 1 ? "#323C3C" : "#DFE9E9";
				}
				return d == 0 ? "#323C3C" : "#DFE9E9";
			});

			// Draw rects
			var rects = svg.append("g").attr("class", "rects").attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width + (outerSpacings * barWidth)) + "," + margin.top + ")");
			var drawingRects = new Array();
			for (var i = 0; i < ctx.data.length; i++) {
				var rectSets = rects.append("g").attr("class", "rectSet");
				rectSets.append("g").attr("class", "rects");
				rectSets.append("g").attr("class", "labels");
				drawingRects.push(rectSets);
			}

			for (var i = 0; i < numCategories; i++) {
				var base = (type == "logarithmic") ? yScale(1) : yScale(0);
				var yTop = yBottom = base;
				for (var j = 0; j < ctx.data.length; j++) {
					var drawingRect = drawingRects[j];
					var dataSrc = ctx.data[j];
					var obj = dataSrc.values[i];
					var val = obj.value;
					if (isNaN(val)) {
						val = type == "logarithmic" ? 1 : 0;
					}
					var x = j * barWidth + i * (numBars + groupSpacings) * barWidth;
					var volume = Math.abs(base - yScale(val));
					var y = val > 0 ? yTop : yBottom;
					var dy = val > 0 ? -volume : 0;
					var textY = val >= 0 ? (yTop - volume > 10 ? yTop - volume - 10 : yTop - volume + 10) : (yBottom + volume + 10);
					if (type == "inverse") {
						dy = val > 0 ? 0 : -volume;
						textY = val > 0 ? (yBottom + volume + 15) : (yTop - volume - 5);
					}
					if (type == "stacked") {
						x = i * (numBars + groupSpacings) * barWidth;
						var measureText = svg.append("text").style(styles.label).text(valFormatter(val));
						var box = measureText.node().getBBox();
						var height = box.height * 0.3;
						measureText.remove();

						if (val == 0) {
							textY = base;
						}
						else {
							textY = val > 0 ? (yTop - volume / 2.0) : (yBottom + volume / 2.0);
						}
					}
					drawingRect.select(".rects").append("rect").attr("class", "barrects").attr("x", x).attr("y", y).attr("width", barWidth).attr("height", volume).attr("transform",
						"translate(0," + dy + ")").attr("fill", dataSrc.color).on("click", function() {
						navigateTo(this.link);
					}.bind(obj));

					drawingRect.select(".labels").append("defs").append("text").attr("class", "barlabels").attr("x", x + barWidth / 2.0).attr("y", textY).attr("dy", "0.4em").style(styles.label).attr(
						"opacity", ctx.showValues ? 1.0 : 0.0).attr("pointer-events", "none").attr("text-anchor", "middle").text(valFormatter(val));

					if (type == "stacked") {
						if (val > 0) {
							yTop -= volume;
						}
						else {
							yBottom += volume;
						}
					}
				}
			}

			//show text labels - so they appear on top of the bars
			var barLabels = rects.selectAll('.labels text');
			barLabels.attr('id', function(d, i) {
				return containerID + "_barLabel_" + i;
			})

			barLabels.each(function(d, i) {
				rects.append('use').attr('xlink:href', '#' + this.id);
			});

			// Draw main y-axis
			var yAxisMain = svg.append("g").attr('class', 'yAxis');
			yAxisMain.attr("transform", yAxis.attr("transform"));
			var yAxisLine = yAxis.select("line");
			yAxisMain.append("line").attr("x1", yAxisLine.attr("x1")).attr("x2", yAxisLine.attr("x2")).attr("y1", yAxisLine.attr("y1")).attr("y2", yAxisLine.attr("y2")).attr("transform",
				"translate(0," + yScale(type === 'logarithmic' ? 1 : 0) + ")").attr("stroke", "#323C3C");

			var rectSets = rects.selectAll(".rectSet");
			rectSets.on('mouseover', applyMouseOverHoverFX).on('mouseout', applyMouseOutHoverFX).on('click', applyMouseClickFX).style("cursor", "pointer");
			addHoverGroup(rectSets, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0, function(d, i, rectSets) {
				var text = d3.select(rectSets[0][i]).selectAll("text");
				text.style("font-weight", "bold").style("font-weight", "bold").attr("opacity", 1.0);

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(ctx.data[i].values[ind].value, true));
				}
			}, function(d, i, rectSets) {
				var text = d3.select(rectSets[0][i]).selectAll("text");
				text.style("font-weight", "normal").attr("opacity", ctx.showValues ? 1.0 : 0.0);

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(ctx.data[i].values[ind].value));
				}
			});
		};

		var renderScrollingChart = function(containerID, type) {
			var ctx = getMSDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			var legendData = ctx.data.map(function(d) {
				return {
					text: d.key
				};
			});
			var initData = init(ctx, svg, legendData);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			var heightOverview = Math.max(60, height * 0.1);
			margin.bottom += heightOverview;

			var dimensions = getDimensions(initData.dimensions.yAxisDim.width, initData.dimensions.xAxisDim.height, margin);
			var chartHeight = dimensions.chartDim.height;
			var chartWidth = dimensions.chartDim.width;
			var circleRadius = type === "line" ? 7.5 : 0; // offset to cover the circles 

			var yAxisDomain = [
				0,
				0
			];
			var data = new Array();
			for (var i = 0; i < ctx.data[0].values.length; i++) {
				var valArray = new Array();
				var label = ctx.data[0].values[i].label;
				if (type === "stacked") {
					var minTemp = maxTemp = 0;
					for (var j = 0; j < ctx.data.length; j++) {
						var value = ctx.data[j].values[i].value;
						var link = ctx.data[j].values[i].link;
						if (value < 0) {
							minTemp += value;
						}
						else {
							maxTemp += value;
						}

						valArray.push({
							color: ctx.data[j].color,
							dataSource: ctx.data[j].key,
							value: value,
							link: link,
							groupIndex: i
						});
					}
					if (yAxisDomain[0] > minTemp) {
						yAxisDomain[0] = minTemp;
					}
					if (yAxisDomain[1] < maxTemp) {
						yAxisDomain[1] = maxTemp;
					}
				}
				else {
					for (var j = 0; j < ctx.data.length; j++) {
						var value = ctx.data[j].values[i].value;
						var link = ctx.data[j].values[i].link;
						if (yAxisDomain[0] > value) {
							yAxisDomain[0] = value;
						}
						if (yAxisDomain[1] < value) {
							yAxisDomain[1] = value;
						}

						valArray.push({
							color: ctx.data[j].color,
							dataSource: ctx.data[j].key,
							value: value,
							link: link,
							groupIndex: i
						});
					}
				}
				data.push({
					index: i,
					label: label,
					valArray: valArray
				});
			}
			if (ctx.YMin)
				yAxisDomain[0] = Math.min(yAxisDomain[0], ctx.YMin);
			if (ctx.YMax)
				yAxisDomain[1] = Math.max(yAxisDomain[1], ctx.YMax);

			var y = d3.scale.linear().domain(yAxisDomain);
			var yOverview = d3.scale.linear().domain(yAxisDomain).range([
				heightOverview - circleRadius,
				circleRadius
			]);

			var yNiceTicks = getNiceLinearTicks(y, getTickCount(chartHeight));
			var yAxisWidth = adjustVerticalAxisWidth(svg, dimensions.yAxisDim, yNiceTicks); // adjust yAxisWidth
			dimensions = getDimensions(yAxisWidth, dimensions.xAxisDim.height, margin); // recalculate dimensions
			chartWidth = dimensions.chartDim.width;
			chartHeight = dimensions.chartDim.height;

			if (type === "columns" || type === "stacked") {
				var groupSpacings = 1.0;
				var outerSpacings = 0.5;
				var numGroups = data.length;
				var numBarsPerGroup = data[0].valArray.length;
				if (type === 'stacked') {
					groupSpacings = 0.5;
					numBarsPerGroup = 1;
				}
				var totalNumBars = numBarsPerGroup * numGroups;
				var barWidth = chartWidth / (totalNumBars + groupSpacings * (numGroups - 1) + outerSpacings * 2);
				var outerBand = barWidth * outerSpacings;
				var groupBand = barWidth * groupSpacings;
				var xRangeBand = barWidth * (numBarsPerGroup + groupSpacings);
				var xRange = [
					outerBand,
					chartWidth - outerBand
				];
				var xOverviewRange = [
					outerBand,
					chartWidth - outerBand
				];
				var brushRange = [
					outerBand,
					chartWidth - outerBand
				];
				var xDomain = [
					0,
					data.length - groupBand / xRangeBand
				];
			}
			else {
				var xRangeBand = chartWidth / data.length;
				var xRange = [
					xRangeBand / 2.0,
					chartWidth - xRangeBand / 2.0
				];
				var xOverviewRange = [
					xRangeBand / 2.0,
					chartWidth - xRangeBand / 2.0
				];
				var brushRange = [
					xRangeBand / 2.0 - circleRadius,
					chartWidth - xRangeBand / 2.0 + circleRadius
				];
				var xDomain = [
					0,
					data.length - 1
				];
			}

			var xScale = d3.scale.linear().domain(xDomain).range(xRange);
			var xOverviewScale = d3.scale.linear().domain(xDomain).range(xOverviewRange);
			var brushScale = d3.scale.linear().domain(xDomain).range(brushRange);

			// draw x-axis
			var xAxis = svg.append("g").attr("class", "xAxis");
			xAxis.append("g").append("line").attr("x1", 0).attr("y1", 1).attr("x2", chartWidth).attr("y2", 1).style("stroke", styles.axisLineDark.color);
			// drawXTicks(xAxis, xScale);
			var ticks = xAxis.append("g").attr("class", "ticks");
			var maxHeight = 0;
			var marginLabel = {
				top: 5,
				left: 2,
				right: 2,
				bottom: 5
			};
			var skipMultiLines = checkTooManyLabels(data.length);
			data.forEach(function(d, i) {
				var labelGraph = ticks.append("g");
				var x = xScale(i) - xRangeBand / 2.0;
				if (type === "columns" || type === "stacked") {
					x = xScale(i) - groupBand / 2.0;
				}
				var box = {
					x: x,
					y: 0,
					width: xRangeBand,
					height: dimensions.xAxisDim.height
				};
				maxHeight = Math.max(maxHeight, drawAxisLabel(labelGraph, box, marginLabel, d.label, initData.xAxisDisplay, skipMultiLines));
			});
			maxHeight = maxHeight + marginLabel.top + marginLabel.bottom;
			dimensions = getDimensions(dimensions.yAxisDim.width, maxHeight, margin); // recalculate 
			var chartHeight = dimensions.chartDim.height;
			var chartWidth = dimensions.chartDim.width;
			xAxis.attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + (chartHeight + margin.top) + ")");

			// draw y-axis
			var yRange = [
				chartHeight,
				0
			];
			y.range(yRange);
			var yAxis = drawYAxisWithLines(svg, {
				top: margin.top,
				left: margin.left + dimensions.yAxisDim.width,
				right: margin.right
			}, y, yNiceTicks);

			if (type === "area") {
				var interpolate = d3.svg.area().x(function(d) {
					return d[0];
				}).y0(y(0)).y1(function(d) {
					return d[1];
				});
				var interpolateOverview = d3.svg.area().x(function(d) {
					return d[0];
				}).y0(yOverview(0)).y1(function(d) {
					return d[1];
				});
			}
			if (type === "line") {
				var interpolate = d3.svg.line();
				var interpolateOverview = d3.svg.line();
			}

			var background, leftOpacityMask, rightOpacityMask;
			var drawSelectionBackground = function() {
				background = overview.append("rect").attr("class", "bg").attr("x", 0).attr("y", 0).attr("width", 0).attr("height", heightOverview).attr("fill", "#F4F4F4");
			}
			var drawOpacityMask = function() {
				var opacityMask = overview.append("g").attr("class", "opacityMaskGraph");
				leftOpacityMask = opacityMask.append("rect").attr("class", "leftOpacityMask");
				rightOpacityMask = opacityMask.append("rect").attr("class", "rightOpacityMask");
			}
			var setSelectionMask = function(left, right) {
				var selectionWidth;
				if (right) {
					selectionWidth = right - left;
				}
				else {
					selectionWidth = 0;
					right = chartWidth;
				}

				background.attr("x", left).attr("width", selectionWidth);
				leftOpacityMask.attr("x", 0).attr("y", 0).attr("width", left).attr("height", heightOverview).attr("fill", "white").attr("opacity", 0.5);
				rightOpacityMask.attr("x", right).attr("y", 0).attr("width", chartWidth - right).attr("height", heightOverview).attr("fill", "white").attr("opacity", 0.5);
			}
			var clearGraph = function() {
				mainGraph.remove();
				mainGraph = main.append("g").attr("class", "mainGraph").attr("transform", "translate(0," + circleRadius + ")");
			}
			var redrawLineAreaGraph = function(ctx, xScale, y, interpolate, isArea) {
				clearGraph();
				var graph = drawLineAreaGraph(mainGraph, ctx.data, xScale, y, interpolate, isArea, ctx.showValues);
				graph.textg.attr("x", function(d, i) {
					var x = parseFloat(this.getAttribute("x")), halfSpacingsWidth = xRangeBand / 2.0
					halfTextWidth = this.getBBox().width / 2.0
					if (halfSpacingsWidth < halfTextWidth) {
						if (i === 0)
							x = x + halfTextWidth - halfSpacingsWidth;
						else if (i === data.length - 1)
							x = x - halfTextWidth + halfSpacingsWidth;
					}
					return x;
				})
				if (isArea) {
					mainGraph.selectAll(".path").attr("opacity", TRANSPARENT_LIGHT);
				}

				var paths = mainGraph.selectAll(".path");
				var labels = mainGraph.selectAll(".labels");
				var dots = mainGraph.selectAll(".dot");
				var dotGroups = mainGraph.selectAll(".dots");

				// Add hover effects
				paths.on("mouseover", applyMouseOverHoverFX).on("mouseout", applyMouseOutHoverFX).on("click", applyMouseClickFX).style("cursor", "pointer");
				dotGroups.on("mouseover", applyMouseOverHoverFX).on("mouseout", applyMouseOutHoverFX).on("click", applyMouseClickFX).style("cursor", "pointer");
				dots.on("click", function(d, i) {
					navigateTo(d.link);
				});
				if (isArea) {
					addHoverGroup(paths, TRANSPARENT_LIGHT, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0);
				}
				else {
					addHoverGroup(paths, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0);
				}
				addHoverGroup(labels, ctx.showValues ? 1.0 : 0.0, ctx.showValues ? TRANSPARENT_HEAVY : 0.0, DEFAULT_TRANSITION, 1.0, function(d, i, labels) {
					d3.select(labels[0][i]).selectAll("text").style("font-weight", "bold");
				}, function(d, i, labels) {
					d3.select(labels[0][i]).selectAll("text").style("font-weight", "normal");
				});
				addHoverGroup(dotGroups, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0);
			}
			var redrawColumnsGraph = function(data, xScale, y, barWidth, type) {
				clearGraph();
				var rectSet = mainGraph.selectAll(".bar.stack").data(data).enter().append("g").attr("class", "bar stack").attr("transform", function(d, i) {
					return "translate(" + xScale(i) + ",0)";
				}).selectAll("rect").data(function(d) {
					return d.valArray;
				}).enter().append("g").attr("class", "rectSet").attr("transform", function(d, i) {
					return transColumn(d, i, y, barWidth, type);
				});

				rectSet.append("rect").attr("width", barWidth).attr("height", function(d) {
					return Math.abs(y(0) - y(d.value));
				}).attr("fill", function(d) {
					return d.color;
				}).on("click", function(d) {
					navigateTo(d.link);
				});

				rectSet.append("text").text(function(d) {
					return valFormatter(d.value);
				}).style(styles.label).attr("opacity", ctx.showValues ? 1.0 : 0).attr("text-anchor", "middle").attr("transform", function(d, i) {
					var xOffset = barWidth / 2.0;
					// when the text is the first or last one, check cutoff
					if (d.groupIndex === 0) {
						var halfTextWidth = this.getBBox().width / 2.0, spacingsWidth = ((type === "stacked" ? 0 : i) + outerSpacings) * barWidth;
						if (spacingsWidth + xOffset < halfTextWidth)
							xOffset = halfTextWidth - spacingsWidth;
					}
					else if (d.groupIndex === numGroups - 1) {
						var halfTextWidth = this.getBBox().width / 2.0, spacingsWidth = ((type === "stacked" ? 1 : numBarsPerGroup - i) + outerSpacings) * barWidth;
						if (spacingsWidth - xOffset < halfTextWidth) {
							xOffset = spacingsWidth - halfTextWidth;
						}
					}
					if (type === "columns") {
						return "translate(" + xOffset + "," + (d.value > 0 ? -5 : y(d.value) - y(0) + 15) + ")";
					}
					else {
						return "translate(" + xOffset + "," + (d.value > 0 ? (y(0) - y(d.value)) / 2.0 + 5 : (y(d.value) - y(0)) / 2.0 + 5) + ")";
					}
				});

				var numDataSource = data[0].valArray.length;
				var rectSets = mainGraph.selectAll(".rectSet");
				rectSets.on('mouseover', applyMouseOverHoverFX).on('mouseout', applyMouseOutHoverFX).on('click', applyMouseClickFX).style("cursor", "pointer");
				addHoverGroup(rectSets, 1.0, TRANSPARENT_HEAVY, 0, 1.0, function(d, i, rectSets) {
					var ds = i % numDataSource;

					rectSets.attr("opacity", function(d, i) {
						return i % numDataSource === ds ? 1.0 : TRANSPARENT_HEAVY;
					});
					rectSets.select("text").style("font-weight", "bold").attr("opacity", function(d, i) {
						return i % numDataSource === ds || ctx.showValues ? 1.0 : 0;
					});

					if (initData.legendArea) {
						initData.legendArea.selectAll(".legendItem").attr("opacity", function(d, i) {
							return i === ds ? 1.0 : TRANSPARENT_HEAVY;
						});
					}
				}, function(d, i, rectSets) {
					rectSets.attr("opacity", 1.0);
					rectSets.select("text").style("font-weight", "normal").attr("opacity", ctx.showValues ? 1.0 : 0);

					if (initData.legendArea) {
						initData.legendArea.selectAll(".legendItem").attr("opacity", 1.0);
					}
				});
			}
			var reDrawXTicks = function(g, xScale) {
				g.select(".ticks").remove();
				var ticks = g.append("svg").attr("class", "ticks").attr("width", chartWidth);
				var newXRangeBand = xRangeBand * (xOverviewScale.domain()[1] - xOverviewScale.domain()[0]) / (xScale.domain()[1] - xScale.domain()[0]);
				data.forEach(function(d, i) {
					var boxWidth = newXRangeBand, x = xScale(i) - newXRangeBand / 2.0;
					if (type === "columns" || type === "stacked")
						x = xScale(i) - groupBand / 2.0;

					if (i === 0 || i === data.length - 1)
						boxWidth = xRangeBand / 2.0 + xRangeBand / 2.0 * (xOverviewScale.domain()[1] - xOverviewScale.domain()[0]) / (xScale.domain()[1] - xScale.domain()[0]);
					if (i === 0)
						x = xScale(i) - xRangeBand / 2.0;

					var labelGraph = ticks.append("g");
					var box = {
						x: x,
						y: 0,
						width: boxWidth,
						height: dimensions.xAxisDim.height
					};
					drawAxisLabel(labelGraph, box, marginLabel, d.label, initData.xAxisDisplay, skipMultiLines);
					if (i === 0) {
						labelGraph.attr("transform", "translate(" + (xRangeBand / 2.0 - boxWidth / 2.0 + marginLabel.left) + ",0)");
					}
					else if (i === data.length - 1) {
						labelGraph.attr("transform", "translate(" + (boxWidth / 2.0 - xRangeBand / 2.0) + ",0)");
					}
				});
			};
			var transColumn = function(d, i, y, barWidth, type) {
				var transX = transY = 0;
				if (type === "columns") {
					transX = i * barWidth;
					transY = d.value < 0 ? y(0) : y(d.value);
				}
				else {
					if (i === 0) {
						yTop = yBottom = base = y(0);
					}
					if (d.value > 0) {
						transY = yTop + y(d.value) - y(0);
						yTop = transY;
					}
					else {
						transY = yBottom;
						yBottom = transY + y(d.value) - y(0);
					}
				}
				return "translate(" + transX + "," + transY + ")";
			};

			var overview = svg.append("g").attr("class", "overview").attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + (height - margin.bottom) + ")");
			var main = svg.append("svg").attr("class", "main").attr("x", margin.left + dimensions.yAxisDim.width).attr("y", margin.top - circleRadius);

			// draw main graph
			var mainGraph = main.append("g").attr("class", "mainGraph");
			if (type === "columns" || type === "stacked") {
				redrawColumnsGraph(data, xScale, y, barWidth, type);

				drawSelectionBackground();

				var overviewGraph = overview.append("g").attr("class", "overviewGraph");
				overviewGraph.selectAll(".bars").data(data).enter().append("g").attr("transform", function(d, i) {
					return "translate(" + xOverviewScale(i) + ",0)";
				}).selectAll("rect").data(function(d) {
					return d.valArray;
				}).enter().append("rect").attr("width", barWidth).attr("height", function(d) {
					return Math.abs(yOverview(0) - yOverview(d.value));
				}).attr("fill", function(d) {
					return d.color;
				}).attr("transform", function(d, i) {
					return transColumn(d, i, yOverview, barWidth, type);
				});

				drawOpacityMask();
			}
			else if (type === "area" || type === "line") {
				var isArea = type === "area";
				redrawLineAreaGraph(ctx, xScale, y, interpolate, isArea);

				drawSelectionBackground();
				var overviewGraph = overview.append("g").attr("class", "overviewGraph");
				drawLineAreaGraph(overviewGraph, ctx.data, xOverviewScale, yOverview, interpolateOverview, isArea, false);
				if (isArea) {
					overviewGraph.selectAll(".path").attr("opacity", TRANSPARENT_LIGHT);
				}
				drawOpacityMask();
			}

			// add width and height attributes for the inner svg
			var mainBox = mainGraph.node().getBBox();
			main.attr("width", mainBox.width + mainBox.x).attr("height", mainBox.height + mainBox.y + circleRadius);

			var brushed = function() {
				// update the main chart's x axis data range
				xScale.domain(brush.empty() ? xOverviewScale.domain() : brush.extent());

				// update masks
				if (brush.empty()) {
					setSelectionMask(0);
				}
				else {
					setSelectionMask(brushScale(brush.extent()[0]), brushScale(brush.extent()[1]));
				}

				// Clear old hover objects and keep legend group only
				hoverObjs = initData.legendArea ? [
					hoverObjs[0]
				] : [];
				// Clear selection and click effects
				selectedItem = null;
				applyMouseOutHoverFX(null, 0, null, false);

				// redraw the the main graph
				if (type === "columns" || type === "stacked") {
					var newBarWidth = barWidth * (xOverviewScale.domain()[1] - xOverviewScale.domain()[0]) / (xScale.domain()[1] - xScale.domain()[0]);
					redrawColumnsGraph(data, xScale, y, newBarWidth, type);
				}
				else if (type === "area") {
					redrawLineAreaGraph(ctx, xScale, y, interpolate, true);
				}
				else if (type === "line") {
					redrawLineAreaGraph(ctx, xScale, y, interpolate, false);
				}

				// redraw the x axis of the main chart
				reDrawXTicks(xAxis, xScale);
			};

			var brushend = function() {
				var extent = brush.extent();
				var diff = extent[1] - extent[0];

				if (diff < 1 && diff !== 0) {
					extent[1] = Math.min(extent[0] + 1, xOverviewScale.domain()[1]);
					extent[0] = extent[1] - 1;
				}

				brush.extent(extent)(d3.select(this));
				brushed();
			};
			var brush = d3.svg.brush().x(brushScale).on("brush", brushed);
			// brush.on("brushend", brushend);
			overview.append("g").attr("class", "x brush").call(brush).selectAll("rect").attr("height", heightOverview);
			overview.selectAll(".extent").attr("visibility", "hidden");
		};

		var renderMSLine = function(containerID, type, isArea) {
			var ctx = getMSDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);

			var legendData = ctx.data.map(function(d) {
				return {
					text: d.key
				};
			});
			var initData = init(ctx, svg, legendData);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			var dimensions = initData.dimensions;

			var colorPicker = getColorPicker(ctx.data.length);

			var strokeWidth = 2;
			var circleRadius = 7.5;

			var minVal = null;
			var maxVal = null;
			ctx.data.forEach(function(d, i) {
				d.values.forEach(function(obj, j) {
					if (type === 'logarithmic') {
						obj.value = isNaN(obj.value) ? NaN : Math.abs(obj.value);
					}
					if (minVal == null) {
						minVal = obj.value;
						maxVal = obj.value;
					}
					if (obj.value < minVal) {
						minVal = obj.value;
					}
					if (obj.value > maxVal) {
						maxVal = obj.value;
					}
				});
			});
			if (ctx.YMin)
				minVal = Math.min(minVal, ctx.YMin);
			if (ctx.YMax)
				maxVal = Math.max(maxVal, ctx.YMax);

			if (isArea) {
				if (minVal > 0) {
					minVal = 0;
				}
				else if (maxVal < 0) {
					maxVal = 0;
				}
			}
			else {
				if (minVal === maxVal) {
					minVal--;
					maxVal++;
				}
			}
			var yDomain = [
				minVal,
				maxVal
			];

			var y = d3.scale.linear().domain(yDomain);
			var niceTicks = getNiceLinearTicks(y, getTickCount(dimensions.chartDim.height));
			if (type === 'logarithmic') {
				y = d3.scale.log().base(10).domain([
					minVal,
					maxVal
				]).nice();
				niceTicks = getNiceLogTicks(y);
			}

			var yAxisWidth = adjustVerticalAxisWidth(svg, dimensions.yAxisDim, niceTicks); // adjust yAxisWidth
			dimensions = getDimensions(yAxisWidth, dimensions.xAxisDim.height, margin); // recalculate dimensions

			var xRangeBand = 1.0 * dimensions.chartDim.width / ctx.data[0].values.length;
			var x = d3.scale.linear().domain([
				0,
				ctx.data[0].values.length - 1
			]).range([
				xRangeBand / 2.0,
				dimensions.chartDim.width - xRangeBand / 2.0
			]);

			// Draw x-axis
			var xAxis = svg.append("g").attr('class', 'xAxis');
			var maxHeight = 0;
			var skipMultiLines = checkTooManyLabels(ctx.data[0].values.length);
			ctx.data[0].values.forEach(function(d, i) {
				var centerX = x(i);
				var box = {
					x: centerX - xRangeBand / 2.0,
					y: 0,
					width: xRangeBand,
					height: dimensions.xAxisDim.height
				};
				var margin = {
					top: dimensions.xAxisDim.margin.top,
					left: 2,
					right: 2,
					bottom: 0
				};
				maxHeight = Math.max(maxHeight, drawAxisLabel(xAxis, box, margin, d.label, initData.xAxisDisplay, skipMultiLines));
			});
			maxHeight = maxHeight + dimensions.xAxisDim.margin.top + dimensions.xAxisDim.margin.bottom;
			dimensions = getDimensions(dimensions.yAxisDim.width, maxHeight, margin); // recalculate 
			xAxis.attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + (margin.top + dimensions.chartDim.height) + ")");

			// Draw y-axis
			var yRange = [
				dimensions.chartDim.height,
				0
			];
			if (type === 'inverse') {
				yRange = [
					0,
					dimensions.chartDim.height
				];
			}
			y.range(yRange);
			drawYAxisWithLines(svg, {
				top: margin.top,
				left: margin.left + dimensions.yAxisDim.width,
				right: margin.right
			}, y, niceTicks);

			// The main graph area
			var interpolate = null;
			if (type === 'line' || type === 'spline' || type === 'inverse') {
				if (isArea) {
					if (type === 'inverse' && minVal >= 0) {
						interpolate = d3.svg.area().x(function(d) {
							return d[0];
						}).y0(y(niceTicks[niceTicks.length - 1])).y1(function(d) {
							return d[1];
						});
					}
					else {
						interpolate = d3.svg.area().x(function(d) {
							return d[0];
						}).y0(y(0)).y1(function(d) {
							return d[1];
						});
					}
				}
				else {
					interpolate = d3.svg.line();
				}

				if (type === 'spline') {
					interpolate.interpolate('cardinal');
				}
			}
			else if (type === 'logarithmic') {
				interpolate = d3.svg.line();
			}

			var body = svg.append("g").attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + margin.top + ")").attr("class", "gMainGraphArea");
			drawLineAreaGraph(body, ctx.data, x, y, interpolate, isArea, ctx.showValues, strokeWidth, circleRadius);

			var paths = body.selectAll(".path");
			var labels = body.selectAll(".labels");
			var dots = body.selectAll(".dot");
			var dotGroups = body.selectAll(".dots");

			if (isArea) {
				paths.attr("opacity", TRANSPARENT_LIGHT);
			}

			// Add hover effects
			paths.on("mouseover", applyMouseOverHoverFX).on("mouseout", applyMouseOutHoverFX).on("click", applyMouseClickFX).style("cursor", "pointer");
			dotGroups.on("mouseover", applyMouseOverHoverFX).on("mouseout", applyMouseOutHoverFX).on("click", applyMouseClickFX).style("cursor", "pointer");
			dots.on("click", function(d, i) {
				navigateTo(d.link);
			});
			if (isArea) {
				addHoverGroup(paths, TRANSPARENT_LIGHT, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0);
			}
			else {
				addHoverGroup(paths, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0);
			}
			addHoverGroup(labels, ctx.showValues ? 1.0 : 0.0, ctx.showValues ? TRANSPARENT_HEAVY : 0.0, DEFAULT_TRANSITION, 1.0, function(d, i, labels) {
				var text = d3.select(labels[0][i]).selectAll("text");
				text.style("font-weight", "bold");

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(ctx.data[i].values[ind].value, true));
				}
			}, function(d, i, labels) {
				var text = d3.select(labels[0][i]).selectAll("text");
				text.style("font-weight", "normal");

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(ctx.data[i].values[ind].value));
				}
			});
			addHoverGroup(dotGroups, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1.0);
		};

		var renderMSCombi2D = function(containerID, isBarStacked) {
			var ctx = getMSDrawingContext(chartDoc);
			ctx.hasSecondaryVerticalAxis = true;
			var svg = buildSVG(ctx, containerID);
			var legendData = ctx.data.map(function(d) {
				var shape = 'rect';
				if (d.type === 'area') {
					shape = 'triangle';
				}
				if (d.type === 'line') {
					shape = 'line';
				}
				return {
					text: d.key,
					shape: shape
				};
			})
			var initData = init(ctx, svg, legendData);
			if (!initData) {
				return;
			}
			var margin = initData.margin;
			var dimensions = initData.dimensions;

			var hasY2Axis = false;
			var minVal1 = 0;
			var maxVal1 = 0;
			var minVal2 = null;
			var maxVal2 = null;

			for (var i = 0; i < ctx.data[0].values.length; i++) {
				var minTemp = maxTemp = 0;
				for (var j = 0; j < ctx.data.length; j++) {
					var value = ctx.data[j].values[i].value;
					if (ctx.data[j].yAxis === 1) {
						if (isBarStacked) {
							if (value < 0) {
								minTemp += value;
							}
							else {
								maxTemp += value;
							}
						}
						else {
							if (value < minVal1) {
								minVal1 = value;
							}
							if (value > maxVal1) {
								maxVal1 = value;
							}
						}
					}
					else {
						hasY2Axis = true;
						if (minVal2 == null) {
							minVal2 = value;
							maxVal2 = value;
						}
						if (value < minVal2) {
							minVal2 = value;
						}
						if (value > maxVal2) {
							maxVal2 = value;
						}
					}
				}
				minVal1 = Math.min(minVal1, minTemp);
				maxVal1 = Math.max(maxVal1, maxTemp);
			}

			if (ctx.YMin)
				minVal1 = Math.min(minVal1, ctx.YMin);
			if (ctx.YMax)
				maxVal1 = Math.max(maxVal1, ctx.YMax);
			if (ctx.ZMin)
				minVal2 = Math.min(minVal2, ctx.ZMin);
			if (ctx.ZMax)
				maxVal2 = Math.max(maxVal2, ctx.ZMax);

			// D3 doesn't allow [0, 0] domain
			if (minVal1 === 0 && maxVal1 === 0) {
				maxVal1 = 1;
			}

			var y1Domain = [
				minVal1,
				maxVal1
			];

			if (minVal2 === maxVal2) {
				var diff = Math.max(10, Math.floor(minVal2 * 0.1));
				minVal2 -= diff;
				maxVal2 += diff;
			}

			var y2Domain = [
				minVal2,
				maxVal2
			];

			var isSameScale = false;
			if (y1Domain[0] === y2Domain[0] && y1Domain[1] === y2Domain[1])
				isSameScale = true;

			var colorScale = getColorPicker(ctx.data.length);
			var strokeWidth = 2;
			var circleRadius = 7.5;
			var chartSideMargin = 0.5;

			var y1Scale = d3.scale.linear().domain(y1Domain);
			var niceTicks1 = getNiceLinearTicks(y1Scale, getTickCount(dimensions.chartDim.height));
			var y1AxisWidth = adjustVerticalAxisWidth(svg, dimensions.yAxisDim, niceTicks1); // adjust y1AxisWidth
			var y2AxisWidth = 0;
			var y2Scale = d3.scale.linear().domain(y2Domain);
			var niceTicks2 = getNiceLinearTicks(y2Scale, getTickCount(dimensions.chartDim.height));
			if (hasY2Axis) {
				y2AxisWidth = adjustVerticalAxisWidth(svg, dimensions.y2AxisDim, niceTicks2, false, true); // adjust y2AxisWidth
			}
			dimensions = getFullDimensions(y1AxisWidth, y2AxisWidth, dimensions.xAxisDim.height, margin); // recalculate dimensions

			// draw x-axis
			var x = d3.scale.linear().domain([
				0 - chartSideMargin,
				ctx.data[0].values.length - 1 + chartSideMargin
			]).range([
				0,
				dimensions.chartDim.width
			]);

			var xAxis = svg.append("g").attr("class", "xAxis");
			var xRangeBand = dimensions.chartDim.width / ctx.data[0].values.length;
			var maxHeight = 0;
			var skipMultiLines = checkTooManyLabels(ctx.data[0].values.length);
			ctx.data[0].values.forEach(function(d, i) {
				var centerX = x(i);
				var box = {
					x: centerX - xRangeBand / 2.0,
					y: 0,
					width: xRangeBand,
					height: dimensions.xAxisDim.height
				};
				var margin = {
					top: dimensions.xAxisDim.margin.top,
					left: 2,
					right: 2,
					bottom: 0
				};
				maxHeight = Math.max(maxHeight, drawAxisLabel(xAxis, box, margin, d.label, initData.xAxisDisplay, skipMultiLines));
			});
			maxHeight = maxHeight + dimensions.xAxisDim.margin.top + dimensions.xAxisDim.margin.bottom;
			dimensions = getFullDimensions(dimensions.yAxisDim.width, dimensions.y2AxisDim.width, maxHeight, margin); // recalculate 
			xAxis.attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + (margin.top + dimensions.chartDim.height) + ")");

			// draw y-axes
			var y1Range = y2Range = [
				dimensions.chartDim.height,
				0
			];

			// Draw y2-axis if necessary
			if (hasY2Axis) {
				y2Scale.range(y2Range);
				var y2Axis = svg.append("g").attr("class", "y2Axis").attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width + dimensions.chartDim.width) + "," + margin.top + ")");
				var ticks = y2Axis.append("g").selectAll("text").data(niceTicks2).enter().append("g");

				ticks.append("text").style(styles.sYlabel).attr("dy", "0.4em").attr("text-anchor", "start").attr("transform", function(d, i) {
					return "translate(" + dimensions.y2AxisDim.margin.left + "," + y2Scale(d) + ")";
				}).text(function(d, i) {
					return valFormatter(d, false, true);
				});
			}

			// Draw y1-axis
			y1Scale.range(y1Range);
			var yAxis = drawYAxisWithLines(svg, {
				left: margin.left + dimensions.yAxisDim.width,
				top: margin.top,
				right: margin.right + dimensions.y2AxisDim.width,
			}, y1Scale, niceTicks1);

			// center aline y2-axis title if necessary
			if (hasY2Axis) {
				var sYAxisTitle = svg.select(".sYTitle");
				if (!sYAxisTitle.empty()) {
					var box = yAxis.node().getBBox();
					var transform = sYAxisTitle.attr("transform") || "";
					sYAxisTitle.attr("transform", transform + "translate(" + (margin.top + box.height / 2.0 + box.y) + ",0)");
				}
			}

			var lineInterpolate = d3.svg.line();
			var areaInterpolate = d3.svg.area().x(function(d) {
				return d[0];
			}).y0(y1Scale(0)).y1(function(d) {
				return d[1];
			});

			var lineGraphData = [];
			var areaGraphData = [];
			var columnGraphData = [];

			ctx.data.forEach(function(data, i) {
				if (data.type === "line") {
					lineGraphData.push(data);
				}
				else if (data.type === "area") {
					areaGraphData.push(data);
				}
				else {
					columnGraphData.push(data);
				}
			});

			// The main graph area
			var body = svg.append("g").attr("class", "gMainGraphArea").attr("transform", "translate(" + (margin.left + dimensions.yAxisDim.width) + "," + margin.top + ")");
			var areaGraph = body.append("g").attr("class", "areaGraph");
			var columnGraph = body.append("g").attr("class", "columnGraph");
			var lineGraph = body.append("g").attr("class", "lineGraph");

			if (areaGraphData.length) {
				drawLineAreaGraph(areaGraph, areaGraphData, x, y1Scale, areaInterpolate, true, ctx.showValues);
			}
			if (columnGraphData.length) {
				drawColumnGraph(columnGraph, columnGraphData, isBarStacked ? "stacked" : null, y1Scale, dimensions.chartDim.width);
				columnGraph.selectAll('.labels').data(columnGraphData);
			}
			if (lineGraphData.length) {
				drawLineAreaGraph(lineGraph, lineGraphData, x, hasY2Axis ? y2Scale : y1Scale, lineInterpolate, false, hasY2Axis ? ctx.showSYValues : ctx.showValues, null, null, hasY2Axis ? true
					: false);
			}

			var graphGroup = [];
			var labelGroup = [];

			ctx.data.map(function(d, i) {
				var graph = columnGraph;
				if (d.type === 'area') {
					graph = areaGraph;
				}
				if (d.type === 'line') {
					graph = lineGraph;
				}
				graphGroup.push(graph.select('.ds' + d.index + ' .graph').node());
				labelGroup.push(graph.select('.ds' + d.index + ' .labels').node());
			});

			graphGroup = d3.selectAll(graphGroup).attr("opacity", TRANSPARENT_LIGHT);
			labelGroup = d3.selectAll(labelGroup);

			// TODO: DO NOT REMOVE, WE MAY WANT THIS BACK
			//hideDuplicatedPoints(labelGroup[0], 0, isSameScale);

			// Add hover effects
			graphGroup.on("mouseover", applyMouseOverHoverFX).on("mouseout", applyMouseOutHoverFX).on("click", applyMouseClickFX).style("cursor", "pointer");
			labelGroup.on("mouseover", applyMouseOverHoverFX).on("mouseout", applyMouseOutHoverFX).on("click", applyMouseClickFX).style("cursor", "pointer");

			areaGraph.selectAll("circle").on("click", function(d, i) {
				navigateTo(d.link);
			});
			columnGraph.selectAll("rect").on("click", function(d, i) {
				navigateTo(d.link);
			});
			lineGraph.selectAll("circle").on("click", function(d, i) {
				navigateTo(d.link);
			});
			addHoverGroup(graphGroup, TRANSPARENT_LIGHT, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1);

			addHoverGroup(labelGroup, ctx.showValues ? 1.0 : 0.0, ctx.showValues ? TRANSPARENT_HEAVY : 0.0, DEFAULT_TRANSITION, 1, function(d, i, labelGroup) {
				// labels.attr('opacity', TRANSPARENT_HEAVY);

				var text = d3.select(labelGroup[0][i]).selectAll('text').style('font-weight', 'bold');

				var isSV = false;
				if (d && hasY2Axis) {
					isSV = d.type === "line" || d.shape === "line";
				}

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(ctx.data[i].values[ind].value, true, isSV));
				}

				// TODO: DO NOT REMOVE, WE MAY WANT THIS BACK
				//hideDuplicatedPoints(labelGroup[0], i, isSameScale);
			}, function(d, i, labelGroup) {
				var text = d3.select(labelGroup[0][i]).selectAll('text').style('font-weight', 'normal');

				var isSV = false;
				if (d && hasY2Axis) {
					isSV = d.type === "line" || d.shape === "line";
				}

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(ctx.data[i].values[ind].value, false, isSV));
				}

				labelGroup.attr('opacity', function(d, i) {
					return ctx.data[i].showValues ? 1.0 : 0.0;
				});

				// TODO: DO NOT REMOVE, WE MAY WANT THIS BACK
				//hideDuplicatedPoints(labelGroup[0], 0, isSameScale);
			});
		};

		var drawColumnGraph = function(body, ctxData, type, yScale, chartWidth, showValues, groupSpacings, outerSpacings) {
			groupSpacings = groupSpacings ? groupSpacings : type === 'stacked' ? 0.5 : 1.0;
			outerSpacings = outerSpacings ? outerSpacings : 0.5;
			var numBars = type === 'stacked' ? 1 : ctxData.length;
			var numCategories = ctxData[0].values.length;
			var totalBars = numBars * numCategories;
			var barWidth = chartWidth / (totalBars + outerSpacings * 2 + groupSpacings * (numCategories - 1));

			for (var i = 0; i < ctxData.length; i++) {
				var rectSets = body.append("g").attr("class", "ds" + ctxData[i].index);
				rectSets.append("g").attr("class", "graph");
				rectSets.append("g").attr("class", "labels").attr("opacity", ctxData[i].showValues || showValues ? 1.0 : 0.0);
			}

			for (var i = 0; i < numCategories; i++) {
				var base = (type === "logarithmic") ? yScale(1) : yScale(0);
				var yTop = yBottom = base;
				for (var j = 0; j < ctxData.length; j++) {
					var dataSrc = ctxData[j];
					var val = dataSrc.values[i].value;
					if (isNaN(val)) {
						continue;
					}
					var x = (type === "stacked") ? (i * (numBars + groupSpacings) * barWidth) : (j * barWidth + i * (numBars + groupSpacings) * barWidth);
					x += outerSpacings * barWidth;
					var volume = Math.abs(base - yScale(val));
					var rectSet = body.select('.ds' + dataSrc.index);
					rectSet.select(".graph").append("rect").attr("class", "barrects").attr("x", x).attr("y", val > 0 ? yTop : yBottom).attr("width", barWidth).attr("height", volume).attr("transform",
						"translate(0," + (val > 0 ? -volume : 0) + ")").attr("fill", dataSrc.color).datum(dataSrc.values[i]);

					var offset = type === "stacked" ? -15 : 10;
					var textY = val > 0 ? (yTop - volume) - offset : (yBottom + volume) + offset;
					if (textY < 0) {
						textY = (yTop - volume) + offset;
					}
					rectSet.select(".labels").append("text").attr("class", "barlabels").attr("x", x + barWidth / 2.0).attr("y", textY).style(styles.label).attr("pointer-events", "none").attr("dy",
						"0.4em").attr("text-anchor", "middle").text(valFormatter(val)).datum(dataSrc.values[i]);

					if (type === "stacked") {
						if (val > 0) {
							yTop -= volume;
						}
						else {
							yBottom += volume;
						}
					}
				}
			}
		};

		var drawLineAreaGraph = function(body, ctxData, x, y, interpolate, isArea, showValues, strokeWidth, circleRadius, isSecondaryValue) {
			strokeWidth = strokeWidth ? strokeWidth : 2;
			circleRadius = circleRadius ? circleRadius : 7.5;
			var isSV = isSecondaryValue;
			var num = 0;
			var colorPicker = ctxData.map(function(data, i) {
				return data.color;
			});
			var lineSets = body.selectAll(".datasets").data(ctxData).enter().append("g").attr("class", function(d, i) {
				return "ds" + d.index;
			});

			var lines = lineSets.append("g").attr("class", "graph");

			var paths = lines.append("g").attr("class", "path").selectAll('path').data(function(d, i) {
				var result = new Array();
				var tempArray = new Array();
				d.values.forEach(function(data, i) {
					var v = y(data.value);
					if (isNaN(v)) {
						if (tempArray.length > 0) {
							result.push(tempArray);
							tempArray = [];
						}
					}
					else {
						tempArray.push([
							x(i),
							v
						]);
					}
				});
				if (tempArray.length > 0) {
					result.push(tempArray);
				}
				return result;
			}).enter().append("path").attr("d", interpolate).attr("stroke", function(d, i) {
				var color = colorPicker[num];
				num++;
				return color;
			});

			var m = 0;
			var circles = lines.append("g").attr("class", "dots").selectAll('circle').data(function(d, i) {
				var color = colorPicker[m];
				m++;
				return d.values.map(function(data, i) {
					data.color = color;
					return data;
				});
			}).enter().append("circle").attr('class', 'dot').attr('cx', function(d, i) {
				return x(i);
			}).attr('cy', function(d, i) {
				return y(d.value);
			}).attr('r', function(d, i) {
				if (isNaN(d.value))
					return 0;
				return circleRadius;
			}).attr('fill', function(d, i) {
				return d.color;
			});

			if (isArea) {
				var n = 0;
				paths.attr('stroke-width', 0).attr("fill", function(d, i) {
					var color = colorPicker[n];
					n++;
					return color;
				});
				circles.attr("opacity", 0.0);
			}
			else {
				paths.attr('stroke-width', strokeWidth).attr("fill", "none");
			}

			// draw labels
			var text = lineSets.append("g").attr("class", "labels").attr("opacity", showValues ? 1.0 : 0).selectAll("text").data(function(d, i) {
				return d.values;
			}).enter().append("text").style(isSV ? styles.label2 : styles.label).attr("text-anchor", "middle").text(function(d, i) {
				return valFormatter(d.value, null, isSV ? true : false);
			}).attr("x", function(d, i) {
				return x(i);
			}).attr("y", function(d, i) {
				var offset = isArea ? 10 : 15;
				var dy = (d.value > 0 ? -offset : offset);
				if (y(d.value) + dy < 0) {
					dy = -dy;
				}
				return y(d.value) + dy;
			}).attr("dy", "0.4em").attr("pointer-events", "none");

			return {
				lineg: lines,
				textg: text
			};
		};

		var renderMSArea2D = function(containerID) {
			var ctx = getMSDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			var data = ctx.data;

			// Constants
			var key = 'key';
			var values = 'values';
			var xCol = 'label';
			var yCol = 'value';
			var interpolate = 'linear';
			var offset = 'zero';

			// Draw chart title, axis titles, legend, and calculate spacing
			var initData = init(ctx, svg, ctx.data.map(function(d) {
				return {
					text: d[key]
				};
			}));
			if (!initData) {
				return;
			}

			// Spacing
			var margin = initData.margin;
			var dim = initData.dimensions;
			var innerWidth = dim.chartDim.width;
			var innerHeight = dim.chartDim.height;

			// Stacked area
			var stack = d3.layout.stack().offset(offset).values(function(d) {
				return d[values];
			}).x(function(v) {
				return v[xCol];
			}).y(function(v) {
				return v[yCol];
			})(data);

			// y scale
			var yMin = d3.min(data.map(function(d) {
				return d3.min(d[values], function(v) {
					return v.y0 + v.y;
				});
			}));
			if (ctx.YMin)
				yMin = Math.min(yMin, ctx.YMin);
			yMin = yMin >= 0 ? 0 : yMin;
			var yMax = d3.max(data.map(function(d) {
				return d3.max(d[values], function(v) {
					return v.y0 + v.y;
				});
			}));
			if (ctx.YMax)
				yMax = Math.max(yMax, ctx.YMax);
			yMax = yMax <= 0 ? 0 : yMax;
			var yScale = d3.scale.linear().domain([
				yMin,
				yMax
			]);

			// Recalculate dimensions based on y axis width
			var yTicks = getNiceLinearTicks(yScale, getTickCount(dim.chartDim.height));
			var yAxisWidth = adjustVerticalAxisWidth(svg, dim.yAxisDim, yTicks);
			dim = getDimensions(yAxisWidth, dim.xAxisDim.height, margin);
			innerWidth = dim.chartDim.width;
			innerHeight = dim.chartDim.height;

			// x Scale
			var xScale = d3.scale.ordinal().rangeRoundBands([
				0,
				innerWidth
			], 0, 1).domain(d3.merge(data.map(function(d) {
				return d[values].map(function(v) {
					return v[xCol] += '';
				});
			})));
			xScale.rangeRoundBands([
				0,
				innerWidth + xScale.rangeBand()
			], 0, 0.5);

			// Draw x axis
			var xAxisHeight = dim.xAxisDim.height;
			var xAxisTopMargin = dim.xAxisDim.margin.top;
			var xAxisOrientation = initData.xAxisDisplay;
			var xAxis = svg.append('g').attr('class', 'xAxis');
			xAxisHeight = drawXAxis(xScale, xAxis, xAxisHeight, xAxisTopMargin, xAxisOrientation) + dim.xAxisDim.margin.top + dim.xAxisDim.margin.bottom;

			// Recalculate dimensions based on x axis height
			dim = getDimensions(dim.yAxisDim.width, xAxisHeight, margin);
			innerWidth = dim.chartDim.width;
			innerHeight = dim.chartDim.height;

			// Translate x axis
			xAxis.attr('transform', 'translate(' + (margin.left + dim.yAxisDim.width) + ',' + (innerHeight + margin.top) + ')');

			// Draw y axis
			yScale.range([
				innerHeight,
				0
			]);
			drawYAxisWithLines(svg, {
				top: margin.top,
				left: margin.left + dim.yAxisDim.width,
				right: margin.right
			}, yScale, yTicks);

			// Draw chart
			var chart = svg.append('g').attr('class', 'gMainGraphArea').attr('transform', 'translate(' + (margin.left + dim.yAxisDim.width) + ',' + margin.top + ')');
			var layer = chart.append('g').selectAll('.layer').data(stack).enter().append('g').attr('class', 'layer');
			var colorScale = getColorPicker(data.length);
			var circleRadius = 7.5;
			var path = layer.append('path').attr('d', function(d) {
				return d3.svg.area().interpolate(interpolate).x(function(v) {
					return xScale(v[xCol]);
				}).y0(function(v) {
					return yScale(v.y0);
				}).y1(function(v) {
					return yScale(v.y0 + v.y);
				})(d[values]);
			}).attr('fill', function(d, i) {
				return colorScale(i);
			});

			chart.append('g').selectAll("g").data(stack).enter().append('g').attr('class', 'labels').selectAll("text").data(function(d, i) {
				return d.values;
			}).enter().append("text").style(styles.label).attr("text-anchor", "middle").attr("dy", function(d, i) {
				return (d.y0 + d.y) > 0 ? "0.0em" : "1.0em";
			}).attr("x", function(d, i) {
				return xScale(d[xCol]);
			}).attr("y", function(d, i) {
				return yScale(d.y0 + d.y);
			}).text(function(d, i) {
				return valFormatter(d.value);
			}).attr("opacity", ctx.showValues ? 1.0 : 0.0).attr("pointer-events", "none");

			chart.append('g').selectAll("g").data(stack).enter().append('g').attr('class', 'dots').on("mouseover", applyMouseOverHoverFX).on("mouseout", applyMouseOutHoverFX).style("cursor",
				"pointer").selectAll("dot").data(function(d, i) {
				return d.values;
			}).enter().append("circle").attr("class", "dot").attr("cx", function(d, i) {
				return xScale(d[xCol]);
			}).attr("cy", function(d, i) {
				return yScale(d.y0 + d.y);
			}).attr("r", circleRadius).attr("opacity", 0).on("click", function(d) {
				navigateTo(d.link);
			});

			path.on("mouseover", applyMouseOverHoverFX).on("mouseout", applyMouseOutHoverFX).on("click", applyMouseClickFX).style("cursor", "pointer");
			var labelGroups = chart.selectAll(".labels");
			addHoverGroup(path, 1.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1);
			addHoverGroup(labelGroups, ctx.showValues ? 1.0 : 0.0, TRANSPARENT_HEAVY, DEFAULT_TRANSITION, 1, function(d, i, labelGroups) {
				var text = d3.select(labelGroups[0][i]).selectAll("text");
				text.style("font-weight", "bold").attr("opacity", 1.0);

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(data[i].values[ind].value, true));
				}
			}, function(d, i, labelGroups) {
				var text = d3.select(labelGroups[0][i]).selectAll("text");
				text.style("font-weight", "normal").attr("opacity", ctx.showValues ? 1.0 : 0.0);

				for (var ind = 0; ind < text[0].length; ind++) {
					d3.select(text[0][ind]).text(valFormatter(data[i].values[ind].value));
				}
			});
		};

		var renderAngularGauge = function(containerID) {
			//chart dimensions
			var margin = {
				top: 40,
				bottom: 40,
				left: 30,
				right: 30
			};
			var textBoxMargin = {
				top: 0,
				bottom: 5,
				left: 5,
				right: 5
			};
			var innerRadiusProportion = 0.8;
			var dialRadiusProportion = 0.5;
			var dialPointerSizeProportion = 0.2;
			var rangeLabelDistanceProportion = 0.08;
			var limitLabelDistanceProportion = 0.02;
			var lineOverflowProportion = 0.05;
			var boxPointerSizeProportion = 0.3;

			var chartWidth = width - margin.left - margin.right;
			var chartHeight = height - margin.top - margin.bottom;
			var radius;
			var innerRadius;

			//chart objects
			var ctx = getAngularDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			var scale = d3.scale.linear().domain([
				ctx.data.lowerLimit.value,
				ctx.data.upperLimit.value
			]).range([
				0,
				2 * Math.PI
			]);

			//chart functions
			var getPieData = function() {
				var data = [];
				var size = ctx.colors.length;
				var prev = null;

				var pie = d3.layout.pie().value(function(d) {
					return d.volume;
				}).sort(null);

				for (var i = 0; i < size; i++) {
					var range = ctx.colors[i];
					var colorMax, colorMin;

					if (i < size - 1) {
						var val = Math.min(ctx.colors[i + 1].minVal, ctx.data.upperLimit.value);
						colorMax = Math.max(val, ctx.data.lowerLimit.value);
					}
					else {
						colorMax = ctx.data.upperLimit.value;
					}

					colorMin = (prev == null) ? ctx.data.lowerLimit.value : prev;
					var volume = Math.abs(colorMax - colorMin);

					data.push({
						color: range.color,
						colorMin: colorMin,
						colorMax: colorMax,
						volume: volume,
						rangeMin: range.minVal,
						rangeMax: range.maxVal,
					});

					prev = colorMax;
				}

				return pie(data);
			};

			var loadCurrentValueData = function(pieData) {
				var current = {};

				current.value = ctx.data.dial.value;
				current.label = ctx.data.dial.label;
				current.link = ctx.data.dial.link;
				current.angle = scale(current.value);

				if (current.angle == 0 || current.value == ctx.data.lowerLimit.value) {
					current.color = pieData[0].data.color;
				}
				else {
					for (var i = 0; i < pieData.length; i++) {
						var item = pieData[i];

						if (current.value > item.data.colorMin && current.value <= item.data.colorMax) {
							current.color = item.data.color;
							break;
						}
					}
				}

				return current;
			};

			var drawDonut = function(pieData) {
				var chart = svg.append("g");

				var upperLimitBoxDimensions = getTextBoxDimensions(chart, ctx.data.upperLimit.label, valFormatter(parseFloat(ctx.data.upperLimit.value)), styles.angularGaugeLimitLabel);
				var lowerLimitBoxDimensions = getTextBoxDimensions(chart, ctx.data.lowerLimit.label, valFormatter(parseFloat(ctx.data.lowerLimit.value)), styles.angularGaugeLimitLabel);

				var limitBoxHeight = Math.max(upperLimitBoxDimensions.height, lowerLimitBoxDimensions.height);
				var limitBoxAdjustment = 0.5 * limitBoxHeight;

				radius = Math.min(chartWidth / 2, chartHeight / 2) - limitBoxAdjustment;
				innerRadius = radius * innerRadiusProportion;

				var arc = d3.svg.arc().outerRadius(radius).innerRadius(innerRadius);
				chart.attr("transform", "translate(" + (margin.left + chartWidth / 2.0) + "," + (margin.top + (chartHeight / 2.0) + limitBoxAdjustment) + ")");

				// draw color donut
				if (pieData.length > 0) {
					chart.append("g").selectAll("path").data(pieData).enter().append("path").attr("d", arc).attr("fill", function(d, i) {
						return d.data.color;
					}).attr("stroke", function(d, i) {
						return d.data.color;
					});
				}

				return chart;
			};

			var scaleTextToWidth = function(textSelection, fitWidth, textStyle) {
				var textWidth = textSelection.node().getBBox().width;

				if (textWidth > fitWidth) {
					var fontScale = 1.0 * fitWidth / textWidth;

					var origFontSize = textStyle['font-size'];
					var fontSize = parseFloat(textStyle['font-size'].replace('px', ''));

					if (!fontSize) {
						return;
					}

					var adjustedFontSize = fontScale * fontSize;
					var fontUnit = (origFontSize.indexOf('px') > -1) ? 'px' : '';

					textStyle['font-size'] = adjustedFontSize + fontUnit;
					textSelection.style(textStyle);
				}
			};

			var drawDial = function(currentValue) {
				var currentValueTextBoxProportion = 0.90;
				var tooltipTextBoxProportion = 0.80;
				var dialRadius = radius * dialRadiusProportion;
				var pointerSize = radius * dialPointerSizeProportion;

				var dialContainer = chart.append("g");
				var dial = dialContainer.append("g");

				var circle = dial.append('circle').attr('cx', 0).attr('cy', 0).attr('r', dialRadius).attr("fill", currentValue.color);

				var pointerShiftLeft = 0;
				var pointerShiftTop = -(0.95 * dialRadius);

				var pointer = dial.append("path").attr('d', d3.svg.symbol().type('triangle-up').size(Math.pow(pointerSize, 2))).attr('fill', currentValue.color).attr('transform',
					'translate(' + pointerShiftLeft + ',' + pointerShiftTop + ')');

				var angleInDegrees = (currentValue.angle) * 180 / Math.PI;
				dial.attr('transform', 'rotate(' + angleInDegrees + ')');

				styles.pointerOrFillFont['pointer-events'] = 'none';
				var currentValueText = dialContainer.append('svg:text').text(valFormatter(currentValue.value)).attr('text-anchor', 'middle').style(styles.pointerOrFillFont);

				//scale text to fit width
				var currentValueFitWidth = (2 * dialRadius) * currentValueTextBoxProportion;
				scaleTextToWidth(currentValueText, currentValueFitWidth, styles.pointerOrFillFont);

				//center text vertically by shifting it according to height
				var valueTextHeight = currentValueText.node().getBBox().height;
				var valueTranslateTop = valueTextHeight / 4;
				if (valueTextHeight) {
					currentValueText.attr('transform', 'translate(0,' + valueTranslateTop + ')');
				}

				dialContainer.style("cursor", function(d, i) {
					return currentValue.link ? "pointer" : "default";
				}).on("click", function(d, i) {
					navigateTo(currentValue.link);
				});

				if (currentValue.label) {
					//draw label/tooltip using the same styles as the value, but half the font size
					var labelStyle = JSON.parse(JSON.stringify(styles.pointerOrFillFont)); // get a copy of the styles
					var labelFontSize = 0.5 * parseFloat(labelStyle['font-size'].replace('px', ''));
					labelStyle['font-size'] = labelFontSize + 'px';
					labelStyle['pointer-events'] = 'none';
					var labelText = dialContainer.append('svg:text').text(currentValue.label).attr('text-anchor', 'middle').style(labelStyle);

					var labelWidth = tooltipTextBoxProportion * 2 * dialRadius;
					scaleTextToWidth(labelText, labelWidth, labelStyle);

					var labelTextHeight = labelText.node().getBBox().height;
					labelText.attr('transform', 'translate(0,' + (valueTranslateTop + d3.max([
						labelTextHeight,
						dialRadius / 2.0
					])) + ')');
					labelText.attr('visibility', 'hidden');

					dial.on("mouseover", function(d, a) {
						labelText.attr('visibility', 'visible');
					}).on("mouseout", function(d, a) {
						labelText.attr('visibility', 'hidden');
					});
				}
			};

			var isOverlapping = function(elem1, elem2) {
				elem1Dim = elem1.node().getBoundingClientRect();
				elem2Dim = elem2.node().getBoundingClientRect();

				if ((elem2Dim.top >= elem1Dim.top && elem2Dim.top <= elem1Dim.bottom) || (elem2Dim.bottom >= elem1Dim.top && elem2Dim.bottom <= elem1Dim.bottom)) {
					if ((elem2Dim.right >= elem1Dim.left && elem2Dim.right <= elem1Dim.right) || (elem2Dim.left >= elem1Dim.left && elem2Dim.left <= elem1Dim.right)) {
						return true;
					}
				}

				return false;
			};

			var drawRangeLabels = function(pieData) {
				var rangeLabelDistance = radius * rangeLabelDistanceProportion;
				var rangeLabelRadius = radius + rangeLabelDistance;
				var innerRangeLabelRadius = innerRadius - rangeLabelDistance;

				var rangeLabelsContainer = chart.append('g');

				//draw outer range labels
				var rangeLabels = rangeLabelsContainer.selectAll('text').data(pieData).enter().append('svg:g').attr('class', 'rangeLabel');

				rangeLabels.append('svg:text').text(function(d, i) {
					return ((pieData.length == 1) || i == (pieData.length - 1)) ? '' : valFormatter(d.data.colorMax);
				}).attr('text-anchor', function(d) {
					var errorMargin = 0.0001;
					if (Math.abs(d.endAngle - 0) < errorMargin || Math.abs(d.endAngle - Math.PI) < errorMargin || Math.abs(d.endAngle - 2 * Math.PI) < errorMargin) {
						return 'middle';
					}
					return (d.endAngle <= Math.PI) ? 'start' : 'end';
				}).attr('transform', function(d) {
					var left = rangeLabelRadius * Math.cos(d.endAngle - Math.PI / 2);
					var top = rangeLabelRadius * Math.sin(d.endAngle - Math.PI / 2);

					var textHeight = d3.select(this).node().getBBox().height;

					return 'translate(' + left + ',' + (top + (textHeight / 4)) + ')';
				}).style(styles.gaugeRangeLabel);

				//draw line from pie to range label
				rangeLabels.append('svg:line').attr("x1", function(d, i) {
					return (radius - 2) * Math.cos(d.endAngle - Math.PI / 2) * (1 + rangeLabelDistanceProportion);
				}).attr("y1", function(d, i) {
					return (radius - 2) * Math.sin(d.endAngle - Math.PI / 2) * (1 + rangeLabelDistanceProportion);
				}).attr("x2", function(d, i) {
					return (radius + 3) * Math.cos(d.endAngle - Math.PI / 2);
				}).attr("y2", function(d, i) {
					return (radius + 3) * Math.sin(d.endAngle - Math.PI / 2);
				}).style(styles.gaugeRangeLabelLine);

				//check for overlapping labels
				var prevElem, currentElem;
				rangeLabels.each(function(d, i, j) {
					if (!prevElem) {
						prevElem = d3.select(this).select('text');
					}
					else {
						currentRangeLabel = d3.select(this)
						currentElem = currentRangeLabel.select('text');
						if (isOverlapping(prevElem, currentElem)) {
							currentRangeLabel.style('visibility', 'hidden');
						}
						else {
							prevElem = currentElem;
						}
					}
				});
			};

			var getQuadrant = function(x, y) {
				if (x >= 0 && y > 0) {
					return 'bottomRight';
				}
				else if (x >= 0 && y <= 0) {
					return 'topRight';
				}
				else if (x < 0 && y > 0) {
					return 'bottomLeft';
				}
				else if (x < 0 && y <= 0) {
					return 'topLeft';
				}
			};

			var getTextBoxDimensions = function(container, line1TextValue, line2TextValue, textStyle) {
				//get dimensions for box using temp text elements
				var templine1Text = line1TextValue ? container.append('svg:text').text(line1TextValue).style(textStyle) : null;
				var templine2Text = line2TextValue ? container.append('svg:text').text(line2TextValue).style(textStyle) : null;

				var line1Dim = templine1Text ? templine1Text.node().getBBox() : {
					width: 0,
					height: 0
				};
				var line2Dim = templine2Text ? templine2Text.node().getBBox() : {
					width: 0,
					height: 0
				};

				var textWidth = Math.max(line1Dim.width, line2Dim.width);

				var textHeight = line1Dim.height + line2Dim.height;

				if (templine1Text)
					templine1Text.remove();
				if (templine2Text)
					templine2Text.remove();

				var rectWidth = textWidth + textBoxMargin.left + textBoxMargin.right;
				var rectHeight = textHeight + textBoxMargin.top + textBoxMargin.bottom;

				return {
					width: rectWidth,
					height: rectHeight,
					line1Dim: line1Dim,
					line2Dim: line2Dim
				}
			};

			var drawDirectedTextBox = function(container, x, y, line1TextValue, line2TextValue, textStyle, boxStyle) {
				var rect = getTextBoxDimensions(container, line1TextValue, line2TextValue, textStyle);
				var transform = d3.transform(chart.attr('transform'));
				var chartTopHeight = transform.translate[1];
				var chartBottomHeight = height - transform.translate[1];
				var boxPointerSize = rect.height * boxPointerSizeProportion;

				var quadrant = getQuadrant(x, y);
				var getRectXY = function(rect, boxPointerSize, x, y, quadrant) {
					//rect.width = rect.width > transform.translate[0]? transform.translate[0]: rect.width;
					rect.x = (quadrant == 'topLeft' || quadrant == 'bottomLeft') ? x - rect.width : x;
					rect.y = (quadrant == 'topLeft' || quadrant == 'topRight') ? y - rect.height - boxPointerSize : y + boxPointerSize;
					return rect;
				}
				rect = getRectXY(rect, boxPointerSize, x, y, quadrant);
				var changePointer = false;
				if (quadrant == 'topLeft' || quadrant == 'topRight') {
					if (rect.y < -chartTopHeight) {
						var dy = -chartTopHeight - rect.y;
						if (dy < (boxPointerSize * 0.5)) {
							boxPointerSize *= 0.5;
							rect = getRectXY(rect, boxPointerSize, x, y, quadrant);
						}
						else {
							changePointer = true;
							rect.y += dy;
							if (quadrant == 'topLeft') {
								rect.x -= rect.width * 0.1;
							}
							else if (quadrant == 'topRight') {
								rect.x += rect.width * 0.1;
								;
							}
						}
					}
				}
				else {
					if ((rect.y + rect.height) > chartBottomHeight) {
						var dy = (rect.y + rect.height) - chartBottomHeight;
						if (dy < (boxPointerSize * 0.5)) {
							boxPointerSize *= 0.5;
							rect = getRectXY(rect, boxPointerSize, x, y, quadrant);
						}
						else {
							changePointer = true;
							rect.y -= dy;
							if (quadrant == 'bottomLeft') {
								rect.x -= rect.width * 0.1;
							}
							else if (quadrant == 'bottomRight') {
								rect.x += rect.width * 0.1;
								;
							}
						}
					}
				}

				var textBubble = container.append('g').attr('x', rect.x).attr('y', rect.y);
				var textBox = textBubble.append('svg:rect').attr('x', rect.x).attr('y', rect.y).attr('width', rect.width).attr('height', rect.height).style(boxStyle);

				var pointer_boxEdge, pointer_boxInner, pointer_point;

				switch (quadrant) {
				case 'topLeft':
					pointer_boxEdge = (rect.x + rect.width) + ',' + (rect.y + rect.height);
					pointer_boxInner = (rect.x + rect.width - boxPointerSize) + ',' + (rect.y + rect.height);
					pointer_point = (rect.x + rect.width) + ',' + (rect.y + rect.height + boxPointerSize);
					if (changePointer) {
						pointer_boxEdge = (rect.x + rect.width) + ',' + rect.y;
						pointer_boxInner = (rect.x + rect.width) + ',' + (rect.y + boxPointerSize);
						pointer_point = x + ',' + y;
					}
					break;
				case 'topRight':
					pointer_boxEdge = rect.x + ',' + (rect.y + rect.height);
					pointer_boxInner = (rect.x + boxPointerSize) + ',' + (rect.y + rect.height);
					pointer_point = rect.x + ',' + (rect.y + rect.height + boxPointerSize);
					if (changePointer) {
						pointer_boxEdge = rect.x + ',' + rect.y;
						pointer_boxInner = rect.x + ',' + (rect.y + boxPointerSize);
						pointer_point = x + ',' + y;
					}
					break;
				case 'bottomLeft':
					pointer_boxEdge = (rect.x + rect.width) + ',' + rect.y;
					pointer_boxInner = (rect.x + rect.width - boxPointerSize) + ',' + rect.y;
					pointer_point = (rect.x + rect.width) + ',' + (rect.y - boxPointerSize);
					if (changePointer) {
						pointer_boxEdge = (rect.x + rect.width) + ',' + (rect.y + rect.height);
						pointer_boxInner = (rect.x + rect.width) + ',' + (rect.y + rect.height - boxPointerSize);
						pointer_point = x + ',' + y;
					}
					break;
				case 'bottomRight':
					pointer_boxEdge = rect.x + ',' + (rect.y);
					pointer_boxInner = (rect.x + boxPointerSize) + ',' + rect.y;
					pointer_point = rect.x + ',' + (rect.y - boxPointerSize);
					if (changePointer) {
						pointer_boxEdge = rect.x + ',' + (rect.y + rect.height);
						pointer_boxInner = rect.x + ',' + (rect.y + rect.height - boxPointerSize);
						pointer_point = x + ',' + y;
					}
				}

				var boxPointer = textBubble.append("svg:polygon").attr('points', pointer_boxEdge + ' ' + pointer_boxInner + ' ' + pointer_point).style(boxStyle);

				//add text lines
				if (line1TextValue) {
					var line1Text = textBubble.append('svg:text').text(line1TextValue).attr('x', rect.x + (0.5 * rect.width)).attr('y', rect.y + rect.line1Dim.height).attr("text-anchor", "middle")
						.style(textStyle);
				}
				if (line2TextValue) {
					var line2Text = textBubble.append('svg:text').text(line2TextValue).attr('x', rect.x + (0.5 * rect.width)).attr('y',
						(line1TextValue) ? rect.y + rect.line1Dim.height + rect.line2Dim.height : rect.y + rect.line2Dim.height).attr("text-anchor", "middle").style(textStyle);
				}

				return textBubble;
			};

			var drawTrendpoint = function() {
				if (!ctx.data.trendpoint.value || ctx.data.trendpoint.value < ctx.data.lowerLimit.value || ctx.data.trendpoint.value > ctx.data.upperLimit.value) {
					return;
				}

				var trendpointAngle = scale(ctx.data.trendpoint.value) - Math.PI / 2;
				var trendpoint = chart.append('g');

				//draw dotted line
				var lineX1 = radius * Math.cos(trendpointAngle) * (1 + lineOverflowProportion);
				var lineY1 = radius * Math.sin(trendpointAngle) * (1 + lineOverflowProportion);
				var lineX2 = innerRadius * Math.cos(trendpointAngle);
				var lineY2 = innerRadius * Math.sin(trendpointAngle);

				var dottedLine = trendpoint.append('svg:line').attr("x1", lineX1).attr("y1", lineY1).attr("x2", lineX2).attr("y2", lineY2).style(styles.gaugeTrendpointLine);

				//draw text bubble
				var trendLabel = ctx.data.trendpoint.label || '';
				var trendTextValue = valFormatter(ctx.data.trendpoint.value);

				var textBubble = drawDirectedTextBox(trendpoint, lineX1, lineY1, trendLabel, trendTextValue, styles.gaugeTrendpointText, styles.gaugeTrendpointBox);

				var leftBound = -(chartWidth / 2);
				var rightBound = chartWidth / 2;
				var maxShift = (chartWidth / 2) - radius;

				var textBoxRect = textBubble.node().getBBox();
				var quadrant = getQuadrant(lineX1, lineY1);
				var shift;

				if ((quadrant.indexOf('Left') > -1) && (textBoxRect.x < leftBound)) {
					//shift right
					var diff = Math.abs(textBoxRect.x) - Math.abs(leftBound);
					shift = Math.min(maxShift, diff);
				}
				else if ((quadrant.indexOf('Right') > -1) && (textBoxRect.x + textBoxRect.width > rightBound)) {
					//shift left
					var diff = Math.abs(textBoxRect.x + textBoxRect.width) - Math.abs(rightBound);
					shift = 0 - (Math.min(maxShift, diff));
				}

				if (shift) {
					var transform = d3.transform(chart.attr('transform'));
					transform.translate[0] = transform.translate[0] + shift;
					chart.attr('transform', transform);
				}
			};

			var drawLimitLabels = function() {
				var labelHorizontalSpacing = 2;
				var labelVerticalSpacing = 2;
				var limitLabelDistance = limitLabelDistanceProportion * radius;

				var limitLabels = chart.append('g');

				var upperX = -labelHorizontalSpacing;
				var upperY = -radius - labelVerticalSpacing - limitLabelDistance;
				var lowerX = labelHorizontalSpacing;
				var lowerY = upperY;

				var upperLabel = ctx.data.upperLimit.label;
				var upperValue = valFormatter(parseFloat(ctx.data.upperLimit.value));
				var lowerLabel = ctx.data.lowerLimit.label;
				var lowerValue = valFormatter(parseFloat(ctx.data.lowerLimit.value));

				var upperLimitBox = drawDirectedTextBox(limitLabels, upperX, upperY, upperLabel, upperValue, styles.angularGaugeLimitLabel, styles.gaugeLimitBox);
				var lowerLimitBox = drawDirectedTextBox(limitLabels, lowerX, lowerY, lowerLabel, lowerValue, styles.angularGaugeLimitLabel, styles.gaugeLimitBox);
			};

			var pieData = getPieData();
			var currentValue = loadCurrentValueData(pieData);
			var chart = drawDonut(pieData);
			drawDial(currentValue);
			drawRangeLabels(pieData);
			drawLimitLabels();
			drawTrendpoint();
		};

		var getGaugeContext = function(chartDoc) {
			var cstyles = getStyles(chartDoc);
			var lowerLimit = parseFloat(chartDoc.getAttribute("lowerLimit"));
			var upperLimit = parseFloat(chartDoc.getAttribute("upperLimit"));
			var lowerLimitDisplay = chartDoc.getAttribute("lowerLimitDisplay");
			var upperLimitDisplay = chartDoc.getAttribute("upperLimitDisplay");
			if (lowerLimitDisplay == "") {
				lowerLimitDisplay = null;
			}
			if (upperLimitDisplay == "") {
				upperLimitDisplay = null;
			}
			var leftMargin = parseFloat(chartDoc.getAttribute("chartLeftMargin"));
			var rightMargin = parseFloat(chartDoc.getAttribute("chartRightMargin"));
			if (lowerLimit > upperLimit) {
				var tmp = lowerLimit;
				lowerLimit = upperLimit;
				upperLimit = tmp;
			}

			var targetLabel;
			var target;
			for (var i = 0; i < chartDoc.getElementsByTagName('point').length; i++) {
				var point = chartDoc.getElementsByTagName('point')[i];
				target = parseFloat(point.getAttribute('value'));
				targetLabel = point.getAttribute('displayValue');

				var trendColor = point.getAttribute('color');

				if (trendColor) {
					if (trendColor.indexOf('#') != 0) {
						trendColor = '#' + trendColor;
					}
					styles.gaugeTrendpointBox['fill'] = trendColor;
					styles.gaugeTrendpointBox['stroke'] = trendColor;
					styles.gaugeTrendpointLine['stroke'] = trendColor;
				}
			}

			return {
				data: {
					lowerLimit: lowerLimit,
					upperLimit: upperLimit,
					target: target,
					targetLabel: targetLabel
				},
				margin: {
					left: leftMargin,
					right: rightMargin
				},
				background: "#f2f2f2",
				styles: cstyles,
				lowerLimitDisplay: lowerLimitDisplay,
				upperLimitDisplay: upperLimitDisplay
			};
		};

		var getHLinearGaugeContext = function(chartDoc) {
			var context = getGaugeContext(chartDoc);
			var tooltip;
			var value;
			var link;

			for (var i = 0; i < chartDoc.getElementsByTagName('pointer').length; i++) {
				var pointer = chartDoc.getElementsByTagName('pointer')[i];
				if (parseFloat(pointer.getAttribute('showValue')) == 1 || pointer.getAttribute('showValue') == null) {
					value = parseFloat(pointer.getAttribute('value'));
					tooltip = pointer.getAttribute('toolText');
					link = pointer.getAttribute('link');
				}
			}
			if (tooltip && tooltip == "") {
				tooltip = null;
			}
			if (!value) {
				value = 0;
			}
			context.data.tooltip = tooltip;
			context.data.value = value;
			context.data.link = link;
			// extend limits if value or target are outside limits
			adjustGaugeLimits(context);
			// first collect all colors and put in list
			var ranges = chartDoc.getElementsByTagName('colorRange');
			var colorRanges = new Array();
			for (var i = 0; i < ranges.length; i++) {
				var colors = ranges[i].getElementsByTagName('color');
				for (var j = 0; j < colors.length; j++) {
					var color = colors[j];
					var newMin = parseFloat(color.getAttribute('minValue'));
					var newMax = parseFloat(color.getAttribute('maxValue'));
					colorRanges.push({
						'last': false,
						'minVal': newMin,
						'maxVal': newMax,
						'label': color.getAttribute('label'),
						'code': color.getAttribute('code')
					});
				}
			}
			if (context.data.lowerLimit == context.data.upperLimit) {
				context.data.upperLimit += 1;
			}
			if (colorRanges.length == 0) {
				colorRanges.push({
					'last': true,
					'minVal': context.data.lowerLimit,
					'maxVal': context.data.upperLimit,
					'label': null,
					'code': context.background
				});
			}
			else {
				var size = colorRanges.length;
				// eliminate gaps in bands
				for (var i = 0; i < colorRanges.length - 1; i++) {
					colorRanges[i].maxVal = colorRanges[i + 1].minVal;
				}
				colorRanges[0].minVal = d3.min([
					context.data.lowerLimit,
					colorRanges[0].minVal
				]);
				colorRanges[size - 1].last = true;
				colorRanges[size - 1].maxVal = d3.max([
					context.data.upperLimit,
					colorRanges[size - 1].maxVal
				]);
				context.data.lowerLimit = colorRanges[0].minVal;
				context.data.upperLimit = colorRanges[size - 1].maxVal;
			}
			context.colorRanges = colorRanges;
			return context;
		};

		var getCylinderDrawingContext = function(chartDoc) {
			var context = getGaugeContext(chartDoc);

			var values = chartDoc.getElementsByTagName('value');
			var targets = chartDoc.getElementsByTagName('target');
			var value = parseFloat(values[0].childNodes[0].nodeValue);
			var target = null;
			if (targets.length > 0 && targets[0].childNodes.length > 0) {
				target = parseFloat(targets[0].childNodes[0].nodeValue);
			}
			context.data.target = target;
			context.data.value = value;

			if (context.data.lowerLimit == context.data.upperLimit && context.data.upperLimit == context.data.value) {
				context.data.upperLimit = context.data.upperLimit + 1;
			}

			adjustGaugeLimits(context);

			var color = getCylinderFillColor(context.data.lowerLimit, context.data.upperLimit, context.data.value, context.data.target);
			context.color = color;
			return context;
		};

		var adjustGaugeLimits = function(ctx) {
			var lowMetric = ctx.data.value;
			var highMetric = ctx.data.value;
			if (ctx.data.target != null) {
				lowMetric = Math.min(ctx.data.target, lowMetric);
				highMetric = Math.max(ctx.data.target, highMetric);
			}
			if (highMetric > ctx.data.upperLimit) {
				ctx.data.upperLimit = highMetric;
			}
			if (lowMetric < ctx.data.lowerLimit) {
				ctx.data.lowerLimit = lowMetric;
			}
		};

		var getCylinderFillColor = function(lowerLimit, upperLimit, current, trend) {
			if (trend == null) {
				trend = upperLimit;
			}
			if (current >= trend) {
				return "#5e92cd";
			}
			var middle = (trend - lowerLimit) / 2 + lowerLimit;
			if (current < middle) {
				return "#f06160";
			}
			return "#efc100";
		};

		var renderHLinearGauge = function(containerID) {
			var ctx = getHLinearGaugeContext(chartDoc);
			var svg = buildSVG(ctx, containerID);

			var gaugeDimensions = getHLinearDimensions(svg, ctx);

			var body = svg.append("g").attr("transform", "translate(" + gaugeDimensions.gaugeX + "," + gaugeDimensions.gaugeY + ")").attr("class", "gMainGraphArea");

			drawGaugeColors(body, ctx, gaugeDimensions.gaugeHeight, gaugeDimensions.gaugeWidth);

			var tipBox = drawGaugeTarget(svg, ctx, gaugeDimensions.gaugeX, gaugeDimensions.gaugeY, gaugeDimensions.gaugeHeight, gaugeDimensions.gaugeWidth);

			drawGaugePointer(svg, ctx, gaugeDimensions.gaugeY, gaugeDimensions.gaugeX, gaugeDimensions.gaugeWidth, gaugeDimensions.valueY);

			drawGaugeRangeTicks(svg, ctx, tipBox, gaugeDimensions.gaugeX, gaugeDimensions.gaugeWidth, gaugeDimensions.tickY, gaugeDimensions.limitY);
		};

		var getHLinearDimensions = function(svg, ctx) {
			var topMargin = 0;
			var belowValueMargin = 10;
			var margin = ctx.margin;
			var valueHeight = getTextHeight(svg, 1, styles.pointerOrFillFont);
			var topY = valueHeight + belowValueMargin + topMargin;
			var gaugeBottom = getGaugeBottomDim(svg, ctx);
			var gaugeHeight = height - topY - gaugeBottom.height;
			var tickY = topY + gaugeHeight + gaugeBottom.tickY;
			var limitY = topY + gaugeHeight + gaugeBottom.limitY;
			var marginSpace = margin.left + margin.right;
			var gaugeWidth = width - marginSpace;
			return {
				gaugeX: margin.left,
				gaugeY: topY,
				gaugeWidth: gaugeWidth,
				gaugeHeight: gaugeHeight,
				valueY: topY - belowValueMargin,
				tickY: tickY,
				limitY: limitY
			};
		};

		var drawGaugeBorder = function(svg, ctx) {
			//** draw border for testing
			var margin = ctx.margin;
			svg.append("rect").attr("x", 0).attr("y", 0).attr("width", width).attr("height", height).attr("fill", "#fafafa");
			svg.append("rect").attr("x", margin.left).attr("y", 0).attr("width", width - margin.left - margin.right).attr("height", height).attr("fill", "#f7f7f7");
		};

		var drawGaugeColors = function(body, ctx, gaugeHeight, gaugeWidth) {
			var x = d3.scale.linear().domain([
				ctx.data.lowerLimit,
				ctx.data.upperLimit
			]).range([
				0,
				gaugeWidth
			]);

			var rects = body.append("g").selectAll("rect").data(ctx.colorRanges).enter().append("g").attr("transform", function(d, i) {
				var dx = 0;
				var dy = 0;
				return "translate(" + dx + "," + dy + ")";
			});

			rects.append("rect").style("fill", function(d, i) {
				var code = d.code;
				if (code.indexOf('#') < 0) {
					code = '#' + code;
				}
				return code;
			}).attr("height", gaugeHeight).attr("width", function(d, i) {
				return x(d.maxVal) - x(d.minVal);
			}).attr("x", function(d) {
				return x(d.minVal);
			}).attr("y", 0);

			var skipMultiLines = checkTooManyLabels(ctx.colorRanges.length);
			ctx.colorRanges.forEach(function(d) {
				var margin = {
					top: 0,
					bottom: 0,
					left: 0,
					right: 0
				};
				var box = {
					x: x(d.minVal),
					y: 0,
					width: x(d.maxVal) - x(d.minVal),
					height: gaugeHeight
				};
				drawAxisLabel(body, box, margin, d.label, 'center', skipMultiLines, styles.label);
			});

		};

		var drawGaugePointer = function(svg, ctx, gaugeY, gaugeX, gaugeWidth, valueY) {
			var value = ctx.data.value;
			if (value != null) {
				var minValue = ctx.data.lowerLimit;
				var maxValue = ctx.data.upperLimit;
				var formattedValue = valFormatter(value);
				if (value > maxValue) {
					value = maxValue;
				}
				else if (value < minValue) {
					value = minValue;
				}
				var pointerHeight = 10;
				var pointerWidth = 8;
				var currentTextX = (value - minValue) / (maxValue - minValue) * gaugeWidth + gaugeX;
				svg.append("text").style(styles.pointerOrFillFont).attr("x", currentTextX).attr("y", valueY).attr("text-anchor", "middle").text(formattedValue);
				var pointer = renderTipPointer(svg, currentTextX - pointerWidth, gaugeY, currentTextX + pointerWidth, gaugeY, currentTextX, gaugeY + pointerHeight, styles.pointerOrFillFont);
				if (ctx.data.tooltip) {
					drawGaugeTooltip(svg, ctx.data.tooltip, pointer);
				}
				if (ctx.data.link) {
					pointer.style("cursor", "pointer").on("click", function(d, i) {
						navigateTo(ctx.data.link);
					});
				}
			}
		};

		var drawGaugeRangeTicks = function(svg, ctx, tipBox, gaugeX, gaugeWidth, tickY, limitY) {
			var xa = d3.scale.linear().domain([
				ctx.data.lowerLimit,
				ctx.data.upperLimit
			]).range([
				0,
				gaugeWidth
			]);

			var boxes = tipBox ? [
				tipBox
			] : [];
			var lastColor = ctx.colorRanges[ctx.colorRanges.length - 1];
			drawGaugeTick(svg, ctx, xa(ctx.colorRanges[0].minVal) + gaugeX, tickY, valFormatter(ctx.colorRanges[0].minVal), styles.gaugeLimitLabel, boxes);
			drawGaugeTick(svg, ctx, xa(lastColor.maxVal) + gaugeX, tickY, valFormatter(lastColor.maxVal), styles.gaugeLimitLabel, boxes);
			if (ctx.lowerLimitDisplay) {
				drawGaugeTick(svg, ctx, xa(ctx.colorRanges[0].minVal) + gaugeX, limitY, ctx.lowerLimitDisplay, styles.gaugeLimitLabel, boxes);
			}
			if (ctx.upperLimitDisplay) {
				drawGaugeTick(svg, ctx, xa(lastColor.maxVal) + gaugeX, limitY, ctx.upperLimitDisplay, styles.gaugeLimitLabel, boxes);
			}
			for (var i = 0; i < ctx.colorRanges.length - 1; i++) {
				var range = ctx.colorRanges[i];
				drawGaugeTick(svg, ctx, xa(range.maxVal) + gaugeX, tickY, valFormatter(range.maxVal), styles.gaugeRangeLabel, boxes);
			}
		};

		var drawGaugeTick = function(svg, ctx, fnx, tickY, value, style, boxes) {
			var ftext = renderTipText(svg, fnx, tickY, value, style);
			var ftextBox = ftext.node().getBBox();
			if (handleBoxCollision(boxes, ftextBox)) {
				ftext.attr('display', 'none');
				return null;
			}
			return ftextBox;
		};

		var drawGaugeTarget = function(svg, ctx, gaugeX, gaugeY, gaugeHeight, gaugeWidth) {
			var target = ctx.data.target;
			if (target != null) {
				var minValue = ctx.data.lowerLimit;
				var maxValue = ctx.data.upperLimit;
				var formattedTarget = valFormatter(target);
				if (target > maxValue) {
					target = maxValue;
				}
				else if (target < minValue) {
					target = minValue;
				}
				var trendPercent = (target - minValue) / (maxValue - minValue);
				var trendLineX = gaugeWidth * trendPercent + gaugeX;
				var trendLineY = gaugeY;
				var trendLineDy = gaugeY + gaugeHeight;
				svg.append("line").attr("x1", trendLineX).attr("y1", trendLineY).attr("x2", trendLineX).attr("y2", trendLineDy).style(styles.gaugeTrendpointLine);

				var tipBoxWidth = 60;
				var trendHeight = 23;
				var x1 = trendLineX - tipBoxWidth / 2;
				var y1 = gaugeY + gaugeHeight;
				var x2 = trendLineX + tipBoxWidth / 2;
				var y2 = y1 + trendHeight;
				if (styles.gaugeTrendpointText['fill'] == styles.gaugeTrendpointBox['fill']) {
					styles.gaugeTrendpointText['fill'] = '#ffffff';
				}
				var bubble = renderTipBubble(svg, x1, x2, y1, y2, trendLineX, y1 - 10, ctx.data.targetLabel, formattedTarget, styles.gaugeTrendpointText);
				return bubble.node().getBBox();
			}
			else {
				return null;
			}
		};

		var drawGaugeTooltip = function(svg, tipText, target) {
			var border = 4;
			var gap = 5;
			var targetBox = target.node().getBBox();
			var tx = targetBox.x + targetBox.width + gap + border * 2;
			var ty = targetBox.y + targetBox.height;
			var tooltipText = svg.append("text").style(styles.pointerOrFillFont).text(tipText);
			var toolTipBox = tooltipText.node().getBBox();
			var toolTipWidth = toolTipBox.width;
			var toolTipHeight = toolTipBox.height;
			tooltipText.remove();
			var toolTipBubble = svg.append("rect").style(styles.gaugeTrendpointTipBubble).attr("x", tx).attr("y", ty).attr("width", toolTipWidth + border * 2).attr("height",
				toolTipHeight + border * 2).attr('visibility', 'hidden');
			var tooltip = svg.append("text").style(styles.pointerOrFillFont).attr("x", tx + border).attr("y", ty + toolTipHeight / 2 + border * 2).attr("text-anchor", "start").text(tipText).attr(
				'visibility', 'hidden');
			target.on('mouseover', function() {
				tooltip.attr('visibility', 'visible');
				toolTipBubble.attr('visibility', 'visible');
			}).on('mouseout', function() {
				tooltip.attr('visibility', 'hidden');
				toolTipBubble.attr('visibility', 'hidden');
			});
		};

		var getGaugeBottomDim = function(svg, ctx) {
			var margin = 5;
			var bottomMargin = 5;
			var lineSpace = 2;
			var ticksHeight = getTextHeight(svg, "$_", styles.gaugeRangeLabel);
			var limitHeight = 0;
			if (ctx.lowerLimitDisplay || ctx.upperLimitDisplay) {
				limitHeight = getTextHeight(svg, "$_", styles.gaugeLimitLabel) + lineSpace;
			}
			var trendHeight = 0;
			if (ctx.data.target != null) {
				trendHeight = getTextHeight(svg, "$_", styles.gaugeTrendpointText);
				if (ctx.data.targetLabel) {
					trendHeight *= 2;
				}
				trendHeight += margin;
			}
			var dataHeight = Math.max(ticksHeight + limitHeight, trendHeight);
			return {
				height: dataHeight + margin + bottomMargin,
				tickY: ticksHeight + margin,
				limitY: ticksHeight + limitHeight + margin
			};
		};

		var handleBoxCollision = function(boxList, newBox) {
			for (var i = 0; i < boxList.length; i++) {
				if (isBoxColliding(boxList[i], newBox)) {
					return boxList[i];
				}
			}
			boxList.push(newBox);
			return null;
		};

		var isBoxColliding = function(box1, box2) {
			var box1Right = box1.x + box1.width;
			var box2Right = box2.x + box2.width;
			if (!(box2.x > box1Right || box2Right < box1.x)) {
				var box1Bottom = box1.y + box1.height;
				var box2Bottom = box2.y + box2.height;
				if (!(box2.y > box1Bottom || box2Bottom < box1.y)) {
					return true;
				}
			}
			return false;
		};

		var getTextHeight = function(container, value, style) {
			var tempTextDim = getTextDimensions(container, value, style);
			return tempTextDim.height;
		};

		var getTextDimensions = function(container, value, style) {
			var tempText = value ? container.append('svg:text').text(value).style(style) : null;
			var tempTextDim = tempText ? tempText.node().getBBox() : {
				width: 0,
				height: 0
			};
			if (tempText) {
				tempText.remove();
			}
			return tempTextDim;
		};

		var renderCylinderGauge = function(containerID) {
			var ctx = getCylinderDrawingContext(chartDoc);
			var svg = buildSVG(ctx, containerID);
			var cylinder = getCylinderDimensions(svg, ctx);

			drawCylinderYAxis(svg, ctx, cylinder, ctx.margin, cylinder.axisOffset, cylinder.lowerLimitHeight, cylinder.upperLimitHeight);

			// draw cylinder with fill
			svg.append("rect").attr("x", cylinder.x).attr("y", cylinder.y + cylinder.emptyHeight).attr("width", cylinder.width).attr("height", cylinder.filledHeight).attr("fill", ctx.color);

			// draw empty cylinder
			svg.append("rect").attr("x", cylinder.x).attr("y", cylinder.y).attr("width", cylinder.width).attr("height", cylinder.emptyHeight).attr("fill", ctx.background);

			// draw trend (target) if exists
			drawCylinderTarget(svg, ctx, cylinder, cylinder.axisOffset);

			drawCylinderText(svg, ctx, cylinder, cylinder.filledHeight, cylinder.emptyHeight);
		};

		var getCylinderDimensions = function(svg, ctx) {
			var margin = ctx.margin;
			var axisOffset = 10;
			var arrowWidth = 10;
			var axisMargin = 5;
			var lineSpace = 3;
			var value = ctx.data.value;
			var upperLimitHeight = 0;
			var lowerLimitHeight = 0;
			var minValue = ctx.data.lowerLimit;
			var maxValue = ctx.data.upperLimit;
			var axisWidth = getTextDimensions(svg, valFormatter(maxValue), styles.gaugeRangeLabel).width;

			if (ctx.lowerLimitDisplay) {
				lowerLimitHeight = getTextHeight(svg, ctx.lowerLimitDisplay, styles.gaugeLimitLabel) * 1.5 + lineSpace;
			}
			if (ctx.upperLimitDisplay) {
				upperLimitHeight = getTextHeight(svg, ctx.upperLimitDisplay, styles.gaugeLimitLabel) + lineSpace;
			}

			var filledPercent = (value - minValue) / (maxValue - minValue);
			var cylinderHeight = height * 0.9 - lowerLimitHeight - upperLimitHeight;
			var filledHeight = cylinderHeight * filledPercent;
			filledHeight = filledHeight == 0 ? 1 : filledHeight;
			var emptyHeight = cylinderHeight - filledHeight;

			if (ctx.data.target != null) {
				var targetWidth = getTextDimensions(svg, valFormatter(ctx.data.target), styles.gaugeTrendpointText).width;
				if (ctx.data.targetLabel) {
					targetWidth = Math.max(targetWidth, getTextDimensions(svg, ctx.data.targetLabel, styles.gaugeTrendpointText).width);
				}
				targetWidth += arrowWidth;
				axisWidth = Math.max(axisWidth, targetWidth);
			}
			var offsetX = margin.left + axisWidth + axisMargin * 2 + axisOffset;
			var cylinderWidth = width - margin.right - offsetX;
			if (cylinderWidth < 0) {
				cylinderWidth = width * 0.1;
				offsetX = width - margin.right - cylinderWidth;
			}
			var cylinder = {
				x: offsetX,
				y: height * 0.05 + upperLimitHeight,
				height: cylinderHeight,
				width: cylinderWidth,
				filledHeight: filledHeight,
				emptyHeight: emptyHeight,
				axisOffset: axisOffset,
				upperLimitHeight: upperLimitHeight,
				lowerLimitHeight: lowerLimitHeight
			};
			return cylinder;
		};

		var drawCylinderText = function(svg, ctx, cylinder, filledHeight, emptyHeight) {
			var textYOffset = 10;
			var value = ctx.data.value;
			var formattedValue = valFormatter(value);
			var tempText = svg.append('svg:text').text(formattedValue).style(styles.pointerOrFillFont);
			var valueHeight = tempText.node().getBBox().height;
			tempText.remove();
			var above = filledHeight < (valueHeight + 12);
			var currentY = cylinder.y + emptyHeight + filledHeight / 2 + valueHeight / 3;
			if (above) {
				currentY = cylinder.y + emptyHeight - textYOffset;
			}
			var displayedValue = svg.append("text").style(styles.pointerOrFillFont).attr("x", cylinder.x + cylinder.width / 2).attr("y", currentY).attr("text-anchor", "middle").text(formattedValue);

			if (!above) {
				displayedValue.style('fill', 'white');
			}
			else {
				displayedValue.style('fill', 'black');
			}
		};

		var drawCylinderYAxis = function(svg, ctx, cylinder, margin, axisOffset, lowerLimitHeight, upperLimitHeight) {
			var minValue = ctx.data.lowerLimit;
			var maxValue = ctx.data.upperLimit;
			var y = d3.scale.linear().domain([
				minValue,
				maxValue
			]).range([
				cylinder.height,
				0
			]).clamp(true);

			// Cylinder - need to show exact values, so calculate the ticks manually
			var tickCount = cylinder.height / 80;

			// Get nice ticks, keeping min/max values
			var niceTicks = getNiceExactTicks(y, tickCount);

			var yAxis = drawYAxisWithLines(svg, {
				top: cylinder.y,
				left: cylinder.x - axisOffset,
				right: margin.right
			}, y, niceTicks, function() {
				return "#ffffff";
			}, styles.gaugeRangeLabel, styles.gaugeLimitLabel);
			if (ctx.upperLimitDisplay) {
				svg.append("text").style(styles.gaugeLimitLabel).attr("x", cylinder.x - axisOffset).attr("y", cylinder.y - upperLimitHeight).attr("text-anchor", "end").text(ctx.upperLimitDisplay);
			}
			if (ctx.lowerLimitDisplay) {
				svg.append("text").style(styles.gaugeLimitLabel).attr("x", cylinder.x - axisOffset).attr("y", cylinder.y + cylinder.height + lowerLimitHeight).attr("text-anchor", "end").text(
					ctx.lowerLimitDisplay);
			}

		};

		var drawCylinderTarget = function(svg, ctx, cylinder, axisOffset) {
			var target = ctx.data.target;
			var minValue = ctx.data.lowerLimit;
			var maxValue = ctx.data.upperLimit;
			if (target != null) {
				var formattedTarget = valFormatter(target);
				if (target > maxValue) {
					target = maxValue;
				}
				else if (target < minValue) {
					target = minValue;
				}
				var trendPercent = 1 - (target - minValue) / (maxValue - minValue);
				var trendLineX = cylinder.x;
				var trendLineDx = cylinder.x + cylinder.width;
				var trendLineY = cylinder.height * trendPercent + cylinder.y;

				// draw tip
				var trendHeight = 11.5;
				var trendArrow = 10;
				var trendMargin = axisOffset;
				var x1 = ctx.margin.left;
				var y1 = trendLineY - trendHeight;
				var x2 = cylinder.x - trendMargin - trendArrow;
				var y2 = trendLineY + trendHeight;
				if (styles.gaugeTrendpointText['fill'] == styles.gaugeTrendpointBox['fill']) {
					styles.gaugeTrendpointText['fill'] = '#ffffff';
				}
				renderTipBubble(svg, x1, x2, y1, y2, x2 + trendArrow, trendLineY, ctx.data.targetLabel, formattedTarget, styles.gaugeTrendpointText, true).node().getBBox();
				svg.append("line").attr("x1", trendLineX - trendMargin).attr("y1", trendLineY).attr("x2", trendLineDx).attr("y2", trendLineY).style(styles.gaugeTrendpointLine);
			}
		};

		var renderTipBubble = function(container, x1, x2, y1, y2, x3, y3, line1TextValue, line2TextValue, textStyle, fill) {
			var textBoxMargin = {
				top: 0,
				bottom: 5,
				left: 5,
				right: 5
			};
			var width = x2 - x1 - 2;
			var xCenter = width / 2 + x1;

			//get dimensions for box using temp text elements
			var templine1Text = line1TextValue ? container.append('svg:text').text(line1TextValue).style(textStyle) : null;
			var templine2Text = line2TextValue ? container.append('svg:text').text(line2TextValue).style(textStyle) : null;

			var line1Dim = templine1Text ? templine1Text.node().getBBox() : {
				width: 0,
				height: 0
			};
			var line2Dim = templine2Text ? templine2Text.node().getBBox() : {
				width: 0,
				height: 0
			};

			var textWidth = Math.max(line1Dim.width, line2Dim.width);

			var textHeight = line1Dim.height + line2Dim.height;

			if (templine1Text)
				templine1Text.remove();
			if (templine2Text)
				templine2Text.remove();

			var rectWidth = fill ? width : (textWidth + textBoxMargin.left + textBoxMargin.right);
			if (fill) {
				textBoxMargin.left = (width - textWidth) / 2;
			}
			var rectHeight = textHeight + textBoxMargin.top + textBoxMargin.bottom;

			var rectX = xCenter - rectWidth / 2;
			var rectY = y1;
			if (fill) {
				rectY = (y2 - y1) / 2 + y1 - rectHeight / 2;
			}

			var textBubble = container.append('g').attr('x', rectX).attr('y', rectY);

			var pointerWidth = 8;
			var points;
			if (fill) {
				//points = [[rectX, rectY], [rectX + rectWidth, rectY], [rectX + rectWidth + pointerHeight, rectY + rectHeight / 2], [rectX + rectWidth, rectY + rectHeight], [rectX, rectY + rectHeight]];
				points = [
					[
						rectX,
						rectY
					],
					[
						rectX + rectWidth,
						rectY
					],
					[
						x3,
						y3
					],
					[
						rectX + rectWidth,
						rectY + rectHeight
					],
					[
						rectX,
						rectY + rectHeight
					]
				];
				renderPolygon(textBubble, points, styles.gaugeTrendpointBox);
			}
			else {
				//points = [[rectX, rectY], [xCenter - pointerWidth, rectY], [xCenter, rectY - pointerHeight], [xCenter + pointerWidth, rectY],
				points = [
					[
						rectX,
						rectY
					],
					[
						x3 - pointerWidth,
						rectY
					],
					[
						x3,
						y3
					],
					[
						x3 + pointerWidth,
						rectY
					],
					[
						rectX + rectWidth,
						rectY
					],
					[
						rectX + rectWidth,
						rectY + rectHeight
					],
					[
						rectX,
						rectY + rectHeight
					]
				];
			}
			renderPolygon(textBubble, points, styles.gaugeTrendpointBox);

			//add text lines
			var line1Text, line2Text;

			if (line1TextValue) {
				line1Text = textBubble.append('svg:text').text(line1TextValue).attr('x', rectX + textBoxMargin.left + (0.5 * textWidth)).attr('y', rectY + line1Dim.height).attr("text-anchor",
					"middle").style(textStyle);
			}
			if (line2TextValue) {
				line2Text = textBubble.append('svg:text').text(line2TextValue).attr('x', rectX + textBoxMargin.left + (0.5 * textWidth)).attr('y',
					(line1TextValue) ? rectY + textHeight : rectY + line2Dim.height).attr("text-anchor", "middle").style(textStyle);
			}

			return textBubble;
		};

		var renderTipText = function(svg, xMiddle, y, text, style) {
			return svg.append("text").style(style).attr("x", xMiddle).attr("y", y).attr("text-anchor", "middle").text(text);
		};

		var renderTipPointer = function(svg, x1, y1, x2, y2, x3, y3, style) {
			var points = "";
			points += x1 + "," + y1 + " " + x2 + "," + y2 + " " + x3 + "," + y3;
			var pointer = svg.append("polygon").attr("points", points).style(style);
			return pointer;
		};

		var renderPolygon = function(svg, points, style) {
			var pointStr = "";
			points.forEach(function(d) {
				pointStr += d[0] + "," + d[1] + " ";
			});
			return svg.append("polygon").attr("points", pointStr).style(style);
		};

		this.render = function(containerID) {
			if (path.indexOf('MSBar2D') >= 0) {
				renderMSBar2D(containerID, false);
			}
			else if (path.indexOf("MSColumnLine3D") >= 0) {
				renderMSCombi2D(containerID);
			}
			else if (path.indexOf("MSColumn3DLineDY") >= 0) {
				renderMSCombi2D(containerID);
			}
			else if (path.indexOf("StackedColumn3DLineDY") >= 0) {
				renderMSCombi2D(containerID, true);
			}
			else if (path.indexOf('InverseMSArea') >= 0) {
				renderMSLine(containerID, "line", true);
			}
			else if (path.indexOf('MSArea') >= 0) {
				renderMSLine(containerID, "line", true);
			}
			else if (path.indexOf('MSSplineArea') >= 0) {
				renderMSLine(containerID, "spline", true);
			}
			else if (path.indexOf('InverseMSLine') >= 0) {
				renderMSLine(containerID, "line", false);
			}
			else if (path.indexOf('LogMSLine') >= 0) {
				renderMSLine(containerID, "line", false);
			}
			else if (path.indexOf('MSLine') >= 0) {
				renderMSLine(containerID, "line", false);
			}
			else if (path.indexOf('MSSpline') >= 0) {
				renderMSLine(containerID, "spline", false);
			}
			else if (path.indexOf('MSCombi2D') >= 0) {
				renderMSCombi2D(containerID);
			}
			else if (path.indexOf('MSCombi3D') >= 0) {
				renderMSCombi2D(containerID);
			}
			else if (path.indexOf('MSCombiDY2D') >= 0) {
				renderMSCombi2D(containerID);
			}
			else if (path.indexOf('ScrollColumn2D') >= 0) {
				renderScrollingChart(containerID, "columns");
			}
			else if (path.indexOf('ScrollStackedColumn2D') >= 0) {
				renderScrollingChart(containerID, "stacked");
			}
			else if (path.indexOf('StackedColumn2D') >= 0) {
				renderMSColumn2D(containerID, 'stacked');
			}
			else if (path.indexOf('StackedColumn3D') >= 0) {
				renderMSColumn2D(containerID, 'stacked');
			}
			else if (path.indexOf('InverseMSColumn2D') >= 0) {
				renderMSColumn2D(containerID);
			}
			else if (path.indexOf('LogMSColumn2D') >= 0) {
				renderMSColumn2D(containerID);
			}
			else if (path.indexOf('MSColumn2D') >= 0) {
				renderMSColumn2D(containerID);
			}
			else if (path.indexOf('MSColumn3D') >= 0) {
				renderMSColumn2D(containerID);
			}
			else if (path.indexOf('StackedArea2D') >= 0) {
				renderMSArea2D(containerID, 'stacked');
			}
			else if (path.indexOf('HLinearGauge') >= 0) {
				renderHLinearGauge(containerID);
			}
			else if (path.indexOf('Column2D') >= 0) {
				renderColumn2D(containerID);
			}
			else if (path.indexOf('Column3D') >= 0) {
				renderColumn2D(containerID);
			}
			else if (path.indexOf('Pie2D') >= 0) {
				renderPie2D(containerID, false);
			}
			else if (path.indexOf('Pie3D') >= 0) {
				renderPie2D(containerID, false);
			}
			else if (path.indexOf('Pyramid') >= 0) {
				renderPyramid(containerID, false);
			}
			else if (path.indexOf('SplineArea') >= 0) {
				renderLine(containerID, 'spline', true);
			}
			else if (path.indexOf('Waterfall2D') >= 0) {
				renderWaterfall2D(containerID);
			}
			else if (path.indexOf('Doughnut2D') >= 0) {
				renderPie2D(containerID, true);
			}
			else if (path.indexOf('Doughnut3D') >= 0) {
				renderPie2D(containerID, true);
			}
			else if (path.indexOf('ScrollArea2D') >= 0) {
				renderScrollingChart(containerID, "area");
			}
			else if (path.indexOf('ScrollLine2D') >= 0) {
				renderScrollingChart(containerID, "line");
			}
			else if (path.indexOf('Area2D') >= 0) {
				renderLine(containerID, 'line', true);
			}
			else if (path.indexOf('StackedBar2D') >= 0) {
				renderMSBar2D(containerID, true);
			}
			else if (path.indexOf('StackedBar3D') >= 0) {
				renderMSBar2D(containerID, true);
			}
			else if (path.indexOf('Bar2D') >= 0) {
				renderBar2D(containerID);
			}
			else if (path.indexOf('Funnel') >= 0) {
				renderPyramid(containerID, true);
			}
			else if (path.indexOf('Line') >= 0) {
				renderLine(containerID, 'line');
			}
			else if (path.indexOf('Spline') >= 0) {
				renderLine(containerID, 'spline');
			}
			else if (path.indexOf('Kagi') >= 0) {
				renderLine(containerID, 'line');
			}
			else if (path.indexOf('Scatter') >= 0) {
				renderScatter(containerID, false);
			}
			else if (path.indexOf('Bubble') >= 0) {
				renderScatter(containerID, true);
			}
			else if (path.indexOf('Radar') >= 0) {
				renderRadar(containerID);
			}
			else if (path.indexOf('AngularGauge') >= 0) {
				renderAngularGauge(containerID);
			}
			else if (path.indexOf('Cylinder') >= 0) {
				renderCylinderGauge(containerID);
			}

			// charts are rendered.
			if (onChartsRendered) {
				onChartsRendered();
			}
		}
	};

	this.D3Chart = D3Chart;
}();
