package io.github.flo199213.obstacleracer.tv;

import android.content.Context;
import android.content.pm.ActivityInfo;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import io.github.flo199213.obstacleracer.shell.ShellActivity;

/**
 * Android-TV-Hülle (z. B. XGIMI Halo). Die Web-App ist für Maus/Touch gemacht, deshalb gibt es einen
 * Zeiger für die Fernbedienung:
 *   Steuerkreuz      Zeiger bewegen (gedrückt halten = schneller)
 *   OK               Tippen; OK gedrückt halten = langes Drücken (Menü) bzw. mit Steuerkreuz ziehen
 *   Zurück           Escape an die Seite (Menü schließen), zweimal = App beenden
 *   Menü-Taste       Zeiger aus/an – aus: Steuerkreuz wirkt als Pfeiltasten (Auto fahren), OK als Enter
 * Gamepads und echte Tastaturen werden nicht abgefangen, sie gehen direkt an die Seite.
 */
public class TvActivity extends ShellActivity {
    private Cursor cursor;
    private boolean cursorOn = true;
    private float cx, cy;
    private int dx, dy;            // gehaltene Richtung
    private long moveStart;
    private boolean pressing;      // OK gehalten → Finger liegt auf
    private long downTime;
    private long lastMoveAt;
    private final Runnable tick = new Runnable() { @Override public void run() { step(); } };
    private final Runnable autoHide = () -> { if (!pressing && dx == 0 && dy == 0) { cursor.setAlpha(0f); } };

    @Override protected String platform() { return "android-tv"; }
    @Override protected int defaultOrientation() { return ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE; }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        cursor = new Cursor(this);
        frame.addView(cursor, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web.setFocusable(true);
        web.requestFocus();
        frame.post(() -> { cx = frame.getWidth() / 2f; cy = frame.getHeight() / 2f; cursor.invalidate(); showCursor(); });
    }

