package com.eventsplanner.campuseventsplanner.fragment;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.fragment.app.DialogFragment;
import com.eventsplanner.campuseventsplanner.model.EventCategory;

public class FilterDialogFragment extends DialogFragment {

    private static final String ARG_SELECTED_CATEGORY = "selected_category";
    private EventCategory selectedCategory;
    private FilterListener listener;

    public interface FilterListener {
        void onFiltersApplied(EventCategory category);
    }

    public static FilterDialogFragment newInstance(EventCategory selectedCategory) {
        FilterDialogFragment fragment = new FilterDialogFragment();
        Bundle args = new Bundle();
        args.putString(ARG_SELECTED_CATEGORY, selectedCategory.name());
        fragment.setArguments(args);
        return fragment;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        AlertDialog.Builder builder = new AlertDialog.Builder(getActivity());
        builder.setTitle("Filter Events by Category");

        // Get category names for dialog
        String[] categoryNames = new String[EventCategory.values().length];
        for (int i = 0; i < EventCategory.values().length; i++) {
            categoryNames[i] = EventCategory.values()[i].getDisplayName();
        }

        // Get initial selection
        if (getArguments() != null) {
            String categoryName = getArguments().getString(ARG_SELECTED_CATEGORY);
            selectedCategory = EventCategory.valueOf(categoryName);
        } else {
            selectedCategory = EventCategory.ALL;
        }

        int checkedItem = selectedCategory.ordinal();

        builder.setSingleChoiceItems(categoryNames, checkedItem, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                selectedCategory = EventCategory.values()[which];
            }
        });

        builder.setPositiveButton("Apply", new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                if (listener != null) {
                    listener.onFiltersApplied(selectedCategory);
                }
            }
        });

        builder.setNegativeButton("Cancel", null);

        return builder.create();
    }

    public void setFilterListener(FilterListener listener) {
        this.listener = listener;
    }
}