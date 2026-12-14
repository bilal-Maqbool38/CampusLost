package com.example.adapters;

import com.example.models.CampusItem;

import java.util.List;

/**
 * RecyclerView adapter specifically for Found campus items.
 */
public class FoundItemsAdapter extends BaseCampusItemsAdapter {

    public FoundItemsAdapter(List<CampusItem> foundItems, OnItemInteractionListener listener) {
        super(foundItems, listener);
    }
}
