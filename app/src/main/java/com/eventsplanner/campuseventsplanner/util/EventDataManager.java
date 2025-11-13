package com.eventsplanner.campuseventsplanner.util;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.AsyncTask;
import android.util.Log;
import com.eventsplanner.campuseventsplanner.database.EventDB;
import com.eventsplanner.campuseventsplanner.database.MySQLDatabaseHelper;
import com.eventsplanner.campuseventsplanner.model.Event;
import com.eventsplanner.campuseventsplanner.model.EventCategory;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class EventDataManager {
    private static final String PREF_NAME = "events_data";
    private static final String KEY_EVENTS = "events_list";
    private static final String KEY_LAST_SYNC = "last_sync";
    private static final Gson gson = new Gson();
    private static MySQLDatabaseHelper mySQLHelper;
    private static Context appContext;

    // Database constants
    private static final String DATABASE_NAME = "CampusEvents.db";
    private static final int DATABASE_VERSION = 1;
    private static final String TABLE_EVENTS = "events";

    // Callback interface for async operations
    public interface OperationCallback {
        void onSuccess();
        void onError(String errorMessage);
    }

    // Sync callback interface
    public interface SyncCallback {
        void onSyncComplete(int eventCount);
        void onSyncError(String errorMessage);
    }

    public static void initialize(Context context) {
        appContext = context.getApplicationContext();
        mySQLHelper = new MySQLDatabaseHelper(appContext);

        // Test connection to Spring Boot backend
        boolean connected = mySQLHelper.testConnection();
        if (connected) {
            Log.d("EventDataManager", "✅ Successfully connected to Spring Boot backend");
        } else {
            Log.e("EventDataManager", "❌ Failed to connect to Spring Boot backend - using local storage only");
        }

        // Initialize local database
        getDatabase(appContext);
    }

    private static SQLiteDatabase getDatabase(Context context) {
        try {
            return SQLiteDatabase.openOrCreateDatabase(
                    context.getDatabasePath(DATABASE_NAME),
                    null
            );
        } catch (Exception e) {
            Log.e("EventDataManager", "Error opening database: " + e.getMessage());
            return SQLiteDatabase.create(null);
        }
    }

    private static void createTablesIfNotExist(SQLiteDatabase db) {
        // Simple table creation without new columns to avoid migration issues
        String createTableQuery = "CREATE TABLE IF NOT EXISTS " + TABLE_EVENTS + " (" +
                "id TEXT PRIMARY KEY, " +
                "title TEXT NOT NULL, " +
                "description TEXT, " +
                "location TEXT NOT NULL, " +
                "organizer TEXT, " +
                "date INTEGER, " +
                "time INTEGER, " +
                "duration INTEGER, " +
                "category TEXT, " +
                "image_path TEXT" +
                ")";
        db.execSQL(createTableQuery);
    }

    // Simple duplicate prevention
    private static boolean eventExistsLocally(Context context, Event event) {
        SQLiteDatabase db = getDatabase(context);
        createTablesIfNotExist(db);

        Cursor cursor = db.query(TABLE_EVENTS,
                new String[]{"id"},
                "title = ? AND location = ? AND date = ?",
                new String[]{
                        event.getTitle(),
                        event.getLocation(),
                        event.getDate() != null ? String.valueOf(event.getDate().getTime()) : "0"
                },
                null, null, null);

        boolean exists = cursor != null && cursor.getCount() > 0;
        if (cursor != null) {
            cursor.close();
        }
        db.close();

        if (exists) {
            Log.d("EventDataManager", "Event already exists: " + event.getTitle());
        }
        return exists;
    }

    // Simple sync that clears and reloads
    public static void syncWithBackend(Context context, SyncCallback callback) {
        new Thread(() -> {
            try {
                MySQLDatabaseHelper dbHelper = new MySQLDatabaseHelper(context);
                List<EventDB> backendEvents = dbHelper.getAllEvents();

                if (backendEvents != null && !backendEvents.isEmpty()) {
                    Log.d("EventDataManager", "🔄 Starting sync with " + backendEvents.size() + " backend events");

                    // Clear local events and replace with backend events
                    clearLocalEvents(context);

                    List<Event> events = convertFromEventDBList(backendEvents);
                    for (Event event : events) {
                        // Use backend ID as local ID to maintain consistency
                        String backendId = String.valueOf(event.getId());
                        event.setId(backendId);
                        saveEventToLocalDatabase(context, event);
                    }

                    Log.d("EventDataManager", "✅ Sync completed: " + events.size() + " events loaded from backend");

                    if (callback != null) {
                        callback.onSyncComplete(events.size());
                    }
                } else {
                    Log.d("EventDataManager", "ℹ️ No events from backend during sync");
                    if (callback != null) {
                        callback.onSyncComplete(0);
                    }
                }
            } catch (Exception e) {
                Log.e("EventDataManager", "❌ Sync failed: " + e.getMessage());
                if (callback != null) {
                    callback.onSyncError(e.getMessage());
                }
            }
        }).start();
    }

    // Clear all local events
    private static void clearLocalEvents(Context context) {
        SQLiteDatabase db = getDatabase(context);
        createTablesIfNotExist(db);
        db.delete(TABLE_EVENTS, null, null);
        db.close();
        Log.d("EventDataManager", "🧹 Cleared local events for sync");
    }

    // Manual sync method for UI
    public static void manualSync(Context context, SyncCallback callback) {
        Log.d("EventDataManager", "🔄 Manual sync requested");
        syncWithBackend(context, callback);
    }

    public static List<Event> loadEvents(Context context) {
        if (appContext == null) {
            initialize(context);
        }

        // Only load from local storage - no automatic background sync
        List<Event> localEvents = loadEventsFromLocal(context);
        Log.d("EventDataManager", "📥 Loaded " + localEvents.size() + " events from local storage");

        return localEvents;
    }

    public static void addEvent(Context context, Event event) {
        addEvent(context, event, null);
    }

    public static void addEvent(Context context, Event event, OperationCallback callback) {
        // Generate ID if not exists
        if (event.getId() == null || event.getId().isEmpty()) {
            event.setId(UUID.randomUUID().toString());
        }

        // Check if event already exists locally
        if (eventExistsLocally(context, event)) {
            Log.w("EventDataManager", "⏭️ Event already exists, skipping: " + event.getTitle());
            if (callback != null) {
                callback.onError("Event already exists");
            }
            return;
        }

        // First save locally to SQLite
        long result = saveEventToLocalDatabase(context, event);

        if (result != -1) {
            // Local save successful
            if (callback != null) {
                callback.onSuccess();
            }

            // Try Spring Boot sync in background
            EventDB eventDB = convertToEventDB(event);
            new AddEventToMySQLTask(callback).execute(eventDB);
        } else {
            if (callback != null) {
                callback.onError("Failed to save event locally");
            }
        }
    }

    private static long saveEventToLocalDatabase(Context context, Event event) {
        SQLiteDatabase db = getDatabase(context);
        createTablesIfNotExist(db);

        ContentValues values = new ContentValues();
        values.put("id", event.getId());
        values.put("title", event.getTitle());
        values.put("description", event.getDescription());
        values.put("location", event.getLocation());
        values.put("organizer", event.getOrganizer());
        values.put("date", event.getDate() != null ? event.getDate().getTime() : 0);
        values.put("time", event.getTime() != null ? event.getTime().getTime() : 0);
        values.put("duration", event.getDuration());
        values.put("category", event.getCategory() != null ? event.getCategory().name() : EventCategory.ALL.name());
        values.put("image_path", event.getImagePath());

        long result = db.insertWithOnConflict(TABLE_EVENTS, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        db.close();

        Log.d("EventDataManager", "💾 Saved event locally: " + event.getTitle() + " (ID: " + event.getId() + ")");
        return result;
    }

    private static List<Event> loadEventsFromSQLite(Context context) {
        List<Event> events = new ArrayList<>();
        SQLiteDatabase db = getDatabase(context);
        createTablesIfNotExist(db);

        Cursor cursor = db.query(TABLE_EVENTS, null, null, null, null, null, "date DESC");

        if (cursor != null && cursor.moveToFirst()) {
            do {
                Event event = new Event();
                event.setId(cursor.getString(cursor.getColumnIndexOrThrow("id")));
                event.setTitle(cursor.getString(cursor.getColumnIndexOrThrow("title")));
                event.setDescription(cursor.getString(cursor.getColumnIndexOrThrow("description")));
                event.setLocation(cursor.getString(cursor.getColumnIndexOrThrow("location")));
                event.setOrganizer(cursor.getString(cursor.getColumnIndexOrThrow("organizer")));

                // Date and time
                long dateMillis = cursor.getLong(cursor.getColumnIndexOrThrow("date"));
                long timeMillis = cursor.getLong(cursor.getColumnIndexOrThrow("time"));
                if (dateMillis > 0) {
                    event.setDate(new java.util.Date(dateMillis));
                }
                if (timeMillis > 0) {
                    event.setTime(new java.util.Date(timeMillis));
                }

                event.setDuration(cursor.getInt(cursor.getColumnIndexOrThrow("duration")));

                // Category
                String categoryStr = cursor.getString(cursor.getColumnIndexOrThrow("category"));
                try {
                    event.setCategory(EventCategory.valueOf(categoryStr));
                } catch (Exception e) {
                    event.setCategory(EventCategory.ALL);
                }

                event.setImagePath(cursor.getString(cursor.getColumnIndexOrThrow("image_path")));

                events.add(event);
            } while (cursor.moveToNext());

            cursor.close();
        }

        db.close();
        return events;
    }

    public static void updateEvent(Context context, Event updatedEvent) {
        updateEvent(context, updatedEvent, null);
    }

    public static void updateEvent(Context context, Event updatedEvent, OperationCallback callback) {
        // Update local SQLite database
        SQLiteDatabase db = getDatabase(context);
        createTablesIfNotExist(db);

        ContentValues values = new ContentValues();
        values.put("title", updatedEvent.getTitle());
        values.put("description", updatedEvent.getDescription());
        values.put("location", updatedEvent.getLocation());
        values.put("organizer", updatedEvent.getOrganizer());
        values.put("date", updatedEvent.getDate() != null ? updatedEvent.getDate().getTime() : 0);
        values.put("time", updatedEvent.getTime() != null ? updatedEvent.getTime().getTime() : 0);
        values.put("duration", updatedEvent.getDuration());
        values.put("category", updatedEvent.getCategory() != null ? updatedEvent.getCategory().name() : EventCategory.ALL.name());
        values.put("image_path", updatedEvent.getImagePath());

        int rowsAffected = db.update(TABLE_EVENTS, values, "id = ?", new String[]{updatedEvent.getId()});
        db.close();

        if (rowsAffected > 0) {
            Log.d("EventDataManager", "Updated event locally with ID: " + updatedEvent.getId());
            if (callback != null) {
                callback.onSuccess();
            }

            // Update Spring Boot in background
            EventDB eventDB = convertToEventDB(updatedEvent);
            new UpdateEventInMySQLTask(callback).execute(eventDB);
        } else {
            Log.e("EventDataManager", "Failed to update event locally with ID: " + updatedEvent.getId());
            if (callback != null) {
                callback.onError("Failed to update event locally");
            }
        }
    }

    public static void deleteEvent(Context context, String eventId) {
        deleteEvent(context, eventId, null);
    }

    public static void deleteEvent(Context context, String eventId, OperationCallback callback) {
        // Delete from local SQLite
        SQLiteDatabase db = getDatabase(context);
        createTablesIfNotExist(db);

        int rowsAffected = db.delete(TABLE_EVENTS, "id = ?", new String[]{eventId});
        db.close();

        if (rowsAffected > 0) {
            Log.d("EventDataManager", "Deleted event locally with ID: " + eventId);
            if (callback != null) {
                callback.onSuccess();
            }

            // Delete from Spring Boot in background
            try {
                int id = Integer.parseInt(eventId);
                new DeleteEventFromMySQLTask(callback).execute(id);
            } catch (NumberFormatException e) {
                Log.e("EventDataManager", "Event ID not compatible with Spring Boot: " + eventId);
                // Still call success since local delete worked
            }
        } else {
            Log.e("EventDataManager", "Failed to delete event locally with ID: " + eventId);
            if (callback != null) {
                callback.onError("Failed to delete event locally");
            }
        }
    }

    // Conversion methods between Event and EventDB
    private static EventDB convertToEventDB(Event event) {
        EventDB eventDB = new EventDB();
        eventDB.setTitle(event.getTitle());
        eventDB.setDescription(event.getDescription());

        // Convert Date to String for Spring Boot (format: yyyy-MM-dd)
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

        eventDB.setDate(event.getDate() != null ? dateFormat.format(event.getDate()) : "");
        eventDB.setTime(event.getTime() != null ? timeFormat.format(event.getTime()) : "");
        eventDB.setDuration(event.getDuration());
        eventDB.setLocation(event.getLocation());
        eventDB.setCategory(event.getCategory().name());
        eventDB.setOrganizer(event.getOrganizer());
        eventDB.setImagePath(event.getImagePath());

        // Set ID if available (for updates) - Spring Boot uses Long IDs
        try {
            eventDB.setId(Integer.parseInt(event.getId()));
        } catch (NumberFormatException e) {
            // ID might be UUID format, Spring Boot will auto-generate
            Log.d("EventDataManager", "Using auto-generated ID for Spring Boot");
        }

        return eventDB;
    }

    private static Event convertFromEventDB(EventDB eventDB) {
        Event event = new Event();
        event.setId(String.valueOf(eventDB.getId()));
        event.setTitle(eventDB.getTitle());
        event.setDescription(eventDB.getDescription());

        // Convert String to Date
        try {
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

            if (eventDB.getDate() != null && !eventDB.getDate().isEmpty()) {
                event.setDate(dateFormat.parse(eventDB.getDate()));
            }
            if (eventDB.getTime() != null && !eventDB.getTime().isEmpty()) {
                event.setTime(timeFormat.parse(eventDB.getTime()));
            }
        } catch (Exception e) {
            Log.e("EventDataManager", "Error parsing date/time from Spring Boot: " + e.getMessage());
            // Set current date/time as fallback
            event.setDate(new java.util.Date());
            event.setTime(new java.util.Date());
        }

        event.setDuration(eventDB.getDuration());
        event.setLocation(eventDB.getLocation());

        // Convert category string back to enum
        try {
            event.setCategory(EventCategory.valueOf(eventDB.getCategory()));
        } catch (Exception e) {
            event.setCategory(EventCategory.ALL);
        }

        event.setOrganizer(eventDB.getOrganizer());
        event.setImagePath(eventDB.getImagePath());

        return event;
    }

    private static List<Event> convertFromEventDBList(List<EventDB> eventDBs) {
        List<Event> events = new ArrayList<>();
        for (EventDB eventDB : eventDBs) {
            events.add(convertFromEventDB(eventDB));
        }
        return events;
    }

    // Local storage methods
    @SuppressWarnings("unchecked")
    private static List<Event> loadEventsFromLocal(Context context) {
        // Try to load from SQLite first
        List<Event> sqliteEvents = loadEventsFromSQLite(context);
        if (!sqliteEvents.isEmpty()) {
            return sqliteEvents;
        }

        // Fallback to SharedPreferences (for migration from old version)
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String eventsJson = prefs.getString(KEY_EVENTS, null);

        if (eventsJson != null && !eventsJson.isEmpty()) {
            try {
                Type type = new TypeToken<List<Event>>(){}.getType();
                List<Event> events = gson.fromJson(eventsJson, type);
                if (events != null && !events.isEmpty()) {
                    // Migrate to SQLite
                    for (Event event : events) {
                        saveEventToLocalDatabase(context, event);
                    }
                    Log.d("EventDataManager", "Migrated " + events.size() + " events from SharedPreferences to SQLite");
                    return events;
                }
            } catch (Exception e) {
                Log.e("EventDataManager", "Error migrating from SharedPreferences: " + e.getMessage());
            }
        }

        // Return sample events if no saved events
        Log.d("EventDataManager", "No local events found, returning sample events");
        return getSampleEvents();
    }

    private static void saveEventsToLocal(Context context, List<Event> events) {
        // Save to SQLite
        for (Event event : events) {
            saveEventToLocalDatabase(context, event);
        }
    }

    // AsyncTasks for Spring Boot operations
    private static class SyncEventsToMySQLTask extends AsyncTask<List<Event>, Void, Boolean> {
        @Override
        protected Boolean doInBackground(List<Event>... eventsList) {
            boolean allSuccess = true;
            for (Event event : eventsList[0]) {
                EventDB eventDB = convertToEventDB(event);
                if (!mySQLHelper.addEvent(eventDB)) {
                    allSuccess = false;
                    Log.e("EventDataManager", "Failed to sync event to Spring Boot: " + event.getTitle());
                }
            }
            return allSuccess;
        }

        @Override
        protected void onPostExecute(Boolean success) {
            if (success) {
                Log.d("EventDataManager", "✅ All events synced to Spring Boot successfully");
            } else {
                Log.e("EventDataManager", "❌ Some events failed to sync to Spring Boot");
            }
        }
    }

    private static class LoadEventsFromMySQLTask extends AsyncTask<Void, Void, List<Event>> {
        @Override
        protected List<Event> doInBackground(Void... voids) {
            try {
                List<EventDB> eventDBs = mySQLHelper.getAllEvents();
                if (eventDBs != null && !eventDBs.isEmpty()) {
                    List<Event> springBootEvents = convertFromEventDBList(eventDBs);
                    Log.d("EventDataManager", "✅ Loaded " + springBootEvents.size() + " events from Spring Boot");
                    return springBootEvents;
                } else {
                    Log.d("EventDataManager", "No events found in Spring Boot backend");
                    return null;
                }
            } catch (Exception e) {
                Log.e("EventDataManager", "Error loading events from Spring Boot: " + e.getMessage());
                return null;
            }
        }

        @Override
        protected void onPostExecute(List<Event> events) {
            // Don't auto-save to avoid duplicates
            if (events != null && !events.isEmpty()) {
                Log.d("EventDataManager", "Backend events available for manual sync");
            }
        }
    }

    private static class AddEventToMySQLTask extends AsyncTask<EventDB, Void, Boolean> {
        private OperationCallback callback;

        public AddEventToMySQLTask(OperationCallback callback) {
            this.callback = callback;
        }

        @Override
        protected Boolean doInBackground(EventDB... eventDBs) {
            return mySQLHelper.addEvent(eventDBs[0]);
        }

        @Override
        protected void onPostExecute(Boolean success) {
            if (success) {
                Log.d("EventDataManager", "✅ Event added to Spring Boot successfully");
            } else {
                Log.e("EventDataManager", "❌ Failed to add event to Spring Boot");
                // Don't call callback.onError() here since local save already succeeded
            }
        }
    }

    private static class UpdateEventInMySQLTask extends AsyncTask<EventDB, Void, Boolean> {
        private OperationCallback callback;

        public UpdateEventInMySQLTask(OperationCallback callback) {
            this.callback = callback;
        }

        @Override
        protected Boolean doInBackground(EventDB... eventDBs) {
            return mySQLHelper.updateEvent(eventDBs[0]);
        }

        @Override
        protected void onPostExecute(Boolean success) {
            if (success) {
                Log.d("EventDataManager", "✅ Event updated in Spring Boot successfully");
            } else {
                Log.e("EventDataManager", "❌ Failed to update event in Spring Boot");
            }
        }
    }

    private static class DeleteEventFromMySQLTask extends AsyncTask<Integer, Void, Boolean> {
        private OperationCallback callback;

        public DeleteEventFromMySQLTask(OperationCallback callback) {
            this.callback = callback;
        }

        @Override
        protected Boolean doInBackground(Integer... ids) {
            return mySQLHelper.deleteEvent(ids[0]);
        }

        @Override
        protected void onPostExecute(Boolean success) {
            if (success) {
                Log.d("EventDataManager", "✅ Event deleted from Spring Boot successfully");
            } else {
                Log.e("EventDataManager", "❌ Failed to delete event from Spring Boot");
            }
        }
    }

    // Sample events method
    private static List<Event> getSampleEvents() {
        List<Event> events = new ArrayList<>();
        java.util.Calendar calendar = java.util.Calendar.getInstance();

        // Event 1 - Academic
        Event event1 = new Event();
        event1.setId("1");
        event1.setTitle("Computer Science Lecture");
        event1.setDescription("Advanced algorithms and data structures lecture for all CS students.");
        event1.setDate(calendar.getTime());
        event1.setTime(calendar.getTime());
        event1.setDuration(90);
        event1.setLocation("Room 101, Computer Science Building");
        event1.setCategory(EventCategory.ACADEMIC);
        event1.setOrganizer("Dr. Smith");
        events.add(event1);

        // Event 2 - Sports
        calendar.add(java.util.Calendar.DAY_OF_MONTH, 1);
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 14);
        Event event2 = new Event();
        event2.setId("2");
        event2.setTitle("Basketball Tournament Finals");
        event2.setDescription("Annual inter-department basketball competition finals.");
        event2.setDate(calendar.getTime());
        event2.setTime(calendar.getTime());
        event2.setDuration(120);
        event2.setLocation("Main Gymnasium");
        event2.setCategory(EventCategory.SPORTS);
        event2.setOrganizer("Sports Department");
        events.add(event2);

        return events;
    }
}