package com.example.adapters;

import com.example.models.CampusItem;

import java.util.List;

/**
 * RecyclerView adapter displaying items reported by the currently signed-in student.
 */
public class MyReportsAdapter extends BaseCampusItemsAdapter {

    public MyReportsAdapter(List<CampusItem> myReports, OnItemInteractionListener listener) {
        super(myReports, listener);
    }
}
