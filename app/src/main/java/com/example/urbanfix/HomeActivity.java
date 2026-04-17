package com.example.urbanfix;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ComplaintAdapter adapter;
    private List<Complaint> allComplaints; // Full list from DB
    private List<Complaint> filteredList; // List to display (Search results)
    private TextView tvCommunityImpactCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        recyclerView = findViewById(R.id.recyclerView);
        EditText etSearchIssues = findViewById(R.id.etSearchIssues);
        tvCommunityImpactCount = findViewById(R.id.tvCommunityImpactCount);
        android.widget.ImageView ivHomeProfile = findViewById(R.id.ivHomeProfile);

        String currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : null;
        if (currentUserId != null && ivHomeProfile != null) {
            FirebaseFirestore.getInstance().collection("users").document(currentUserId).get().addOnSuccessListener(doc -> {
                if (doc.exists() && doc.getString("profileImageUrl") != null && !doc.getString("profileImageUrl").isEmpty()) {
                    ivHomeProfile.setImageTintList(null);
                    ivHomeProfile.setPadding(0, 0, 0, 0);
                    Glide.with(this).load(doc.getString("profileImageUrl")).circleCrop().into(ivHomeProfile);
                }
            });
        }

        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));

            allComplaints = new ArrayList<>();
            filteredList = new ArrayList<>();
            adapter = new ComplaintAdapter(this, filteredList);
            recyclerView.setAdapter(adapter);

            loadComplaints();
            updateImpactCount();
        }

        if (etSearchIssues != null) {
            etSearchIssues.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    filter(s.toString());
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
        }

        ExtendedFloatingActionButton fabReportIssue = findViewById(R.id.fabReportIssue);
        if (fabReportIssue != null) {
            fabReportIssue.setOnClickListener(v -> {
                Intent intent = new Intent(HomeActivity.this, ReportIssueActivity.class);
                startActivity(intent);
            });
        }

        // Bottom Navigation Wiring
        View navHome = findViewById(R.id.navHome);
        View navReports = findViewById(R.id.navReports);
        View navProfile = findViewById(R.id.navProfile);
        View navSettings = findViewById(R.id.navSettings);

        if (navHome != null) {
            navHome.setOnClickListener(v -> Toast.makeText(this, "Already on Home", Toast.LENGTH_SHORT).show());
        }
        
        if (navReports != null) {
            navReports.setOnClickListener(v -> {
                Intent intent = new Intent(HomeActivity.this, MyReportsActivity.class);
                startActivity(intent);
                overridePendingTransition(0, 0); // No animation for tab switch feel
            });
        }
        
        if (navProfile != null) {
            navProfile.setOnClickListener(v -> {
                Intent intent = new Intent(HomeActivity.this, ProfileActivity.class);
                startActivity(intent);
            });
        }
        
        if (navSettings != null) {
            navSettings.setOnClickListener(v -> Toast.makeText(this, "Settings screen coming soon!", Toast.LENGTH_SHORT).show());
        }
    }

    private void loadComplaints() {
        FirebaseFirestore.getInstance().collection("complaints")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener((value, error) -> {
                if (error != null) {
                    Toast.makeText(HomeActivity.this, "Error loading complaints.", Toast.LENGTH_SHORT).show();
                    return;
                }

                String currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";

                allComplaints.clear();
                if (value != null) {
                    for (QueryDocumentSnapshot doc : value) {
                        Complaint c = doc.toObject(Complaint.class);
                        // Only show issues under process (Reported, In Progress) for THIS user
                        if (!"Resolved".equalsIgnoreCase(c.getStatus()) && currentUserId.equals(c.getUserId())) {
                            allComplaints.add(c);
                        }
                    }
                }
                // Refresh filtered list based on current search text
                filter(""); 
            });
    }

    private void filter(String text) {
        filteredList.clear();
        if (text.isEmpty()) {
            filteredList.addAll(allComplaints);
        } else {
            String query = text.toLowerCase().trim();
            for (Complaint item : allComplaints) {
                if (item.getTitle().toLowerCase().contains(query) || 
                    item.getDescription().toLowerCase().contains(query) ||
                    item.getCategory().toLowerCase().contains(query)) {
                    filteredList.add(item);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void updateImpactCount() {
        FirebaseFirestore.getInstance().collection("complaints")
            .addSnapshotListener((value, error) -> {
                if (error == null && value != null) {
                    int count = value.size();
                    if (tvCommunityImpactCount != null) {
                        tvCommunityImpactCount.setText(String.format("%,d", count));
                    }
                }
            });
    }
}
