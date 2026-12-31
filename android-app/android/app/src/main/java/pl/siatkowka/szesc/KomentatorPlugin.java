package pl.siatkowka.szesc;

import android.media.AudioAttributes;
import android.media.AudioManager;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// v3.27: własny głos komentatora (zamiast wtyczki społeczności). Mowa idzie jako MULTIMEDIA (USAGE_MEDIA),
// czyli tą samą drogą co dźwięk gry – także na słuchawki i głośniki Bluetooth. Przed pierwszym zdaniem po
// dłuższej ciszy dodajemy krótką ciszę, bo Bluetooth „budzi się” ok. 0,2–0,4 s i ucinał całe krótkie okrzyki.
@CapacitorPlugin(name = "Komentator")
public class KomentatorPlugin extends Plugin implements TextToSpeech.OnInitListener {
    private TextToSpeech tts;
    private boolean ready = false;
    private long lastEnd = 0;
    private final Map<String, PluginCall> calls = new HashMap<>();
    private final ArrayList<PluginCall> waiting = new ArrayList<>();
    private ArrayList<Voice> voices = new ArrayList<>();

    @Override
    public void load() {
        tts = new TextToSpeech(getContext(), this);
    }

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) return;
        tts.setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build());
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}
            @Override public void onDone(String id) { finish(id, true); }
            @Override public void onError(String id) { finish(id, false); }
            @Override public void onStop(String id, boolean interrupted) { finish(id, false); }
        });
        ready = true;
        for (PluginCall c : waiting) { if ("speak".equals(c.getMethodName())) speak(c); else getSupportedVoices(c); }
        waiting.clear();
    }

    private void finish(String id, boolean ok) {
        if (id == null || id.startsWith("sil_")) return;
        lastEnd = System.currentTimeMillis();
        PluginCall c;
        synchronized (calls) { c = calls.remove(id); }
        if (c == null) return;
        if (ok) c.resolve(); else c.reject("przerwane");
    }

    private ArrayList<Voice> loadVoices() {
        ArrayList<Voice> list = new ArrayList<>();
        try { if (tts.getVoices() != null) list.addAll(tts.getVoices()); } catch (Exception e) {}
        Collections.sort(list, (a, b) -> a.getName().compareTo(b.getName()));
        voices = list;
        return list;
    }

    @PluginMethod
    public void getSupportedVoices(PluginCall call) {
        if (!ready) { call.setKeepAlive(true); waiting.add(call); return; }
        JSArray arr = new JSArray();
        for (Voice v : loadVoices()) {
            JSObject o = new JSObject();
            o.put("name", v.getName());
            o.put("voiceURI", v.getName());
            o.put("lang", v.getLocale().toLanguageTag());
            o.put("localService", !v.isNetworkConnectionRequired());
            arr.put(o);
        }
        JSObject r = new JSObject();
        r.put("voices", arr);
        call.resolve(r);
    }

    @PluginMethod
    public void speak(PluginCall call) {
        if (!ready) { call.setKeepAlive(true); waiting.add(call); return; }
        call.setKeepAlive(false);
        String text = call.getString("text", "");
        String lang = call.getString("lang", "pl-PL");
        float rate = call.getFloat("rate", 1.0f), pitch = call.getFloat("pitch", 1.0f), vol = call.getFloat("volume", 1.0f);
        int vi = call.getInt("voice", -1);
        tts.setLanguage(Locale.forLanguageTag(lang));
        if (vi >= 0) { if (voices.isEmpty()) loadVoices(); if (vi < voices.size()) tts.setVoice(voices.get(vi)); }
        tts.setSpeechRate(rate);
        tts.setPitch(pitch);
        Bundle p = new Bundle();
        p.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, vol);
        p.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC);
        String id = "k" + System.nanoTime();
        synchronized (calls) { calls.put(id, call); }
        call.setKeepAlive(true);
        boolean idle = !tts.isSpeaking() && System.currentTimeMillis() - lastEnd > 3000;
        tts.speak("", TextToSpeech.QUEUE_FLUSH, null, "sil_flush");
        if (idle) tts.playSilentUtterance(300, TextToSpeech.QUEUE_ADD, "sil_" + id);
        tts.speak(text, TextToSpeech.QUEUE_ADD, p, id);
    }

    @PluginMethod
    public void stop(PluginCall call) {
        if (tts != null) tts.stop();
        ArrayList<PluginCall> open;
        synchronized (calls) { open = new ArrayList<>(calls.values()); calls.clear(); }
        for (PluginCall c : open) c.reject("przerwane");
        call.resolve();
    }

    @Override
    protected void handleOnDestroy() {
        if (tts != null) { tts.stop(); tts.shutdown(); }
    }
}
