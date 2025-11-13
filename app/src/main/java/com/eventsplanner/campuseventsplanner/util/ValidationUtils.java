package com.eventsplanner.campuseventsplanner.util;

import java.util.Date;

public class ValidationUtils {

    public static boolean isFutureDateTime(Date dateTime) {
        if (dateTime == null) return false;
        return dateTime.after(new Date());
    }

    public static boolean isValidDuration(int duration) {
        return duration > 0 && duration <= 480; // Max 8 hours
    }

    public static boolean isValidTitle(String title) {
        return title != null && title.trim().length() >= 3 && title.trim().length() <= 100;
    }

    public static boolean isValidDescription(String description) {
        return description == null || description.trim().length() <= 500;
    }

    public static boolean isValidLocation(String location) {
        return location != null && location.trim().length() >= 3 && location.trim().length() <= 100;
    }
}