package com.flotilla.app.models;

import com.google.firebase.firestore.DocumentId;
import java.io.Serializable;

public class Vehicle implements Serializable {
    @DocumentId
    private String id;
    private String plate;        // Placa del vehículo
    private String brand;        // Marca (Toyota, Isuzu, etc.)
    private String model;        // Modelo
    private int year;            // Año
    private String type;         // Tipo (camión, pickup, etc.)
    private int lastOilChangeKm; // Km del último cambio de aceite
    private int oilChangeIntervalKm; // Cada cuántos km se cambia aceite (ej: 5000)
    private String assignedDriverId; // ID del conductor asignado
    private boolean active;

    public Vehicle() {}

    public Vehicle(String plate, String brand, String model, int year, String type,
                   int oilChangeIntervalKm) {
        this.plate = plate;
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.type = type;
        this.oilChangeIntervalKm = oilChangeIntervalKm;
        this.lastOilChangeKm = 0;
        this.active = true;
    }

    // Getters y Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPlate() { return plate; }
    public void setPlate(String plate) { this.plate = plate; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public int getLastOilChangeKm() { return lastOilChangeKm; }
    public void setLastOilChangeKm(int lastOilChangeKm) { this.lastOilChangeKm = lastOilChangeKm; }

    public int getOilChangeIntervalKm() { return oilChangeIntervalKm; }
    public void setOilChangeIntervalKm(int oilChangeIntervalKm) { this.oilChangeIntervalKm = oilChangeIntervalKm; }

    public String getAssignedDriverId() { return assignedDriverId; }
    public void setAssignedDriverId(String assignedDriverId) { this.assignedDriverId = assignedDriverId; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getDisplayName() {
        return brand + " " + model + " (" + plate + ")";
    }
}
