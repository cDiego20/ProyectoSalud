package mx.pulsodiario.app.view;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SwipeGestureTest {
    private static final int ROW_WIDTH = 320;

    @Test
    public void swipeLeftAndRightReachTheSameThreshold() {
        SwipeGesture left = new SwipeGesture(150, 100, 8);
        assertEquals(SwipeGesture.Direction.HORIZONTAL, left.move(120, 104));
        assertTrue(left.reachedDeleteThreshold(60, ROW_WIDTH));

        SwipeGesture right = new SwipeGesture(150, 100, 8);
        assertEquals(SwipeGesture.Direction.HORIZONTAL, right.move(180, 95));
        assertTrue(right.reachedDeleteThreshold(240, ROW_WIDTH));
    }

    @Test
    public void verticalScrollStaysVertical() {
        SwipeGesture gesture = new SwipeGesture(150, 100, 8);
        assertEquals(SwipeGesture.Direction.VERTICAL, gesture.move(152, 128));
        assertEquals(SwipeGesture.Direction.VERTICAL, gesture.move(20, 140));
        assertFalse(gesture.reachedDeleteThreshold(20, ROW_WIDTH));
    }

    @Test
    public void diagonalScrollDoesNotTriggerDeletion() {
        SwipeGesture gesture = new SwipeGesture(150, 100, 8);
        assertEquals(SwipeGesture.Direction.VERTICAL, gesture.move(180, 125));
        assertFalse(gesture.reachedDeleteThreshold(280, ROW_WIDTH));
    }

    @Test
    public void tapRemainsUndecided() {
        SwipeGesture gesture = new SwipeGesture(150, 100, 8);
        assertEquals(SwipeGesture.Direction.UNDECIDED, gesture.move(155, 104));
        assertFalse(gesture.reachedDeleteThreshold(155, ROW_WIDTH));
    }

    @Test
    public void shortSwipeDoesNotTriggerDeletion() {
        SwipeGesture gesture = new SwipeGesture(150, 100, 8);
        assertEquals(SwipeGesture.Direction.HORIZONTAL, gesture.move(105, 100));
        assertFalse(gesture.reachedDeleteThreshold(105, ROW_WIDTH));
    }

    @Test
    public void movingBackBeforeReleasingCancelsDeletion() {
        SwipeGesture gesture = new SwipeGesture(150, 100, 8);
        assertEquals(SwipeGesture.Direction.HORIZONTAL, gesture.move(265, 100));
        assertTrue(gesture.reachedDeleteThreshold(265, ROW_WIDTH));
        assertFalse(gesture.reachedDeleteThreshold(155, ROW_WIDTH));
    }
}
