package im.hoho.alipaybeautify;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Decorative overlay only. No extra child or touch target in the list. */
final class HomeFooter extends Drawable {
    private static final WeakHashMap<ViewGroup, HomeFooter> ATTACHED = new WeakHashMap<>();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    // Release the worker between infrequent theme changes.
    private static final ThreadPoolExecutor DECODER = new ThreadPoolExecutor(
            0, 1, 15, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
    private static Station selected, requested;
    private static Bitmap bitmap;

    private final WeakReference<ViewGroup> owner;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destination = new RectF();
    private final Matrix transform = new Matrix();
    private LinearGradient gradient;
    private int lastTint;
    private float lastStart, lastLimit;

    static void select(String id) {
        Station station = Station.find(id);
        if (station == null || station == requested) return;
        requested = station;
        if (station == selected) return;
        DECODER.execute(() -> {
            Bitmap result = decode(station);
            MAIN.post(() -> {
                if (station != requested) return;
                if (result == null) {
                    requested = null; // Allow a later retry without dropping the last good image.
                    return;
                }
                bitmap = result;
                selected = station;
                for (HomeFooter footer : ATTACHED.values()) footer.invalidateSelf();
            });
        });
    }

    private static Bitmap decode(Station station) {
        String path = "assets/footers/" + station.id + ".png";
        try (InputStream in = HomeFooter.class.getClassLoader().getResourceAsStream(path)) {
            return in == null ? null : BitmapFactory.decodeStream(in);
        } catch (IOException | RuntimeException ignored) {
            return null;
        }
    }

    static void bind(ViewGroup view) {
        HomeFooter footer = ATTACHED.get(view);
        if (footer == null) {
            footer = new HomeFooter(view);
            ATTACHED.put(view, footer);
            view.getOverlay().add(footer);
        }
        footer.setBounds(0, 0, view.getWidth(), view.getHeight());
    }

    private HomeFooter(ViewGroup view) { owner = new WeakReference<>(view); }

    @Override public void draw(Canvas canvas) {
        ViewGroup view = owner.get();
        Bitmap image = bitmap;
        if (view == null || image == null || view.canScrollVertically(1)) return;
        int bottom = 0;
        int limit = view.getHeight() - view.getPaddingBottom();
        int width = view.getWidth();
        for (int i = 0; i < view.getChildCount(); i++) {
            View child = view.getChildAt(i);
            if (child.getVisibility() == View.VISIBLE && child.getHeight() > 0) {
                bottom = Math.max(bottom, (int) Math.ceil(child.getBottom() + child.getTranslationY()));
            }
        }
        float dp = view.getResources().getDisplayMetrics().density;
        float start = bottom + 10 * dp;
        float room = limit - start;
        if (bottom == 0 || width <= 0 || room < 80 * dp) return;

        int checkpoint = canvas.save();
        canvas.clipRect(0, start, width, limit);
        int tint = selected.tint;
        if (gradient == null || lastTint != tint) {
            gradient = new LinearGradient(0, 0, 0, 1, tint & 0xffffff, tint, Shader.TileMode.CLAMP);
            lastTint = tint;
            lastLimit = -1;
        }
        if (lastStart != start || lastLimit != limit) {
            transform.setScale(1, room);
            transform.postTranslate(0, start);
            gradient.setLocalMatrix(transform);
            lastStart = start;
            lastLimit = limit;
        }
        paint.setShader(gradient);
        canvas.drawRect(0, start, width, limit, paint);
        paint.setShader(null);

        float scale = Math.min((room - 16 * dp) / image.getHeight(), width * .91f / image.getWidth());
        float left = (width - scale * image.getWidth()) / 2;
        float top = start + (room - scale * image.getHeight()) * .55f;
        destination.set(left, top, left + scale * image.getWidth(), top + scale * image.getHeight());
        canvas.drawBitmap(image, null, destination, paint);
        canvas.restoreToCount(checkpoint);
    }

    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
