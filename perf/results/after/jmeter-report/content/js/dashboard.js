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
    createTable($("#apdexTable"), {"supportsControllersDiscrimination": true, "overall": {"data": [0.99643364870827, 500, 1500, "Total"], "isController": false}, "titles": ["Apdex", "T (Toleration threshold)", "F (Frustration threshold)", "Label"], "items": [{"data": [1.0, 500, 1500, "GET /answer"], "isController": false}, {"data": [0.9966002163498686, 500, 1500, "GET /answer/stats"], "isController": false}, {"data": [1.0, 500, 1500, "POST /api/parse 404"], "isController": false}, {"data": [1.0, 500, 1500, "GET /answer фильтр"], "isController": false}, {"data": [1.0, 500, 1500, "POST /api/tasks"], "isController": false}, {"data": [1.0, 500, 1500, "GET /api/file-results"], "isController": false}, {"data": [1.0, 500, 1500, "GET /answer/history"], "isController": false}, {"data": [0.49557522123893805, 500, 1500, "POST /api/parse/batch"], "isController": false}, {"data": [0.9921212121212121, 500, 1500, "GET /api/tasks/{id}?wait"], "isController": false}, {"data": [0.99951992318771, 500, 1500, "POST /api/parse"], "isController": false}]}, function(index, item){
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
    createTable($("#statisticsTable"), {"supportsControllersDiscrimination": true, "overall": {"data": ["Total", 40798, 0, 0.0, 98.07198882298088, 0, 1555, 70.0, 247.0, 305.9500000000007, 446.9800000000032, 339.73985310527456, 8029.9012595660615, 67.20337566670969], "isController": false}, "titles": ["Label", "#Samples", "FAIL", "Error %", "Average", "Min", "Max", "Median", "90th pct", "95th pct", "99th pct", "Transactions/s", "Received", "Sent"], "items": [{"data": ["GET /answer", 6481, 0, 0.0, 57.2157074525536, 0, 400, 41.0, 135.0, 169.0, 249.0, 53.99393495067982, 1258.7475777943591, 8.278366979742902], "isController": false}, {"data": ["GET /answer/stats", 6471, 0, 0.0, 203.83557409982973, 1, 918, 190.0, 322.0, 366.0, 484.0, 53.914666355615175, 728.0059489248936, 9.108630155782642], "isController": false}, {"data": ["POST /api/parse 404", 312, 0, 0.0, 112.09935897435895, 102, 169, 109.0, 123.69999999999999, 132.34999999999997, 147.61, 2.6235683893644577, 0.964712886913271, 0.5739055851734751], "isController": false}, {"data": ["GET /answer фильтр", 6475, 0, 0.0, 52.25235521235522, 4, 478, 37.0, 122.0, 155.19999999999982, 233.23999999999978, 53.962830235852984, 2875.1078947334154, 13.069122947745646], "isController": false}, {"data": ["POST /api/tasks", 825, 0, 0.0, 3.311515151515152, 0, 48, 2.0, 6.0, 10.0, 30.74000000000001, 6.883891693437357, 2.5142094345821686, 2.4634602898535607], "isController": false}, {"data": ["GET /api/file-results", 6461, 0, 0.0, 3.8356291595728274, 0, 278, 2.0, 7.0, 12.0, 28.0, 53.90635429181685, 1248.2285383084702, 9.26515464390602], "isController": false}, {"data": ["GET /answer/history", 6473, 0, 0.0, 45.770585509037645, 0, 417, 31.0, 115.0, 145.29999999999927, 225.52000000000044, 53.96955093464957, 1769.8285227315362, 11.378299035230702], "isController": false}, {"data": ["POST /api/parse/batch", 226, 0, 0.0, 1051.0353982300887, 753, 1555, 1035.0, 1219.9, 1297.6, 1520.459999999999, 1.8830665655698777, 43.646909135789095, 0.42542801228159344], "isController": false}, {"data": ["GET /api/tasks/{id}?wait", 825, 0, 0.0, 284.15030303030306, 118, 672, 278.0, 389.0, 431.69999999999993, 528.3600000000001, 6.872995376348565, 41.97968300912234, 1.3759414571791562], "isController": false}, {"data": ["POST /api/parse", 6249, 0, 0.0, 182.78956633061273, 107, 579, 173.0, 249.0, 286.0, 375.0, 52.04464062630132, 68.7620779154868, 11.32862926313817], "isController": false}]}, function(index, item){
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
    createTable($("#top5ErrorsBySamplerTable"), {"supportsControllersDiscrimination": false, "overall": {"data": ["Total", 40798, 0, "", "", "", "", "", "", "", "", "", ""], "isController": false}, "titles": ["Sample", "#Samples", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors"], "items": [{"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}]}, function(index, item){
        return item;
    }, [[0, 0]], 0);

});
