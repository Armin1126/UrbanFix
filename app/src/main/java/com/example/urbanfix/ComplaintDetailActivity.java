package com.example.urbanfix;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class ComplaintDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_complaint_detail);

        // Syncing with Modern Material 3 IDs
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        TextView tvDetailTitle = findViewById(R.id.tvDetailTitle);
        Chip chipDetailCategory = findViewById(R.id.chipDetailCategory);
        Chip chipDetailStatus = findViewById(R.id.chipDetailStatus);
        TextView tvDetailDescription = findViewById(R.id.tvDetailDescription);
        TextView tvDetailLocation = findViewById(R.id.tvDetailLocation);
        ImageView ivDetailImage = findViewById(R.id.ivDetailImage);
        ImageView ivDetailProfile = findViewById(R.id.ivDetailProfile);

        // Setup Back Navigation via Toolbar
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        // Load Current User Profile Image
        String currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : null;
        if (currentUserId != null && ivDetailProfile != null) {
            FirebaseFirestore.getInstance().collection("users").document(currentUserId).get().addOnSuccessListener(doc -> {
                if (doc.exists() && doc.getString("profileImageUrl") != null) {
                    ivDetailProfile.setImageTintList(null);
                    ivDetailProfile.setPadding(0, 0, 0, 0);
                    Glide.with(this).load(doc.getString("profileImageUrl")).into(ivDetailProfile);
                }
            });
        }

        // Populate Data
        Complaint complaint = (Complaint) getIntent().getSerializableExtra("complaint");
        if (complaint != null) {
            if (tvDetailTitle != null) tvDetailTitle.setText(complaint.getTitle());
            if (chipDetailCategory != null) chipDetailCategory.setText(complaint.getCategory());
            if (chipDetailStatus != null) chipDetailStatus.setText(complaint.getStatus());
            if (tvDetailDescription != null) tvDetailDescription.setText(complaint.getDescription());
            if (tvDetailLocation != null) tvDetailLocation.setText(complaint.getLocationAddress());

            if (complaint.getImageUrl() != null && !complaint.getImageUrl().isEmpty()) {
                Glide.with(this)
                    .load(complaint.getImageUrl())
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .centerCrop()
                    .into(ivDetailImage);
            }
        }
    }
}
