package com.seashell.legadocopy;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import de.robv.android.xposed.XposedHelpers;

/** Local, per-book copy text storage. No book file or Legado database is modified. */
final class CopyStore {
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private final File file;
    private final Map<String, String> texts = new HashMap<>();
    String lastLineKey = "";

    static CopyStore open(Context context) {
        String identity = "unknown-book";
        try {
            Class<?> readBook = XposedHelpers.findClass("tv.v1", context.getClassLoader());
            Object book = XposedHelpers.getStaticObjectField(readBook, "Y");
            if (book != null) {
                String url = (String) XposedHelpers.callMethod(book, "getBookUrl");
                String name = (String) XposedHelpers.callMethod(book, "getName");
                if (url != null && !url.isEmpty()) identity = url;
                else if (name != null && !name.isEmpty()) identity = name;
            }
        } catch (Throwable t) {
            CopyModule.error("resolve book identity failed", t);
        }
        File dir = new File(context.getFilesDir(), "legado_copy");
        return new CopyStore(new File(dir, sha256(identity) + ".json"));
    }

    private CopyStore(File file) {
        this.file = file;
        load();
    }

    synchronized String get(String key) {
        return texts.getOrDefault(key, "");
    }

    synchronized void put(String key, String value) {
        texts.put(key, value == null ? "" : value);
        lastLineKey = key;
    }

    /** Clears this book's saved copy progress so copying restarts from the first line. */
    synchronized void clear() {
        texts.clear();
        lastLineKey = "";
    }

    void saveAsync() {
        final Snapshot snapshot = snapshot();
        IO.execute(() -> write(snapshot));
    }

    /** Flushes on the same queue as saveAsync(), so an older queued snapshot can never land after this one. */
    void saveNow() {
        try {
            IO.submit(() -> write(snapshot())).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Throwable t) {
            CopyModule.error("save copy store (sync) failed", t);
        }
    }

    private synchronized Snapshot snapshot() {
        return new Snapshot(new HashMap<>(texts), lastLineKey);
    }

    private void load() {
        if (!file.isFile()) return;
        try {
            byte[] data = new byte[(int) file.length()];
            try (FileInputStream in = new FileInputStream(file)) {
                int offset = 0;
                while (offset < data.length) {
                    int read = in.read(data, offset, data.length - offset);
                    if (read < 0) break;
                    offset += read;
                }
            }
            JSONObject root = new JSONObject(new String(data, StandardCharsets.UTF_8));
            lastLineKey = root.optString("lastLineKey", "");
            JSONArray entries = root.optJSONArray("entries");
            if (entries != null) {
                synchronized (this) {
                    for (int i = 0; i < entries.length(); i++) {
                        JSONObject entry = entries.getJSONObject(i);
                        texts.put(entry.getString("key"), entry.optString("text", ""));
                    }
                }
            }
        } catch (Throwable t) {
            CopyModule.error("load copy store failed", t);
        }
    }

    private void write(Snapshot snapshot) {
        try {
            File parent = file.getParentFile();
            if (parent != null) parent.mkdirs();
            JSONObject root = new JSONObject();
            root.put("version", 1);
            root.put("lastLineKey", snapshot.lastLineKey);
            JSONArray entries = new JSONArray();
            for (Map.Entry<String, String> item : snapshot.texts.entrySet()) {
                JSONObject entry = new JSONObject();
                entry.put("key", item.getKey());
                entry.put("text", item.getValue());
                entries.put(entry);
            }
            root.put("entries", entries);
            File tmp = new File(file.getPath() + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                out.write(root.toString().getBytes(StandardCharsets.UTF_8));
                out.getFD().sync();
            }
            if (!tmp.renameTo(file)) {
                try (FileOutputStream out = new FileOutputStream(file)) {
                    out.write(root.toString().getBytes(StandardCharsets.UTF_8));
                }
                tmp.delete();
            }
        } catch (Throwable t) {
            CopyModule.error("save copy store failed", t);
        }
    }

    static String lineKey(int chapterIndex, int chapterPosition, String source) {
        return chapterIndex + ":" + chapterPosition + ":" + Integer.toHexString(source.hashCode());
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder();
            for (byte b : bytes) out.append(String.format("%02x", b));
            return out.toString();
        } catch (Throwable t) {
            return Integer.toHexString(value.hashCode());
        }
    }

    private static final class Snapshot {
        final Map<String, String> texts;
        final String lastLineKey;
        Snapshot(Map<String, String> texts, String lastLineKey) {
            this.texts = texts;
            this.lastLineKey = lastLineKey;
        }
    }
}
