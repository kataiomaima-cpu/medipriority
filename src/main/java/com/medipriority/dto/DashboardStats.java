package com.medipriority.dto;

/** Statistiques simples du tableau de bord admin. */
public class DashboardStats {
    private long specialties;
    private long availableSlots;
    private long waiting;        // demandes dans la file
    private long planned;        // rendez-vous planifiés
    private long totalRequests;
    private long urgent, high, medium, low;   // file d'attente par priorité

    public long getSpecialties() { return specialties; }
    public void setSpecialties(long v) { this.specialties = v; }
    public long getAvailableSlots() { return availableSlots; }
    public void setAvailableSlots(long v) { this.availableSlots = v; }
    public long getWaiting() { return waiting; }
    public void setWaiting(long v) { this.waiting = v; }
    public long getPlanned() { return planned; }
    public void setPlanned(long v) { this.planned = v; }
    public long getTotalRequests() { return totalRequests; }
    public void setTotalRequests(long v) { this.totalRequests = v; }
    public long getUrgent() { return urgent; }
    public void setUrgent(long v) { this.urgent = v; }
    public long getHigh() { return high; }
    public void setHigh(long v) { this.high = v; }
    public long getMedium() { return medium; }
    public void setMedium(long v) { this.medium = v; }
    public long getLow() { return low; }
    public void setLow(long v) { this.low = v; }
}
