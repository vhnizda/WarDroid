package com.vaclav.wargusport;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.StatFs;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

// The app's entry point. It makes sure the game data is in place, then
// starts the game.
//
// The normal APK carries only free files: Wargus's scripts, maps and
// campaigns (assets/wargus.zip) and Wargus's extractor (libwartool.so). On
// the first launch the player picks the folder with their own Warcraft II
// files; this copies them in, runs the extractor and keeps the result. After
// an update it refreshes Wargus's files and keeps the extracted data.
//
// The offline build instead carries the whole data folder as assets/data.zip
// and unpacks that.
public class SetupActivity extends Activity {

    private static final String DATA_ZIP = "data.zip";
    private static final String DATA_SIZE = "data.size";
    private static final String WARGUS_ZIP = "wargus.zip";
    private static final String STAMP = ".wardroid-unpacked";
    private static final String WARGUS_STAMP = ".wardroid-wargus";
    // wartool writes this file when it has finished.
    private static final String EXTRACTED = "extracted";
    private static final long SPARE_BYTES = 50L * 1024 * 1024;
    // Room for the extracted game data (about 315 MB) and the extractor's
    // temporary files, beyond the copied CD files.
    private static final long EXTRACT_BYTES = 450L * 1024 * 1024;
    private static final int PICK_FOLDER = 1;
    // Blizzard sells the Battle.net Edition, which WarDroid is tested with.
    private static final String STORE_URL =
        "https://us.shop.battle.net/en-us/product/warcraft-2-battle-net-edition";
    // Lines wartool prints for a Battle.net CD, for the progress bar.
    private static final int WARTOOL_LINES = 760;
    // Folders on the CD the extractor never reads.
    private static final Set<String> SKIP_FOLDERS = new HashSet<>(Arrays.asList(
        "directx6", "isp", "manual", "updates", "__macosx"));

    private TextView message;
    private ProgressBar progress;
    private Button pickButton;
    private LinearLayout buttonRow;
    private boolean busy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        File data = dataDir();
        String stamp = installStamp();

