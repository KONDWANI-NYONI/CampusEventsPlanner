package com.eventsplanner.campuseventsplanner.model;

import android.os.Parcel;
import android.os.Parcelable;
import java.util.Date;

public class Event implements Parcelable {
    private String id;
    private String title;
    private String description;
    private String location;
    private String organizer;
    private Date date;
    private Date time;
    private int duration;
    private EventCategory category;
    private String imagePath;

    public Event() {
        // Default constructor
    }

    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getOrganizer() { return organizer; }
    public void setOrganizer(String organizer) { this.organizer = organizer; }

    public Date getDate() { return date; }
    public void setDate(Date date) { this.date = date; }

    public Date getTime() { return time; }
    public void setTime(Date time) { this.time = time; }

    public int getDuration() { return duration; }
    public void setDuration(int duration) { this.duration = duration; }

    public EventCategory getCategory() { return category; }
    public void setCategory(EventCategory category) { this.category = category; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    // Parcelable implementation
    protected Event(Parcel in) {
        id = in.readString();
        title = in.readString();
        description = in.readString();
        location = in.readString();
        organizer = in.readString();
        long tmpDate = in.readLong();
        date = tmpDate != -1 ? new Date(tmpDate) : null;
        long tmpTime = in.readLong();
        time = tmpTime != -1 ? new Date(tmpTime) : null;
        duration = in.readInt();
        category = (EventCategory) in.readSerializable();
        imagePath = in.readString();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(id);
        dest.writeString(title);
        dest.writeString(description);
        dest.writeString(location);
        dest.writeString(organizer);
        dest.writeLong(date != null ? date.getTime() : -1);
        dest.writeLong(time != null ? time.getTime() : -1);
        dest.writeInt(duration);
        dest.writeSerializable(category);
        dest.writeString(imagePath);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    public static final Creator<Event> CREATOR = new Creator<Event>() {
        @Override
        public Event createFromParcel(Parcel in) {
            return new Event(in);
        }

        @Override
        public Event[] newArray(int size) {
            return new Event[size];
        }
    };
}