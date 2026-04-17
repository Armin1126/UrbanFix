package com.example.urbanfix;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class ComplaintDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_complaint_detail);

        TextView tvDetailTitle = findViewById(R.id.tvDetailTitle);
        TextView tvDetailCategory = findViewById(R.id.tvDetailCategory);
        TextView tvDetailStatus = findViewById(R.id.tvDetailStatus);
        TextView tvDetailDescription = findViewById(R.id.tvDetailDescription);
        TextView tvDetailLocation = findViewById(R.id.tvDetailLocation);
        ImageView ivDetailImage = findViewById(R.id.ivDetailImage);
        ImageView ivDetailProfile = findViewById(R.id.ivDetailProfile);

        String currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : null;
        if (currentUserId != null && ivDetailProfile != null) {
            FirebaseFirestore.getInstance().collection("users").document(currentUserId).get().addOnSuccessListener(doc -> {
                if (doc.exists() && doc.getString("profileImageUrl") != null && !doc.getString("profileImageUrl").isEmpty()) {
                    ivDetailProfile.setImageTintList(null);
                    ivDetailProfile.setPadding(0, 0, 0, 0);
                    Glide.with(this).load(doc.getString("profileImageUrl")).circleCrop().into(ivDetailProfile);
                }
            });
        }

        Complaint complaint = (Complaint) getIntent().getSerializableExtra("complaint");
        if (complaint != null) {
            tvDetailTitle.setText(complaint.getTitle());
            tvDetailCategory.setText(complaint.getCategory());
            tvDetailStatus.setText(complaint.getStatus());
            tvDetailDescription.setText(complaint.getDescription());

            if (complaint.getLocationAddress() != null && !complaint.getLocationAddress().isEmpty()) {
                if (tvDetailLocation != null) {
                    tvDetailLocation.setText(complaint.getLocationAddress());
                }
            }

            if (complaint.getImageUrl() != null && !complaint.getImageUrl().isEmpty()) {
                Glide.with(this)
                    .load(complaint.getImageUrl())
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(ivDetailImage);
            }
        }

        ImageView btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
    }
}
