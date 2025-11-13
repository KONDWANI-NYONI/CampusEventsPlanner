package com.eventsplanner.campuseventsplanner.api;

import com.eventsplanner.campuseventsplanner.database.EventDB;
import retrofit2.Call;
import retrofit2.http.*;

import java.util.List;

public interface EventApiService {

    // Get all events
    @GET("events")
    Call<List<EventDB>> getAllEvents();

    // Get event by ID
    @GET("events/{id}")
    Call<EventDB> getEventById(@Path("id") int id);

    // Create new event
    @POST("events")
    Call<EventDB> createEvent(@Body EventDB event);

    // Update event
    @PUT("events/{id}")
    Call<EventDB> updateEvent(@Path("id") int id, @Body EventDB event);

    // Delete event
    @DELETE("events/{id}")
    Call<Void> deleteEvent(@Path("id") int id);

    // Test connection
    @GET("test")
    Call<TestResponse> testConnection();

    // Test database connection
    @GET("test/database")
    Call<TestResponse> testDatabase();

    // Health check
    @GET("health")
    Call<TestResponse> healthCheck();

    // Public static response class
    public static class TestResponse {
        private String status;
        private String message;
        private String endpoint;
        private String timestamp;

        // Public getters
        public String getStatus() { return status; }
        public String getMessage() { return message; }
        public String getEndpoint() { return endpoint; }
        public String getTimestamp() { return timestamp; }

        // Public setters
        public void setStatus(String status) { this.status = status; }
        public void setMessage(String message) { this.message = message; }
        public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    }
}