    /** Fernbedienung (kein Gamepad, keine vollwertige Tastatur)? */
    private static boolean isRemote(KeyEvent e) {
        int src = e.getSource();
        if ((src & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD || (src & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) return false;
        InputDevice d = e.getDevice();
        return d == null || d.getKeyboardType() != InputDevice.KEYBOARD_TYPE_ALPHABETIC;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN, up = e.getAction() == KeyEvent.ACTION_UP;
        if (k == KeyEvent.KEYCODE_MENU || k == KeyEvent.KEYCODE_SETTINGS || k == KeyEvent.KEYCODE_BOOKMARK) {
            if (up && isRemote(e)) {
                cursorOn = !cursorOn;
                if (pressing) touch(MotionEvent.ACTION_UP);
                dx = dy = 0;
                cursor.setAlpha(cursorOn ? 1f : 0f);
                Toast.makeText(this, cursorOn ? "Zeiger an – Steuerkreuz bewegt den Zeiger" : "Zeiger aus – Steuerkreuz = Pfeiltasten (fahren), OK = Enter", Toast.LENGTH_LONG).show();
            }
            if (isRemote(e)) return true;
        }
        if (!cursorOn || !isRemote(e)) return super.dispatchKeyEvent(e);

        int ndx = 0, ndy = 0;
        switch (k) {
            case KeyEvent.KEYCODE_DPAD_LEFT: ndx = -1; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: ndx = 1; break;
            case KeyEvent.KEYCODE_DPAD_UP: ndy = -1; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: ndy = 1; break;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER: case KeyEvent.KEYCODE_BUTTON_A:
                if (down && e.getRepeatCount() == 0 && !pressing) { showCursor(); touch(MotionEvent.ACTION_DOWN); }
                else if (up && pressing) touch(MotionEvent.ACTION_UP);
                return true;
            default: return super.dispatchKeyEvent(e);
        }
        if (down) {
            if (e.getRepeatCount() == 0 || (dx == 0 && dy == 0)) {
                if (ndx != 0) dx = ndx;
                if (ndy != 0) dy = ndy;
                moveStart = SystemClock.uptimeMillis();
                showCursor();
                ui.removeCallbacks(tick);
                ui.post(tick);
            }
        } else if (up) {
            if (ndx != 0 && dx == ndx) dx = 0;
            if (ndy != 0 && dy == ndy) dy = 0;
        }
        return true;
    }

    private void step() {
        if (dx == 0 && dy == 0) { scheduleHide(); return; }
        long held = SystemClock.uptimeMillis() - moveStart;
        float dens = getResources().getDisplayMetrics().density;
        // erst fein, dann schneller: 2 → 22 dp pro Bild
        float sp = dens * (held < 150 ? 2f : Math.min(22f, 2f + (held - 150) / 40f));
        float w = frame.getWidth(), h = frame.getHeight();
        cx = Math.max(0, Math.min(w - 1, cx + dx * sp));
        cy = Math.max(0, Math.min(h - 1, cy + dy * sp));
        cursor.invalidate();
        if (pressing) touch(MotionEvent.ACTION_MOVE);
        ui.postDelayed(tick, 16);
    }

    private void showCursor() { ui.removeCallbacks(autoHide); cursor.setAlpha(1f); }
    private void scheduleHide() { ui.removeCallbacks(autoHide); ui.postDelayed(autoHide, 6000); }

    /** Finger-Ereignis an der Zeigerposition in die WebView schicken. */
    private void touch(int action) {
        long now = SystemClock.uptimeMillis();
        if (action == MotionEvent.ACTION_DOWN) { downTime = now; pressing = true; }
        if (action == MotionEvent.ACTION_MOVE && now - lastMoveAt < 8) return;
        lastMoveAt = now;
        MotionEvent.PointerProperties[] pp = { new MotionEvent.PointerProperties() };
        pp[0].id = 0; pp[0].toolType = MotionEvent.TOOL_TYPE_FINGER;
        MotionEvent.PointerCoords[] pc = { new MotionEvent.PointerCoords() };
        pc[0].x = cx; pc[0].y = cy; pc[0].pressure = 1f; pc[0].size = 1f;
        MotionEvent ev = MotionEvent.obtain(downTime, now, action, 1, pp, pc, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        web.dispatchTouchEvent(ev);
        ev.recycle();
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) { pressing = false; scheduleHide(); }
        cursor.invalidate();
    }

    @Override protected void onPause() { if (pressing) touch(MotionEvent.ACTION_CANCEL); dx = dy = 0; super.onPause(); }

    /** Der Zeiger: gelber Comic-Pfeil mit schwarzem Rand; beim Drücken ein Ring. */
    private final class Cursor extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), edge = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path arrow = new Path();
        Cursor(Context c) {
            super(c);
            float d = getResources().getDisplayMetrics().density;
            fill.setColor(Color.rgb(255, 210, 63));
            edge.setColor(Color.rgb(17, 17, 17)); edge.setStyle(Paint.Style.STROKE); edge.setStrokeWidth(2.5f * d); edge.setStrokeJoin(Paint.Join.ROUND);
            ring.setColor(Color.rgb(232, 49, 47)); ring.setStyle(Paint.Style.STROKE); ring.setStrokeWidth(3f * d);
            float s = d * 1.4f;
            arrow.moveTo(0, 0); arrow.lineTo(0, 22 * s); arrow.lineTo(6 * s, 16.5f * s); arrow.lineTo(10 * s, 25 * s);
            arrow.lineTo(14 * s, 23 * s); arrow.lineTo(10 * s, 15 * s); arrow.lineTo(17.5f * s, 15 * s); arrow.close();
            setWillNotDraw(false);
            setClickable(false); setFocusable(false);
        }
        @Override public boolean onTouchEvent(MotionEvent e) { return false; }   // echte Touch-Eingaben gehen durch
        @Override protected void onDraw(Canvas c) {
            if (!cursorOn) return;
            float d = getResources().getDisplayMetrics().density;
            if (pressing) c.drawCircle(cx, cy, 16 * d, ring);
            c.save(); c.translate(cx, cy); c.drawPath(arrow, fill); c.drawPath(arrow, edge); c.restore();
        }
    }
}
