package com.flotilla.app.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.flotilla.app.R;
import com.flotilla.app.utils.ApiClient;
import com.flotilla.app.utils.SessionManager;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class PhotoPreviewActivity extends AppCompatActivity {

    private static final String TAG = "PhotoPreview";

    private ImageView ivPreview;
    private EditText etOdometer, etNotes;
    private Spinner spinnerFuel;
    private Button btnSubmit, btnRetake;
    private ProgressBar progressUpload;
    private TextView tvUploadStatus;

    private String photoPath;
    private SessionManager sessionManager;

    private final String[] fuelLevels = {"Selecciona nivel", "Lleno (F)", "3/4", "1/2", "1/4", "Vacío (E)"};
    private final String[] fuelValues = {"", "full", "3/4", "1/2", "1/4", "empty"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo_preview);

        sessionManager = new SessionManager(this);

        photoPath = getIntent().getStringExtra("photo_path");
        if (photoPath == null) {
            Toast.makeText(this, "Error: no se encontró la foto", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        displayPhoto();
        readOdometerWithAI();
    }

    private void initViews() {
        ivPreview = findViewById(R.id.ivPreview);
        etOdometer = findViewById(R.id.etOdometer);
        etNotes = findViewById(R.id.etNotes);
        spinnerFuel = findViewById(R.id.spinnerFuel);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnRetake = findViewById(R.id.btnRetake);
        progressUpload = findViewById(R.id.progressUpload);
        tvUploadStatus = findViewById(R.id.tvUploadStatus);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, fuelLevels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFuel.setAdapter(adapter);

        btnSubmit.setOnClickListener(v -> validateAndUpload());
        btnRetake.setOnClickListener(v -> {
            startActivity(new Intent(this, CameraActivity.class));
            finish();
        });
    }

    private void displayPhoto() {
        ivPreview.setImageBitmap(BitmapFactory.decodeFile(photoPath));
    }

    /**
     * Comprime la foto antes de enviarla al servidor.
     * Las fotos de cámara pueden pesar 5-10MB, las comprimimos a ~200KB
     * para que suban rápido y Claude las procese rápido.
     */
    private File compressPhoto(String originalPath) {
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 2; // Reducir a la mitad
            Bitmap bitmap = BitmapFactory.decodeFile(originalPath, options);

            if (bitmap == null) return new File(originalPath);

            // Redimensionar si es muy grande
            int maxDim = 1200;
            int w = bitmap.getWidth();
            int h = bitmap.getHeight();
            if (w > maxDim || h > maxDim) {
                float scale = Math.min((float) maxDim / w, (float) maxDim / h);
                bitmap = Bitmap.createScaledBitmap(bitmap, (int)(w * scale), (int)(h * scale), true);
            }

            File compressed = new File(getCacheDir(), "odo_compressed.jpg");
            FileOutputStream fos = new FileOutputStream(compressed);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 75, fos);
            fos.close();
            bitmap.recycle();

            Log.d(TAG, "Foto comprimida: " + new File(originalPath).length() / 1024 + "KB -> " + compressed.length() / 1024 + "KB");
            return compressed;

        } catch (Exception e) {
            Log.e(TAG, "Error comprimiendo foto", e);
            return new File(originalPath);
        }
    }

    /**
     * Envía la foto comprimida al servidor donde Claude Vision la lee.
     */
    private void readOdometerWithAI() {
        tvUploadStatus.setVisibility(View.VISIBLE);
        tvUploadStatus.setText("Analizando foto con IA...");
        tvUploadStatus.setTextColor(getResources().getColor(R.color.text_secondary, null));
        progressUpload.setVisibility(View.VISIBLE);
        progressUpload.setIndeterminate(true);
        btnSubmit.setEnabled(false);
        btnRetake.setEnabled(false);

        // Comprimir foto para envío rápido
        File compressedPhoto = compressPhoto(photoPath);
        Log.d(TAG, "Enviando foto a read_odometer.php (" + compressedPhoto.length() / 1024 + "KB)");

        Map<String, String> fields = new HashMap<>();
        fields.put("action", "read");

        ApiClient.uploadMultipart("read_odometer.php", fields, compressedPhoto, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                progressUpload.setVisibility(View.GONE);
                btnSubmit.setEnabled(true);
                btnRetake.setEnabled(true);

                Log.d(TAG, "Respuesta AI: " + response.toString());

                try {
                    if (response.has("odometer") && !response.isNull("odometer")) {
                        int odometer = response.getInt("odometer");
                        String fuel = response.optString("fuel", null);

                        etOdometer.setText(String.valueOf(odometer));
                        tvUploadStatus.setText("Odómetro detectado: " + String.format("%,d", odometer) + " km");
                        tvUploadStatus.setTextColor(getResources().getColor(R.color.success_green, null));

                        if (fuel != null && !fuel.isEmpty()) {
                            selectFuelLevel(fuel);
                        }
                    } else {
                        tvUploadStatus.setText("No se pudo leer. Ingrésalo manualmente.");
                        tvUploadStatus.setTextColor(getResources().getColor(R.color.warning_orange, null));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error parseando", e);
                    tvUploadStatus.setText("Error leyendo respuesta. Ingresa manualmente.");
                    tvUploadStatus.setTextColor(getResources().getColor(R.color.warning_orange, null));
                }
            }

            @Override
            public void onError(String errorMessage) {
                progressUpload.setVisibility(View.GONE);
                btnSubmit.setEnabled(true);
                btnRetake.setEnabled(true);

                Log.e(TAG, "Error AI: " + errorMessage);
                tvUploadStatus.setText("Error: " + errorMessage + ". Ingresa el valor manualmente.");
                tvUploadStatus.setTextColor(getResources().getColor(R.color.warning_orange, null));
            }
        });
    }

    private void selectFuelLevel(String fuel) {
        int pos = 0;
        switch (fuel.toLowerCase().trim()) {
            case "full":  pos = 1; break;
            case "3/4":   pos = 2; break;
            case "1/2":   pos = 3; break;
            case "1/4":   pos = 4; break;
            case "empty": pos = 5; break;
        }
        if (pos > 0) spinnerFuel.setSelection(pos);
    }

    private void validateAndUpload() {
        String odometerStr = etOdometer.getText().toString().trim();
        if (odometerStr.isEmpty()) { etOdometer.setError("Ingresa la lectura del odómetro"); return; }

        int odometer;
        try { odometer = Integer.parseInt(odometerStr.replace(",", "").replace(".", "")); }
        catch (NumberFormatException e) { etOdometer.setError("Ingresa un número válido"); return; }

        if (spinnerFuel.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Selecciona el nivel de combustible", Toast.LENGTH_SHORT).show();
            return;
        }

        showUploading(true);
        tvUploadStatus.setText("Subiendo registro...");
        tvUploadStatus.setTextColor(getResources().getColor(R.color.text_secondary, null));

        String date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());

        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("driver_id", sessionManager.getDriverDocId());
        fields.put("driver_name", sessionManager.getUserName());
        fields.put("vehicle_id", sessionManager.getVehicleId());
        fields.put("vehicle_plate", sessionManager.getVehiclePlate());
        fields.put("odometer_km", String.valueOf(odometer));
        fields.put("fuel_level", fuelValues[spinnerFuel.getSelectedItemPosition()]);
        fields.put("notes", etNotes.getText().toString().trim());
        fields.put("record_date", date);

        ApiClient.uploadMultipart("upload_record.php", fields, new File(photoPath), new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                Toast.makeText(PhotoPreviewActivity.this, "Registro guardado exitosamente", Toast.LENGTH_LONG).show();
                new File(photoPath).delete();
                Intent intent = new Intent(PhotoPreviewActivity.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                finish();
            }
            @Override
            public void onError(String msg) {
                showUploading(false);
                Toast.makeText(PhotoPreviewActivity.this, "Error: " + msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showUploading(boolean up) {
        progressUpload.setVisibility(up ? View.VISIBLE : View.GONE);
        tvUploadStatus.setVisibility(View.VISIBLE);
        btnSubmit.setEnabled(!up);
        btnRetake.setEnabled(!up);
        etOdometer.setEnabled(!up);
        etNotes.setEnabled(!up);
        spinnerFuel.setEnabled(!up);
    }
}
