package com.flotilla.app.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.flotilla.app.R;
import com.flotilla.app.utils.ApiClient;
import com.flotilla.app.utils.NotificationHelper;
import com.flotilla.app.utils.SessionManager;

import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {

    private SessionManager sessionManager;
    private TextView tvGreeting, tvVehicle, tvTodayStatus, tvLastOdometer, tvLastDate;
    private Button btnTakePhoto;
    private CardView cardLastRecord;
    private ImageView ivLastPhoto;
    private LinearLayout layoutNoRecord;

    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) NotificationHelper.scheduleDailyReminder(this);
            });

    private final ActivityResultLauncher<String> cameraPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) openCamera();
                else Toast.makeText(this, "Se necesita permiso de cámara", Toast.LENGTH_LONG).show();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        sessionManager = new SessionManager(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) getSupportActionBar().setTitle("Flotilla App");

        initViews();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadDashboard();
    }

    private void initViews() {
        tvGreeting = findViewById(R.id.tvGreeting);
        tvVehicle = findViewById(R.id.tvVehicle);
        tvTodayStatus = findViewById(R.id.tvTodayStatus);
        tvLastOdometer = findViewById(R.id.tvLastOdometer);
        tvLastDate = findViewById(R.id.tvLastDate);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        cardLastRecord = findViewById(R.id.cardLastRecord);
        ivLastPhoto = findViewById(R.id.ivLastPhoto);
        layoutNoRecord = findViewById(R.id.layoutNoRecord);
        btnTakePhoto.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                openCamera();
            else cameraPermLauncher.launch(Manifest.permission.CAMERA);
        });
    }

    private void loadDashboard() {
        String plate = sessionManager.getVehiclePlate();
        tvVehicle.setText(plate != null && !plate.isEmpty() ? "Vehículo: " + plate : "Sin vehículo asignado");

        // Cargar nombre actualizado desde el servidor
        String driverId = sessionManager.getDriverDocId();
        ApiClient.get("records.php?driver_id=" + driverId + "&action=profile", new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                try {
                    if (response.has("name")) {
                        String name = response.getString("name");
                        sessionManager.updateName(name);
                        tvGreeting.setText("Hola, " + name.split(" ")[0] + "!");

                        // Actualizar vehículo también
                        String vPlate = response.optString("vehicle_plate", "");
                        if (!vPlate.isEmpty()) {
                            sessionManager.setVehicleInfo(
                                    response.optString("vehicle_id", ""),
                                    vPlate
                            );
                            tvVehicle.setText("Vehículo: " + vPlate);
                        }
                    }
                } catch (Exception e) {
                    String name = sessionManager.getUserName();
                    tvGreeting.setText("Hola, " + (name != null && !name.isEmpty() ? name.split(" ")[0] : "Conductor") + "!");
                }
            }

            @Override
            public void onError(String errorMessage) {
                String name = sessionManager.getUserName();
                tvGreeting.setText("Hola, " + (name != null && !name.isEmpty() ? name.split(" ")[0] : "Conductor") + "!");
            }
        });

        checkTodayStatus();
        loadLastRecord();
    }

    private void checkTodayStatus() {
        String driverId = sessionManager.getDriverDocId();

        ApiClient.get("records.php?driver_id=" + driverId + "&action=today", new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                try {
                    boolean hasRecord = response.getBoolean("has_record_today");
                    if (hasRecord) {
                        JSONObject record = response.getJSONObject("record");
                        int odo = record.getInt("odometer_km");
                        int dailyKm = record.getInt("daily_km");
                        tvTodayStatus.setText("Foto enviada hoy\nOdómetro: " + String.format("%,d", odo) + " km"
                                + (dailyKm > 0 ? "\nRecorrido hoy: " + String.format("%,d", dailyKm) + " km" : ""));
                        tvTodayStatus.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.success_green));
                        btnTakePhoto.setText("Actualizar foto de hoy");
                    } else {
                        tvTodayStatus.setText("Pendiente: foto del odómetro");
                        tvTodayStatus.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.warning_orange));
                        btnTakePhoto.setText("Tomar foto del odómetro");
                    }
                } catch (Exception e) {
                    tvTodayStatus.setText("Error cargando estado");
                }
            }

            @Override
            public void onError(String errorMessage) {
                tvTodayStatus.setText("Sin conexión al servidor");
            }
        });
    }

    private void loadLastRecord() {
        String driverId = sessionManager.getDriverDocId();

        ApiClient.get("records.php?driver_id=" + driverId + "&action=last", new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                try {
                    if (response.isNull("record")) {
                        cardLastRecord.setVisibility(View.GONE);
                        layoutNoRecord.setVisibility(View.VISIBLE);
                        return;
                    }

                    JSONObject record = response.getJSONObject("record");
                    cardLastRecord.setVisibility(View.VISIBLE);
                    layoutNoRecord.setVisibility(View.GONE);

                    int odo = record.getInt("odometer_km");
                    String date = record.getString("record_date");
                    String photoUrl = record.optString("photo_url", "");

                    tvLastOdometer.setText(String.format("%,d km", odo));
                    tvLastDate.setText(date);

                    if (!photoUrl.isEmpty()) {
                        Glide.with(MainActivity.this).load(photoUrl).centerCrop().into(ivLastPhoto);
                    }
                } catch (Exception e) {
                    cardLastRecord.setVisibility(View.GONE);
                    layoutNoRecord.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorMessage) {
                cardLastRecord.setVisibility(View.GONE);
                layoutNoRecord.setVisibility(View.VISIBLE);
            }
        });
    }

    private void openCamera() { startActivity(new Intent(this, CameraActivity.class)); }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) { getMenuInflater().inflate(R.menu.menu_main, menu); return true; }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_history) { startActivity(new Intent(this, HistoryActivity.class)); return true; }
        else if (id == R.id.action_logout) {
            sessionManager.logout();
            NotificationHelper.cancelReminder(this);
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
