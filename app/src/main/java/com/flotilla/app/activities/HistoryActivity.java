package com.flotilla.app.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.flotilla.app.R;
import com.flotilla.app.adapters.RecordAdapter;
import com.flotilla.app.models.OdometerRecord;
import com.flotilla.app.utils.ApiClient;
import com.flotilla.app.utils.SessionManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private RecordAdapter adapter;
    private List<OdometerRecord> records = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Historial");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recyclerView);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RecordAdapter(records, this);
        recyclerView.setAdapter(adapter);

        loadHistory();
    }

    private void loadHistory() {
        progressBar.setVisibility(View.VISIBLE);
        SessionManager session = new SessionManager(this);
        String driverId = session.getDriverDocId();

        ApiClient.get("records.php?driver_id=" + driverId + "&action=history&limit=30", new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(JSONObject response) {
                progressBar.setVisibility(View.GONE);
                records.clear();

                try {
                    JSONArray arr = response.getJSONArray("records");
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject obj = arr.getJSONObject(i);
                        OdometerRecord record = new OdometerRecord();
                        record.setId(String.valueOf(obj.getInt("id")));
                        record.setDriverId(String.valueOf(obj.getInt("driver_id")));
                        record.setDriverName(obj.optString("driver_name", ""));
                        record.setVehiclePlate(obj.optString("vehicle_plate", ""));
                        record.setPhotoUrl(obj.optString("photo_url", ""));
                        record.setOdometerKm(obj.getInt("odometer_km"));
                        record.setDailyKm(obj.getInt("daily_km"));
                        record.setFuelLevel(obj.optString("fuel_level", ""));
                        record.setNotes(obj.optString("notes", ""));
                        record.setDate(obj.getString("record_date"));
                        records.add(record);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }

                adapter.notifyDataSetChanged();

                if (records.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    recyclerView.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String errorMessage) {
                progressBar.setVisibility(View.GONE);
                tvEmpty.setText("Error cargando historial");
                tvEmpty.setVisibility(View.VISIBLE);
            }
        });
    }
}
