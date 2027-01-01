package io.github.flo199213.obstacleracer.tv;

import android.content.pm.ActivityInfo;
import android.os.Bundle;

import io.github.flo199213.obstacleracer.shell.ShellActivity;

/**
 * Android-TV-Hülle (z. B. XGIMI Halo). Enthält bewusst keine Bedienlogik: Die Web-App übernimmt mit
 * ObstacleShell.keys(true) die Fernbedienung und zeichnet den Zeiger selbst (Bewegen, Scrollen, Greifen,
 * Zurück, Beenden). Finger-Drücke löst sie über ObstacleShell.touch() aus. So kommt jede Verbesserung der
 * Bedienung als normales Web-Update – die App muss dafür nie neu installiert werden.
 */
public class TvActivity extends ShellActivity {
    @Override protected String platform() { return "android-tv"; }
    @Override protected int defaultOrientation() { return ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE; }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        web.setFocusable(true);
        web.requestFocus();
    }
}
