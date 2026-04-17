package com.flotilla.app.receivers;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.flotilla.app.utils.NotificationHelper;
import com.flotilla.app.utils.SessionManager;

/**
 * Re-programa la alarma de recordatorio después de reiniciar el dispositivo.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            SessionManager session = new SessionManager(context);
            if (session.isLoggedIn()) {
                NotificationHelper.scheduleDailyReminder(context);
            }
        }
    }
}
