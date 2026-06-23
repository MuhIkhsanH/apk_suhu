package com.aplikasiku.plugin;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.BatteryManager;
import android.os.Build;
import android.os.IBinder;
import androidx.core.app.NotificationCompat;

public class TemperatureForegroundService extends Service {
    private static final String CHANNEL_ID = "TemperatureServiceChannel";
    private static final int NOTIFICATION_ID = 1001;

    private static float currentTemperature = 0.0f;
    private static boolean isServiceRunning = false;

    private BroadcastReceiver batteryReceiver;
    private NotificationManager notificationManager;

    public static float getCurrentTemperature() {
        return currentTemperature;
    }

    public static boolean isRunning() {
        return isServiceRunning;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        createNotificationChannel();
        registerBatteryReceiver();
        isServiceRunning = true;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Build initial notification
        Notification notification = buildNotification("Membaca suhu...");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        // Trigger an immediate reading if possible
        updateTemperatureReading();

        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        isServiceRunning = false;
        if (batteryReceiver != null) {
            unregisterReceiver(batteryReceiver);
        }
        stopForeground(true);
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Pemantau Suhu Baterai",
                    NotificationManager.IMPORTANCE_LOW);
            serviceChannel.setDescription("Menampilkan suhu perangkat secara real-time di area notifikasi.");
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(serviceChannel);
            }
        }
    }

    private Notification buildNotification(String text) {
        Intent notificationIntent = new Intent(this, getApplication().getClass());
        // Using FLAG_IMMUTABLE is required for newer Android versions
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // We use system resources for a default icon to keep the plugin self-contained
        int iconId = getApplication().getResources().getIdentifier("ic_launcher", "mipmap",
                getApplication().getPackageName());
        if (iconId == 0) {
            iconId = android.R.drawable.ic_dialog_info;
        }

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Suhu Perangkat")
                .setContentText(text)
                .setSmallIcon(iconId)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build();
    }

    private void registerBatteryReceiver() {
        batteryReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (Intent.ACTION_BATTERY_CHANGED.equals(intent.getAction())) {
                    int rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
                    currentTemperature = rawTemp / 10.0f;

                    String text = String.format("Suhu saat ini: %.1f°C", currentTemperature);
                    Notification notification = buildNotification(text);
                    if (notificationManager != null) {
                        notificationManager.notify(NOTIFICATION_ID, notification);
                    }
                }
            }
        };
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        registerReceiver(batteryReceiver, filter);
    }

    private void updateTemperatureReading() {
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent batteryStatus = registerReceiver(null, filter);
        if (batteryStatus != null) {
            int rawTemp = batteryStatus.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
            currentTemperature = rawTemp / 10.0f;
            String text = String.format("Suhu saat ini: %.1f°C", currentTemperature);
            Notification notification = buildNotification(text);
            if (notificationManager != null) {
                notificationManager.notify(NOTIFICATION_ID, notification);
            }
        }
    }
}
