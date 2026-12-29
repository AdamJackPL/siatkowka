package pl.siatkowka.szesc;

import android.content.SharedPreferences;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.android.play.core.appupdate.AppUpdateInfo;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.InstallStateUpdatedListener;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.InstallStatus;
import com.google.android.play.core.install.model.UpdateAvailability;

// Łagodna aktualizacja z Google Play (tryb FLEXIBLE): przy starcie Google pyta, czy pobrać nową wersję;
// pobiera się w tle, gra działa dalej; po pobraniu gra pokazuje przycisk „Uruchom ponownie”.
// Po odmowie pytamy znowu dopiero za 2 dni. Działa tylko w wersji zainstalowanej z Google Play.
@CapacitorPlugin(name = "Update")
public class UpdatePlugin extends Plugin {
    private static final int REQ = 7311;
    private static final long PAUSE_MS = 2L * 24 * 60 * 60 * 1000;
    private AppUpdateManager mgr;
    private boolean ready = false;
    private final InstallStateUpdatedListener lis = st -> {
        if (st.installStatus() == InstallStatus.DOWNLOADED) { ready = true; notifyListeners("gotowa", new JSObject()); }
    };

    @Override
    public void load() {
        try { mgr = AppUpdateManagerFactory.create(getContext()); mgr.registerListener(lis); } catch (Exception e) { mgr = null; }
    }

    @Override
    protected void handleOnDestroy() { try { if (mgr != null) mgr.unregisterListener(lis); } catch (Exception e) {} }

    // pobrana wcześniej, a gra była zamknięta: przypomnij po powrocie
    @Override
    protected void handleOnResume() {
        if (mgr == null) return;
        try { mgr.getAppUpdateInfo().addOnSuccessListener(i -> {
            if (i.installStatus() == InstallStatus.DOWNLOADED) { ready = true; notifyListeners("gotowa", new JSObject()); }
        }); } catch (Exception e) {}
    }

    @PluginMethod
    public void check(PluginCall call) {
        JSObject r = new JSObject();
        if (mgr == null) { r.put("stan", "brak"); call.resolve(r); return; }
        SharedPreferences sp = getContext().getSharedPreferences("aktualizacja", 0);
        mgr.getAppUpdateInfo().addOnSuccessListener(i -> {
            if (i.installStatus() == InstallStatus.DOWNLOADED) { ready = true; r.put("stan", "gotowa"); call.resolve(r); return; }
            boolean jest = i.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && i.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE);
            long ost = sp.getLong("pytano", 0), teraz = System.currentTimeMillis();
            if (!jest) { r.put("stan", "aktualna"); call.resolve(r); return; }
            if (teraz - ost < PAUSE_MS) { r.put("stan", "pozniej"); call.resolve(r); return; }
            sp.edit().putLong("pytano", teraz).apply();
            try { mgr.startUpdateFlowForResult(i, AppUpdateType.FLEXIBLE, getActivity(), REQ); r.put("stan", "pytam"); }
            catch (Exception e) { r.put("stan", "blad"); }
            call.resolve(r);
        }).addOnFailureListener(e -> { r.put("stan", "blad"); call.resolve(r); });
    }

    // instalacja pobranej wersji: Google zamyka i uruchamia grę ponownie
    @PluginMethod
    public void install(PluginCall call) {
        if (mgr != null && ready) { try { mgr.completeUpdate(); } catch (Exception e) {} }
        call.resolve();
    }
}
