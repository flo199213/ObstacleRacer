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
 *   Steuerkreuz      Zeiger bewegen (gedrückt halten = schneller); am Rand einer Liste oder des Bildes
 *                    weiterdrücken = dort scrollen (der Zeiger bleibt stehen, bis das Ende erreicht ist)
 *   OK               Tippen; OK gedrückt halten = langes Drücken (Menü)
 *   OK doppelt       Greifen: der Finger bleibt liegen, das Steuerkreuz zieht (Objekte verschieben,
 *                    Listen wischen), nächstes OK lässt los
 *   Kanal/Seite ±    Liste unter dem Zeiger seitenweise blättern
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
    private boolean grab;          // Greifen: Finger liegt, bis OK erneut gedrückt wird
    private long lastTapUp;        // Zeitpunkt des letzten kurzen OK (für Doppeldruck)
    private boolean okDown;
    private int holdDx, holdDy;    // Richtung, in der gerade gescrollt wird (Zeiger steht)
    private boolean jsBusy;
    private boolean hinted;
    // Scrollt das scrollbare Element unter (x, y) in Richtung (dx, dy) um a CSS-px, wenn der Punkt in dessen
    // Randstreifen liegt (force: überall) und es in diese Richtung noch Platz hat. Antwort 1 = gescrollt.
    private static final String SCROLL_JS = "(function(x,y,dx,dy,a,force){var B=44,W=innerWidth,H=innerHeight;"
        + "function sc(e,r){var s=getComputedStyle(e),v=dy!==0,o=v?s.overflowY:s.overflowX;"
        + "var root=e===document.scrollingElement;if(!root&&!/(auto|scroll)/.test(o))return -1;"
        + "var max=v?e.scrollHeight-e.clientHeight:e.scrollWidth-e.clientWidth;if(max<2)return -1;"
        + "var pos=v?e.scrollTop:e.scrollLeft,d=v?dy:dx;if(d>0?pos>=max-1:pos<=0)return -1;"
        + "if(!force){var near=v?(dy>0?y>Math.min(r.bottom,H)-B:y<Math.max(r.top,0)+B):(dx>0?x>Math.min(r.right,W)-B:x<Math.max(r.left,0)+B);if(!near)return 0;}"
        + "if(v)e.scrollTop+=d*a;else e.scrollLeft+=d*a;return 1}"
        + "for(var e=document.elementFromPoint(x,y);e&&e!==document.body&&e!==document.documentElement;e=e.parentElement){"
        + "var k=sc(e,e.getBoundingClientRect());if(k>=0)return k}"
        + "var se=document.scrollingElement;return se?Math.max(0,sc(se,{left:0,top:0,right:W,bottom:H})):0})";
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
                if (grab) setGrabFlag(false);
                grab = false; dx = dy = 0;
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
                if (down && e.getRepeatCount() == 0 && !okDown) {
                    okDown = true; showCursor();
                    if (grab) { grab = false; touch(MotionEvent.ACTION_UP); setGrabFlag(false); return true; }   // Greifen beenden
                    if (SystemClock.uptimeMillis() - lastTapUp < 400) {                         // Doppeldruck → Greifen
                        lastTapUp = 0; grab = true; setGrabFlag(true); touch(MotionEvent.ACTION_DOWN);
                        if (!hinted) { hinted = true; Toast.makeText(this, "Greifen – Steuerkreuz zieht, OK lässt los", Toast.LENGTH_SHORT).show(); }
                        return true;
                    }
                    touch(MotionEvent.ACTION_DOWN);
                } else if (up) {
                    okDown = false;
                    if (pressing && !grab) { lastTapUp = SystemClock.uptimeMillis() - downTime < 350 ? SystemClock.uptimeMillis() : 0; touch(MotionEvent.ACTION_UP); }
                }
                return true;
            case KeyEvent.KEYCODE_CHANNEL_UP: case KeyEvent.KEYCODE_PAGE_UP: case KeyEvent.KEYCODE_CHANNEL_DOWN: case KeyEvent.KEYCODE_PAGE_DOWN:
                if (down) { boolean upK = k == KeyEvent.KEYCODE_CHANNEL_UP || k == KeyEvent.KEYCODE_PAGE_UP;
                    float dens = getResources().getDisplayMetrics().density;
                    scrollJs(0, upK ? -1 : 1, frame.getHeight() / dens * 0.6f, true); showCursor(); }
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
        if (dx == 0 && dy == 0) { holdDx = holdDy = 0; cursor.invalidate(); scheduleHide(); return; }
        long held = SystemClock.uptimeMillis() - moveStart;
        float dens = getResources().getDisplayMetrics().density;
        // erst fein, dann schneller: 2 → 22 dp pro Bild
        float sp = dens * (held < 150 ? 2f : Math.min(22f, 2f + (held - 150) / 40f));
        float w = frame.getWidth(), h = frame.getHeight();
        boolean holding = !pressing && holdDx == dx && holdDy == dy && (holdDx != 0 || holdDy != 0);
        if (!holding) {
            cx = Math.max(0, Math.min(w - 1, cx + dx * sp));
            cy = Math.max(0, Math.min(h - 1, cy + dy * sp));
            cursor.invalidate();
        }
        if (pressing) touch(MotionEvent.ACTION_MOVE);
        else if (!jsBusy) {   // am Rand einer Liste bzw. des Bildes: dort scrollen statt weiterfahren
            final int sdx = dy != 0 ? 0 : dx, sdy = dy;
            scrollJs(sdx, sdy, Math.max(4f, sp / dens * 1.3f), false);
        }
        ui.postDelayed(tick, 16);
    }

    private void scrollJs(int sdx, int sdy, float amount, boolean force) {
        float dens = getResources().getDisplayMetrics().density;
        jsBusy = true;
        String js = SCROLL_JS + "(" + (cx / dens) + "," + (cy / dens) + "," + sdx + "," + sdy + "," + amount + "," + force + ")";
        web.evaluateJavascript(js, r -> {
            jsBusy = false;
            boolean ok = "1".equals(r);
            if (ok && !force) { holdDx = dx; holdDy = dy; } else if (!force) { holdDx = holdDy = 0; }
            cursor.invalidate();
        });
    }

    /** Die Seite soll beim Greifen kein langes Drücken erkennen (sonst gehen ständig Menüs auf). */
    private void setGrabFlag(boolean on) { web.evaluateJavascript("window.__tvGrab=" + on, null); }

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

    @Override protected void onPause() { if (pressing) touch(MotionEvent.ACTION_CANCEL); if (grab) setGrabFlag(false); grab = false; okDown = false; dx = dy = 0; super.onPause(); }

    /** Der Zeiger: gelber Comic-Pfeil mit schwarzem Rand; beim Drücken ein Ring. */
    private final class Cursor extends View {
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), edge = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path arrow = new Path(), chev = new Path();
        private final Paint grabFill = new Paint(Paint.ANTI_ALIAS_FLAG), chevPaint = new Paint(Paint.ANTI_ALIAS_FLAG), chevEdge = new Paint(Paint.ANTI_ALIAS_FLAG);
        Cursor(Context c) {
            super(c);
            float d = getResources().getDisplayMetrics().density;
            fill.setColor(Color.rgb(255, 210, 63));
            edge.setColor(Color.rgb(17, 17, 17)); edge.setStyle(Paint.Style.STROKE); edge.setStrokeWidth(2.5f * d); edge.setStrokeJoin(Paint.Join.ROUND);
            ring.setColor(Color.rgb(232, 49, 47)); ring.setStyle(Paint.Style.STROKE); ring.setStrokeWidth(3f * d);
            grabFill.setColor(Color.argb(170, 232, 49, 47));
            chevPaint.setColor(Color.rgb(255, 210, 63)); chevPaint.setStyle(Paint.Style.STROKE); chevPaint.setStrokeWidth(3f * d); chevPaint.setStrokeCap(Paint.Cap.ROUND); chevPaint.setStrokeJoin(Paint.Join.ROUND);
            chevEdge.setColor(Color.rgb(17, 17, 17)); chevEdge.setStyle(Paint.Style.STROKE); chevEdge.setStrokeWidth(6f * d); chevEdge.setStrokeCap(Paint.Cap.ROUND); chevEdge.setStrokeJoin(Paint.Join.ROUND);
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
            if (grab) { c.drawCircle(cx, cy, 10 * d, grabFill); c.drawCircle(cx, cy, 10 * d, edge); }
            if (holdDx != 0 || holdDy != 0) {   // Scroll-Anzeige: zwei Winkel in Scrollrichtung
                for (int i = 0; i < 2; i++) { float o = (22 + i * 8) * d, bx = cx + holdDx * o, by = cy + holdDy * o, px = -holdDy * 7 * d, py = holdDx * 7 * d;
                    chev.reset(); chev.moveTo(bx - holdDx * 6 * d + px, by - holdDy * 6 * d + py); chev.lineTo(bx, by); chev.lineTo(bx - holdDx * 6 * d - px, by - holdDy * 6 * d - py);
                    c.drawPath(chev, chevEdge); c.drawPath(chev, chevPaint); }
            }
            c.save(); c.translate(cx, cy); c.drawPath(arrow, fill); c.drawPath(arrow, edge); c.restore();
        }
    }
}
