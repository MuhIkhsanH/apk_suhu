document.addEventListener('deviceready', onDeviceReady, false);

const tempValue = document.getElementById('temp-value');
const tempStatus = document.getElementById('temp-status');
const tempGauge = document.getElementById('temp-gauge');
const serviceBadge = document.getElementById('service-badge');
const serviceBadgeText = document.getElementById('service-badge-text');
const btnToggleService = document.getElementById('btn-toggle-service');
const cordovaStatusText = document.getElementById('cordova-status-text');
const deviceReadyEl = document.getElementById('deviceready');

let isServiceRunning = false;
let updateInterval = null;

function onDeviceReady() {
    console.log('Cordova is ready!');
    deviceReadyEl.classList.add('ready');
    cordovaStatusText.textContent = "Sistem Siap";
    
    // Initial fetch
    refreshData();
    
    // Periodically refresh the data every 2 seconds
    updateInterval = setInterval(refreshData, 2000);
    
    // Setup button listener
    btnToggleService.addEventListener('click', toggleService);
}

function refreshData() {
    if (!window.cordova || !window.cordova.plugins || !window.cordova.plugins.TemperatureService) {
        tempValue.textContent = "??";
        tempStatus.textContent = "Plugin Tidak Siap";
        return;
    }

    window.cordova.plugins.TemperatureService.getTemperature(
        function (data) {
            updateUI(data.temperature, data.isRunning);
        },
        function (error) {
            console.error("Gagal mengambil suhu:", error);
        }
    );
}

function updateUI(temperature, isRunning) {
    isServiceRunning = isRunning;
    
    // Update temperature value
    if (temperature > 0) {
        tempValue.textContent = temperature.toFixed(1);
    } else {
        tempValue.textContent = "--";
    }

    // Determine state/color
    tempGauge.className = "temp-gauge-inner"; // reset
    if (temperature === 0) {
        tempGauge.classList.add('state-normal');
        tempStatus.textContent = "Membaca...";
    } else if (temperature < 30) {
        tempGauge.classList.add('state-cool');
        tempStatus.textContent = "Dingin";
    } else if (temperature >= 30 && temperature < 38) {
        tempGauge.classList.add('state-normal');
        tempStatus.textContent = "Normal";
    } else if (temperature >= 38 && temperature < 43) {
        tempGauge.classList.add('state-warm');
        tempStatus.textContent = "Hangat";
    } else {
        tempGauge.classList.add('state-hot');
        tempStatus.textContent = "Panas!";
    }

    // Update Notification Service Status
    if (isRunning) {
        serviceBadge.classList.add('active');
        serviceBadgeText.textContent = "Aktif";
        btnToggleService.textContent = "Matikan Notifikasi";
        btnToggleService.className = "control-btn btn-stop";
    } else {
        serviceBadge.classList.remove('active');
        serviceBadgeText.textContent = "Nonaktif";
        btnToggleService.textContent = "Aktifkan Notifikasi";
        btnToggleService.className = "control-btn btn-start";
    }
}

function toggleService() {
    if (!window.cordova || !window.cordova.plugins || !window.cordova.plugins.TemperatureService) {
        alert("Plugin tidak terdeteksi.");
        return;
    }

    if (isServiceRunning) {
        window.cordova.plugins.TemperatureService.stopService(
            function (response) {
                console.log(response);
                refreshData();
            },
            function (error) {
                alert("Gagal mematikan layanan: " + error);
            }
        );
    } else {
        window.cordova.plugins.TemperatureService.startService(
            function (response) {
                console.log(response);
                refreshData();
            },
            function (error) {
                alert("Gagal menyalakan layanan: " + error);
            }
        );
    }
}
