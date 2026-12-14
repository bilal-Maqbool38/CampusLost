package com.example.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.models.ItemCategory;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying horizontal category filter chips.
 */
public class CategoriesAdapter extends RecyclerView.Adapter<CategoriesAdapter.CategoryViewHolder> {

    public interface OnCategorySelectedListener {
        void onCategorySelected(ItemCategory category);
    }

    private final List<ItemCategory> categories = new ArrayList<>();
    private final OnCategorySelectedListener listener;
    private String selectedCategoryName = "All";

    public CategoriesAdapter(List<ItemCategory> initialCategories, OnCategorySelectedListener listener) {
        if (initialCategories != null) {
            categories.addAll(initialCategories);
        }
        this.listener = listener;
    }

    public void setSelectedCategory(String categoryName) {
        this.selectedCategoryName = categoryName;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_chip, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        ItemCategory category = categories.get(position);
        Context context = holder.itemView.getContext();
        boolean isSelected = category.getName().equalsIgnoreCase(selectedCategoryName);

        holder.tvName.setText(category.getName());
        holder.ivIcon.setImageResource(category.getIconRes());

        if (isSelected) {
            holder.card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.brand_navy));
            holder.card.setStrokeColor(ContextCompat.getColor(context, R.color.brand_navy));
            holder.tvName.setTextColor(ContextCompat.getColor(context, R.color.text_on_brand));
            holder.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.text_on_brand));
        } else {
            holder.card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.app_surface));
            holder.card.setStrokeColor(ContextCompat.getColor(context, R.color.app_outline));
            holder.tvName.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            holder.ivIcon.setColorFilter(ContextCompat.getColor(context, R.color.brand_navy));
        }

        holder.card.setOnClickListener(v -> {
            selectedCategoryName = category.getName();
            notifyDataSetChanged();
            if (listener != null) {
                listener.onCategorySelected(category);
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView card;
        final ImageView ivIcon;
        final TextView tvName;

        CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.chipCategoryCard);
            ivIcon = itemView.findViewById(R.id.ivCategoryIcon);
            tvName = itemView.findViewById(R.id.tvCategoryName);
        }
    }
}
