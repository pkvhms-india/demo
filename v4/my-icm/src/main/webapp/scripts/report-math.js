// Group Functions
var MAX_ROUNDING_PRECISION = 28;
function groupSum(currentSum, value) {
	if (value !== undefined) {
		if (!currentSum)
			currentSum = value;
		else
			currentSum = parseFloat(currentSum) + parseFloat(value);
	}
	
	return currentSum;
}

function groupMult(currentMult, value) {
	if (currentMult === undefined) {
		currentMult = value;
	} else if (value !== undefined){
		currentMult = currentMult * value;
	}
	
	return currentValue;
}

function total(total, value) {
	if (value !== undefined) {
		if (total === undefined)
			total = value;
		else
			total = parseFloat(total) + parseFloat(value);
	}
	
	return total;
}

function groupAvg(count, total) {
	var result;
	
	if (count != 0)
		result = total / count;
	
	return result;	
}

function groupCount(count){
	if (count === undefined)
		count = 0;
	
	return  count + 1;
}

function groupMax(currentMax, value) {
	if (value !== undefined) {
		if (currentMax === undefined || value > currentMax) {
			currentMax = value;
		}
	}
	
	return currentMax;
}

function groupMin(currentMin, value) {
	if (value !== undefined) {
		if (currentMin === undefined || value < currentMin) {
			currentMin = value;
		}
	}
	
	return currentMin;
}

// Binary functions

function add(value1, value2) {
	
	if (value1 === undefined || value2 === undefined)
		return undefined;
	
	return  parseFloat(value1) +  parseFloat(value2);
}

function divide(value, divisor) {
	
	if (divisor === undefined || value === undefined)
		return undefined;
	
	// Cannot divide 0/0
	if (divisor == 0)
		return divisor;
	
	return value / divisor;
}

function mult(value1, value2) {
	if (value1 === undefined || value2 === undefined)
		return undefined;
	
	return value1 * value2;
}

function power(base, power) {
	if (base === undefined || power === undefined)
		return undefined;
	
	return Math.pow(base, power);
}

function subtract(value1, value2) {
	if (value1 === undefined || value2 === undefined)
		return undefined;
	
	return value1 - value2; 
}

// Conditional Binary functions

function equal(value1, value2) {
	return value1 == value2;
}

function notEqual(value1, value2) {
	return value1 != value2;
}

function greater(value1, value2) {
	return  value1 > value2;
}

function greaterEq(value1, value2) {
	return value1 >= value2;
}

function less(value1, value2) {
	return value1 < value2;
}

function lessEq(value1, value2) {
	return value1 <= value2;
}

// Unary functions

function cell(value) {
	return value;
}

function abs(value) {
	if (value === undefined)
		return value;
	
	return Math.abs(value);
}

function unaryMinus(value) {
	if (value === undefined)
		return value;
	
	return value * -1;
}

// Other functions

function max(values) {
	var max = values[0];

	for (i = 1; i < values.length; i++) {
		var value = values[i];
		
		if (max === undefined || (value && value > max)) {
			max = value;
		}
	}

	return max;
}

function min(values) {
	var min = values[0];

	for (i = 1; i < values.length; i++) {
		var value = values[i];
		
		if (min === undefined || (value && value < min)) {
			min = value;
		}
	}

	return min;
}

//And, Or, Not, IsEmpty, If 

function and(values) {
	for (i = 0; i < values.length; i++)
		if (values[i] == 0)
			return 0;
	
	return 1;
}

function or(values) {
	for (i = 0; i < values.length; i++)
		if (values[i] == 0)
			return 1;
	
	return 0;
}

function not(value) {
	if (value == 0)
		return 1;
	
	return 0;
}

function isEmpty(value) {
	if (value !== undefined && value != "")
		return 0;

	return 1;
}

function ifFunc(condition, trueValue, falseValue) {
	if (condition)
		return trueValue;
	
	return falseValue;		
}

/*Prev, Round, RoundDown*/

function round(lhs, rhs) {
	var output
	
	if (rhs === undefined || lhs === undefined)
		return undefined;

	var rounded = Math.round(rhs);

	var decimals;

	if (rounded < 0)
		decimals = 0;
	else if (rounded > MAX_ROUNDING_PRECISION)
		decimals = MAX_ROUNDING_PRECISION;
	else
		decimals = parseInt(String(rounded));

	var num = new Number(eval(Math.round(lhs)));
	return num.toPrecision(decimals);
}

function roundDown(lhs, rhs) {
	var output;
	
	if (rhs === undefined || lhs === undefined)
		return output;

	var rounded = Math.round(rhs);
	var intComponent = parseInt(String(lhs));
	var decComponent = parseInt(String ( eval( eval(lhs % 1) * powerTen(rounded) ) ) ) / powerTen(rounded);

	return intComponent + decComponent;
}

function powerTen(powerOfTen) {
	var output = 1;

	for (i = 0; i < powerOfTen; i++)
		output *= 10;

	return output;
}


