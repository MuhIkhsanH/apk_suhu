var exec = require('cordova/exec');

var TemperatureService = {
    startService: function (success, error) {
        exec(success, error, 'TemperatureService', 'startService', []);
    },
    stopService: function (success, error) {
        exec(success, error, 'TemperatureService', 'stopService', []);
    },
    getTemperature: function (success, error) {
        exec(success, error, 'TemperatureService', 'getTemperature', []);
    }
};

module.exports = TemperatureService;
