package com.example.buggygo;

import android.content.Intent;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

final class MemberNavigation {
    private MemberNavigation() {}

    static void bind(AppCompatActivity activity, boolean onFavourites) {
        View content = activity.findViewById(android.R.id.content);
        View bar = activity.findViewById(R.id.memberBottomNav);
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), content);
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(true);
        content.setBackgroundColor(activity.getColor(R.color.member_teal));
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, windowInsets) -> {
            Insets safe = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(safe.left, safe.top, safe.right, 0);
            bar.setPadding(0, 0, 0, safe.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(content);

        TextView favourites = bar.findViewById(R.id.nav_favourites);
        favourites.setSelected(onFavourites);
        if (onFavourites) {
            favourites.setTypeface(favourites.getTypeface(), Typeface.BOLD);
        } else {
            favourites.setOnClickListener(v ->
                    activity.startActivity(new Intent(activity, FavouriteStopsActivity.class)));
        }

        bar.findViewById(R.id.nav_home).setOnClickListener(v -> {
            activity.startActivity(new Intent(activity, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            activity.finish();
        });

        // Keep these destinations visible until the team supplies their screens.
        for (int id : new int[]{R.id.nav_timetable, R.id.nav_map}) {
            TextView tab = bar.findViewById(id);
            tab.setOnClickListener(v -> Toast.makeText(activity,
                    activity.getString(R.string.member_unavailable, tab.getText()),
                    Toast.LENGTH_SHORT).show());
        }
    }
}
