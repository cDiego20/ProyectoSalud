package mx.pulsodiario.app.view;

import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import mx.pulsodiario.app.R;

final class HomeTour {
    private record Step(int target, int title, int body) {
    }

    private static final Step[] STEPS = {
            new Step(R.id.home_add, R.string.tour_add_title, R.string.tour_add_body),
            new Step(R.id.glucose_metric, R.string.tour_dashboard_title, R.string.tour_dashboard_body),
            new Step(R.id.nav_history, R.string.tour_history_title, R.string.tour_history_body)
    };

    private final ViewGroup screen;
    private final View layer;
    private final ScrollView card;
    private final ScrollView home;
    private final HomeTourShade shade;
    private final int previousAccessibility;
    private final int previousFocus;
    private final int previousScroll;
    private final Runnable complete;
    private final View.OnLayoutChangeListener updateOnLayout =
            (view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> scheduleHighlight();
    private int step;
    private boolean active = true;

    HomeTour(ViewGroup screen, View layer, int initialStep, Runnable complete) {
        this.screen = screen;
        this.layer = layer;
        this.complete = complete;
        home = screen.findViewById(R.id.home_scroll);
        card = layer.findViewById(R.id.tour_card);
        shade = layer.findViewById(R.id.tour_shade);
        previousScroll = home.getScrollY();
        previousAccessibility = screen.getImportantForAccessibility();
        previousFocus = screen.getDescendantFocusability();
        screen.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        screen.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        layer.setVisibility(View.VISIBLE);
        shade.addOnLayoutChangeListener(updateOnLayout);

        layer.findViewById(R.id.tour_skip).setOnClickListener(view -> complete.run());
        layer.findViewById(R.id.tour_next).setOnClickListener(view -> {
            if (step == STEPS.length - 1) complete.run();
            else display(step + 1);
        });
        display(Math.min(Math.max(0, initialStep), STEPS.length - 1));
    }

    int step() {
        return step;
    }

    void back() {
        if (step == 0) complete.run();
        else display(step - 1);
    }

    void close() {
        active = false;
        shade.removeOnLayoutChangeListener(updateOnLayout);
        layer.setVisibility(View.GONE);
        screen.setImportantForAccessibility(previousAccessibility);
        screen.setDescendantFocusability(previousFocus);
        home.scrollTo(0, previousScroll);
    }

    private void display(int index) {
        step = index;
        Step current = STEPS[step];
        String progress = layer.getContext().getString(R.string.tour_step, step + 1, STEPS.length);
        text(R.id.tour_progress).setText(progress);
        text(R.id.tour_title).setText(current.title());
        text(R.id.tour_body).setText(current.body());
        text(R.id.tour_next).setText(step == STEPS.length - 1 ? R.string.end_tour : R.string.welcome_next);

        FrameLayout.LayoutParams placement = (FrameLayout.LayoutParams) card.getLayoutParams();
        placement.gravity = step == STEPS.length - 1 ? Gravity.TOP : Gravity.BOTTOM;
        card.setLayoutParams(placement);
        card.scrollTo(0, 0);
        scheduleHighlight();
        text(R.id.tour_title).announceForAccessibility(progress + ". " + text(R.id.tour_title).getText()
                + ". " + text(R.id.tour_body).getText());
    }

    private void scheduleHighlight() {
        shade.post(() -> {
            if (!active) return;
            View target = screen.findViewById(STEPS[step].target());
            if (step == 0) {
                home.scrollTo(0, 0);
            } else if (step == 1) {
                int[] targetPosition = new int[2];
                int[] homePosition = new int[2];
                target.getLocationInWindow(targetPosition);
                home.getLocationInWindow(homePosition);
                float density = home.getResources().getDisplayMetrics().density;
                home.scrollBy(0, targetPosition[1] - homePosition[1] - Math.round(32 * density));
            }
            shade.highlight(target);
        });
    }

    private TextView text(int id) {
        return layer.findViewById(id);
    }
}
