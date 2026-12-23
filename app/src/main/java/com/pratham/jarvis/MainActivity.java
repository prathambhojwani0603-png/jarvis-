package com.pratham.jarvis;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView status;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);

        status = new TextView(this);
        status.setText("Tap the button to start Jarvis");
        status.setTextSize(22);
        status.setGravity(Gravity.CENTER);

        Button button = new Button(this);
        button.setText("START JARVIS");
        button.setOnClickListener(v -> startJarvis());

        layout.addView(status);
        layout.addView(button);
        setContentView(layout);
    }

    private void startJarvis() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.RECORD_AUDIO,
                    "android.permission.POST_NOTIFICATIONS"}, 1);
            status.setText("Allow the permissions, then tap the button again");
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            status.setText("Turn on Jarvis, come back, tap the button again");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }
        startForegroundService(new Intent(this, JarvisService.class));
        status.setText("Jarvis is starting...");
    }
}
