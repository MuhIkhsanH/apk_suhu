package com.aplikasiku.plugin;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import org.apache.cordova.CallbackContext;
import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.PluginResult;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class TemperatureService extends CordovaPlugin {
    private static final String START_SERVICE = "startService";
    private static final String STOP_SERVICE = "stopService";
    private static final String GET_TEMPERATURE = "getTemperature";
    private static final int NOTIFICATION_PERMISSION_REQ_CODE = 2001;

    private CallbackContext permissionCallbackContext;

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        Context context = this.cordova.getActivity().getApplicationContext();

        if (START_SERVICE.equals(action)) {
            if (Build.VERSION.SDK_INT >= 33) { // Android 13+
                if (!cordova.hasPermission(Manifest.permission.POST_NOTIFICATIONS)) {
                    permissionCallbackContext = callbackContext;
                    cordova.requestPermission(this, NOTIFICATION_PERMISSION_REQ_CODE,
                            Manifest.permission.POST_NOTIFICATIONS);
                    return true;
                }
            }
            startForegroundServiceInternal(context, callbackContext);
            return true;
        } else if (STOP_SERVICE.equals(action)) {
            Intent serviceIntent = new Intent(context, TemperatureForegroundService.class);
            context.stopService(serviceIntent);
            callbackContext.success("Service stopped");
            return true;
        } else if (GET_TEMPERATURE.equals(action)) {
            float temp = TemperatureForegroundService.getCurrentTemperature();
            boolean isRunning = TemperatureForegroundService.isRunning();

            // If the service is not running, try reading the temperature once using
            // standard Android APIs
            if (!isRunning || temp == 0.0f) {
                IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
                Intent batteryStatus = context.registerReceiver(null, filter);
                if (batteryStatus != null) {
                    int rawTemp = batteryStatus.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE, 0);
                    temp = rawTemp / 10.0f;
                }
            }

            JSONObject result = new JSONObject();
            result.put("temperature", temp);
            result.put("isRunning", isRunning);
            callbackContext.success(result);
            return true;
        }
        return false;
    }

    private void startForegroundServiceInternal(Context context, CallbackContext callbackContext) {
        try {
            Intent serviceIntent = new Intent(context, TemperatureForegroundService.class);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent);
            } else {
                context.startService(serviceIntent);
            }
            callbackContext.success("Service started");
        } catch (Exception e) {
            callbackContext.error("Failed to start service: " + e.getMessage());
        }
    }

    @Override
    public void onRequestPermissionResult(int requestCode, String[] permissions, int[] grantResults)
            throws JSONException {
        if (requestCode == NOTIFICATION_PERMISSION_REQ_CODE && permissionCallbackContext != null) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Context context = this.cordova.getActivity().getApplicationContext();
                startForegroundServiceInternal(context, permissionCallbackContext);
            } else {
                permissionCallbackContext.error("Notification permission denied. Cannot start foreground service.");
            }
            permissionCallbackContext = null;
        }
    }
}
