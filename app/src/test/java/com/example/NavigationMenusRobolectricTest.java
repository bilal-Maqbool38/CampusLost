package com.example;

import androidx.fragment.app.FragmentActivity;

import com.example.adapters.ItemsPagerAdapter;
import com.example.fragments.ItemsTabFragment;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class NavigationMenusRobolectricTest {

    @Test
    public void itemsPagerAdapterCreatesFourTabs() {
        FragmentActivity host = Robolectric.buildActivity(FragmentActivity.class).setup().get();
        ItemsPagerAdapter pagerAdapter = new ItemsPagerAdapter(host);
        assertEquals(4, pagerAdapter.getItemCount());
        for (int i = 0; i < 4; i++) {
            assertTrue(pagerAdapter.createFragment(i) instanceof ItemsTabFragment);
        }
    }
}
