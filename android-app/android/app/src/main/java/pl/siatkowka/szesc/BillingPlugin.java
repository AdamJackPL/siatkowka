package pl.siatkowka.szesc;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.PendingPurchasesParams;
import com.android.billingclient.api.ProductDetails;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.QueryProductDetailsParams;
import com.android.billingclient.api.QueryPurchasesParams;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Premium: jednorazowy zakup w Google Play (produkt „premium”, bez subskrypcji).
// status() – czy kupione + cena, buy() – okno zakupu Google, zdarzenie „premium” po udanym zakupie.
@CapacitorPlugin(name = "Billing")
public class BillingPlugin extends Plugin implements PurchasesUpdatedListener {
    static final String PRODUCT = "premium";
    private BillingClient client;
    private ProductDetails details;
    private final List<Runnable> waiting = new ArrayList<>();
    private boolean connecting = false;
    private PluginCall buyCall;

    @Override
    public void load() {
        client = BillingClient.newBuilder(getContext())
            .setListener(this)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build();
    }

    // uruchamia r po połączeniu z Google Play (albo od razu, gdy już połączone)
    private void withClient(Runnable r) {
        if (client.isReady()) { r.run(); return; }
        waiting.add(r);
        if (connecting) return;
        connecting = true;
        client.startConnection(new BillingClientStateListener() {
            @Override public void onBillingSetupFinished(BillingResult res) {
                connecting = false;
                List<Runnable> w = new ArrayList<>(waiting); waiting.clear();
                for (Runnable x : w) x.run();
            }
            @Override public void onBillingServiceDisconnected() { connecting = false; }
        });
    }

    private void loadDetails(Runnable then) {
        QueryProductDetailsParams p = QueryProductDetailsParams.newBuilder()
            .setProductList(Collections.singletonList(QueryProductDetailsParams.Product.newBuilder()
                .setProductId(PRODUCT).setProductType(BillingClient.ProductType.INAPP).build()))
            .build();
        client.queryProductDetailsAsync(p, (res, result) -> {
            List<ProductDetails> l = result.getProductDetailsList();
            if (l != null && !l.isEmpty()) details = l.get(0);
            then.run();
        });
    }

    private boolean owned(List<Purchase> list) {
        boolean ok = false;
        if (list == null) return false;
        for (Purchase pu : list) {
            if (!pu.getProducts().contains(PRODUCT)) continue;
            if (pu.getPurchaseState() != Purchase.PurchaseState.PURCHASED) continue;
            ok = true;
            if (!pu.isAcknowledged()) {
                client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(pu.getPurchaseToken()).build(), r -> {});
            }
        }
        return ok;
    }

    @PluginMethod
    public void status(PluginCall call) {
        withClient(() -> {
            if (!client.isReady()) { JSObject o = new JSObject(); o.put("ready", false); call.resolve(o); return; }
            client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build(), (res, list) -> {
                boolean prem = owned(list);
                loadDetails(() -> {
                    JSObject o = new JSObject();
                    o.put("ready", true);
                    o.put("premium", prem);
                    if (details != null && details.getOneTimePurchaseOfferDetails() != null)
                        o.put("price", details.getOneTimePurchaseOfferDetails().getFormattedPrice());
                    call.resolve(o);
                });
            });
        });
    }

    @PluginMethod
    public void buy(PluginCall call) {
        withClient(() -> {
            if (!client.isReady()) { call.reject("Google Play niedostępny"); return; }
            Runnable go = () -> {
                if (details == null) { call.reject("Produkt niedostępny"); return; }
                buyCall = call;
                BillingFlowParams fp = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(Collections.singletonList(
                        BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build()))
                    .build();
                getActivity().runOnUiThread(() -> {
                    BillingResult r = client.launchBillingFlow(getActivity(), fp);
                    if (r.getResponseCode() != BillingClient.BillingResponseCode.OK && buyCall != null) {
                        buyCall.reject("Nie udało się otworzyć zakupu (" + r.getResponseCode() + ")"); buyCall = null;
                    }
                });
            };
            if (details == null) loadDetails(go); else go.run();
        });
    }

    @Override
    public void onPurchasesUpdated(BillingResult res, List<Purchase> list) {
        int code = res.getResponseCode();
        boolean prem = code == BillingClient.BillingResponseCode.OK && owned(list);
        if (code == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) prem = true;
        boolean pending = false;
        if (list != null) for (Purchase pu : list) if (pu.getPurchaseState() == Purchase.PurchaseState.PENDING) pending = true;
        JSObject o = new JSObject();
        o.put("premium", prem);
        o.put("pending", pending);
        o.put("cancelled", code == BillingClient.BillingResponseCode.USER_CANCELED);
        if (prem) notifyListeners("premium", o, true);
        if (buyCall != null) { buyCall.resolve(o); buyCall = null; }
    }
}
