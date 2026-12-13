package io.github.nisceneauto;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/** Opens the projector's automatic keystone (tilt sensor) screen, then closes. */
public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = new Intent(Intent.ACTION_MAIN)
                .setComponent(new ComponentName("com.softwinner.tcorrection",
                        "com.softwinner.tcorrection.CheckGsensorActivity"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "Keystone app not found", Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
