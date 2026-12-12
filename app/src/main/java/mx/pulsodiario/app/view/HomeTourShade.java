package mx.pulsodiario.app.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import mx.pulsodiario.app.R;

public final class HomeTourShade extends View {
    private final RectF highlight = new RectF();
    private final Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path cutout = new Path();
    private final float corner;

    public HomeTourShade(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        corner = 15 * density;
        mask.setColor(context.getColor(R.color.tour_scrim));
        border.setColor(context.getColor(R.color.tour_ring));
        border.setStrokeWidth(2 * density);
        border.setStyle(Paint.Style.STROKE);
    }

    void highlight(View target) {
        int[] overlayPosition = new int[2];
        int[] targetPosition = new int[2];
        getLocationInWindow(overlayPosition);
        target.getLocationInWindow(targetPosition);
        int x = targetPosition[0] - overlayPosition[0];
        int y = targetPosition[1] - overlayPosition[1];
        float padding = 4 * getResources().getDisplayMetrics().density;
        highlight.set(x - padding, y - padding, x + target.getWidth() + padding,
                y + target.getHeight() + padding);
        if (!highlight.intersect(0, 0, getWidth(), getHeight())) highlight.setEmpty();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        cutout.rewind();
        cutout.setFillType(Path.FillType.EVEN_ODD);
        cutout.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
        if (!highlight.isEmpty()) cutout.addRoundRect(highlight, corner, corner, Path.Direction.CW);
        canvas.drawPath(cutout, mask);
        if (!highlight.isEmpty()) canvas.drawRoundRect(highlight, corner, corner, border);
    }
}