        long total = bundledDataSize();
        if (total >= 0) {
            unpackOfflineData(data, total, stamp);
        } else if (new File(data, EXTRACTED).exists()) {
            if (stamp.equals(readStamp(new File(data, WARGUS_STAMP)))) {
                startGame();
            } else {
                refreshWargusFiles(data, stamp);
            }
        } else {
            showWelcomeScreen();
        }
    }

    @Override
    public void onBackPressed() {
        // Leaving mid-setup is harmless, it restarts next time, but stay put
        // while working.
        if (!busy) {
            super.onBackPressed();
        }
    }

    private File dataDir() {
        return new File(getExternalFilesDir(null), "data.Wargus");
    }

    private void startGame() {
        startActivity(new Intent(this, GameActivity.class));
        finish();
    }

    // ---- Offline build: the whole data folder is inside the APK ----

    private void unpackOfflineData(File data, long total, String stamp) {
        if (stamp.equals(readStamp(new File(data, STAMP)))) {
            startGame();
            return;
        }
        showProgressScreen("Setting up the game data. This happens only once and takes about a minute.");
        long free = freeBytes();
        if (free < total + SPARE_BYTES) {
            showError(notEnoughSpace(total + SPARE_BYTES, free));
            return;
        }
        work(() -> {
            File tmp = freshFolder("data.Wargus.unpacking");
            unzip(DATA_ZIP, tmp, total, 0, 100, "Setting up the game data");
            writeStamp(new File(tmp, STAMP), stamp);
            moveIntoPlace(tmp, data);
        });
    }

    // The unpacked size the build recorded next to data.zip, or -1 if this
    // APK carries no data.
    private long bundledDataSize() {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(getAssets().open(DATA_SIZE)))) {
            return Long.parseLong(r.readLine().trim());
        } catch (IOException | NumberFormatException | NullPointerException e) {
            return -1;
        }
    }

    // ---- Normal build: Wargus's files plus the player's own CD ----

    // After an update: lay the new Wargus files over the old ones. Wargus's
    // files and the extracted ones never share a name.
    private void refreshWargusFiles(File data, String stamp) {
        showProgressScreen("Updating the game files.");
        work(() -> {
            // The instruments now come with the app (FreePats); drop any
            // older set before laying the new one in.
            deleteTree(new File(data, "timidity"));
            unzip(WARGUS_ZIP, data, -1, 0, 100, "Updating the game files");
            placeContribFiles(data);
            useMidiMusic(data);
            writeStamp(new File(data, WARGUS_STAMP), stamp);
        });
    }

    // Older WarDroid setups played music rendered to Ogg files on a PC. Go
    // back to Wargus's way: the game's own MIDI files, played on the phone.
    private static void useMidiMusic(File data) throws IOException {
        File[] music = new File(data, "music").listFiles();
        if (music != null) {
            for (File f : music) {
                if (f.getName().toLowerCase(Locale.ROOT).endsWith(".ogg")) {
                    f.delete();
                }
            }
        }
        File config = new File(data, "scripts/wc2-config.lua");
        if (!config.exists()) {
            return;
        }
        StringBuilder text = new StringBuilder();
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new FileInputStream(config), "UTF-8"))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().startsWith("wargus.music_extension")) {
                    line = "wargus.music_extension = \".mid\"";
                }
                text.append(line).append('\n');
            }
        }
        config.delete();
        try (OutputStream os = new FileOutputStream(config)) {
            os.write(text.toString().getBytes("UTF-8"));
        }
    }

    private void showWelcomeScreen() {
        LinearLayout layout = baseLayout();

        message = text("WarDroid needs the game files from your own copy of Warcraft II: "
            + "the Battle.net Edition from Blizzard's shop or on CD, the original DOS CD, "
            + "or the GOG version.\n\n"
            + "1. Copy everything from the CD, or your whole Warcraft II folder from a PC, "
            + "into a new folder on this phone (for example Download/Warcraft II).\n"
            + "2. Tap the button below and choose that folder.\n\n"
            + "WarDroid then builds its game data from those files. This happens only once, "
            + "takes a few minutes and needs about 1.1 GB of free space besides the copied files. "
            + "Afterwards you can delete the copied folder.", 17);
        // Left-aligned, with room on both sides so it never touches the edge.
        message.setGravity(Gravity.START);
        message.setPadding(dp(24), dp(12), dp(24), dp(12));
        layout.addView(message);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setVisibility(View.GONE);
        layout.addView(progress, new LinearLayout.LayoutParams(dp(420), dp(24)));

        pickButton = new Button(this);
        pickButton.setText("Choose Warcraft II folder");
        pickButton.setAllCaps(false);
        pickButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        pickButton.setTextColor(Color.rgb(255, 214, 0));
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(Color.rgb(60, 40, 16));
        frame.setStroke(dp(2), Color.rgb(230, 180, 40));
        frame.setCornerRadius(dp(6));
        pickButton.setBackground(frame);
        pickButton.setPadding(dp(32), dp(12), dp(32), dp(12));
        pickButton.setOnClickListener(v -> pickFolder());

        // For players without the game: Blizzard's own store page. Plainer
        // than the gold-framed main button.
        Button buyButton = new Button(this);
        buyButton.setText("Buy Warcraft II");
        buyButton.setAllCaps(false);
        buyButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        buyButton.setTextColor(Color.WHITE);
        GradientDrawable plain = new GradientDrawable();
        plain.setColor(Color.rgb(48, 34, 18));
        plain.setStroke(dp(1), Color.rgb(140, 120, 90));
        plain.setCornerRadius(dp(6));
        buyButton.setBackground(plain);
        buyButton.setPadding(dp(32), dp(12), dp(32), dp(12));
        buyButton.setOnClickListener(v -> openStore());

        buttonRow = new LinearLayout(this);
        buttonRow.setOrientation(LinearLayout.HORIZONTAL);
        buttonRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gap.setMarginStart(dp(24));
        buttonRow.addView(pickButton);
        buttonRow.addView(buyButton, gap);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        layout.addView(buttonRow, lp);

        setScrollingContent(layout);
    }

    private void openStore() {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(STORE_URL)));
        } catch (Exception e) {
            message.setText("This phone has no web browser to open the store. "
                + "Warcraft II: Battle.net Edition is sold at " + STORE_URL);
        }
    }

    private void pickFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        try {
            startActivityForResult(intent, PICK_FOLDER);
        } catch (Exception e) {
            message.setText("This phone has no folder picker, so WarDroid can't read the Warcraft II files.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent result) {
        super.onActivityResult(requestCode, resultCode, result);
        if (requestCode != PICK_FOLDER || resultCode != RESULT_OK || result == null || result.getData() == null) {
            return;
        }
        Uri tree = result.getData();
        buttonRow.setVisibility(View.GONE);
        progress.setVisibility(View.VISIBLE);
        progress.setProgress(0);
        message.setText("Looking at the folder...");
        work(() -> extractFromCd(tree));
    }

    // One file to copy from the chosen folder.
    private static final class CdFile {
        final Uri uri;
        final String path;
        final long size;

        CdFile(Uri uri, String path, long size) {
            this.uri = uri;
            this.path = path;
            this.size = size;
        }
    }

    private void extractFromCd(Uri tree) throws IOException {
        List<CdFile> files = listFolder(tree);
        if (!looksLikeWarcraft2(files)) {
            throw new UserError("This folder doesn't look like Warcraft II. Choose the folder that has "
                + "INSTALL.MPQ or install.exe in it (Battle.net Edition or GOG), or the DATA folder of the DOS CD.");
        }
        long cdBytes = 0;
        for (CdFile f : files) {
            cdBytes += f.size;
        }
        // The player's files are copied in first; the extractor reads them
        // where they are, without a second copy (see copyArchive in wartool).
        long needed = cdBytes + EXTRACT_BYTES + SPARE_BYTES;
        long free = freeBytes();
        if (free < needed) {
            throw new UserError(notEnoughSpace(needed, free));
        }

        File cd = freshFolder("cd-import");
        File tmp = freshFolder("data.Wargus.unpacking");
        try {
            copyCdFiles(files, cd, cdBytes);
            unzip(WARGUS_ZIP, tmp, -1, 30, 33, "Building the game data");
            runExtractor(cd, tmp);
        } finally {
            deleteTree(cd);
        }
        if (!new File(tmp, EXTRACTED).exists()) {
            throw new IOException("the extractor stopped early");
        }
        // The extractor keeps a copy of the CD's archive; the game doesn't
        // need it.
        for (String name : new String[] {"install.exe", "INSTALL.EXE", "Install.exe",
                                         "install.mpq", "INSTALL.MPQ", "Install.mpq"}) {
            new File(tmp, name).delete();
        }
        placeContribFiles(tmp);
        writeStamp(new File(tmp, WARGUS_STAMP), installStamp());
        moveIntoPlace(tmp, dataDir());
    }

    private List<CdFile> listFolder(Uri tree) {
        ContentResolver resolver = getContentResolver();
        List<CdFile> files = new ArrayList<>();
        ArrayDeque<String[]> folders = new ArrayDeque<>();
        folders.add(new String[] {DocumentsContract.getTreeDocumentId(tree), ""});
        String[] columns = {Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME,
                            Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE};
        while (!folders.isEmpty()) {
            String[] folder = folders.poll();
            Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, folder[0]);
            try (Cursor c = resolver.query(children, columns, null, null, null)) {
                if (c == null) {
                    continue;
                }
                while (c.moveToNext()) {
                    String id = c.getString(0);
                    String name = c.getString(1);
                    String path = folder[1] + name;
                    if (Document.MIME_TYPE_DIR.equals(c.getString(2))) {
                        if (!SKIP_FOLDERS.contains(name.toLowerCase(Locale.ROOT))) {
                            folders.add(new String[] {id, path + "/"});
                        }
                    } else {
                        files.add(new CdFile(DocumentsContract.buildDocumentUriUsingTree(tree, id),
                                             path, c.isNull(3) ? 0 : c.getLong(3)));
                    }
                }
            }
        }
        return files;
    }

    // The files the extractor looks for: the Battle.net CD's or GOG's
    // install.exe, the DOS CD's rezdat.war, or the Mac CD's War Resources.
    private static boolean looksLikeWarcraft2(List<CdFile> files) {
        for (CdFile f : files) {
            String p = f.path.toLowerCase(Locale.ROOT);
            if (p.equals("install.exe") || p.equals("install.mpq") || p.equals("rezdat.war")
                || p.equals("data/rezdat.war") || p.equals("war resources")) {
                return true;
            }
        }
        return false;
    }

    private void copyCdFiles(List<CdFile> files, File cd, long cdBytes) throws IOException {
        ContentResolver resolver = getContentResolver();
        byte[] buffer = new byte[256 * 1024];
        long done = 0;
        int lastPercent = -1;
        for (CdFile f : files) {
            File out = new File(cd, f.path);
            out.getParentFile().mkdirs();
            try (InputStream in = resolver.openInputStream(f.uri);
                 OutputStream os = new FileOutputStream(out)) {
                if (in == null) {
                    throw new IOException("cannot read " + f.path);
                }
                int n;
                while ((n = in.read(buffer)) > 0) {
                    os.write(buffer, 0, n);
                    done += n;
                    int percent = (int) (done * 30 / Math.max(1, cdBytes));
                    if (percent != lastPercent) {
                        lastPercent = percent;
                        report(percent, "Copying the Warcraft II files");
                    }
                }
            }
        }
    }

    // Runs Wargus's extractor, wartool, and keeps its output in
    // extract-log.txt next to the game data for troubleshooting.
    private void runExtractor(File cd, File out) throws IOException {
        File tool = new File(getApplicationInfo().nativeLibraryDir, "libwartool.so");
        ProcessBuilder pb = new ProcessBuilder(tool.getPath(), cd.getPath(), out.getPath());
        pb.directory(getExternalFilesDir(null));
        pb.redirectErrorStream(true);
        Process p = pb.start();
        // On an error wartool may wait for a key press; give it none.
        p.getOutputStream().close();
        File log = new File(getExternalFilesDir(null), "extract-log.txt");
        ArrayDeque<String> lastLines = new ArrayDeque<>();
        int lines = 0;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
             OutputStream os = new FileOutputStream(log)) {
            String line;
            while ((line = r.readLine()) != null) {
                os.write((line + "\n").getBytes("UTF-8"));
                lastLines.add(line);
                if (lastLines.size() > 4) {
                    lastLines.poll();
                }
                lines++;
                report(33 + Math.min(66, lines * 66 / WARTOOL_LINES), "Building the game data");
            }
        }
        int code;
        try {
            code = p.waitFor();
        } catch (InterruptedException e) {
            p.destroy();
            throw new IOException("interrupted");
        }
        if (code != 0) {
            throw new UserError("The extractor couldn't read these files (code " + code + "). "
                + "Check that you copied the whole CD.\n\n" + String.join("\n", lastLines));
        }
    }

    // Two of Wargus's own pictures that its installer puts in place after
    // extracting.
    private static void placeContribFiles(File data) throws IOException {
        copyFile(new File(data, "graphics/ui/red_cross.png"), new File(data, "graphics/missiles/red_cross.png"));
        copyFile(new File(data, "graphics/ui/cross.png"), new File(data, "graphics/ui/cursors/cross.png"));
    }

    // ---- Shared helpers ----

    // Something the player can fix; shown without "failed:" in front.
    private static final class UserError extends IOException {
        UserError(String text) {
            super(text);
        }
    }

    private interface Job {
        void run() throws IOException;
    }

    // Runs a setup job off the screen thread, then starts the game, or shows
    // what went wrong.
    private void work(Job job) {
        busy = true;
        new Thread(() -> {
            try {
                job.run();
                runOnUiThread(this::startGame);
            } catch (UserError e) {
                runOnUiThread(() -> failed(e.getMessage()));
            } catch (IOException | RuntimeException e) {
                runOnUiThread(() -> failed("Setting up the game data failed: " + e.getMessage()
                    + "\n\nOpen WarDroid again to retry."));
            }
        }).start();
    }

    private void failed(String text) {
        busy = false;
        showError(text);
        if (buttonRow != null) {
            pickButton.setText("Choose another folder");
            buttonRow.setVisibility(View.VISIBLE);
        }
    }

    private File freshFolder(String name) throws IOException {
        File f = new File(getExternalFilesDir(null), name);
        deleteTree(f);
        if (!f.mkdirs()) {
            throw new IOException("cannot create " + f);
        }
        return f;
    }

    // Swaps a finished folder in, so an interrupted setup never leaves half
    // the data in place.
    private static void moveIntoPlace(File tmp, File data) throws IOException {
        deleteTree(data);
        if (!tmp.renameTo(data)) {
            throw new IOException("cannot move the data into place");
        }
    }

    // Unpacks an asset zip into a folder, moving the progress bar from
    // `from` to `to`. With total < 0 the zip's own sizes are used.
    private void unzip(String asset, File into, long total, int from, int to, String label) throws IOException {
        if (total < 0) {
            total = 0;
            try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(getAssets().open(asset)))) {
                ZipEntry entry;
                while ((entry = zip.getNextEntry()) != null) {
                    total += Math.max(0, entry.getSize());
                }
            }
        }
        String root = into.getCanonicalPath() + File.separator;
        byte[] buffer = new byte[256 * 1024];
        long done = 0;
        int lastPercent = -1;
        try (ZipInputStream zip = new ZipInputStream(new BufferedInputStream(getAssets().open(asset), 256 * 1024))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                File out = new File(into, entry.getName());
                if (!out.getCanonicalPath().startsWith(root)) {
                    throw new IOException("bad entry " + entry.getName());
                }
                if (entry.isDirectory()) {
                    out.mkdirs();
                    continue;
                }
                out.getParentFile().mkdirs();
                // A file pushed with adb belongs to the shell user and is
                // read-only for the app, but the app may delete it.
                out.delete();
                try (OutputStream os = new FileOutputStream(out)) {
                    int n;
                    while ((n = zip.read(buffer)) > 0) {
                        os.write(buffer, 0, n);
                        done += n;
                        int percent = from + (int) Math.min(to - from, done * (to - from) / Math.max(1, total));
                        if (percent != lastPercent) {
                            lastPercent = percent;
                            report(percent, label);
                        }
                    }
                }
            }
        }
    }

    private static void copyFile(File from, File to) throws IOException {
        if (!from.exists()) {
            return;
        }
        to.getParentFile().mkdirs();
        to.delete();
        try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
            byte[] buffer = new byte[64 * 1024];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
        }
    }

    // Changes with every install or update.
    private String installStamp() {
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            return info.versionName + "/" + info.lastUpdateTime;
        } catch (Exception e) {
            return "unknown";
        }
    }

    private static String readStamp(File f) {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f)))) {
            return r.readLine();
        } catch (IOException e) {
            return null;
        }
    }

    private static void writeStamp(File f, String stamp) throws IOException {
        try (OutputStream os = new FileOutputStream(f)) {
            os.write((stamp + "\n").getBytes("UTF-8"));
        }
    }

    private static void deleteTree(File f) {
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) {
                deleteTree(c);
            }
        }
        f.delete();
    }

    private long freeBytes() {
        return new StatFs(getExternalFilesDir(null).getPath()).getAvailableBytes();
    }

    private static String notEnoughSpace(long needed, long free) {
        return "Not enough free space. WarDroid needs " + megabytes(needed)
            + " MB free, and this phone has " + megabytes(free)
            + " MB. Free up some space, then try again.";
    }

    private static long megabytes(long bytes) {
        return (bytes + 1024 * 1024 - 1) / (1024 * 1024);
    }

    // ---- Screens ----

    private LinearLayout baseLayout() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        int pad = dp(32);
        layout.setPadding(pad, dp(16), pad, dp(16));

        TextView title = new TextView(this);
        title.setText("WarDroid");
        title.setTextColor(Color.rgb(255, 214, 0));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 32);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);
        return layout;
    }

    private TextView text(String s, int sp) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setGravity(Gravity.CENTER);
        t.setMaxWidth(dp(640));
        t.setPadding(0, dp(12), 0, dp(12));
        return t;
    }

    private void setScrollingContent(LinearLayout layout) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(24, 16, 8));
        scroll.addView(layout, new ScrollView.LayoutParams(
            ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
    }

    private void showProgressScreen(String text) {
        LinearLayout layout = baseLayout();
        message = text(text, 18);
        layout.addView(message);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        layout.addView(progress, new LinearLayout.LayoutParams(dp(420), dp(24)));
        setScrollingContent(layout);
    }

    private void report(int percent, String label) {
        runOnUiThread(() -> {
            progress.setProgress(percent);
            message.setText(label + ": " + percent + "%\nThis happens only once.");
        });
    }

    private void showError(String text) {
        progress.setVisibility(View.GONE);
        message.setText(text);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
