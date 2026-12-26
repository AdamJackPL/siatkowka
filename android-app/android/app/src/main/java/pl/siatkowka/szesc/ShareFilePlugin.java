package pl.siatkowka.szesc;

import android.content.Intent;
import android.net.Uri;
import androidx.core.content.FileProvider;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

// „Przekaż znajomemu”: zapisuje drużynę / ligę jako plik .json w pamięci podręcznej i otwiera systemowe „Udostępnij”
@CapacitorPlugin(name = "ShareFile")
public class ShareFilePlugin extends Plugin {
    @PluginMethod
    public void share(PluginCall call) {
        String name = call.getString("name", "spike_six.json").replaceAll("[^A-Za-z0-9_.-]", "_");
        String data = call.getString("data", "");
        String text = call.getString("text", "");
        String title = call.getString("title", "");
        try {
            File dir = new File(getContext().getCacheDir(), "share");
            dir.mkdirs();
            File f = new File(dir, name);
            String b64 = call.getString("b64", null); // zdjęcie z trybu zdjęcia (PNG w base64)
            try (FileOutputStream o = new FileOutputStream(f)) { o.write(b64 != null ? android.util.Base64.decode(b64, android.util.Base64.DEFAULT) : data.getBytes(StandardCharsets.UTF_8)); }
            Uri uri = FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".fileprovider", f);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(call.getString("mime", "application/json"));
            i.putExtra(Intent.EXTRA_STREAM, uri);
            if (!text.isEmpty()) i.putExtra(Intent.EXTRA_TEXT, text);
            i.putExtra(Intent.EXTRA_SUBJECT, name);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent ch = Intent.createChooser(i, title);
            ch.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            getActivity().startActivity(ch);
            call.resolve();
        } catch (Exception e) {
            call.reject(e.getMessage());
        }
    }
}
