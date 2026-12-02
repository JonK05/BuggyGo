package com.example.buggygo.member3;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.example.buggygo.R;

public class Member3PreviewActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.member3_preview);
        findViewById(R.id.preview_planner).setOnClickListener(v -> show(JourneyPlannerFragment.class));
        findViewById(R.id.preview_map).setOnClickListener(v -> show(CampusMapFragment.class));
    }

    private void show(Class<? extends Fragment> screen) {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.preview_screen);
        if (screen.isInstance(current) && current.getArguments() == null) return;
        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
            getSupportFragmentManager().popBackStackImmediate();
            if (screen == JourneyPlannerFragment.class) return;
        }
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.preview_screen, screen, null)
                .addToBackStack(null)
                .commit();
    }
}
