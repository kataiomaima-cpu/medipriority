package com.medipriority.dto;

import com.medipriority.entity.Specialty;
import com.medipriority.util.SpecialtyStyle;

/** Une ligne du tableau des spécialités, prête à être affichée par la JSP. */
public class SpecialtyRow {
    private final Long id;
    private final String idText;          // 0001
    private final String name;
    private final String description;
    private final String icon;            // identifiant de l'icône (sprite SVG)
    private final String color;
    private final long slotCount;         // créneaux à venir
    private final long freeCount;         // dont libres
    private final boolean active;         // "Active" = au moins un créneau à venir

    public SpecialtyRow(Specialty s, long slotCount, long freeCount) {
        this.id = s.getId();
        this.idText = String.format("%04d", s.getId());
        this.name = s.getName();
        this.description = s.getDescription() == null ? "" : s.getDescription();
        this.icon = SpecialtyStyle.icon(s.getName());
        this.color = SpecialtyStyle.color(s.getName());
        this.slotCount = slotCount;
        this.freeCount = freeCount;
        this.active = slotCount > 0;
    }

    public Long getId() { return id; }
    public String getIdText() { return idText; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getIcon() { return icon; }
    public String getColor() { return color; }
    public long getSlotCount() { return slotCount; }
    public long getFreeCount() { return freeCount; }
    public boolean isActive() { return active; }
}
