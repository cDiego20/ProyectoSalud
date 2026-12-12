package mx.pulsodiario.app.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import android.widget.ListView;

import mx.pulsodiario.app.R;

import java.util.function.LongConsumer;

public final class SwipeListView extends ListView {
    private final int touchSlop;
    private LongConsumer onSwipe;
    private SwipeGesture gesture;
    private View row;
    private long rowId;
    private boolean discardStream;

    public SwipeListView(Context context, AttributeSet attributes) {
        super(context, attributes);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    void setOnSwipe(LongConsumer listener) {
        onSwipe = listener;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            discardStream = false;
            clearGesture();
            int position = pointToPosition((int) event.getX(), (int) event.getY());
            if (onSwipe != null && position != INVALID_POSITION) {
                row = getChildAt(position - getFirstVisiblePosition());
                rowId = getItemIdAtPosition(position);
                if (row != null) gesture = new SwipeGesture(event.getX(), event.getY(), touchSlop);
            }
        }
        if (discardStream) return true;
        if (gesture == null) return super.dispatchTouchEvent(event);

        switch (action) {
            case MotionEvent.ACTION_MOVE:
                boolean wasHorizontal = gesture.isHorizontal();
                SwipeGesture.Direction direction = gesture.move(event.getX(), event.getY());
                if (direction == SwipeGesture.Direction.VERTICAL) {
                    clearGesture();
                } else if (direction == SwipeGesture.Direction.HORIZONTAL) {
                    if (!wasHorizontal) {
                        MotionEvent cancel = MotionEvent.obtain(event);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                    }
                    revealDelete(gesture.distance(event.getX()));
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
                boolean consumed = gesture.isHorizontal();
                int position = getPositionForView(row);
                long id = rowId;
                boolean shouldDelete = position != INVALID_POSITION && getItemIdAtPosition(position) == id
                        && gesture.reachedDeleteThreshold(event.getX(), row.getWidth());
                clearGesture();
                if (shouldDelete) onSwipe.accept(id);
                if (consumed) return true;
                break;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_POINTER_DOWN:
                discardStream = gesture.isHorizontal();
                clearGesture();
                if (discardStream) return true;
                break;
            default:
                break;
        }
        return super.dispatchTouchEvent(event);
    }

    private void revealDelete(float distance) {
        View surface = row.findViewById(R.id.history_row_content);
        View reveal = row.findViewById(R.id.history_delete_reveal);
        View icon = row.findViewById(R.id.history_swipe_icon);
        float offset = Math.min(row.getWidth() * 0.65f, Math.abs(distance) * 0.9f);
        surface.setTranslationX(Math.copySign(offset, distance));
        reveal.setVisibility(View.VISIBLE);

        FrameLayout.LayoutParams location = (FrameLayout.LayoutParams) icon.getLayoutParams();
        int gravity = (distance > 0 ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL;
        if (location.gravity != gravity) {
            location.gravity = gravity;
            icon.setLayoutParams(location);
        }
        icon.setAlpha(Math.min(1f, offset / Math.max(1, icon.getWidth())));
    }

    private void clearGesture() {
        if (row != null) {
            row.findViewById(R.id.history_row_content).setTranslationX(0);
            row.findViewById(R.id.history_delete_reveal).setVisibility(View.INVISIBLE);
        }
        gesture = null;
        row = null;
    }
}
