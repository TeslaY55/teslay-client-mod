package tr.teslay.mod.core;

/** Turns outlines into how much of each pixel they cover (signed areas, summed up along the row). */
final class Shape {
    final int wide;
    final int tall;
    private final float[] area;

    Shape(int wide, int tall) {
        this.wide = wide;
        this.tall = tall;
        this.area = new float[wide * tall + 2];
    }

    void line(float x0, float y0, float x1, float y1) {
        if (y0 == y1) {
            return;
        }
        float way = y0 < y1 ? 1 : -1;
        float topX = way > 0 ? x0 : x1;
        float top = Math.min(y0, y1);
        float bottom = Math.min(this.tall, Math.max(y0, y1));
        float step = (x1 - x0) / (y1 - y0);
        float x = topX;
        if (top < 0) {
            x -= top * step;
            top = 0;
        }
        for (int row = (int) top; row < (int) Math.ceil(bottom); row++) {
            int start = row * this.wide;
            float high = Math.min(row + 1, bottom) - Math.max(row, top);
            float next = x + step * high;
            float d = high * way;
            float left = Math.max(0, Math.min(x, next));
            float right = Math.min(this.wide, Math.max(0, Math.max(x, next)));
            left = Math.min(left, right);
            int first = (int) left;
            int last = (int) Math.ceil(right);
            if (last <= first + 1) {
                float middle = 0.5f * (left + right) - first;
                this.area[start + first] += d - d * middle;
                this.area[start + first + 1] += d * middle;
            } else {
                float s = 1 / (right - left);
                float in = 1 - (left - first);
                float a0 = 0.5f * s * in * in;
                float out = right - last + 1;
                float am = 0.5f * s * out * out;
                this.area[start + first] += d * a0;
                if (last == first + 2) {
                    this.area[start + first + 1] += d * (1 - a0 - am);
                } else {
                    float a1 = s * (1.5f - (left - first));
                    this.area[start + first + 1] += d * (a1 - a0);
                    for (int i = first + 2; i < last - 1; i++) {
                        this.area[start + i] += d * s;
                    }
                    float a2 = a1 + (last - first - 3) * s;
                    this.area[start + last - 1] += d * (1 - a2 - am);
                }
                this.area[start + last] += d * am;
            }
            x = next;
        }
    }

    void curve(float x0, float y0, float x1, float y1, float x2, float y2) {
        float bend = Math.abs(x0 - 2 * x1 + x2) + Math.abs(y0 - 2 * y1 + y2);
        int parts = Math.max(1, Math.min(16, (int) Math.ceil(Math.sqrt(bend * 2))));
        float x = x0;
        float y = y0;
        for (int i = 1; i <= parts; i++) {
            float t = (float) i / parts;
            float u = 1 - t;
            float nextX = u * u * x0 + 2 * u * t * x1 + t * t * x2;
            float nextY = u * u * y0 + 2 * u * t * y1 + t * t * y2;
            line(x, y, nextX, nextY);
            x = nextX;
            y = nextY;
        }
    }

    byte[] cover() {
        byte[] out = new byte[this.wide * this.tall];
        float sum = 0;
        for (int i = 0; i < out.length; i++) {
            sum += this.area[i];
            out[i] = (byte) Math.min(255, Math.round(Math.abs(sum) * 255));
        }
        return out;
    }
}
