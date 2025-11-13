package com.eventsplanner.campuseventsplanner.database;

import android.content.Context;
import android.util.Log;
import com.eventsplanner.campuseventsplanner.api.RetrofitClient;
import com.eventsplanner.campuseventsplanner.api.EventApiService;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class MySQLDatabaseHelper {
    private static final String TAG = "MySQLDatabaseHelper";
    private Context context;
    private EventApiService apiService;

    public MySQLDatabaseHelper(Context context) {
        this.context = context;
        RetrofitClient retrofitClient = RetrofitClient.getInstance(context);
        this.apiService = retrofitClient.getApiService();
    }

    public boolean testConnection() {
        final boolean[] connected = {false};
        final CountDownLatch latch = new CountDownLatch(1);

        RetrofitClient.getInstance(context).testConnection(new RetrofitClient.ConnectionTestCallback() {
            @Override
            public void onSuccess(EventApiService.TestResponse response) {
                connected[0] = true;
                latch.countDown();
            }

            @Override
            public void onFailure(String error) {
                connected[0] = false;
                latch.countDown();
            }
        });

        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Log.e(TAG, "Connection test interrupted: " + e.getMessage());
        }

        return connected[0];
    }

    public List<EventDB> getAllEvents() {
        final List<EventDB>[] events = new List[]{null};
        final CountDownLatch latch = new CountDownLatch(1);

        apiService.getAllEvents().enqueue(new retrofit2.Callback<List<EventDB>>() {
            @Override
            public void onResponse(retrofit2.Call<List<EventDB>> call, retrofit2.Response<List<EventDB>> response) {
                if (response.isSuccessful()) {
                    events[0] = response.body();
                    Log.d(TAG, "✅ Retrieved " + (events[0] != null ? events[0].size() : 0) + " events");
                } else {
                    Log.e(TAG, "❌ Failed to get events: HTTP " + response.code());
                }
                latch.countDown();
            }

            @Override
            public void onFailure(retrofit2.Call<List<EventDB>> call, Throwable t) {
                Log.e(TAG, "❌ Error getting events: " + t.getMessage());
                latch.countDown();
            }
        });

        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Log.e(TAG, "Get events interrupted: " + e.getMessage());
        }

        return events[0];
    }

    public boolean addEvent(EventDB event) {
        final boolean[] success = {false};
        final CountDownLatch latch = new CountDownLatch(1);

        apiService.createEvent(event).enqueue(new retrofit2.Callback<EventDB>() {
            @Override
            public void onResponse(retrofit2.Call<EventDB> call, retrofit2.Response<EventDB> response) {
                success[0] = response.isSuccessful();
                if (success[0]) {
                    Log.d(TAG, "✅ Event added successfully: " + event.getTitle());
                } else {
                    Log.e(TAG, "❌ Failed to add event: HTTP " + response.code());
                }
                latch.countDown();
            }

            @Override
            public void onFailure(retrofit2.Call<EventDB> call, Throwable t) {
                Log.e(TAG, "❌ Error adding event: " + t.getMessage());
                latch.countDown();
            }
        });

        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Log.e(TAG, "Add event interrupted: " + e.getMessage());
        }

        return success[0];
    }

    public boolean updateEvent(EventDB event) {
        final boolean[] success = {false};
        final CountDownLatch latch = new CountDownLatch(1);

        apiService.updateEvent(event.getId(), event).enqueue(new retrofit2.Callback<EventDB>() {
            @Override
            public void onResponse(retrofit2.Call<EventDB> call, retrofit2.Response<EventDB> response) {
                success[0] = response.isSuccessful();
                if (success[0]) {
                    Log.d(TAG, "✅ Event updated successfully: " + event.getTitle());
                } else {
                    Log.e(TAG, "❌ Failed to update event: HTTP " + response.code());
                }
                latch.countDown();
            }

            @Override
            public void onFailure(retrofit2.Call<EventDB> call, Throwable t) {
                Log.e(TAG, "❌ Error updating event: " + t.getMessage());
                latch.countDown();
            }
        });

        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Log.e(TAG, "Update event interrupted: " + e.getMessage());
        }

        return success[0];
    }

    public boolean deleteEvent(int eventId) {
        final boolean[] success = {false};
        final CountDownLatch latch = new CountDownLatch(1);

        apiService.deleteEvent(eventId).enqueue(new retrofit2.Callback<Void>() {
            @Override
            public void onResponse(retrofit2.Call<Void> call, retrofit2.Response<Void> response) {
                success[0] = response.isSuccessful();
                if (success[0]) {
                    Log.d(TAG, "✅ Event deleted successfully: " + eventId);
                } else {
                    Log.e(TAG, "❌ Failed to delete event: HTTP " + response.code());
                }
                latch.countDown();
            }

            @Override
            public void onFailure(retrofit2.Call<Void> call, Throwable t) {
                Log.e(TAG, "❌ Error deleting event: " + t.getMessage());
                latch.countDown();
            }
        });

        try {
            latch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Log.e(TAG, "Delete event interrupted: " + e.getMessage());
        }

        return success[0];
    }
}