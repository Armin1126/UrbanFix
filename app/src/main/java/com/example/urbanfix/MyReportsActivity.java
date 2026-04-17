package com.example.urbanfix;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class MyReportsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ComplaintAdapter adapter;
    private List<Complaint> complaintList;
    private View layoutEmptyState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_reports);

        recyclerView = findViewById(R.id.recyclerViewMyReports);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        
        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));

            complaintList = new ArrayList<>();
            adapter = new ComplaintAdapter(this, complaintList);
            recyclerView.setAdapter(adapter);

            FirebaseFirestore.getInstance().collection("complaints")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Toast.makeText(MyReportsActivity.this, "Error loading complaints.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";

                    complaintList.clear();
                    if (value != null) {
                        for (QueryDocumentSnapshot doc : value) {
                            Complaint c = doc.toObject(Complaint.class);
                            // Filter for Resolved issues specifically for THIS user
                            if ("Resolved".equalsIgnoreCase(c.getStatus()) && currentUserId.equals(c.getUserId())) {
                                complaintList.add(c);
                            }
                        }
                    }
                    adapter.notifyDataSetChanged();
                    
                    if (layoutEmptyState != null) {
                        if (complaintList.isEmpty()) {
                            recyclerView.setVisibility(View.GONE);
                            layoutEmptyState.setVisibility(View.VISIBLE);
                        } else {
                            recyclerView.setVisibility(View.VISIBLE);
                            layoutEmptyState.setVisibility(View.GONE);
                        }
                    }
                });
        }

        // Bottom Navigation Wiring
        View navHome = findViewById(R.id.navHome);
        View navReports = findViewById(R.id.navReports);
        View navProfile = findViewById(R.id.navProfile);
        View navSettings = findViewById(R.id.navSettings);

        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                Intent intent = new Intent(MyReportsActivity.this, HomeActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(intent);
                overridePendingTransition(0, 0);
                finish();
            });
        }
        
        if (navReports != null) {
            navReports.setOnClickListener(v -> Toast.makeText(this, "Already on My Reports", Toast.LENGTH_SHORT).show());
        }
        
        if (navProfile != null) {
            navProfile.setOnClickListener(v -> {
                Intent intent = new Intent(MyReportsActivity.this, ProfileActivity.class);
                startActivity(intent);
                overridePendingTransition(0, 0);
            });
        }
        
        if (navSettings != null) {
            navSettings.setOnClickListener(v -> Toast.makeText(this, "Settings screen coming soon!", Toast.LENGTH_SHORT).show());
        }
    }
}
