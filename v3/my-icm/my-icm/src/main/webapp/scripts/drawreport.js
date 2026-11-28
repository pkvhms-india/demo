/*
 *  Licensed Materials - Property of IBM
 *  IBM Product Name: 5725I02
 *  � Copyright IBM Corp. 2005, 2015
 *  U.S. Government Users Restricted Rights: Use, duplication or disclosure
 *  restricted by GSA ADP Schedule Contract with IBM Corp.
 *  
 */
jQuery(document).ready(function($) {
    var overviewLink = $('#overviewLink')
    var assignmentsLink = $('#assignmentsLink')
    var ytdPayoutLink = $('#ytdPayoutLink')
    var periodPayoutLink = $('#periodPayoutLink')

    if (overviewLink.length > 0) {
        overviewLink.click(function() {
            $('#filterOptions').attr("action", "overview.do");
            $('#filterOptions').submit();
        });
    }

    if (assignmentsLink.length > 0) {
        assignmentsLink.click(function() {
            $('#filterOptions').attr("action", "assignments.do");
            $('#filterOptions').submit();
        });
    }

    if (ytdPayoutLink.length > 0) {
        ytdPayoutLink.click(function() {
            $('#filterOptions').attr("action", "ytdpayout.do");
            $('#filterOptions').submit();
        });
    }

    if (periodPayoutLink.length > 0) {
        periodPayoutLink.click(function() {
            $('#filterOptions').attr("action", "periodpayout.do");
            $('#filterOptions').submit();
        });
    }

    $('#templateSelect').change(populatePeriodSelect);


    if ($('#groupIdSelect').length > 0) {
        //if a payee is selected, clear any group selection
        $('#payeeIdSelect').change(function() {
            $('#groupIdSelect').children('[selected]').removeAttr('selected');
            $('#groupIdSelect').children('[value=""]').prop('selected', true);
        });

        //if a group is selected, clear any payee selection
        $('#groupIdSelect').change(function() {
            $('#payeeIdSelect').children('[selected]').removeAttr('selected');
            $('#payeeIdSelect').children('[value=""]').prop('selected', 'selected');
        });
    }

    $('#periodSelect').change(function() {
        //find index ("All Periods" is at index 0)
        var index = jQuery('#periodSelect').children('[selected]').index() - 1;
        if (index >= 0) {
            jQuery('#selectedPeriodLevel').val(jQuery('#periodLevels_' + index).val());
        }
    });
});

function RemoveApos(message) {
    return message.replace("'", "&apos;");
}

function populatePeriodSelect() {
    var drawId = jQuery('#drawId')[0].value;
    var templateId = jQuery('#templateSelect').children('[selected]')[0].value;

    if (templateId == "") {
        jQuery('#periodSelect').empty();
        jQuery('#periodLevels').empty();
        jQuery('#periodSelect').append('<option value="" selected>All Periods</option>');
        return;
    }

    jQuery.getJSON("filter/getPeriods.do", { drawId: drawId, templateId: templateId }, function(responseContent) {
        var periods = responseContent.periods;
        var allPeriodsString = responseContent.allPeriodsString;
        var periodSelect = jQuery('#periodSelect');
        var periodLevels = jQuery('#periodLevels');
        periodLevels.empty();
        periodSelect.empty();
        periodSelect.append('<option value="" selected>' + responseContent.allPeriodsString + '</option>');
        for (var i = 0;i < periods.length;i++) {
            var newOption = document.createElement('option');
            jQuery(newOption).attr('value', periods[i].name);
            jQuery(newOption).append(periods[i].name);
            periodSelect.append(newOption);

            var newLevel = document.createElement('input');
            jQuery(newLevel).attr('type', 'hidden');
            jQuery(newLevel).attr('id', 'periodLevels_' + i);
            jQuery(newLevel).val(periods[i].level);
            periodLevels.append(newLevel);
        }
    });
}

