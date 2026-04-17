package com.flotilla.app.utils;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class FlotillaFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "FlotillaFCM";

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        if (remoteMessage.getData().containsKey("type")) {
            String type = remoteMessage.getData().get("type");
            if ("reminder".equals(type)) {
                NotificationHelper.showReminderNotification(this);
            }
        }

        if (remoteMessage.getNotification() != null) {
            Log.d(TAG, "Notification: " + remoteMessage.getNotification().getBody());
        }
    }

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "FCM Token: " + token);
        // Aquí se puede guardar el token en Firestore para enviar notificaciones push
    }
}
