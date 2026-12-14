package com.example.adapters;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.activities.ItemsListActivity;
import com.example.fragments.ItemsTabFragment;

/**
 * ViewPager2 FragmentStateAdapter hosting the 4 main item tabs:
 * All Items, Lost Items, Found Items, and My Reports.
 */
public class ItemsPagerAdapter extends FragmentStateAdapter {

    public ItemsPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 1:
                return ItemsTabFragment.newInstance(ItemsListActivity.MODE_LOST);
            case 2:
                return ItemsTabFragment.newInstance(ItemsListActivity.MODE_FOUND);
            case 3:
                return ItemsTabFragment.newInstance(ItemsListActivity.MODE_MY_REPORTS);
            case 0:
            default:
                return ItemsTabFragment.newInstance(ItemsListActivity.MODE_ALL);
        }
    }

    @Override
    public int getItemCount() {
        return 4;
    }
}
