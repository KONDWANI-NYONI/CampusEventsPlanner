package com.eventsplanner.campuseventsplanner.activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import com.bumptech.glide.Glide;
import com.eventsplanner.campuseventsplanner.R;
import com.eventsplanner.campuseventsplanner.model.Event;
import com.eventsplanner.campuseventsplanner.util.DateUtils;

import java.io.File;

public class EventDetailsActivity extends AppCompatActivity {

    private Event event;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_details);

        // Use getParcelableExtra instead of getSerializableExtra
        event = getIntent().getParcelableExtra("event");
        if (event == null) {
            Toast.makeText(this, "Event data is null", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initializeViews();
    }

    private void initializeViews() {
        ImageView imageView = findViewById(R.id.iv_event_image);
        TextView titleTextView = findViewById(R.id.tv_event_title);
        TextView dateTextView = findViewById(R.id.tv_event_date);
        TextView timeTextView = findViewById(R.id.tv_event_time);
        TextView durationTextView = findViewById(R.id.tv_event_duration);
        TextView locationTextView = findViewById(R.id.tv_event_location);
        TextView categoryTextView = findViewById(R.id.tv_event_category);
        TextView descriptionTextView = findViewById(R.id.tv_event_description);
        TextView organizerTextView = findViewById(R.id.tv_event_organizer);

        // Debug: Check what's in the event object
        Log.d("EventDetails", "Event title: " + event.getTitle());
        Log.d("EventDetails", "Event imagePath: " + event.getImagePath());

        Toast.makeText(this, "Event image path: " + event.getImagePath(), Toast.LENGTH_LONG).show();

        // Load event image with multiple fallback methods
        loadEventImage(imageView, event.getImagePath());

        // Set other event details with resource strings
        titleTextView.setText(event.getTitle());
        dateTextView.setText(getString(R.string.date_label, DateUtils.formatDate(event.getDate())));
        timeTextView.setText(getString(R.string.time_label, DateUtils.formatTime(event.getTime())));
        durationTextView.setText(getString(R.string.duration_label, event.getDuration()));
        locationTextView.setText(getString(R.string.location_label, event.getLocation()));
        categoryTextView.setText(getString(R.string.category_label, event.getCategory().getDisplayName()));
        descriptionTextView.setText(event.getDescription());
        organizerTextView.setText(getString(R.string.organizer_label, event.getOrganizer()));

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(event.getTitle());
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
    }

    private void loadEventImage(ImageView imageView, String imagePath) {
        if (imagePath != null && !imagePath.isEmpty()) {
            Log.d("EventDetails", "Loading image from: " + imagePath);

            // Check if file exists
            File imageFile = new File(imagePath);
            if (imageFile.exists()) {
                // Use Glide to load the image
                Glide.with(this)
                        .load(imageFile)
                        .placeholder(R.drawable.ic_event_placeholder)
                        .error(R.drawable.ic_event_placeholder)
                        .into(imageView);
                Toast.makeText(this, "Image loaded successfully", Toast.LENGTH_SHORT).show();
            } else {
                Log.d("EventDetails", "Image file does not exist: " + imagePath);
                setPlaceholderImage(imageView);
                Toast.makeText(this, "Image file not found", Toast.LENGTH_SHORT).show();
            }
        } else {
            Log.d("EventDetails", "No image path provided");
            setPlaceholderImage(imageView);
            Toast.makeText(this, "No image available", Toast.LENGTH_SHORT).show();
        }
    }

    private void setPlaceholderImage(ImageView imageView) {
        imageView.setImageResource(R.drawable.ic_event_placeholder);
        Toast.makeText(this, "Using placeholder image", Toast.LENGTH_SHORT).show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_event_details, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == android.R.id.home) {
            onBackPressed();
            return true;
        } else if (id == R.id.action_share) {
            shareEvent();
            return true;
        } else if (id == R.id.action_edit) {
            editEvent();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void shareEvent() {
        try {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);

            // Check if we have an image to share
            if (event.getImagePath() != null && !event.getImagePath().isEmpty()) {
                File imageFile = new File(event.getImagePath());
                if (imageFile.exists()) {
                    // Share both image and text
                    shareIntent.setType("image/*");

                    // Add the image URI using FileProvider
                    Uri imageUri = FileProvider.getUriForFile(
                            this,
                            getPackageName() + ".provider",
                            imageFile
                    );
                    shareIntent.putExtra(Intent.EXTRA_STREAM, imageUri);
                    shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                    // Add text
                    String shareText = createShareText();
                    shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                    shareIntent.putExtra(Intent.EXTRA_SUBJECT, event.getTitle());
                } else {
                    // Fallback to text only if image doesn't exist
                    shareTextOnly(shareIntent);
                }
            } else {
                // No image, share text only
                shareTextOnly(shareIntent);
            }

            startActivity(Intent.createChooser(shareIntent, "Share Event"));
        } catch (Exception e) {
            Log.e("EventDetails", "Error sharing event: " + e.getMessage());
            // Fallback to text sharing if image sharing fails
            try {
                Intent fallbackIntent = new Intent(Intent.ACTION_SEND);
                shareTextOnly(fallbackIntent);
                startActivity(Intent.createChooser(fallbackIntent, "Share Event"));
            } catch (Exception ex) {
                Toast.makeText(this, "Error sharing event", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void shareTextOnly(Intent shareIntent) {
        shareIntent.setType("text/plain");
        String shareText = createShareText();
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, event.getTitle());
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
    }

    private String createShareText() {
        StringBuilder shareText = new StringBuilder();
        shareText.append("🎉 ").append(event.getTitle()).append("\n\n");
        shareText.append("📅 Date: ").append(DateUtils.formatDate(event.getDate())).append("\n");
        shareText.append("⏰ Time: ").append(DateUtils.formatTime(event.getTime())).append("\n");
        shareText.append("📍 Location: ").append(event.getLocation()).append("\n");
        shareText.append("⏱️ Duration: ").append(event.getDuration()).append(" minutes\n");
        shareText.append("🏷️ Category: ").append(event.getCategory().getDisplayName()).append("\n");

        if (event.getDescription() != null && !event.getDescription().isEmpty()) {
            shareText.append("\n").append(event.getDescription()).append("\n");
        }

        if (event.getOrganizer() != null && !event.getOrganizer().isEmpty()) {
            shareText.append("\nOrganized by: ").append(event.getOrganizer());
        }

        return shareText.toString();
    }

    private void editEvent() {
        Intent intent = new Intent(this, EventFormActivity.class);
        intent.putExtra("event", event); // Now using Parcelable
        startActivityForResult(intent, 1);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK) {
            // Refresh data if event was edited
            setResult(RESULT_OK);
            finish();
        }
    }
}