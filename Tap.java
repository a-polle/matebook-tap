package org.matebook.tap;

import android.app.Activity;
import android.content.*;
import android.graphics.Typeface;
import android.net.Uri;
import android.nfc.*;
import android.nfc.tech.Ndef;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;

public final class Tap extends Activity implements NfcAdapter.ReaderCallback {
    private static final String TARGET = "org.localsend.localsend_app";
    private NfcAdapter adapter;
    private TextView status;
    private boolean sent;

    private int dp(int n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }

    private TextView label(LinearLayout box, String title, int size, boolean bold) {
        TextView view = new TextView(this);
        view.setText(title);
        view.setTextSize(size);
        view.setTextColor(bold ? 0xff074d4b : 0xff345153);
        if (bold) view.setTypeface(Typeface.DEFAULT_BOLD);
        view.setPadding(0,0,0,dp(18));
        box.addView(view);
        return view;
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        adapter = NfcAdapter.getDefaultAdapter(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(30),dp(54),dp(30),dp(54));
        box.setBackgroundColor(0xfff3f9f6);
        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_tap);
        box.addView(icon,dp(68),dp(68));
        icon.setPadding(0,0,0,dp(12));
        label(box,"MateBook Tap",32,true);
        label(box,"Hold the back of your unlocked phone against the MateBook touchpad. Move it slowly until the phone vibrates.",18,false);
        status = label(box,"Ready to read the NFC tag",16,true);
        label(box,"Choose the receiving device in LocalSend to send a file. To receive, leave LocalSend open. Nothing is sent by tapping.",16,false);
        Button open = new Button(this);
        open.setAllCaps(false);
        open.setText("Open LocalSend");
        open.setOnClickListener(v -> openLocalSend());
        box.addView(open,-1,dp(56));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(box);
        setContentView(scroll);
        if (NfcAdapter.ACTION_NDEF_DISCOVERED.equals(getIntent().getAction())) {
            Tag tag = getIntent().getParcelableExtra(NfcAdapter.EXTRA_TAG);
            if (tag != null) onTagDiscovered(tag);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (adapter == null || !adapter.isEnabled()) {
            status.setText("NFC is off. You can still open LocalSend.");
        } else {
            adapter.enableReaderMode(this,this,NfcAdapter.FLAG_READER_NFC_A |
                NfcAdapter.FLAG_READER_NFC_B | NfcAdapter.FLAG_READER_NFC_F |
                NfcAdapter.FLAG_READER_NFC_V,null);
        }
    }

    @Override protected void onPause() {
        if (adapter != null) adapter.disableReaderMode(this);
        super.onPause();
    }

    @Override public void onTagDiscovered(Tag tag) {
        Ndef ndef = Ndef.get(tag);
        NdefMessage message = ndef == null ? null : ndef.getCachedNdefMessage();
        if (message != null) {
            for (NdefRecord record : message.getRecords()) {
                Uri link = record.toUri();
                if (TagMatch.accepts(record.toMimeType(), link == null ? null : link.getScheme(),
                        link == null ? null : link.getHost(), link == null ? null : link.getPath())) {
                    runOnUiThread(this::openLocalSend);
                    return;
                }
            }
        }
        runOnUiThread(() -> status.setText(message == null ?
            "Tag detected without readable NFC records." : "Tag detected without a Huawei Share record."));
    }

    private void openLocalSend() {
        if (sent || isFinishing()) return;
        Intent out = getPackageManager().getLaunchIntentForPackage(TARGET);
        if (out == null) {
            status.setText("LocalSend is unavailable.");
            return;
        }
        try {
            forwardSelection(out);
        } catch (ActivityNotFoundException | SecurityException | BadParcelableException |
                 IllegalArgumentException | ClassCastException e) {
            status.setText("Unable to open this selection. Share directly to LocalSend.");
        }
    }

    private void forwardSelection(Intent out) {
        Intent in = getIntent();
        String action = in.getAction();
        if (Intent.ACTION_SEND.equals(action) || Intent.ACTION_SEND_MULTIPLE.equals(action)) {
            out = new Intent(action).setType(in.getType()).setPackage(TARGET);
            ArrayList<Uri> files = new ArrayList<>();
            if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
                ArrayList<Uri> streams = in.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if (streams != null) files.addAll(streams);
            } else {
                Uri stream = in.getParcelableExtra(Intent.EXTRA_STREAM);
                if (stream != null) files.add(stream);
            }
            ClipData clip = null;
            for (Uri uri : files) {
                if (uri == null || !"content".equals(uri.getScheme()) ||
                    checkUriPermission(uri,android.os.Process.myPid(),android.os.Process.myUid(),Intent.FLAG_GRANT_READ_URI_PERMISSION) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    status.setText("Cannot read this selection. Share directly to LocalSend.");
                    return;
                }
                if (clip == null) clip = ClipData.newRawUri("Selection",uri);
                else clip.addItem(new ClipData.Item(uri));
            }
            if (clip != null) {
                out.setClipData(clip);
                out.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                if (Intent.ACTION_SEND_MULTIPLE.equals(action)) out.putParcelableArrayListExtra(Intent.EXTRA_STREAM,files);
                else out.putExtra(Intent.EXTRA_STREAM,files.get(0));
            }
            CharSequence text = in.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if (text != null) out.putExtra(Intent.EXTRA_TEXT,text.toString());
            if (clip == null && text == null) {
                status.setText("Share this selection directly to LocalSend.");
                return;
            }
        }
        startActivity(out);
        sent = true;
        finish();
    }
}
