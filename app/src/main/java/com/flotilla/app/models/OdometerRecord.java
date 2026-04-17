package com.flotilla.app.models;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;
import java.io.Serializable;

public class OdometerRecord implements Serializable {
    @DocumentId
    private String id;
    private String driverId;
    private String driverName;
    private String vehicleId;
    private String vehiclePlate;
    private String photoUrl;         // URL de la foto en Firebase Storage
    private int odometerKm;          // Lectura del odómetro
    private int dailyKm;             // Km recorridos en el día (calculado)
    private String fuelLevel;        // Nivel de combustible: "full", "3/4", "1/2", "1/4", "empty"
    private String notes;            // Notas opcionales del conductor
    private double latitude;         // Ubicación donde se tomó la foto
    private double longitude;
    @ServerTimestamp
    private Timestamp timestamp;
    private String date;             // Fecha en formato "yyyy-MM-dd" para consultas

    public OdometerRecord() {}

    // Getters y Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getDriverId() { return driverId; }
    public void setDriverId(String driverId) { this.driverId = driverId; }

    public String getDriverName() { return driverName; }
    public void setDriverName(String driverName) { this.driverName = driverName; }

    public String getVehicleId() { return vehicleId; }
    public void setVehicleId(String vehicleId) { this.vehicleId = vehicleId; }

    public String getVehiclePlate() { return vehiclePlate; }
    public void setVehiclePlate(String vehiclePlate) { this.vehiclePlate = vehiclePlate; }

    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }

    public int getOdometerKm() { return odometerKm; }
    public void setOdometerKm(int odometerKm) { this.odometerKm = odometerKm; }

    public int getDailyKm() { return dailyKm; }
    public void setDailyKm(int dailyKm) { this.dailyKm = dailyKm; }

    public String getFuelLevel() { return fuelLevel; }
    public void setFuelLevel(String fuelLevel) { this.fuelLevel = fuelLevel; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
}
