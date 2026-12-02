package com.example.buggygo.member3;

import android.os.Bundle;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;
import androidx.annotation.NonNull;
import com.example.buggygo.R;
import java.util.Arrays;

public final class CampusMapFragment extends StopScreen {
    static final String BOARDING_STOP = "boardingStop";
    static final String DESTINATION_STOP = "destinationStop";
    static final String TRIP_TIMES = "tripTimes";
    /** Implement on the parent Fragment or Activity to receive the official stop name. */
    public interface TimetableHost {
        void openTimetable(String stop);
    }

    private String stop = BuggySchedule.STOPS.get(0);
    private String boardingStop, destinationStop;

    public CampusMapFragment() {
        super(R.layout.fragment_m3_map);
    }

    @Override public void onViewCreated(@NonNull View root, Bundle state) {
        Bundle stops = getArguments();
        if (stops != null) {
            boardingStop = stops.getString(BOARDING_STOP);
            destinationStop = stops.getString(DESTINATION_STOP);
            if (BuggySchedule.STOPS.contains(boardingStop) && BuggySchedule.STOPS.contains(destinationStop)) {
                stop = boardingStop;
                TextView journey = root.findViewById(R.id.m3_map_journey);
                journey.setText(getString(R.string.m3_map_journey, boardingStop, destinationStop));
                journey.setVisibility(View.VISIBLE);
            }
        }
        if (state != null) stop = state.getString("stop", stop);
        bindBack(root);
        WebView plan = root.findViewById(R.id.m3_plan);
        plan.getSettings().setBuiltInZoomControls(true);
        plan.getSettings().setDisplayZoomControls(true);
        plan.getSettings().setUseWideViewPort(true);
        plan.getSettings().setLoadWithOverviewMode(true);
        plan.getSettings().setBlockNetworkLoads(true);
        // Only the packaged map runs script, to highlight a marker without reloading on zoom.
        plan.getSettings().setJavaScriptEnabled(true);
        plan.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if ("buggystop".equals(request.getUrl().getScheme())) {
                    String number = request.getUrl().getSchemeSpecificPart();
                    if (number.matches("[1-7]")) {
                        stop = BuggySchedule.STOPS.get(Integer.parseInt(number) - 1);
                        bindStop(root);
                    }
                }
                return true;
            }

            @Override public void onPageFinished(WebView view, String url) {
                if (root != getView()) return;
                highlightStop(view);
                if (stops != null && boardingStop != null && destinationStop != null) {
                    int boarding = BuggySchedule.STOPS.indexOf(boardingStop);
                    int destination = BuggySchedule.STOPS.indexOf(destinationStop);
                    String times = Arrays.toString(stops.getLongArray(TRIP_TIMES));
                    view.evaluateJavascript("startEstimate(" + times + "," + boarding + "," + destination + ")", null);
                }
            }
        });
        plan.loadUrl("file:///android_asset/member3/campus_stops.html");
        bindStop(root);
        TimetableHost target = host(TimetableHost.class);
        View button = root.findViewById(R.id.m3_timetable);
        enableAction(button, target != null);
        if (target != null) button.setOnClickListener(v -> target.openTimetable(stop));
    }

    private void bindStop(View root) {
        TextView details = root.findViewById(R.id.m3_stop_details);
        details.setText(R.string.m3_stop_details);
        selectStop(root.findViewById(R.id.m3_stop), R.string.m3_stops, stop, selected -> {
            stop = selected;
            bindStop(root);
        });
        highlightStop(root.findViewById(R.id.m3_plan));
    }

    private void highlightStop(WebView plan) {
        int number = BuggySchedule.STOPS.indexOf(stop) + 1;
        // The standalone map has no journey arguments, so both endpoint numbers are zero.
        int boarding = BuggySchedule.STOPS.indexOf(boardingStop) + 1;
        int destination = BuggySchedule.STOPS.indexOf(destinationStop) + 1;
        plan.evaluateJavascript("if (window.highlightStop) highlightStop(" + number + ","
                + boarding + "," + destination + ")", null);
    }

    @Override public void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("stop", stop);
    }

    @Override public void onDestroyView() {
        WebView plan = requireView().findViewById(R.id.m3_plan);
        plan.evaluateJavascript("if (window.estimateTimer) clearInterval(window.estimateTimer)", null);
        super.onDestroyView();
    }
}
