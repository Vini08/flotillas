package com.flotilla.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;

import com.flotilla.app.R;
import com.flotilla.app.utils.ApiClient;
import com.flotilla.app.utils.NotificationHelper;
import com.flotilla.app.utils.SessionManager;

import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {

    private EditText etUser, etPassword;
    private Button btnLogin;
    private ProgressBar progressBar;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        sessionManager = new SessionManager(this);

        etUser = findViewById(R.id.etEmail);       // Reutilizamos el campo, ahora acepta user o email
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);

        // Cambiar hint para aceptar usuario o email
        etUser.setHint("Usuario o correo electrónico");

        String savedEmail = sessionManager.getUserEmail();
        if (!savedEmail.isEmpty()) etUser.setText(savedEmail);

        btnLogin.setOnClickListener(v -> attemptLogin());

        tvForgotPassword.setOnClickListener(v -> {
            Toast.makeText(this, "Contacta al administrador para restablecer tu contraseña", Toast.LENGTH_LONG).show();
        });
    }

    private void attemptLogin() {
        String user = etUser.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (user.isEmpty()) {
            etUser.setError("Ingresa tu usuario o email");
            return;
        }
        if (password.isEmpty()) {
            etPassword.setError("Ingresa tu contraseña");
            return;
        }

        showLoading(true);

        try {
            JSONObject body = new JSONObject();
            body.put("user", user);
            body.put("password", password);

            ApiClient.post("login.php", body, new ApiClient.ApiCallback() {
                @Override
                public void onSuccess(JSONObject response) {
                    showLoading(false);
                    try {
                        JSONObject driver = response.getJSONObject("driver");

                        String driverId = String.valueOf(driver.getInt("id"));
                        String name = driver.getString("name");
                        String email = driver.optString("email", "");
                        String role = driver.getString("role");
                        String vehicleId = driver.isNull("assigned_vehicle_id") ? "" : String.valueOf(driver.getInt("assigned_vehicle_id"));
                        String vehiclePlate = driver.optString("vehicle_plate", "");

                        // Guardar sesión
                        sessionManager.createSession(driverId, name, email, role, driverId);
                        if (!vehicleId.isEmpty()) {
                            sessionManager.setVehicleInfo(vehicleId, vehiclePlate);
                        }

                        // Programar recordatorio
                        NotificationHelper.scheduleDailyReminder(LoginActivity.this);

                        // Preguntar por huella
                        askForBiometric();

                    } catch (Exception e) {
                        Toast.makeText(LoginActivity.this,
                                "Error procesando respuesta: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onError(String errorMessage) {
                    showLoading(false);
                    Toast.makeText(LoginActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                }
            });

        } catch (Exception e) {
            showLoading(false);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void askForBiometric() {
        BiometricManager biometricManager = BiometricManager.from(this);
        if (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG |
                BiometricManager.Authenticators.BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
                && !sessionManager.isBiometricEnabled()) {
            new AlertDialog.Builder(this)
                    .setTitle("Acceso con huella")
                    .setMessage("¿Deseas activar el ingreso con huella dactilar?")
                    .setPositiveButton("Sí, activar", (d, w) -> {
                        sessionManager.setBiometricEnabled(true);
                        goToMain();
                    })
                    .setNegativeButton("No, gracias", (d, w) -> goToMain())
                    .setCancelable(false).show();
        } else {
            goToMain();
        }
    }

    private void goToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void showLoading(boolean show) {
        progressBar.setVisibility(show ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!show);
        etUser.setEnabled(!show);
        etPassword.setEnabled(!show);
    }
}
