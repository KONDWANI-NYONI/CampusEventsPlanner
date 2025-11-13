package com.eventsplanner.campuseventsplanner.activity;

import java.net.HttpURLConnection;
import java.net.URL;
import android.util.Log;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.eventsplanner.campuseventsplanner.R;
import com.eventsplanner.campuseventsplanner.adapter.EventAdapter;
import com.eventsplanner.campuseventsplanner.database.MySQLDatabaseHelper;
import com.eventsplanner.campuseventsplanner.model.Event;
import com.eventsplanner.campuseventsplanner.model.EventCategory;
import com.eventsplanner.campuseventsplanner.util.EventDataManager;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import java.util.ArrayList;
import java.util.List;

public class EventListActivity extends AppCompatActivity implements EventAdapter.OnItemClickListener {

    private RecyclerView eventsRecyclerView;
    private EventAdapter eventAdapter;
    private FloatingActionButton fabAddEvent;
    private TextView textConnectionStatus;
    private List<Event> allEvents = new ArrayList<>();
    private List<Event> filteredEvents = new ArrayList<>();
    private EventCategory currentFilter = EventCategory.ALL;
    private String currentSearchQuery = "";

    private static final int REQUEST_ADD_EVENT = 1;
    private static final int REQUEST_VIEW_EVENT = 2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_list);

        // Initialize EventDataManager with MySQL support
        EventDataManager.initialize(this);

        initializeViews();
        setupRecyclerView();
        setupEventListeners();

        // Test backend connection first, then load events
        testBackendConnection();
    }

    private void initializeViews() {
        eventsRecyclerView = findViewById(R.id.rv_events);
        fabAddEvent = findViewById(R.id.fab_add_event);
        textConnectionStatus = findViewById(R.id.textConnectionStatus);
    }

    private void setupRecyclerView() {
        eventsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        eventAdapter = new EventAdapter();
        eventAdapter.setOnItemClickListener(this);
        eventsRecyclerView.setAdapter(eventAdapter);
    }

    private void loadEvents() {
        allEvents = EventDataManager.loadEvents(this);
        applyFilters();
        Toast.makeText(this, "Loaded " + allEvents.size() + " events", Toast.LENGTH_SHORT).show();
    }

    // UPDATED: Simple sync that replaces local data with backend data
    private void loadEventsFromBackend() {
        if (textConnectionStatus != null) {
            textConnectionStatus.setVisibility(View.VISIBLE);
            textConnectionStatus.setText("🔄 Syncing with backend...");
            textConnectionStatus.setBackgroundColor(Color.YELLOW);
        }

        Toast.makeText(this, "Starting sync with backend...", Toast.LENGTH_SHORT).show();

        EventDataManager.manualSync(this, new EventDataManager.SyncCallback() {
            @Override
            public void onSyncComplete(int eventCount) {
                runOnUiThread(() -> {
                    if (textConnectionStatus != null) {
                        textConnectionStatus.setText("✅ Sync complete: " + eventCount + " events");
                        textConnectionStatus.setBackgroundColor(Color.GREEN);
                        new Handler().postDelayed(() -> {
                            if (textConnectionStatus != null) {
                                textConnectionStatus.setVisibility(View.GONE);
                            }
                        }, 3000);
                    }

                    Toast.makeText(EventListActivity.this,
                            "✅ Synced " + eventCount + " events from backend",
                            Toast.LENGTH_LONG).show();

                    // Reload events from local storage (now updated with backend data)
                    loadEvents();
                });
            }

            @Override
            public void onSyncError(String errorMessage) {
                runOnUiThread(() -> {
                    if (textConnectionStatus != null) {
                        textConnectionStatus.setText("❌ Sync failed");
                        textConnectionStatus.setBackgroundColor(Color.RED);
                    }
                    Toast.makeText(EventListActivity.this,
                            "❌ Sync failed: " + errorMessage,
                            Toast.LENGTH_LONG).show();
                    // Still load local events as fallback
                    loadEvents();
                });
            }
        });
    }

    private void applyFilters() {
        filteredEvents.clear();

        for (Event event : allEvents) {
            boolean categoryMatches = currentFilter == EventCategory.ALL ||
                    event.getCategory() == currentFilter;
            boolean searchMatches = currentSearchQuery.isEmpty() ||
                    event.getTitle().toLowerCase().contains(currentSearchQuery.toLowerCase()) ||
                    event.getDescription().toLowerCase().contains(currentSearchQuery.toLowerCase()) ||
                    event.getLocation().toLowerCase().contains(currentSearchQuery.toLowerCase());

            if (categoryMatches && searchMatches) {
                filteredEvents.add(event);
            }
        }

        eventAdapter.setEvents(filteredEvents);
    }

    private void setupEventListeners() {
        fabAddEvent.setOnClickListener(v -> {
            Intent intent = new Intent(EventListActivity.this, EventFormActivity.class);
            startActivityForResult(intent, REQUEST_ADD_EVENT);
        });
    }

    // Enhanced connection testing method
    private void testBackendConnection() {
        if (textConnectionStatus != null) {
            textConnectionStatus.setVisibility(View.VISIBLE);
            textConnectionStatus.setText("Testing connection to backend...");
            textConnectionStatus.setBackgroundColor(Color.YELLOW);
        }

        new Thread(() -> {
            MySQLDatabaseHelper dbHelper = new MySQLDatabaseHelper(this);
            boolean connected = dbHelper.testConnection();

            runOnUiThread(() -> {
                if (connected) {
                    Toast.makeText(this, "✅ App connected to backend!", Toast.LENGTH_LONG).show();
                    if (textConnectionStatus != null) {
                        textConnectionStatus.setText("✅ Connected to Spring Boot");
                        textConnectionStatus.setBackgroundColor(Color.GREEN);
                        // Hide after 3 seconds
                        new Handler().postDelayed(() -> {
                            if (textConnectionStatus != null) {
                                textConnectionStatus.setVisibility(View.GONE);
                            }
                        }, 3000);
                    }

                    // Now load events from backend since we're connected
                    loadEventsFromBackend();
                } else {
                    Toast.makeText(this, "❌ Cannot connect to backend - Using local storage", Toast.LENGTH_LONG).show();
                    if (textConnectionStatus != null) {
                        textConnectionStatus.setText("❌ Offline mode - Using local storage");
                        textConnectionStatus.setBackgroundColor(Color.RED);
                        // Keep visible when offline so user knows
                    }
                    // Load local events as fallback
                    loadEvents();
                }
            });
        }).start();
    }

    // Test all backend endpoints
    private void testAllBackendEndpoints() {
        new Thread(() -> {
            StringBuilder results = new StringBuilder();
            results.append("Backend Endpoint Tests:\n\n");

            String baseUrl = "http://172.16.6.244:8080";
            String[] endpoints = {
                    "/api/test",
                    "/api/test/database",
                    "/api/health",
                    "/api/events",
                    "/api/events/test/connection"
            };

            for (String endpoint : endpoints) {
                try {
                    URL url = new URL(baseUrl + endpoint);
                    HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                    connection.setConnectTimeout(5000);
                    connection.setReadTimeout(5000);

                    int responseCode = connection.getResponseCode();
                    results.append("✅ ").append(endpoint).append(" - ").append(responseCode).append("\n");
                } catch (Exception e) {
                    results.append("❌ ").append(endpoint).append(" - ").append(e.getMessage()).append("\n");
                }
            }

            runOnUiThread(() -> {
                Log.d("BackendTest", results.toString());
                // Show in dialog
                new android.app.AlertDialog.Builder(this)
                        .setTitle("Backend Endpoint Tests")
                        .setMessage(results.toString())
                        .setPositiveButton("OK", null)
                        .show();
            });
        }).start();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_event_list, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                currentSearchQuery = newText.toLowerCase();
                applyFilters();
                return false;
            }
        });

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_filter_all) {
            currentFilter = EventCategory.ALL;
            applyFilters();
            return true;
        } else if (id == R.id.action_filter_academic) {
            currentFilter = EventCategory.ACADEMIC;
            applyFilters();
            return true;
        } else if (id == R.id.action_filter_sports) {
            currentFilter = EventCategory.SPORTS;
            applyFilters();
            return true;
        } else if (id == R.id.action_filter_career) {
            currentFilter = EventCategory.CAREER;
            applyFilters();
            return true;
        } else if (id == R.id.action_filter_cultural) {
            currentFilter = EventCategory.CULTURAL;
            applyFilters();
            return true;
        } else if (id == R.id.action_filter_workshop) {
            currentFilter = EventCategory.WORKSHOP;
            applyFilters();
            return true;
        } else if (id == R.id.action_filter_technical) {
            currentFilter = EventCategory.TECHNICAL;
            applyFilters();
            return true;
        } else if (id == R.id.action_filter_social) {
            currentFilter = EventCategory.SOCIAL;
            applyFilters();
            return true;
        } else if (id == R.id.action_filter_ceremony) {
            currentFilter = EventCategory.CEREMONY;
            applyFilters();
            return true;
        } else if (id == R.id.action_about) {
            Intent intent = new Intent(this, AboutActivity.class);
            startActivity(intent);
            return true;
        } else if (id == R.id.action_sync) {
            // Manual sync with backend
            loadEventsFromBackend();
            Toast.makeText(this, "Syncing with backend...", Toast.LENGTH_SHORT).show();
            return true;
        } else if (id == R.id.action_test_connection) {
            // Manual connection test
            testBackendConnection();
            return true;
        } else if (id == R.id.action_test_endpoints) {
            // Test all backend endpoints
            testAllBackendEndpoints();
            return true;
        }else if (id == R.id.action_sync) {
            // Manual sync with backend - REPLACES local data with backend data
            loadEventsFromBackend();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onItemClick(Event event) {
        Intent intent = new Intent(this, EventDetailsActivity.class);
        intent.putExtra("event", event);
        startActivityForResult(intent, REQUEST_VIEW_EVENT);
    }

    @Override
    public void onItemLongClick(Event event) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Delete Event")
                .setMessage("Are you sure you want to delete '" + event.getTitle() + "'?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    EventDataManager.deleteEvent(this, event.getId(), new EventDataManager.OperationCallback() {
                        @Override
                        public void onSuccess() {
                            runOnUiThread(() -> {
                                loadEvents();
                                Toast.makeText(EventListActivity.this, "Event deleted", Toast.LENGTH_SHORT).show();
                            });
                        }

                        @Override
                        public void onError(String errorMessage) {
                            runOnUiThread(() -> {
                                Toast.makeText(EventListActivity.this, "Error: " + errorMessage, Toast.LENGTH_SHORT).show();
                            });
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            loadEvents();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh events when returning to this activity
        loadEvents();
    }
}