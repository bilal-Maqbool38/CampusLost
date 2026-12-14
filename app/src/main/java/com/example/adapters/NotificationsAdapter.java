package com.example.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.models.CampusNotification;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView Adapter displaying campus notifications and alerts.
 */
public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.NotificationViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClicked(CampusNotification notification);
    }

    private final List<CampusNotification> items = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public NotificationsAdapter(OnNotificationClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<CampusNotification> notifications) {
        items.clear();
        if (notifications != null) {
            items.addAll(notifications);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        CampusNotification notif = items.get(position);
        holder.tvTitle.setText(notif.getTitle());
        holder.tvMessage.setText(notif.getMessage());
        holder.tvTimestamp.setText(notif.getTimestamp());
        holder.viewUnreadDot.setVisibility(notif.isRead() ? View.GONE : View.VISIBLE);

        if (CampusNotification.TYPE_RECOVERY.equals(notif.getType())) {
            holder.ivIcon.setImageResource(R.drawable.ic_check_circle);
            holder.ivIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_found));
            holder.cardIconBg.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_found_bg));
        } else if (CampusNotification.TYPE_SYNC.equals(notif.getType())) {
            holder.ivIcon.setImageResource(R.drawable.ic_refresh);
            holder.ivIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_recovered));
            holder.cardIconBg.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.status_recovered_bg));
        } else {
            holder.ivIcon.setImageResource(R.drawable.ic_notifications);
            holder.ivIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.brand_navy));
            holder.cardIconBg.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.brand_navy_container));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNotificationClicked(notif);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class NotificationViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardIconBg;
        final ImageView ivIcon;
        final TextView tvTitle;
        final TextView tvMessage;
        final TextView tvTimestamp;
        final View viewUnreadDot;

        NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            cardIconBg = itemView.findViewById(R.id.cardNotifIconBg);
            ivIcon = itemView.findViewById(R.id.ivNotifIcon);
            tvTitle = itemView.findViewById(R.id.tvNotifTitle);
            tvMessage = itemView.findViewById(R.id.tvNotifMessage);
            tvTimestamp = itemView.findViewById(R.id.tvNotifTimestamp);
            viewUnreadDot = itemView.findViewById(R.id.viewNotifUnreadDot);
        }
    }
}
