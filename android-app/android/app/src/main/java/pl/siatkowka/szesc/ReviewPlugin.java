package pl.siatkowka.szesc;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.android.play.core.review.ReviewInfo;
import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;

// Prośba o opinię w Google Play bez wychodzenia z gry (In-App Review). Google sam decyduje, czy i jak często okno się pojawi.
@CapacitorPlugin(name = "Review")
public class ReviewPlugin extends Plugin {
    @PluginMethod
    public void ask(PluginCall call) {
        try {
            ReviewManager m = ReviewManagerFactory.create(getContext());
            m.requestReviewFlow().addOnCompleteListener(t -> {
                if (!t.isSuccessful() || getActivity() == null) { call.resolve(); return; }
                ReviewInfo info = t.getResult();
                m.launchReviewFlow(getActivity(), info).addOnCompleteListener(x -> call.resolve());
            });
        } catch (Exception e) { call.resolve(); }
    }
}
