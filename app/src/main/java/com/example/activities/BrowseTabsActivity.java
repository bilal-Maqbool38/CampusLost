package com.example.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.example.R;
import com.example.adapters.ItemsPagerAdapter;
import com.example.fragments.ItemsTabFragment;
import com.example.models.CampusItem;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.ItemMenuHelper;
import com.example.utils.LocalAuthStore;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * Hosts TabLayout + ViewPager2 navigation across All Items, Lost Items, Found Items, and My Reports,
 * along with Options Menu support.
 */
public class BrowseTabsActivity extends AppCompatActivity {

    public static final String EXTRA_INITIAL_TAB = "extra_initial_tab";
    public static final int TAB_ALL = 0;
    public static final int TAB_LOST = 1;
    public static final int TAB_FOUND = 2;
    public static final int TAB_MY_REPORTS = 3;

    private LocalAuthStore authStore;
    private ViewPager2 viewPager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_browse_tabs);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.browseTabsRoot));

        authStore = new LocalAuthStore(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbarBrowseTabs);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        TabLayout tabLayout = findViewById(R.id.tabLayoutItems);
        viewPager = findViewById(R.id.viewPagerItems);
        viewPager.setAdapter(new ItemsPagerAdapter(this));

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            switch (position) {
                case TAB_LOST:
                    tab.setText(R.string.tab_lost_items);
                    break;
                case TAB_FOUND:
                    tab.setText(R.string.tab_found_items);
                    break;
                case TAB_MY_REPORTS:
                    tab.setText(R.string.tab_my_reports);
                    break;
                case TAB_ALL:
                default:
                    tab.setText(R.string.tab_all_items);
                    break;
            }
        }).attach();

        int initialTab = getIntent().getIntExtra(EXTRA_INITIAL_TAB, TAB_ALL);
        if (initialTab >= 0 && initialTab < 4) {
            viewPager.setCurrentItem(initialTab, false);
        }

        FloatingActionButton fabReport = findViewById(R.id.fabTabsReport);
        fabReport.setOnClickListener(v -> {
            Intent intent = new Intent(BrowseTabsActivity.this, ReportItemActivity.class);
            String defaultType = viewPager.getCurrentItem() == TAB_FOUND
                    ? CampusItem.TYPE_FOUND : CampusItem.TYPE_LOST;
            intent.putExtra(ReportItemActivity.EXTRA_REPORT_TYPE, defaultType);
            startActivity(intent);
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_options_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (ItemMenuHelper.handleOptionsMenuSelection(this, item, authStore, this::refreshCurrentFragments)) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void refreshCurrentFragments() {
        for (Fragment fragment : getSupportFragmentManager().getFragments()) {
            if (fragment instanceof ItemsTabFragment) {
                ((ItemsTabFragment) fragment).refreshList();
            }
        }
    }
}
