package com.example.adapters;

import com.example.models.CampusItem;

import java.util.List;

/**
 * RecyclerView adapter specifically for Lost campus items.
 */
public class LostItemsAdapter extends BaseCampusItemsAdapter {

    public LostItemsAdapter(List<CampusItem> lostItems, OnItemInteractionListener listener) {
        super(lostItems, listener);
    }
}
