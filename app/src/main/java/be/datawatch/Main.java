package be.datawatch;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.TextView;

/** Eén tik = schakelen. Toont enkel uitleg als de toestemming nog ontbreekt. */
public class Main extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
            return;
        }
        go();
    }
    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) { go(); }

    void go() {
        if (Tapper.instance != null) {
            Tapper.instance.toggle();
            finish();
        } else if (enableService()) {
            getSharedPreferences("s", 0).edit().putBoolean("pending", true).apply();
            finish();
        } else {
            TextView t = new TextView(this);
            t.setPadding(60, 90, 60, 90);
            t.setText("Eenmalig via adb:\n\nadb shell pm grant be.datawatch android.permission.WRITE_SECURE_SETTINGS\n\nOpen daarna de app opnieuw.");
            setContentView(t);
        }
    }
    /** Voegt onze dienst toe zonder andere toegankelijkheidsdiensten te wissen. */
    boolean enableService() {
        if (checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) != PackageManager.PERMISSION_GRANTED) return false;
        String me = new ComponentName(this, Tapper.class).flattenToString();
        String list = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (list == null) list = "";
        StringBuilder others = new StringBuilder();
        for (String s : list.split(":")) if (!s.isEmpty() && !s.equals(me)) others.append(s).append(':');
        // eerst weg en dan terug, zodat een vastgelopen dienst opnieuw start
        Settings.Secure.putString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, others.toString());
        Settings.Secure.putString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, others + me);
        Settings.Secure.putInt(getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED, 1);
        return true;
    }
}
