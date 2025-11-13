package com.eventsplanner.campuseventsplanner.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.eventsplanner.campuseventsplanner.R;
import com.eventsplanner.campuseventsplanner.model.Event;
import com.eventsplanner.campuseventsplanner.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {

    private List<Event> events;
    private OnItemClickListener onItemClickListener;

    public EventAdapter() {
        this.events = new ArrayList<>();
    }

    public void setEvents(List<Event> events) {
        this.events = events;
        notifyDataSetChanged();
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.onItemClickListener = listener;
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        Event event = events.get(position);
        holder.bind(event);
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    class EventViewHolder extends RecyclerView.ViewHolder {
        private TextView tvTitle, tvDate, tvTime, tvLocation, tvCategory;
        private ImageView ivEventImage;

        public EventViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_event_title);
            tvDate = itemView.findViewById(R.id.tv_event_date);
            tvTime = itemView.findViewById(R.id.tv_event_time);
            tvLocation = itemView.findViewById(R.id.tv_event_location);
            tvCategory = itemView.findViewById(R.id.tv_event_category);
            ivEventImage = itemView.findViewById(R.id.iv_event_image);

            itemView.setOnClickListener(v -> {
                if (onItemClickListener != null) {
                    onItemClickListener.onItemClick(events.get(getAdapterPosition()));
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (onItemClickListener != null) {
                    onItemClickListener.onItemLongClick(events.get(getAdapterPosition()));
                    return true;
                }
                return false;
            });
        }

        public void bind(Event event) {
            tvTitle.setText(event.getTitle());
            tvDate.setText(DateUtils.formatDate(event.getDate()));
            tvTime.setText(DateUtils.formatTime(event.getTime()));
            tvLocation.setText(event.getLocation());
            tvCategory.setText(event.getCategory().getDisplayName());

            // Use getImagePath() instead of getImageUri()
            if (event.getImagePath() != null && !event.getImagePath().isEmpty()) {
                Glide.with(itemView.getContext())
                        .load(event.getImagePath())
                        .placeholder(R.drawable.ic_event_placeholder)
                        .error(R.drawable.ic_event_placeholder)
                        .into(ivEventImage);
            } else {
                ivEventImage.setImageResource(R.drawable.ic_event_placeholder);
            }
        }
    }

    public interface OnItemClickListener {
        void onItemClick(Event event);
        void onItemLongClick(Event event);
    }
}