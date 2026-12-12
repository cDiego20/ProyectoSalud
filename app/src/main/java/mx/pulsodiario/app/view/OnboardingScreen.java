package mx.pulsodiario.app.view;

import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import mx.pulsodiario.app.R;

final class OnboardingScreen {
    private final Context context;
    private final TextView progress;
    private final TextView title;
    private final TextView copy;
    private final Button primary;
    private final Button secondary;
    private int page;

    OnboardingScreen(View view, int page, Runnable finish) {
        context = view.getContext();
        progress = view.findViewById(R.id.onboarding_page);
        title = view.findViewById(R.id.onboarding_title);
        copy = view.findViewById(R.id.onboarding_copy);
        primary = view.findViewById(R.id.start);
        secondary = view.findViewById(R.id.onboarding_secondary);
        primary.setOnClickListener(button -> {
            if (isLastPage()) finish.run();
            else show(1);
        });
        secondary.setOnClickListener(button -> {
            if (isLastPage()) show(0);
            else finish.run();
        });
        show(page);
    }

    int page() {
        return page;
    }

    boolean goBack() {
        if (!isLastPage()) return false;
        show(0);
        return true;
    }

    private boolean isLastPage() {
        return page == 1;
    }

    private void show(int nextPage) {
        page = nextPage;
        boolean last = isLastPage();
        progress.setText(context.getString(R.string.welcome_progress, page + 1));
        title.setText(last ? R.string.welcome_review : R.string.onboarding_title);
        copy.setText(last ? R.string.welcome_review_body : R.string.onboarding_description);
        primary.setText(last ? R.string.start : R.string.welcome_next);
        secondary.setText(last ? R.string.back : R.string.welcome_skip);
    }
}
