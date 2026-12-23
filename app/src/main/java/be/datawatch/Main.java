package be.datawatch;

import android.app.Activity;
import android.os.Bundle;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.wear.remote.interactions.RemoteActivityHelper;

import com.google.android.gms.wearable.Node;
import com.google.android.gms.wearable.Wearable;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Watch-only remote trigger for a Samsung Modes & Routines shortcut. */
public class Main extends Activity {
    private static final String SAMSUNG_PACKAGE = "com.samsung.android.app.routines";
    private static final String SAMSUNG_ACTIVITY = "com.samsung.android.app.routines.ui.shortcut.ShortcutLaunchActivity";
    private static final String EXTRA_UUID = "EXTRA_KEY_ROUTINE_UUID";
    private static final String EXTRA_NAME = "EXTRA_KEY_ROUTINE_NAME";
    private static final String ROUTINE_NAME = "Data aan";

    private EditText uuidInput;
    private TextView status;
    private Button toggle;
    private final Executor executor = Executors.newSingleThreadExecutor();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setKeepScreenOn(true);
        buildUi();
        String saved = getPreferences(0).getString("routine_uuid", "");
        uuidInput.setText(saved);
        updateUi();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(24, 16, 24, 16);

        TextView heading = new TextView(this);
        heading.setText("Mobiele data");
        heading.setTextSize(18);
        heading.setTypeface(null, Typeface.BOLD);
        heading.setGravity(Gravity.CENTER);
        root.addView(heading);

        status = new TextView(this);
        status.setTextSize(13);
        status.setGravity(Gravity.CENTER);
        root.addView(status);

        toggle = new Button(this);
        toggle.setText("Wisselen");
        toggle.setOnClickListener(v -> triggerRoutine());
        root.addView(toggle);

        TextView hint = new TextView(this);
        hint.setText("Eenmalig routine-ID invullen:");
        hint.setTextSize(11);
        hint.setGravity(Gravity.CENTER);
        root.addView(hint);

        uuidInput = new EditText(this);
        uuidInput.setSingleLine(true);
        uuidInput.setTextSize(12);
        uuidInput.setHint("Numerieke UUID");
        root.addView(uuidInput);

        Button save = new Button(this);
        save.setText("ID opslaan");
        save.setOnClickListener(v -> saveUuid());
        root.addView(save);
        setContentView(root);
    }

    private void saveUuid() {
        String value = uuidInput.getText().toString().trim();
        try {
            long id = Long.parseLong(value);
            if (id == 0L) throw new NumberFormatException();
            getPreferences(0).edit().putString("routine_uuid", Long.toString(id)).apply();
            Toast.makeText(this, "Routine-ID opgeslagen", Toast.LENGTH_SHORT).show();
            updateUi();
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Vul de numerieke routine-UUID in", Toast.LENGTH_LONG).show();
        }
    }

    private void updateUi() {
        boolean on = getPreferences(0).getBoolean("last_requested_on", false);
        status.setText(getPreferences(0).getString("routine_uuid", "").isEmpty()
                ? "Routine-ID ontbreekt" : "Laatste opdracht: " + (on ? "AAN" : "UIT"));
        toggle.setText(on ? "Zet UIT" : "Zet AAN");
    }

    private void triggerRoutine() {
        String raw = getPreferences(0).getString("routine_uuid", "");
        if (raw.isEmpty()) {
            Toast.makeText(this, "Vul eerst de routine-UUID in", Toast.LENGTH_LONG).show();
            return;
        }
        final long uuid;
        try { uuid = Long.parseLong(raw); }
        catch (NumberFormatException e) {
            Toast.makeText(this, "Ongeldige routine-UUID", Toast.LENGTH_LONG).show(); return;
        }

        toggle.setEnabled(false);
        status.setText("Verbinden met telefoon…");
        Wearable.getNodeClient(this).getConnectedNodes().addOnSuccessListener(nodes -> {
            Node phone = choosePhone(nodes);
            if (phone == null) {
                fail("Telefoon niet verbonden met de watch");
                return;
            }
            Intent remote = new Intent();
            remote.setComponent(new ComponentName(SAMSUNG_PACKAGE, SAMSUNG_ACTIVITY));
            remote.putExtra(EXTRA_UUID, uuid);
            remote.putExtra(EXTRA_NAME, ROUTINE_NAME);
            remote.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            RemoteActivityHelper helper = new RemoteActivityHelper(this, executor);
            helper.startRemoteActivity(remote, phone.getId()).addListener(() -> runOnUiThread(() -> {
                boolean next = !getPreferences(0).getBoolean("last_requested_on", false);
                getPreferences(0).edit().putBoolean("last_requested_on", next).apply();
                toggle.setEnabled(true);
                updateUi();
                Toast.makeText(this, "Opdracht naar telefoon verstuurd", Toast.LENGTH_SHORT).show();
            }), executor);
        }).addOnFailureListener(e -> fail("Telefoon niet gevonden"));
    }

    private Node choosePhone(List<Node> nodes) {
        for (Node node : nodes) if (node.isNearby()) return node;
        return nodes.isEmpty() ? null : nodes.get(0);
    }

    private void fail(String message) {
        runOnUiThread(() -> {
            toggle.setEnabled(true);
            status.setText(message);
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        });
    }
}
