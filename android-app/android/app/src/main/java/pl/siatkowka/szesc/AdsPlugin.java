package pl.siatkowka.szesc;

import androidx.annotation.NonNull;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;
import com.google.android.gms.ads.RequestConfiguration;
import com.google.android.gms.ads.interstitial.InterstitialAd;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;
import com.google.android.gms.ads.rewarded.RewardedAd;
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;
import java.util.concurrent.atomic.AtomicBoolean;

// Reklamy AdMob tylko w wersji darmowej: zgoda RODO (UMP), pełnoekranowa po meczu, za nagrodę (podwójne XP).
// Identyfikatory jednostek przychodzą z gry (JS), żeby dało się je zmienić bez ruszania kodu Androida.
@CapacitorPlugin(name = "Ads")
public class AdsPlugin extends Plugin {
    private ConsentInformation consent;
    private final AtomicBoolean started = new AtomicBoolean(false);
    private InterstitialAd inter;
    private RewardedAd rewarded;
    private String interId, rewardId;

    // init({inter, reward}) – pyta o zgodę (jeśli trzeba), potem uruchamia reklamy i wczytuje pierwsze
    @PluginMethod
    public void init(PluginCall call) {
        interId = call.getString("inter", "");
        rewardId = call.getString("reward", "");
        getActivity().runOnUiThread(() -> {
            consent = UserMessagingPlatform.getConsentInformation(getContext());
            ConsentRequestParameters params = new ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(false).build();
            consent.requestConsentInfoUpdate(getActivity(), params,
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(getActivity(), err -> { start(); call.resolve(state()); }),
                err -> { start(); call.resolve(state()); });
        });
    }

    private JSObject state() {
        JSObject o = new JSObject();
        o.put("canAds", consent != null && consent.canRequestAds());
        o.put("privacyForm", consent != null && consent.getPrivacyOptionsRequirementStatus() == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED);
        return o;
    }

    private void start() {
        if (consent == null || !consent.canRequestAds() || !started.compareAndSet(false, true)) return;
        // gra dla 13+: treści reklam ograniczone do kategorii „T” (nastolatki)
        MobileAds.setRequestConfiguration(new RequestConfiguration.Builder()
            .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_T).build());
        MobileAds.initialize(getContext(), s -> getActivity().runOnUiThread(() -> { loadInter(); loadReward(); }));
    }

    private void loadInter() {
        if (interId == null || interId.isEmpty() || inter != null) return;
        InterstitialAd.load(getContext(), interId, new AdRequest.Builder().build(), new InterstitialAdLoadCallback() {
            @Override public void onAdLoaded(@NonNull InterstitialAd ad) { inter = ad; }
            @Override public void onAdFailedToLoad(@NonNull LoadAdError e) { inter = null; }
        });
    }

    private void loadReward() {
        if (rewardId == null || rewardId.isEmpty() || rewarded != null) return;
        RewardedAd.load(getContext(), rewardId, new AdRequest.Builder().build(), new RewardedAdLoadCallback() {
            @Override public void onAdLoaded(@NonNull RewardedAd ad) { rewarded = ad; }
            @Override public void onAdFailedToLoad(@NonNull LoadAdError e) { rewarded = null; }
        });
    }

    @PluginMethod
    public void ready(PluginCall call) {
        JSObject o = state();
        o.put("inter", inter != null);
        o.put("reward", rewarded != null);
        call.resolve(o);
    }

    // pełnoekranowa: kończy się, gdy gracz ją zamknie ({shown:true}) albo od razu ({shown:false})
    @PluginMethod
    public void showInter(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            InterstitialAd ad = inter;
            if (ad == null) { JSObject o = new JSObject(); o.put("shown", false); call.resolve(o); loadInter(); return; }
            inter = null;
            ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override public void onAdDismissedFullScreenContent() { JSObject o = new JSObject(); o.put("shown", true); call.resolve(o); loadInter(); }
                @Override public void onAdFailedToShowFullScreenContent(@NonNull AdError e) { JSObject o = new JSObject(); o.put("shown", false); call.resolve(o); loadInter(); }
            });
            ad.show(getActivity());
        });
    }

    // za nagrodę: {reward:true}, gdy gracz obejrzał do końca
    @PluginMethod
    public void showReward(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            RewardedAd ad = rewarded;
            if (ad == null) { JSObject o = new JSObject(); o.put("reward", false); o.put("shown", false); call.resolve(o); loadReward(); return; }
            rewarded = null;
            final boolean[] got = {false};
            ad.setFullScreenContentCallback(new FullScreenContentCallback() {
                @Override public void onAdDismissedFullScreenContent() { JSObject o = new JSObject(); o.put("reward", got[0]); o.put("shown", true); call.resolve(o); loadReward(); }
                @Override public void onAdFailedToShowFullScreenContent(@NonNull AdError e) { JSObject o = new JSObject(); o.put("reward", false); o.put("shown", false); call.resolve(o); loadReward(); }
            });
            ad.show(getActivity(), item -> got[0] = true);
        });
    }

    // „Ustawienia prywatności reklam” – zmiana zgody RODO
    @PluginMethod
    public void privacy(PluginCall call) {
        getActivity().runOnUiThread(() -> UserMessagingPlatform.showPrivacyOptionsForm(getActivity(), err -> { start(); call.resolve(state()); }));
    }
}
