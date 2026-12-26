package pl.siatkowka.szesc;

import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

// Plik od znajomego (drużyna, liga, rekordy) otwarty z komunikatora albo udostępniony do Spike Six:
// czytamy treść i przekazujemy grze, która pyta, czy ją dodać (import bez szukania pliku w menu)
@CapacitorPlugin(name = "Incoming")
public class IncomingPlugin extends Plugin {
    private static final int MAX = 8 * 1024 * 1024;
    private JSObject pending = null;

    @Override
    public void load() { take(getActivity().getIntent()); }

    @Override
    protected void handleOnNewIntent(Intent intent) { super.handleOnNewIntent(intent); take(intent); }

    // gra pyta o plik po starcie (gdy jest już gotowa do pokazania okna)
    @PluginMethod
    public void get(PluginCall call) { JSObject r = pending != null ? pending : new JSObject(); pending = null; call.resolve(r); }

    private void take(Intent intent) {
        if (intent == null) return;
        String a = intent.getAction();
        if (!Intent.ACTION_VIEW.equals(a) && !Intent.ACTION_SEND.equals(a)) return;
        try {
            String text = null, name = "";
            Uri uri = Intent.ACTION_VIEW.equals(a) ? intent.getData() : (Uri) intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri != null && "content".equals(uri.getScheme()) || uri != null && "file".equals(uri.getScheme())) {
                name = nameOf(uri);
                try (InputStream in = getContext().getContentResolver().openInputStream(uri)) {
                    ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384]; int n, all = 0;
                    while ((n = in.read(b)) > 0) { all += n; if (all > MAX) throw new Exception("za duży plik"); o.write(b, 0, n); }
                    text = new String(o.toByteArray(), StandardCharsets.UTF_8);
                }
            } else if (Intent.ACTION_SEND.equals(a)) {
                CharSequence t = intent.getCharSequenceExtra(Intent.EXTRA_TEXT); if (t != null) text = t.toString();
            }
            if (text == null || text.isEmpty()) return;
            JSObject r = new JSObject(); r.put("data", text); r.put("name", name);
            pending = r;
            notifyListeners("plik", r);
        } catch (Exception e) {
            JSObject r = new JSObject(); r.put("error", e.getMessage() == null ? "błąd" : e.getMessage()); pending = r; notifyListeners("plik", r);
        } finally {
            // ten sam plik nie wczyta się drugi raz (np. po obróceniu ekranu albo powrocie do aplikacji)
            getActivity().setIntent(new Intent(Intent.ACTION_MAIN));
        }
    }

    private String nameOf(Uri uri) {
        try (Cursor c = getContext().getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) { int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME); if (i >= 0) return c.getString(i); }
        } catch (Exception e) {}
        String p = uri.getLastPathSegment(); return p == null ? "" : p;
    }
}
