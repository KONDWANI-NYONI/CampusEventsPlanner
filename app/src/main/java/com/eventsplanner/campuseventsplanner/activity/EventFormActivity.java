package com.eventsplanner.campuseventsplanner.activity;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.eventsplanner.campuseventsplanner.R;
import com.eventsplanner.campuseventsplanner.model.Event;
import com.eventsplanner.campuseventsplanner.model.EventCategory;
import com.eventsplanner.campuseventsplanner.util.EventDataManager;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class EventFormActivity extends AppCompatActivity {

    private EditText etTitle, etDescription, etLocation, etOrganizer;
    private Button btnDate, btnTime, btnSave, btnCancel, btnAddImage;
    private ImageView ivEventImage;
    private Spinner spinnerCategory, spinnerDuration;

    private Calendar selectedDateTime = Calendar.getInstance();
    private Event existingEvent;
    private boolean isEditMode = false;
    private String currentImagePath = null;

    private static final int PICK_IMAGE_REQUEST = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_event_form);

        initializeViews();
        setupSpinners();
        setupEventListeners();
        updateDateTimeButton();

        // Use getParcelableExtra instead of getSerializableExtra
        existingEvent = getIntent().getParcelableExtra("event");
        if (existingEvent != null) {
            isEditMode = true;
            populateFormWithEventData();
        }

        // Update action bar title based on mode
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(isEditMode ? "Edit Event" : "Add New Event");
        }
    }

    private void initializeViews() {
        etTitle = findViewById(R.id.et_event_title);
        etDescription = findViewById(R.id.et_event_description);
        etLocation = findViewById(R.id.et_event_location);
        etOrganizer = findViewById(R.id.et_event_organizer);

        btnDate = findViewById(R.id.btn_date_picker);
        btnTime = findViewById(R.id.btn_time_picker);
        btnSave = findViewById(R.id.btn_save);
        btnCancel = findViewById(R.id.btn_cancel);
        btnAddImage = findViewById(R.id.btn_add_image);

        ivEventImage = findViewById(R.id.iv_event_image);

        spinnerCategory = findViewById(R.id.spinner_category);
        spinnerDuration = findViewById(R.id.spinner_duration);
    }

    private void setupSpinners() {
        ArrayAdapter<EventCategory> categoryAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, EventCategory.values());
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(categoryAdapter);

        Integer[] durations = {30, 60, 90, 120, 150, 180};
        ArrayAdapter<Integer> durationAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, durations);
        durationAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerDuration.setAdapter(durationAdapter);
        spinnerDuration.setSelection(2);
    }

    private void populateFormWithEventData() {
        if (existingEvent != null) {
            etTitle.setText(existingEvent.getTitle());
            etDescription.setText(existingEvent.getDescription());
            etLocation.setText(existingEvent.getLocation());
            etOrganizer.setText(existingEvent.getOrganizer());

            selectedDateTime.setTime(existingEvent.getDate());
            spinnerDuration.setSelection(getDurationIndex(existingEvent.getDuration()));
            spinnerCategory.setSelection(existingEvent.getCategory().ordinal());

            // Use getImagePath() instead of getImageUri()
            if (existingEvent.getImagePath() != null && !existingEvent.getImagePath().isEmpty()) {
                currentImagePath = existingEvent.getImagePath();
                // Load the image using Glide or BitmapFactory
                Glide.with(this)
                        .load(currentImagePath)
                        .placeholder(R.drawable.ic_event_placeholder)
                        .error(R.drawable.ic_event_placeholder)
                        .into(ivEventImage);
            }

            updateDateTimeButton();
        }
    }

    private int getDurationIndex(int duration) {
        Integer[] durations = {30, 60, 90, 120, 150, 180};
        for (int i = 0; i < durations.length; i++) {
            if (durations[i] == duration) {
                return i;
            }
        }
        return 2;
    }

    private void setupEventListeners() {
        btnDate.setOnClickListener(v -> showDatePicker());
        btnTime.setOnClickListener(v -> showTimePicker());
        btnAddImage.setOnClickListener(v -> selectImage());

        btnSave.setOnClickListener(v -> saveEvent());
        btnCancel.setOnClickListener(v -> finish());
    }

    private void selectImage() {
        try {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            intent.setType("image/*");
            startActivityForResult(intent, PICK_IMAGE_REQUEST);
        } catch (Exception e) {
            Toast.makeText(this, "Error opening gallery", Toast.LENGTH_SHORT).show();
        }
    }

    private void showDatePicker() {
        DatePickerDialog datePicker = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    selectedDateTime.set(Calendar.YEAR, year);
                    selectedDateTime.set(Calendar.MONTH, month);
                    selectedDateTime.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    updateDateTimeButton();
                },
                selectedDateTime.get(Calendar.YEAR),
                selectedDateTime.get(Calendar.MONTH),
                selectedDateTime.get(Calendar.DAY_OF_MONTH)
        );

        datePicker.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        datePicker.show();
    }

    private void showTimePicker() {
        TimePickerDialog timePicker = new TimePickerDialog(
                this,
                (view, hourOfDay, minute) -> {
                    selectedDateTime.set(Calendar.HOUR_OF_DAY, hourOfDay);
                    selectedDateTime.set(Calendar.MINUTE, minute);
                    updateDateTimeButton();
                },
                selectedDateTime.get(Calendar.HOUR_OF_DAY),
                selectedDateTime.get(Calendar.MINUTE),
                false
        );
        timePicker.show();
    }

    private void updateDateTimeButton() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());

        btnDate.setText(getString(R.string.date_button_label, dateFormat.format(selectedDateTime.getTime())));
        btnTime.setText(getString(R.string.time_button_label, timeFormat.format(selectedDateTime.getTime())));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            Uri selectedImage = data.getData();
            if (selectedImage != null) {
                try {
                    // Copy the image to app's internal storage and get the actual file path
                    currentImagePath = copyImageToInternalStorage(selectedImage);

                    // Load the selected image using Glide
                    Glide.with(this)
                            .load(currentImagePath)
                            .placeholder(R.drawable.ic_event_placeholder)
                            .error(R.drawable.ic_event_placeholder)
                            .into(ivEventImage);
                    Toast.makeText(this, "Image selected and saved", Toast.LENGTH_SHORT).show();
                    Log.d("EventForm", "Image saved to: " + currentImagePath);
                } catch (IOException e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Error saving image", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    private String copyImageToInternalStorage(Uri uri) throws IOException {
        // Create a unique file name
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "EVENT_IMG_" + timeStamp + ".jpg";

        // Get the internal storage directory for the app
        File storageDir = getFilesDir();
        File imageFile = new File(storageDir, imageFileName);

        // Copy the image
        InputStream inputStream = getContentResolver().openInputStream(uri);
        FileOutputStream outputStream = new FileOutputStream(imageFile);

        byte[] buffer = new byte[1024];
        int bytesRead;
        while ((bytesRead = inputStream.read(buffer)) != -1) {
            outputStream.write(buffer, 0, bytesRead);
        }

        inputStream.close();
        outputStream.close();

        return imageFile.getAbsolutePath();
    }

    private void saveEvent() {
        String title = etTitle.getText().toString().trim();
        if (TextUtils.isEmpty(title)) {
            Toast.makeText(this, "Please enter event title", Toast.LENGTH_SHORT).show();
            etTitle.requestFocus();
            return;
        }

        String location = etLocation.getText().toString().trim();
        if (TextUtils.isEmpty(location)) {
            Toast.makeText(this, "Please enter event location", Toast.LENGTH_SHORT).show();
            etLocation.requestFocus();
            return;
        }

        Event event;
        if (isEditMode) {
            event = existingEvent;
        } else {
            event = new Event();
        }

        event.setTitle(title);
        event.setDescription(etDescription.getText().toString().trim());
        event.setLocation(location);
        event.setOrganizer(etOrganizer.getText().toString().trim());
        event.setDate(selectedDateTime.getTime());
        event.setTime(selectedDateTime.getTime());
        event.setDuration((Integer) spinnerDuration.getSelectedItem());
        event.setCategory((EventCategory) spinnerCategory.getSelectedItem());
        event.setImagePath(currentImagePath);

        // Debug: Check what image path is being saved
        Log.d("EventForm", "Saving event with image path: " + event.getImagePath());
        Toast.makeText(this, "Saving event...", Toast.LENGTH_SHORT).show();

        if (isEditMode) {
            EventDataManager.updateEvent(this, event, new EventDataManager.OperationCallback() {
                @Override
                public void onSuccess() {
                    runOnUiThread(() -> {
                        Toast.makeText(EventFormActivity.this, "Event updated successfully!", Toast.LENGTH_LONG).show();
                        setResult(RESULT_OK);
                        finish();
                    });
                }

                @Override
                public void onError(String errorMessage) {
                    runOnUiThread(() -> {
                        Toast.makeText(EventFormActivity.this, "Error: " + errorMessage, Toast.LENGTH_LONG).show();
                        // Keep the form open so user can retry
                    });
                }
            });
        } else {
            EventDataManager.addEvent(this, event, new EventDataManager.OperationCallback() {
                @Override
                public void onSuccess() {
                    runOnUiThread(() -> {
                        Toast.makeText(EventFormActivity.this, "Event created successfully!", Toast.LENGTH_LONG).show();
                        setResult(RESULT_OK);
                        finish();
                    });
                }

                @Override
                public void onError(String errorMessage) {
                    runOnUiThread(() -> {
                        Toast.makeText(EventFormActivity.this, "Error: " + errorMessage, Toast.LENGTH_LONG).show();
                        // Keep the form open so user can retry
                    });
                }
            });
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        onBackPressed();
        return true;
    }
}