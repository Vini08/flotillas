package com.flotilla.app.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.flotilla.app.R;
import com.flotilla.app.models.OdometerRecord;

import java.util.List;

public class RecordAdapter extends RecyclerView.Adapter<RecordAdapter.ViewHolder> {

    private final List<OdometerRecord> records;
    private final Context context;

    public RecordAdapter(List<OdometerRecord> records, Context context) {
        this.records = records;
        this.context = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_record, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        OdometerRecord record = records.get(position);

        holder.tvDate.setText(record.getDate() != null ? record.getDate() : "--");
        holder.tvOdometer.setText(String.format("%,d km", record.getOdometerKm()));
        holder.tvVehicle.setText(record.getVehiclePlate() != null
                ? record.getVehiclePlate() : "");

        // Nivel de combustible con emoji
        String fuelDisplay = getFuelDisplay(record.getFuelLevel());
        holder.tvFuel.setText(fuelDisplay);

        // Calcular km diarios si hay registro anterior
        if (position < records.size() - 1) {
            int prevOdo = records.get(position + 1).getOdometerKm();
            int dailyKm = record.getOdometerKm() - prevOdo;
            if (dailyKm >= 0) {
                holder.tvDailyKm.setText("+" + String.format("%,d", dailyKm) + " km hoy");
                holder.tvDailyKm.setVisibility(View.VISIBLE);
            } else {
                holder.tvDailyKm.setVisibility(View.GONE);
            }
        } else {
            holder.tvDailyKm.setVisibility(View.GONE);
        }

        // Foto miniatura
        if (record.getPhotoUrl() != null && !record.getPhotoUrl().isEmpty()) {
            Glide.with(context)
                    .load(record.getPhotoUrl())
                    .centerCrop()
                    .into(holder.ivThumbnail);
            holder.ivThumbnail.setVisibility(View.VISIBLE);
        } else {
            holder.ivThumbnail.setVisibility(View.GONE);
        }

        // Notas
        if (record.getNotes() != null && !record.getNotes().isEmpty()) {
            holder.tvNotes.setText(record.getNotes());
            holder.tvNotes.setVisibility(View.VISIBLE);
        } else {
            holder.tvNotes.setVisibility(View.GONE);
        }
    }

    private String getFuelDisplay(String level) {
        if (level == null) return "";
        switch (level) {
            case "full": return "⛽ Lleno";
            case "3/4": return "⛽ 3/4";
            case "1/2": return "⛽ 1/2";
            case "1/4": return "⛽ 1/4";
            case "empty": return "⛽ Vacío";
            default: return "";
        }
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate, tvOdometer, tvVehicle, tvFuel, tvDailyKm, tvNotes;
        ImageView ivThumbnail;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvOdometer = itemView.findViewById(R.id.tvOdometer);
            tvVehicle = itemView.findViewById(R.id.tvVehicle);
            tvFuel = itemView.findViewById(R.id.tvFuel);
            tvDailyKm = itemView.findViewById(R.id.tvDailyKm);
            tvNotes = itemView.findViewById(R.id.tvNotes);
            ivThumbnail = itemView.findViewById(R.id.ivThumbnail);
        }
    }
}
