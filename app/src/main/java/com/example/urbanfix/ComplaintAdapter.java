package com.example.urbanfix;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.chip.Chip;
import com.google.android.material.imageview.ShapeableImageView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ComplaintAdapter extends RecyclerView.Adapter<ComplaintAdapter.ComplaintViewHolder> {

    private final Context context;
    private final List<Complaint> complaintList;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());

    public ComplaintAdapter(Context context, List<Complaint> complaintList) {
        this.context = context;
        this.complaintList = complaintList;
    }

    @NonNull
    @Override
    public ComplaintViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_complaint, parent, false);
        return new ComplaintViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ComplaintViewHolder holder, int position) {
        Complaint complaint = complaintList.get(position);
        
        holder.tvTitle.setText(complaint.getTitle());
        holder.chipCategory.setText(complaint.getCategory());
        holder.chipStatus.setText(complaint.getStatus());
        
        // Format and set the real date
        if (complaint.getTimestamp() > 0) {
            String dateStr = dateFormat.format(new Date(complaint.getTimestamp()));
            holder.tvDate.setText(dateStr);
        } else {
            holder.tvDate.setText("Date Unknown");
        }
        
        // Load Image Thumbnail
        if (complaint.getImageUrl() != null && !complaint.getImageUrl().isEmpty()) {
            holder.ivThumbnail.setVisibility(View.VISIBLE);
            Glide.with(context)
                .load(complaint.getImageUrl())
                .placeholder(android.R.drawable.ic_menu_gallery)
                .centerCrop()
                .into(holder.ivThumbnail);
        } else {
            holder.ivThumbnail.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, ComplaintDetailActivity.class);
            intent.putExtra("complaint", complaint);
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return complaintList.size();
    }

    static class ComplaintViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDate;
        Chip chipCategory, chipStatus;
        ShapeableImageView ivThumbnail;

        public ComplaintViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDate = itemView.findViewById(R.id.tvDate);
            chipCategory = itemView.findViewById(R.id.chipCategory);
            chipStatus = itemView.findViewById(R.id.chipStatus);
            ivThumbnail = itemView.findViewById(R.id.ivComplaintThumbnail);
        }
    }
}
