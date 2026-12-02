package com.example.buggygo.member3;

import android.view.View;
import android.widget.Button;
import android.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import com.example.buggygo.R;
import java.util.function.Consumer;

abstract class StopScreen extends Fragment {
    StopScreen(int layout) {
        super(layout);
    }

    void bindBack(View view) {
        view.findViewById(R.id.m3_back).setOnClickListener(v ->
                requireActivity().getOnBackPressedDispatcher().onBackPressed());
    }

    void selectStop(Button button, int label, String selected, Consumer<String> changed) {
        button.setText(selected);
        button.setContentDescription(getString(label) + ", " + selected);
        button.setOnClickListener(v -> {
            PopupMenu menu = new PopupMenu(v.getContext(), button);
            for (String stop : BuggySchedule.STOPS) menu.getMenu().add(stop);
            menu.setOnMenuItemClickListener(item -> {
                changed.accept(item.getTitle().toString());
                return true;
            });
            menu.show();
        });
    }

    <T> T host(Class<T> type) {
        for (Fragment parent = getParentFragment(); parent != null; parent = parent.getParentFragment()) {
            if (type.isInstance(parent)) return type.cast(parent);
        }
        return type.isInstance(getActivity()) ? type.cast(getActivity()) : null;
    }

    void enableAction(View button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.5f);
    }
}
