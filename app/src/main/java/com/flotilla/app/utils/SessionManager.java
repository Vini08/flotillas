package com.flotilla.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "FlotillaSession";
    private static final String KEY_IS_LOGGED_IN = "isLoggedIn";
    private static final String KEY_USER_UID = "userUid";
    private static final String KEY_USER_NAME = "userName";
    private static final String KEY_USER_EMAIL = "userEmail";
    private static final String KEY_USER_ROLE = "userRole";
    private static final String KEY_DRIVER_DOC_ID = "driverDocId";
    private static final String KEY_VEHICLE_ID = "vehicleId";
    private static final String KEY_VEHICLE_PLATE = "vehiclePlate";
    private static final String KEY_BIOMETRIC_ENABLED = "biometricEnabled";

    private final SharedPreferences prefs;
    private final SharedPreferences.Editor editor;

    public SessionManager(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        editor = prefs.edit();
    }

    public void createSession(String uid, String name, String email, String role, String driverDocId) {
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        editor.putString(KEY_USER_UID, uid);
        editor.putString(KEY_USER_NAME, name);
        editor.putString(KEY_USER_EMAIL, email);
        editor.putString(KEY_USER_ROLE, role);
        editor.putString(KEY_DRIVER_DOC_ID, driverDocId);
        editor.apply();
    }

    public void setVehicleInfo(String vehicleId, String vehiclePlate) {
        editor.putString(KEY_VEHICLE_ID, vehicleId);
        editor.putString(KEY_VEHICLE_PLATE, vehiclePlate);
        editor.apply();
    }

    public void setBiometricEnabled(boolean enabled) {
        editor.putBoolean(KEY_BIOMETRIC_ENABLED, enabled);
        editor.apply();
    }

    public boolean isBiometricEnabled() {
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false);
    }

    public boolean isLoggedIn() {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false);
    }

    public String getUserUid() { return prefs.getString(KEY_USER_UID, ""); }
    public String getUserName() { return prefs.getString(KEY_USER_NAME, ""); }
    public String getUserEmail() { return prefs.getString(KEY_USER_EMAIL, ""); }
    public String getUserRole() { return prefs.getString(KEY_USER_ROLE, "driver"); }
    public String getDriverDocId() { return prefs.getString(KEY_DRIVER_DOC_ID, ""); }
    public String getVehicleId() { return prefs.getString(KEY_VEHICLE_ID, ""); }
    public String getVehiclePlate() { return prefs.getString(KEY_VEHICLE_PLATE, ""); }

    public void logout() {
        // Mantener biometric preference pero limpiar sesión
        boolean biometric = isBiometricEnabled();
        String email = getUserEmail();
        editor.clear();
        editor.putBoolean(KEY_BIOMETRIC_ENABLED, biometric);
        editor.putString(KEY_USER_EMAIL, email);
        editor.apply();
    }

    public void updateName(String name) {
        editor.putString("userName", name);
        editor.apply();
    }
}
