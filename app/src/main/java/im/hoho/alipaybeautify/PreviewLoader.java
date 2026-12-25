package im.hoho.alipaybeautify;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Owns the catalog's bitmap work. Only the main thread touches views and the cache. */
final class PreviewLoader {
    private final AssetManager assets;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService workers = Executors.newFixedThreadPool(2);
    private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(6 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap bitmap) {
            return bitmap.getAllocationByteCount();
        }
    };
    private Future<?> pending;
    private int generation;
    private boolean closed;

    PreviewLoader(AssetManager assets) { this.assets = assets; }

    void ticket(ImageView view, String id) {
        // Each ticket is already retained by its card for the lifetime of the screen.
        workers.execute(() -> {
            Bitmap image = decode("tickets/" + id + ".png");
            main.post(() -> {
                if (!closed && image != null) view.setImageBitmap(image);
            });
        });
    }

    void preview(ImageView view, TextView hint, String path) {
        int request = ++generation;
        if (pending != null) pending.cancel(false);
        Bitmap hit = cache.get(path);
        view.setImageBitmap(hit);
        hint.setVisibility(hit == null ? View.VISIBLE : View.GONE);
        if (hit != null) return;
        hint.setText("正在加载预览…");
        pending = workers.submit(() -> {
            Bitmap image = decode(path);
            main.post(() -> {
                // A decode already in progress can finish after a newer selection.
                if (closed || request != generation) return;
                if (image == null) {
                    hint.setText("这张预览暂时不可用");
                    return;
                }
                cache.put(path, image);
                view.setImageBitmap(image);
                hint.setVisibility(View.GONE);
            });
        });
    }

    private Bitmap decode(String path) {
        try (InputStream input = assets.open(path)) {
            return BitmapFactory.decodeStream(input);
        } catch (IOException e) {
            return null;
        }
    }

    void close() {
        closed = true;
        workers.shutdownNow();
        main.removeCallbacksAndMessages(null);
        cache.evictAll();
    }
}
