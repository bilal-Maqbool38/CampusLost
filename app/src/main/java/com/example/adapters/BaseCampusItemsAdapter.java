package com.example.adapters;

import android.content.Context;
import android.net.Uri;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.models.CampusItem;
import com.example.repositories.CampusDataSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Reusable base RecyclerView Adapter for CampusItem cards.
 * Subclassed by LostItemsAdapter, FoundItemsAdapter, and MyReportsAdapter.
 */
public abstract class BaseCampusItemsAdapter extends RecyclerView.Adapter<BaseCampusItemsAdapter.ItemViewHolder> {

    public interface OnItemInteractionListener {
        void onItemClick(CampusItem item);
        void onItemMoreClick(CampusItem item, View anchorView);
        void onItemLongClick(CampusItem item, View anchorView);
    }

    private final List<CampusItem> items = new ArrayList<>();
    private final OnItemInteractionListener listener;

    protected BaseCampusItemsAdapter(List<CampusItem> initialItems, OnItemInteractionListener listener) {
        if (initialItems != null) {
            items.addAll(initialItems);
        }
        this.listener = listener;
    }

    public void updateItems(List<CampusItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    public CampusItem getItemAt(int position) {
        if (position < 0 || position >= items.size()) {
            return null;
        }
        return items.get(position);
    }

    @NonNull
    @Override
    public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_campus_item, parent, false);
        return new ItemViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
        CampusItem item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvTitle.setText(item.getTitle());
        holder.tvDescription.setText(item.getDescription());
        holder.tvCategory.setText(item.getCategory());
        holder.tvLocation.setText(item.getLocation());
        holder.tvDate.setText(item.getDate());

        bindStatusBadge(context, holder.tvStatusBadge, item);
        bindThumbnail(context, holder.ivThumb, item);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });

        holder.btnMore.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemMoreClick(item, holder.btnMore);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onItemLongClick(item, holder.itemView);
                return true;
            }
            return false;
        });
    }

    private void bindStatusBadge(Context context, TextView badge, CampusItem item) {
        if (item.isRecovered()) {
            badge.setText(R.string.status_recovered);
            badge.setBackgroundResource(R.drawable.bg_badge_recovered);
            badge.setTextColor(ContextCompat.getColor(context, R.color.status_recovered));
        } else if (item.isLost()) {
            badge.setText(R.string.status_lost);
            badge.setBackgroundResource(R.drawable.bg_badge_lost);
            badge.setTextColor(ContextCompat.getColor(context, R.color.status_lost));
        } else {
            badge.setText(R.string.status_found);
            badge.setBackgroundResource(R.drawable.bg_badge_found);
            badge.setTextColor(ContextCompat.getColor(context, R.color.status_found));
        }
    }

    private void bindThumbnail(Context context, ImageView ivThumb, CampusItem item) {
        if (!TextUtils.isEmpty(item.getImagePath())) {
            try {
                ivThumb.setPadding(0, 0, 0, 0);
                ivThumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
                ivThumb.clearColorFilter();
                ivThumb.setImageURI(Uri.parse(item.getImagePath()));
                return;
            } catch (Exception ignored) {
                // Fall back to category icon below
            }
        }
        int padPx = Math.round(14 * context.getResources().getDisplayMetrics().density);
        ivThumb.setPadding(padPx, padPx, padPx, padPx);
        ivThumb.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        ivThumb.setImageResource(CampusDataSource.getInstance().getCategoryIconRes(item.getCategory()));
        int tint = item.isLost() ? R.color.status_lost : R.color.status_found;
        ivThumb.setColorFilter(ContextCompat.getColor(context, tint));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ItemViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivThumb;
        final TextView tvStatusBadge;
        final TextView tvCategory;
        final TextView tvTitle;
        final TextView tvDescription;
        final TextView tvLocation;
        final TextView tvDate;
        final ImageButton btnMore;

        public ItemViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumb = itemView.findViewById(R.id.ivItemThumb);
            tvStatusBadge = itemView.findViewById(R.id.tvItemStatusBadge);
            tvCategory = itemView.findViewById(R.id.tvItemCategory);
            tvTitle = itemView.findViewById(R.id.tvItemTitle);
            tvDescription = itemView.findViewById(R.id.tvItemDescription);
            tvLocation = itemView.findViewById(R.id.tvItemLocation);
            tvDate = itemView.findViewById(R.id.tvItemDate);
            btnMore = itemView.findViewById(R.id.btnItemMore);
        }
    }
}
