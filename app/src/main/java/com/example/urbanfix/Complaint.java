package com.example.urbanfix;

import androidx.annotation.Keep;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.IgnoreExtraProperties;
import java.io.Serializable;

/**
 * Model class for a Community Complaint.
 * The @Keep annotation prevents ProGuard from removing these methods during minification.
 */
@Keep
@IgnoreExtraProperties
public class Complaint implements Serializable {
    @DocumentId
    private String id;
    private String title;
    private String category;
    private String description;
    private String status;
    private long timestamp;
    private String userId;
    private String imageUrl;
    private String locationAddress;

    /**
     * Required empty constructor for Firebase Firestore reflection.
     */
    public Complaint() {}

    public Complaint(String title, String category, String description, String status, String userId, String imageUrl, String locationAddress) {
        this.title = title;
        this.category = category;
        this.description = description;
        this.status = status;
        this.userId = userId;
        this.imageUrl = imageUrl;
        this.locationAddress = locationAddress;
        this.timestamp = System.currentTimeMillis();
    }

    // Getters and Setters used by Firestore reflection
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getLocationAddress() { return locationAddress; }
    public void setLocationAddress(String locationAddress) { this.locationAddress = locationAddress; }
}
