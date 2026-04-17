package com.flotilla.app.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.flotilla.app.utils.NotificationHelper;
import com.flotilla.app.utils.SessionManager;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Se ejecuta todos los días a las 7:00 PM.
 * Verifica si el conductor ya envió la foto del odómetro hoy.
 * Si no la ha enviado, muestra una notificación de recordatorio.
 */
public class ReminderReceiver extends BroadcastReceiver {

    private static final String TAG = "ReminderReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        SessionManager session = new SessionManager(context);

        if (!session.isLoggedIn()) {
            return;
        }

        String driverId = session.getDriverDocId();
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        // Verificar en Firestore si ya existe un registro para hoy
        FirebaseFirestore.getInstance()
                .collection("odometer_records")
                .whereEqualTo("driverId", driverId)
                .whereEqualTo("date", today)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    if (querySnapshot.isEmpty()) {
                        // No hay registro de hoy -> notificar
                        Log.d(TAG, "No se encontró registro de hoy. Enviando notificación.");
                        NotificationHelper.showReminderNotification(context);
                    } else {
                        Log.d(TAG, "El conductor ya envió su foto hoy.");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error verificando registro", e);
                    // En caso de error, mejor notificar por precaución
                    NotificationHelper.showReminderNotification(context);
                });
    }
}
