package ru.arena.speedo;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.TextureView;

/** Full-screen looping video background. */
public final class VideoBg extends TextureView implements TextureView.SurfaceTextureListener {

    private MediaPlayer player;
    private Uri uri;
    private boolean ready;
    private float videoAspect = 0f;

    public VideoBg(Context c) {
        super(c);
        setSurfaceTextureListener(this);
    }

    public void play(Uri u) {
        if (player != null && u != null && u.equals(uri) && player.isPlaying()) return;
        this.uri = u;
        if (ready) openPlayer();
    }

    public void releasePlayer() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
        if (uri != null) openPlayer();
    }

    /** Hard release (view detached). */
    public void shutdown() {
        uri = null;
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
    }

    private void openPlayer() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) { }
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
        if (uri == null || getSurfaceTexture() == null) return;
        try {
            SurfaceTexture st = getSurfaceTexture();
            player = new MediaPlayer();
            player.setSurface(new android.view.Surface(st));
            player.setLooping(true);
            player.setVolume(0f, 0f);
            player.setDataSource(getContext(), uri);
            player.setOnVideoSizeChangedListener(new MediaPlayer.OnVideoSizeChangedListener() {
                @Override public void onVideoSizeChanged(MediaPlayer mp, int w, int h) {
                    videoAspect = h == 0 ? 0 : w / (float) h;
                    updateTransform();
                }
            });
            player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
                @Override public void onPrepared(MediaPlayer mp) {
                    mp.start();
                    updateTransform();
                }
            });
            player.prepareAsync();
        } catch (Throwable t) {
            player = null;
        }
    }

    private void updateTransform() {
        int vw = getWidth(), vh = getHeight();
        if (vw == 0 || vh == 0 || videoAspect <= 0) return;
        float viewAspect = vw / (float) vh;
        float sx = 1f, sy = 1f;
        if (videoAspect > viewAspect) sx = videoAspect / viewAspect; // crop top/bottom
        else sy = viewAspect / videoAspect;                          // crop left/right
        Matrix m = new Matrix();
        m.setScale(sx, sy);
        setTransform(m);
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        updateTransform();
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
        ready = true;
        if (uri != null && player == null) openPlayer();
    }

    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) { }

    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
        ready = false;
        return true;
    }

    @Override public void onSurfaceTextureUpdated(SurfaceTexture st) { }
}
