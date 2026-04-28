package com.example.urbanfix;

import android.view.View;
import androidx.core.content.ContextCompat;
import com.google.android.material.snackbar.Snackbar;

/**
 * Utility class to show styled Material 3 Snackbars.
 */
public class SnackbarHelper {

    /**
     * Shows a success snackbar with a teal background.
     */
    public static void showSuccessSnackbar(View rootLayout, String message) {
        createBaseSnackbar(rootLayout, message, Snackbar.LENGTH_SHORT, R.color.primary, R.color.on_primary, null).show();
    }

    /**
     * Shows an error snackbar with a red background.
     */
    public static void showErrorSnackbar(View rootLayout, String message) {
        createBaseSnackbar(rootLayout, message, Snackbar.LENGTH_LONG, R.color.error, R.color.on_error, null).show();
    }

    /**
     * Shows a snackbar anchored above a specific view (like Bottom Navigation) to avoid overlapping.
     * Changed anchor parameter to generic View to support custom navigation bars.
     */
    public static void showSnackbarAboveBottomNav(View rootLayout, String message, View anchorView, boolean isSuccess) {
        int duration = isSuccess ? Snackbar.LENGTH_SHORT : Snackbar.LENGTH_LONG;
        int bgColor = isSuccess ? R.color.primary : R.color.error;
        int textColor = isSuccess ? R.color.on_primary : R.color.on_error;

        createBaseSnackbar(rootLayout, message, duration, bgColor, textColor, anchorView).show();
    }

    private static Snackbar createBaseSnackbar(View rootLayout, String message, int duration, int bgColorRes, int textColorRes, View anchorView) {
        Snackbar snackbar = Snackbar.make(rootLayout, message, duration);
        
        // Material 3 Styling
        snackbar.setBackgroundTint(ContextCompat.getColor(rootLayout.getContext(), bgColorRes));
        snackbar.setTextColor(ContextCompat.getColor(rootLayout.getContext(), textColorRes));
        
        // Anchor logic
        if (anchorView != null) {
            snackbar.setAnchorView(anchorView);
        }
        
        return snackbar;
    }
}
