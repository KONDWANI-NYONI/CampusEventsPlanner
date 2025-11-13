package com.eventsplanner.campuseventsplanner.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.eventsplanner.campuseventsplanner.R;
import com.eventsplanner.campuseventsplanner.model.EventCategory;
import java.util.ArrayList;
import java.util.List;

public class CategoryChipAdapter extends RecyclerView.Adapter<CategoryChipAdapter.CategoryViewHolder> {
    private List<EventCategory> categories = new ArrayList<>();
    private EventCategory selectedCategory = EventCategory.ALL;
    private OnCategoryClickListener listener;

    public interface OnCategoryClickListener {
        void onCategoryClick(EventCategory category);
    }

    public void setCategories(List<EventCategory> categories) {
        this.categories = categories;
        notifyDataSetChanged();
    }

    public void setOnCategoryClickListener(OnCategoryClickListener listener) {
        this.listener = listener;
    }

    public void setSelectedCategory(EventCategory category) {
        this.selectedCategory = category;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.chip_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        EventCategory category = categories.get(position);
        holder.bind(category);

        holder.itemView.setOnClickListener(v -> {
            selectedCategory = category;
            notifyDataSetChanged();
            if (listener != null) {
                listener.onCategoryClick(category);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    class CategoryViewHolder extends RecyclerView.ViewHolder {
        private TextView categoryTextView;

        public CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            categoryTextView = itemView.findViewById(R.id.tv_category);
        }

        public void bind(EventCategory category) {
            categoryTextView.setText(category.getDisplayName());

            boolean isSelected = category == selectedCategory;
            categoryTextView.setSelected(isSelected);

            // Set different background and text color based on selection state
            if (isSelected) {
                categoryTextView.setBackgroundResource(R.drawable.chip_selected);
                categoryTextView.setTextColor(itemView.getContext().getColor(android.R.color.white));
            } else {
                categoryTextView.setBackgroundResource(R.drawable.chip_unselected);
                categoryTextView.setTextColor(itemView.getContext().getColor(R.color.colorPrimary));
            }
        }
    }
}