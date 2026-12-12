package mx.pulsodiario.app.view;

final class SwipeGesture {
    enum Direction { UNDECIDED, HORIZONTAL, VERTICAL }

    private final float originX;
    private final float originY;
    private final float touchSlop;
    private Direction direction = Direction.UNDECIDED;

    SwipeGesture(float originX, float originY, float touchSlop) {
        this.originX = originX;
        this.originY = originY;
        this.touchSlop = touchSlop;
    }

    Direction move(float x, float y) {
        if (direction != Direction.UNDECIDED) return direction;
        float horizontal = Math.abs(distance(x));
        float vertical = Math.abs(y - originY);
        if (horizontal > touchSlop && horizontal > vertical * 1.35f) direction = Direction.HORIZONTAL;
        else if (vertical > touchSlop) direction = Direction.VERTICAL;
        return direction;
    }

    boolean isHorizontal() {
        return direction == Direction.HORIZONTAL;
    }

    float distance(float x) {
        return x - originX;
    }

    boolean reachedDeleteThreshold(float x, int rowWidth) {
        return isHorizontal() && rowWidth > 0 && Math.abs(distance(x)) >= rowWidth * 0.25f;
    }
}
