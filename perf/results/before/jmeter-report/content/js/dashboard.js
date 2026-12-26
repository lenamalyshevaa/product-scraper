/*
   Licensed to the Apache Software Foundation (ASF) under one or more
   contributor license agreements.  See the NOTICE file distributed with
   this work for additional information regarding copyright ownership.
   The ASF licenses this file to You under the Apache License, Version 2.0
   (the "License"); you may not use this file except in compliance with
   the License.  You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
*/
var showControllersOnly = false;
var seriesFilter = "";
var filtersOnlySampleSeries = true;

/*
 * Add header in statistics table to group metrics by category
 * format
 *
 */
function summaryTableHeader(header) {
    var newRow = header.insertRow(-1);
    newRow.className = "tablesorter-no-sort";
    var cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Requests";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 3;
    cell.innerHTML = "Executions";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 7;
    cell.innerHTML = "Response Times (ms)";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Throughput";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 2;
    cell.innerHTML = "Network (KB/sec)";
    newRow.appendChild(cell);
}

/*
 * Populates the table identified by id parameter with the specified data and
 * format
 *
 */
function createTable(table, info, formatter, defaultSorts, seriesIndex, headerCreator) {
    var tableRef = table[0];

    // Create header and populate it with data.titles array
    var header = tableRef.createTHead();

    // Call callback is available
    if(headerCreator) {
        headerCreator(header);
    }

    var newRow = header.insertRow(-1);
    for (var index = 0; index < info.titles.length; index++) {
        var cell = document.createElement('th');
        cell.innerHTML = info.titles[index];
        newRow.appendChild(cell);
    }

    var tBody;

    // Create overall body if defined
    if(info.overall){
        tBody = document.createElement('tbody');
        tBody.className = "tablesorter-no-sort";
        tableRef.appendChild(tBody);
        var newRow = tBody.insertRow(-1);
        var data = info.overall.data;
        for(var index=0;index < data.length; index++){
            var cell = newRow.insertCell(-1);
            cell.innerHTML = formatter ? formatter(index, data[index]): data[index];
        }
    }

    // Create regular body
    tBody = document.createElement('tbody');
    tableRef.appendChild(tBody);

    var regexp;
    if(seriesFilter) {
        regexp = new RegExp(seriesFilter, 'i');
    }
    // Populate body with data.items array
    for(var index=0; index < info.items.length; index++){
        var item = info.items[index];
        if((!regexp || filtersOnlySampleSeries && !info.supportsControllersDiscrimination || regexp.test(item.data[seriesIndex]))
                &&
                (!showControllersOnly || !info.supportsControllersDiscrimination || item.isController)){
            if(item.data.length > 0) {
                var newRow = tBody.insertRow(-1);
                for(var col=0; col < item.data.length; col++){
                    var cell = newRow.insertCell(-1);
                    cell.innerHTML = formatter ? formatter(col, item.data[col]) : item.data[col];
                }
            }
        }
    }

    // Add support of columns sort
    table.tablesorter({sortList : defaultSorts});
}

