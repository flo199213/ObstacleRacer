package io.github.flo199213.obstacleracer.phone;

import io.github.flo199213.obstacleracer.shell.ShellActivity;

/**
 * Android-Smartphone/Tablet-Hülle. Drehen ist frei; tritt das Handy als Controller einem Spiel bei,
 * stellt die Web-App über ObstacleShell.setOrientation('landscape') auf Querformat.
 * Touch, Kamera (QR-Scan) und Vibration kommen direkt aus der WebView.
 */
public class PhoneActivity extends ShellActivity {
    @Override protected String platform() { return "android"; }
}
