package com.example.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ContextMenu;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.adapters.BaseCampusItemsAdapter;
import com.example.adapters.CategoriesAdapter;
import com.example.adapters.FoundItemsAdapter;
import com.example.adapters.LostItemsAdapter;
import com.example.adapters.MyReportsAdapter;
import com.example.models.CampusItem;
import com.example.models.User;
import com.example.repositories.CampusDataSource;
import com.example.utils.EdgeToEdgeHelper;
import com.example.utils.ItemMenuHelper;
import com.example.utils.LocalAuthStore;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays Lost Items, Found Items, My Reports, or All Items using custom RecyclerView adapters,
 * horizontal CategoriesAdapter filtering, keyword search, Options Menu, Popup Menu, and Context Menu.
 */
public class ItemsListActivity extends AppCompatActivity implements BaseCampusItemsAdapter.OnItemInteractionListener {

    public static final String EXTRA_MODE = "extra_mode";
    public static final String MODE_ALL = "ALL";
    public static final String MODE_LOST = "LOST";
    public static final String MODE_FOUND = "FOUND";
    public static final String MODE_MY_REPORTS = "MY_REPORTS";

    private String currentMode = MODE_ALL;
    private String selectedCategory = CampusDataSource.CATEGORY_ALL;
    private String currentQuery = "";
    private String statusFilter = "ALL";
    private boolean newestFirst = true;

    private CampusDataSource dataSource;
    private LocalAuthStore authStore;
    private BaseCampusItemsAdapter itemsAdapter;
    private RecyclerView rvItems;
    private LinearLayout emptyState;
    private CampusItem contextSelectedItem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_items_list);
        EdgeToEdgeHelper.setup(this, findViewById(R.id.itemsListRoot));

        dataSource = CampusDataSource.getInstance();
        authStore = new LocalAuthStore(this);

        String mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode != null) {
            currentMode = mode;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbarItemsList);
        toolbar.setTitle(resolveTitle());
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        rvItems = findViewById(R.id.rvItems);
        emptyState = findViewById(R.id.emptyItemsState);
        rvItems.setLayoutManager(new LinearLayoutManager(this));
        registerForContextMenu(rvItems);

        setupCategoriesRecycler();
        setupItemsAdapter();
        setupSearchInput();
        setupStatusAndSortControls();

        FloatingActionButton fabReport = findViewById(R.id.fabReportItem);
        fabReport.setOnClickListener(v -> {
            Intent intent = new Intent(ItemsListActivity.this, ReportItemActivity.class);
            String defaultType = MODE_FOUND.equals(currentMode) ? CampusItem.TYPE_FOUND : CampusItem.TYPE_LOST;
            intent.putExtra(ReportItemActivity.EXTRA_REPORT_TYPE, defaultType);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshList();
    }

    private String resolveTitle() {
        if (MODE_LOST.equals(currentMode)) return getString(R.string.title_lost_items);
        if (MODE_FOUND.equals(currentMode)) return getString(R.string.title_found_items);
        if (MODE_MY_REPORTS.equals(currentMode)) return getString(R.string.title_my_reports);
        return getString(R.string.title_all_items);
    }

    private void setupCategoriesRecycler() {
        RecyclerView rvCategories = findViewById(R.id.rvCategories);
        rvCategories.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        CategoriesAdapter categoriesAdapter = new CategoriesAdapter(dataSource.getCategories(), category -> {
            selectedCategory = category.getName();
            refreshList();
        });
        rvCategories.setAdapter(categoriesAdapter);
    }

    private void setupItemsAdapter() {
        if (MODE_LOST.equals(currentMode)) {
            itemsAdapter = new LostItemsAdapter(new ArrayList<>(), this);
        } else if (MODE_FOUND.equals(currentMode)) {
            itemsAdapter = new FoundItemsAdapter(new ArrayList<>(), this);
        } else {
            itemsAdapter = new MyReportsAdapter(new ArrayList<>(), this);
        }
        rvItems.setAdapter(itemsAdapter);
    }

    private void setupSearchInput() {
        TextInputEditText etSearch = findViewById(R.id.etSearchItems);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s != null ? s.toString() : "";
                refreshList();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    private void setupStatusAndSortControls() {
        ChipGroup statusGroup = findViewById(R.id.chipGroupStatusList);
        statusGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipStatusOpen) {
                statusFilter = CampusItem.STATUS_OPEN;
            } else if (id == R.id.chipStatusRecovered) {
                statusFilter = CampusItem.STATUS_RECOVERED;
            } else {
                statusFilter = "ALL";
            }
            refreshList();
        });

        Chip sortChip = findViewById(R.id.chipSortDateList);
        sortChip.setOnClickListener(v -> {
            newestFirst = !newestFirst;
            sortChip.setText(newestFirst ? R.string.sort_newest_first : R.string.sort_oldest_first);
            refreshList();
        });
    }

    private void refreshList() {
        List<CampusItem> baseList;
        if (MODE_LOST.equals(currentMode)) {
            baseList = dataSource.getLostItems();
        } else if (MODE_FOUND.equals(currentMode)) {
            baseList = dataSource.getFoundItems();
        } else if (MODE_MY_REPORTS.equals(currentMode)) {
            User currentUser = authStore.getCurrentUser();
            String userId = currentUser != null ? currentUser.getUserId() : "";
            baseList = dataSource.getMyReports(userId);
        } else {
            baseList = dataSource.getAllItems();
        }

        List<CampusItem> filtered = dataSource.filterAndSortItems(
                baseList, currentQuery, selectedCategory, statusFilter, newestFirst);
        itemsAdapter.updateItems(filtered);

        if (filtered.isEmpty()) {
            rvItems.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
        } else {
            rvItems.setVisibility(View.VISIBLE);
            emptyState.setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_options_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (ItemMenuHelper.handleOptionsMenuSelection(this, item, authStore, this::refreshList)) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onCreateContextMenu(
            ContextMenu menu,
            View v,
            @Nullable ContextMenu.ContextMenuInfo menuInfo
    ) {
        super.onCreateContextMenu(menu, v, menuInfo);
        getMenuInflater().inflate(R.menu.menu_item_context, menu);
        if (contextSelectedItem != null) {
            menu.setHeaderTitle(contextSelectedItem.getTitle());
        }
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        if (contextSelectedItem == null) {
            return super.onContextItemSelected(item);
        }
        boolean handled = ItemMenuHelper.handleContextMenuSelection(
                this, item, contextSelectedItem, authStore, this::refreshList);
        return handled || super.onContextItemSelected(item);
    }

    @Override
    public void onItemClick(CampusItem item) {
        ItemMenuHelper.openItemDetail(this, item);
    }

    @Override
    public void onItemMoreClick(CampusItem item, View anchorView) {
        ItemMenuHelper.showItemPopupMenu(this, anchorView, item, authStore, this::refreshList);
    }

    @Override
    public void onItemLongClick(CampusItem item, View anchorView) {
        contextSelectedItem = item;
        rvItems.showContextMenu();
    }
}
