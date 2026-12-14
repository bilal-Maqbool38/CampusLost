package com.example.models;

import androidx.annotation.DrawableRes;

/**
 * Represents a lost/found item category (e.g., Electronics, Books, ID Cards).
 */
public class ItemCategory {
    private final String categoryId;
    private final String name;
    @DrawableRes
    private final int iconRes;

    public ItemCategory(String categoryId, String name, @DrawableRes int iconRes) {
        this.categoryId = categoryId;
        this.name = name;
        this.iconRes = iconRes;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getName() {
        return name;
    }

    @DrawableRes
    public int getIconRes() {
        return iconRes;
    }
}
