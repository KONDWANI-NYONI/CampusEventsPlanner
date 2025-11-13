package com.eventsplanner.campuseventsplanner.api;

import android.content.Context;
import android.util.Log;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.util.concurrent.TimeUnit;

public class RetrofitClient {
    private static final String TAG = "RetrofitClient";
    private static RetrofitClient instance;
    private EventApiService apiService;
    private String currentBaseUrl;

    // Possible server URLs
    private static final String[] POSSIBLE_URLS = {
            "https://crucificial-unfasciated-preston.ngrok-free.dev/api/",  // Your ngrok URL
            "http://172.16.6.244:8080/api/",    // University fallback
            "http://192.168.1.100:8080/api/",   // Home fallback
            "http://10.0.2.2:8080/api/"         // Emulator fallback
    };

    private RetrofitClient(Context context) {
        findWorkingServer();
    }

    public static synchronized RetrofitClient getInstance(Context context) {
        if (instance == null) {
            instance = new RetrofitClient(context);
        }
        return instance;
    }

    private void findWorkingServer() {
        for (String baseUrl : POSSIBLE_URLS) {
            if (testConnection(baseUrl)) {
                currentBaseUrl = baseUrl;
                setupRetrofit(baseUrl);
                Log.d(TAG, "✅ Connected to: " + baseUrl);
                return;
            }
        }
        // Fallback to first URL
        currentBaseUrl = POSSIBLE_URLS[0];
        setupRetrofit(currentBaseUrl);
        Log.e(TAG, "❌ Could not connect to any server, using: " + currentBaseUrl);
    }

    private boolean testConnection(String baseUrl) {
        try {
            // Simple connection test with short timeout
            OkHttpClient testClient = new OkHttpClient.Builder()
                    .connectTimeout(3, TimeUnit.SECONDS)
                    .readTimeout(3, TimeUnit.SECONDS)
                    .build();

            Retrofit testRetrofit = new Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(testClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            EventApiService testService = testRetrofit.create(EventApiService.class);

            // Execute synchronously for testing
            retrofit2.Response<EventApiService.TestResponse> response = testService.testConnection().execute();
            return response.isSuccessful();

        } catch (Exception e) {
            Log.d(TAG, "Connection test failed for " + baseUrl + ": " + e.getMessage());
            return false;
        }
    }

    private void setupRetrofit(String baseUrl) {
        // Logging interceptor for debugging
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build();

        Gson gson = new GsonBuilder()
                .setDateFormat("yyyy-MM-dd HH:mm:ss")
                .create();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();

        apiService = retrofit.create(EventApiService.class);
    }

    public EventApiService getApiService() {
        return apiService;
    }

    public String getCurrentBaseUrl() {
        return currentBaseUrl;
    }

    // Test connection with callback
    public void testConnection(ConnectionTestCallback callback) {
        apiService.testConnection().enqueue(new retrofit2.Callback<EventApiService.TestResponse>() {
            @Override
            public void onResponse(retrofit2.Call<EventApiService.TestResponse> call, retrofit2.Response<EventApiService.TestResponse> response) {
                if (response.isSuccessful() && callback != null) {
                    callback.onSuccess(response.body());
                } else if (callback != null) {
                    callback.onFailure("HTTP " + response.code());
                }
            }

            @Override
            public void onFailure(retrofit2.Call<EventApiService.TestResponse> call, Throwable t) {
                if (callback != null) {
                    callback.onFailure(t.getMessage());
                }
            }
        });
    }

    public interface ConnectionTestCallback {
        void onSuccess(EventApiService.TestResponse response);
        void onFailure(String error);
    }
}