$(document).ready(function() {

    // Customize table sorter default options
    $.extend( $.tablesorter.defaults, {
        theme: 'blue',
        cssInfoBlock: "tablesorter-no-sort",
        widthFixed: true,
        widgets: ['zebra']
    });

    var data = {"OkPercent": 100.0, "KoPercent": 0.0};
    var dataset = [
        {
            "label" : "FAIL",
            "data" : data.KoPercent,
            "color" : "#FF6347"
        },
        {
            "label" : "PASS",
            "data" : data.OkPercent,
            "color" : "#9ACD32"
        }];
    $.plot($("#flot-requests-summary"), dataset, {
        series : {
            pie : {
                show : true,
                radius : 1,
                label : {
                    show : true,
                    radius : 3 / 4,
                    formatter : function(label, series) {
                        return '<div style="font-size:8pt;text-align:center;padding:2px;color:white;">'
                            + label
                            + '<br/>'
                            + Math.round10(series.percent, -2)
                            + '%</div>';
                    },
                    background : {
                        opacity : 0.5,
                        color : '#000'
                    }
                }
            }
        },
        legend : {
            show : true
        }
    });

    // Creates APDEX table
    createTable($("#apdexTable"), {"supportsControllersDiscrimination": true, "overall": {"data": [0.6780792876828493, 500, 1500, "Total"], "isController": false}, "titles": ["Apdex", "T (Toleration threshold)", "F (Frustration threshold)", "Label"], "items": [{"data": [0.15864022662889518, 500, 1500, "GET /answer"], "isController": false}, {"data": [0.17164179104477612, 500, 1500, "GET /answer/stats"], "isController": false}, {"data": [0.9955357142857143, 500, 1500, "POST /api/parse 404"], "isController": false}, {"data": [1.0, 500, 1500, "POST /api/tasks"], "isController": false}, {"data": [0.12351190476190477, 500, 1500, "GET /answer фильтр"], "isController": false}, {"data": [0.9462686567164179, 500, 1500, "GET /api/file-results"], "isController": false}, {"data": [0.9151785714285714, 500, 1500, "GET /answer/history"], "isController": false}, {"data": [0.05421686746987952, 500, 1500, "POST /api/parse/batch"], "isController": false}, {"data": [0.6433566433566433, 500, 1500, "GET /api/tasks/{id}?wait"], "isController": false}, {"data": [0.812860310421286, 500, 1500, "POST /api/parse"], "isController": false}]}, function(index, item){
        switch(index){
            case 0:
                item = item.toFixed(3);
                break;
            case 1:
            case 2:
                item = formatDuration(item);
                break;
        }
        return item;
    }, [[0, 0]], 3);

    // Create statistics table
    createTable($("#statisticsTable"), {"supportsControllersDiscrimination": true, "overall": {"data": ["Total", 4717, 0, 0.0, 855.3792664829317, 1, 5931, 418.0, 2260.0, 2968.0999999999995, 4582.639999999999, 38.76625191078091, 441.4845817444403, 8.335203878268874], "isController": false}, "titles": ["Label", "#Samples", "FAIL", "Error %", "Average", "Min", "Max", "Median", "90th pct", "95th pct", "99th pct", "Transactions/s", "Received", "Sent"], "items": [{"data": ["GET /answer", 353, 0, 0.0, 1899.4532577903683, 191, 4115, 1804.0, 2794.0000000000005, 3149.3000000000006, 3909.5199999999986, 2.901099623596706, 67.6392125245525, 0.44479750088347936], "isController": false}, {"data": ["GET /answer/stats", 335, 0, 0.0, 2588.6119402985087, 114, 5931, 2501.0, 4672.2, 5038.0, 5550.799999999997, 2.820197666391662, 38.0809307941382, 0.47645917606031013], "isController": false}, {"data": ["POST /api/parse 404", 112, 0, 0.0, 185.95535714285722, 106, 600, 157.0, 296.50000000000006, 357.7, 579.4600000000007, 0.9471859275233625, 0.3487198190198317, 0.20719692164573555], "isController": false}, {"data": ["POST /api/tasks", 286, 0, 0.0, 9.339160839160842, 1, 172, 4.0, 17.30000000000001, 30.649999999999977, 147.37999999999988, 2.393906420021763, 0.874336915125136, 0.8566235901272286], "isController": false}, {"data": ["GET /answer фильтр", 336, 0, 0.0, 2010.5833333333326, 291, 4465, 1896.5, 2939.6000000000004, 3282.7, 3996.869999999998, 2.8132221440771628, 146.7868464203632, 0.6813272380186878], "isController": false}, {"data": ["GET /api/file-results", 335, 0, 0.0, 248.56119402985078, 11, 897, 212.0, 509.2000000000003, 638.8, 888.3999999999999, 2.8096484165324744, 65.06993881938155, 0.4829083215915191], "isController": false}, {"data": ["GET /answer/history", 336, 0, 0.0, 232.4553571428572, 2, 2446, 52.5, 861.8000000000001, 1174.7999999999997, 1468.8999999999999, 2.794155557957938, 73.83950581751918, 0.5890917097363015], "isController": false}, {"data": ["POST /api/parse/batch", 83, 0, 0.0, 2893.771084337349, 926, 5194, 2797.0, 4147.400000000001, 4792.8, 5194.0, 0.683375049400606, 15.842044263972138, 0.154417096005961], "isController": false}, {"data": ["GET /api/tasks/{id}?wait", 286, 0, 0.0, 823.437062937063, 101, 3234, 615.0, 1639.1000000000001, 2148.799999999999, 2876.1199999999994, 2.36414436159836, 14.43966652958487, 0.47329061926529664], "isController": false}, {"data": ["POST /api/parse", 2255, 0, 0.0, 514.864301552107, 113, 2995, 364.0, 1159.8000000000002, 1320.1999999999998, 1599.0800000000004, 18.627588656583264, 24.61089642947124, 4.054690210500012], "isController": false}]}, function(index, item){
        switch(index){
            // Errors pct
            case 3:
                item = item.toFixed(2) + '%';
                break;
            // Mean
            case 4:
            // Mean
            case 7:
            // Median
            case 8:
            // Percentile 1
            case 9:
            // Percentile 2
            case 10:
            // Percentile 3
            case 11:
            // Throughput
            case 12:
            // Kbytes/s
            case 13:
            // Sent Kbytes/s
                item = item.toFixed(2);
                break;
        }
        return item;
    }, [[0, 0]], 0, summaryTableHeader);

    // Create error table
    createTable($("#errorsTable"), {"supportsControllersDiscrimination": false, "titles": ["Type of error", "Number of errors", "% in errors", "% in all samples"], "items": []}, function(index, item){
        switch(index){
            case 2:
            case 3:
                item = item.toFixed(2) + '%';
                break;
        }
        return item;
    }, [[1, 1]]);

        // Create top5 errors by sampler
    createTable($("#top5ErrorsBySamplerTable"), {"supportsControllersDiscrimination": false, "overall": {"data": ["Total", 4717, 0, "", "", "", "", "", "", "", "", "", ""], "isController": false}, "titles": ["Sample", "#Samples", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors"], "items": [{"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}]}, function(index, item){
        return item;
    }, [[0, 0]], 0);

});
