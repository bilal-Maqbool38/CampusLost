package com.example.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.activities.ItemsListActivity;
import com.example.adapters.BaseCampusItemsAdapter;
import com.example.adapters.CategoriesAdapter;
import com.example.adapters.FoundItemsAdapter;
import com.example.adapters.LostItemsAdapter;
import com.example.adapters.MyReportsAdapter;
import com.example.models.CampusItem;
import com.example.models.User;
import com.example.repositories.CampusDataSource;
import com.example.utils.ItemMenuHelper;
import com.example.utils.LocalAuthStore;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

/**
 * Reusable tab fragment displaying All Items, Lost Items, Found Items, or My Reports
 * with search, category filter, Popup Menu, and Context Menu support.
 */
public class ItemsTabFragment extends Fragment implements BaseCampusItemsAdapter.OnItemInteractionListener {

    private static final String ARG_MODE = "arg_mode";

    private String mode = ItemsListActivity.MODE_ALL;
    private String selectedCategory = CampusDataSource.CATEGORY_ALL;
    private String currentQuery = "";
    private String statusFilter = "ALL";
    private boolean newestFirst = true;

    private CampusDataSource dataSource;
    private LocalAuthStore authStore;
    private BaseCampusItemsAdapter adapter;
    private RecyclerView rvItems;
    private LinearLayout emptyState;
    private CampusItem contextSelectedItem;

    public static ItemsTabFragment newInstance(String mode) {
        ItemsTabFragment fragment = new ItemsTabFragment();
        Bundle args = new Bundle();
        args.putString(ARG_MODE, mode);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mode = getArguments().getString(ARG_MODE, ItemsListActivity.MODE_ALL);
        }
        dataSource = CampusDataSource.getInstance();
        authStore = new LocalAuthStore(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(R.layout.fragment_items_tab, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvItems = view.findViewById(R.id.rvTabItems);
        emptyState = view.findViewById(R.id.tabEmptyState);
        rvItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        registerForContextMenu(rvItems);

        RecyclerView rvCategories = view.findViewById(R.id.rvTabCategories);
        rvCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvCategories.setAdapter(new CategoriesAdapter(dataSource.getCategories(), category -> {
            selectedCategory = category.getName();
            refreshList();
        }));

        if (ItemsListActivity.MODE_LOST.equals(mode)) {
            adapter = new LostItemsAdapter(new ArrayList<>(), this);
        } else if (ItemsListActivity.MODE_FOUND.equals(mode)) {
            adapter = new FoundItemsAdapter(new ArrayList<>(), this);
        } else {
            adapter = new MyReportsAdapter(new ArrayList<>(), this);
        }
        rvItems.setAdapter(adapter);

        TextInputEditText etSearch = view.findViewById(R.id.etTabSearch);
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

        ChipGroup statusGroup = view.findViewById(R.id.chipGroupStatusTab);
        statusGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chipTabStatusOpen) {
                statusFilter = CampusItem.STATUS_OPEN;
            } else if (id == R.id.chipTabStatusRecovered) {
                statusFilter = CampusItem.STATUS_RECOVERED;
            } else {
                statusFilter = "ALL";
            }
            refreshList();
        });

        Chip sortChip = view.findViewById(R.id.chipSortDateTab);
        sortChip.setOnClickListener(v -> {
            newestFirst = !newestFirst;
            sortChip.setText(newestFirst ? R.string.sort_newest_first : R.string.sort_oldest_first);
            refreshList();
        });

        refreshList();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshList();
    }

    public void refreshList() {
        if (adapter == null || dataSource == null) return;
        List<CampusItem> base;
        if (ItemsListActivity.MODE_LOST.equals(mode)) {
            base = dataSource.getLostItems();
        } else if (ItemsListActivity.MODE_FOUND.equals(mode)) {
            base = dataSource.getFoundItems();
        } else if (ItemsListActivity.MODE_MY_REPORTS.equals(mode)) {
            User currentUser = authStore.getCurrentUser();
            base = dataSource.getMyReports(currentUser != null ? currentUser.getUserId() : "");
        } else {
            base = dataSource.getAllItems();
        }

        List<CampusItem> filtered = dataSource.filterAndSortItems(
                base, currentQuery, selectedCategory, statusFilter, newestFirst);
        adapter.updateItems(filtered);

        if (filtered.isEmpty()) {
            rvItems.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
        } else {
            rvItems.setVisibility(View.VISIBLE);
            emptyState.setVisibility(View.GONE);
        }
    }

    @Override
    public void onItemClick(CampusItem item) {
        ItemMenuHelper.openItemDetail(requireContext(), item);
    }

    @Override
    public void onItemMoreClick(CampusItem item, View anchorView) {
        ItemMenuHelper.showItemPopupMenu(requireContext(), anchorView, item, authStore, this::refreshList);
    }

    @Override
    public void onItemLongClick(CampusItem item, View anchorView) {
        contextSelectedItem = item;
        rvItems.showContextMenu();
    }

    @Override
    public void onCreateContextMenu(
            @NonNull ContextMenu menu,
            @NonNull View v,
            @Nullable ContextMenu.ContextMenuInfo menuInfo
    ) {
        super.onCreateContextMenu(menu, v, menuInfo);
        requireActivity().getMenuInflater().inflate(R.menu.menu_item_context, menu);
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
                requireContext(), item, contextSelectedItem, authStore, this::refreshList);
        return handled || super.onContextItemSelected(item);
    }
}
