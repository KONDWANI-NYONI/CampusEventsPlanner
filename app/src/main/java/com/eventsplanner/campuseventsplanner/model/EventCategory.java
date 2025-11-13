package com.eventsplanner.campuseventsplanner.model;

public enum EventCategory {
    ALL("All Events"),
    ACADEMIC("Academic"),
    SPORTS("Sports"),
    CULTURAL("Cultural"),
    TECHNICAL("Technical"),
    WORKSHOP("Workshop"),
    CAREER("Career"),
    SOCIAL("Social"),
    CEREMONY("Ceremony");

    private final String displayName;

    EventCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}