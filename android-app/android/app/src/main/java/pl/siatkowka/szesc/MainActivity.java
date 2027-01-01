package pl.siatkowka.szesc;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(ShareFilePlugin.class);
        registerPlugin(ReminderPlugin.class);
        registerPlugin(BillingPlugin.class);
        registerPlugin(AdsPlugin.class);
        registerPlugin(IncomingPlugin.class);
        registerPlugin(UpdatePlugin.class);
        registerPlugin(KomentatorPlugin.class);
        registerPlugin(ReviewPlugin.class);
        super.onCreate(savedInstanceState);
        // ekran nie gaśnie w trakcie meczu
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // gra rysuje się także obok wycięcia aparatu (boisko i tak jest wyśrodkowane)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        // tło okna ciemne (a nie białe) – także pod wycięciem aparatu
        getWindow().getDecorView().setBackgroundColor(Color.parseColor("#070d18"));
        if (getBridge() != null && getBridge().getWebView() != null) getBridge().getWebView().setBackgroundColor(Color.parseColor("#070d18"));
        hideSystemBars();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }

    // pełny ekran: ukryte paski systemowe, wracają na chwilę po przesunięciu palcem od krawędzi
    private void hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        c.hide(WindowInsetsCompat.Type.systemBars());
        c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }
}
