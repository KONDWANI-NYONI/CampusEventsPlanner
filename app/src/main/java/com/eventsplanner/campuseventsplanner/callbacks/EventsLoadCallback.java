package com.eventsplanner.campuseventsplanner.callbacks;

import android.media.metrics.Event;

import java.util.List;

public interface EventsLoadCallback {
    void onEventsLoaded(List<Event> events);
    void onEventsLoadFailed(String errorMessage);
}