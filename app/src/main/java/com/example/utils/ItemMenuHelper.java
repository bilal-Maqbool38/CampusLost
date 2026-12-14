package com.example.utils;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.widget.PopupMenu;

import com.example.R;
import com.example.activities.DashboardActivity;
import com.example.activities.ItemDetailActivity;
import com.example.activities.LoginActivity;
import com.example.activities.ProfileActivity;
import com.example.activities.ReportItemActivity;
import com.example.activities.SettingsActivity;
import com.example.models.CampusItem;
import com.example.models.User;
import com.example.repositories.CampusDataSource;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Centralizes Options Menu, Popup Menu, Context Menu actions, About dialog, and Logout dialog
 * so all Activities and Fragments behave consistently across CampusLostFound.
 */
public final class ItemMenuHelper {

    public interface OnDataChangedCallback {
        void onDataChanged();
    }

    private ItemMenuHelper() {
    }

    public static void showItemPopupMenu(
            Context context,
            View anchorView,
            CampusItem item,
            LocalAuthStore authStore,
            OnDataChangedCallback callback
    ) {
        PopupMenu popup = new PopupMenu(context, anchorView);
        popup.getMenuInflater().inflate(R.menu.menu_item_popup, popup.getMenu());
        popup.setOnMenuItemClickListener(menuItem -> {
            int id = menuItem.getItemId();
            if (id == R.id.action_pop_view) {
                openItemDetail(context, item);
                return true;
            } else if (id == R.id.action_pop_edit) {
                openEditItem(context, item, authStore);
                return true;
            } else if (id == R.id.action_pop_share) {
                shareItem(context, item);
                return true;
            } else if (id == R.id.action_pop_delete) {
                confirmDeleteItem(context, item, authStore, callback);
                return true;
            }
            return false;
        });
        popup.show();
    }

    public static boolean handleContextMenuSelection(
            Context context,
            MenuItem menuItem,
            CampusItem item,
            LocalAuthStore authStore,
            OnDataChangedCallback callback
    ) {
        if (item == null) return false;
        int id = menuItem.getItemId();
        if (id == R.id.action_ctx_view) {
            openItemDetail(context, item);
            return true;
        } else if (id == R.id.action_ctx_edit) {
            openEditItem(context, item, authStore);
            return true;
        } else if (id == R.id.action_ctx_mark_recovered) {
            CampusDataSource.getInstance().markAsRecovered(item.getItemId());
            Toast.makeText(context, R.string.item_marked_recovered, Toast.LENGTH_SHORT).show();
            if (callback != null) callback.onDataChanged();
            return true;
        } else if (id == R.id.action_ctx_delete) {
            confirmDeleteItem(context, item, authStore, callback);
            return true;
        }
        return false;
    }

    public static boolean handleOptionsMenuSelection(
            Activity activity,
            MenuItem menuItem,
            LocalAuthStore authStore,
            OnDataChangedCallback refreshCallback
    ) {
        int id = menuItem.getItemId();
        if (id == R.id.action_opt_home) {
            if (!(activity instanceof DashboardActivity)) {
                Intent intent = new Intent(activity, DashboardActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(intent);
            }
            return true;
        } else if (id == R.id.action_opt_profile) {
            if (!(activity instanceof ProfileActivity)) {
                activity.startActivity(new Intent(activity, ProfileActivity.class));
            }
            return true;
        } else if (id == R.id.action_opt_settings) {
            if (!(activity instanceof SettingsActivity)) {
                activity.startActivity(new Intent(activity, SettingsActivity.class));
            }
            return true;
        } else if (id == R.id.action_opt_refresh) {
            if (refreshCallback != null) {
                refreshCallback.onDataChanged();
            }
            Toast.makeText(activity, R.string.refreshed_notice, Toast.LENGTH_SHORT).show();
            return true;
        } else if (id == R.id.action_opt_about) {
            showAboutDialog(activity);
            return true;
        } else if (id == R.id.action_opt_logout) {
            confirmLogout(activity, authStore);
            return true;
        }
        return false;
    }

    public static void openItemDetail(Context context, CampusItem item) {
        Intent intent = new Intent(context, ItemDetailActivity.class);
        intent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, item.getItemId());
        context.startActivity(intent);
    }

    public static void openEditItem(Context context, CampusItem item, LocalAuthStore authStore) {
        if (!isOwner(item, authStore)) {
            Toast.makeText(context, R.string.owner_only_action, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(context, ReportItemActivity.class);
        intent.putExtra(ReportItemActivity.EXTRA_EDIT_ITEM_ID, item.getItemId());
        context.startActivity(intent);
    }

    public static void confirmDeleteItem(
            Context context,
            CampusItem item,
            LocalAuthStore authStore,
            OnDataChangedCallback callback
    ) {
        if (!isOwner(item, authStore)) {
            Toast.makeText(context, R.string.owner_only_action, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.delete_confirm_title)
                .setMessage(context.getString(R.string.delete_confirm_message, item.getTitle()))
                .setPositiveButton(R.string.detail_delete_item, (dialog, which) -> {
                    CampusDataSource.getInstance().deleteItem(item.getItemId());
                    Toast.makeText(context, R.string.item_deleted_message, Toast.LENGTH_SHORT).show();
                    if (callback != null) callback.onDataChanged();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    public static void shareItem(Context context, CampusItem item) {
        String shareText = "[" + item.getItemType() + "] " + item.getTitle()
                + "\nLocation: " + item.getLocation()
                + "\nDate: " + item.getDate()
                + "\nDetails: " + item.getDescription();
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, item.getTitle());
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.detail_share_item)));
    }

    public static void showAboutDialog(Context context) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.about_title)
                .setMessage(R.string.about_message)
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    public static void confirmLogout(Activity activity, LocalAuthStore authStore) {
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setPositiveButton(R.string.profile_logout, (dialog, which) -> {
                    authStore.logout();
                    Intent intent = new Intent(activity, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    activity.startActivity(intent);
                    activity.finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static boolean isOwner(CampusItem item, LocalAuthStore authStore) {
        User currentUser = authStore != null ? authStore.getCurrentUser() : null;
        return currentUser != null && currentUser.getUserId().equals(item.getUserId());
    }
}
