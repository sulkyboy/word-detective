package kr.word.detective;

import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import kr.word.detective.core.Data;
import kr.word.detective.core.Deck;
import kr.word.detective.core.Lines;
import kr.word.detective.core.Word;

/**
 * 단어 확인·고치기. 두 가지로 쓰인다.
 *  - 사진에서 읽었거나 붙여넣은 단어(Store.pending)를 확인해서 새 단어장으로 저장
 *  - 이미 있는 단어장(deck)의 단어를 고치거나 더하기
 * 어느 쪽이든 [사진으로 더하기]로 다음 쪽을 찍어, 읽은 단어를 아래에 이어 붙일 수 있다 (여러 쪽짜리 단어장).
 */
public class EditActivity extends SubActivity {
    private Deck deck;                       // 고치는 단어장 (새로 만들 때는 null)
    private EditText name;
    private LinearLayout rows;
    private static final int REQ_CAMERA = 21, REQ_GALLERY = 22;
    private Uri photo;                       // 카메라가 사진을 써넣을 자리
    private boolean reading;                 // 사진에서 단어를 읽는 중
    private LinearLayout page;
    private final List<EditText[]> fields = new ArrayList<EditText[]>();
    private final List<Word> origin = new ArrayList<Word>();   // 각 줄의 원래 단어 (공부 기록을 잇기 위해). 새 줄은 null

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Data d = Store.get(this);
        deck = d.deck(getIntent().getLongExtra("deck", 0));
        List<Word> src = deck != null ? deck.words : Store.pending;

        page = Ui.page(this);
        LinearLayout top = Ui.card(page);
        if (deck == null) {
            top.addView(Ui.heading(this, "읽어 온 단어 " + src.size() + "개"));
            top.addView(Ui.note(this, "잘못 읽은 글자는 눌러서 고치고, 필요 없는 줄은 ✕ 로 지워 주세요. 뜻이 빈 줄은 뜻을 넣어야 문제로 나옵니다. 다음 쪽이 있으면 아래의 [사진으로 더하기]로 이어서 찍고, 다 보았으면 [저장]을 눌러 주세요."));
            Ui.button(top, "이대로 저장", Ui.BTN_PRIMARY, this::save);
        }
        top.addView(Ui.label(this, "단어장 이름"));
        name = Ui.input(this, "예: Day 1, 3단원", false);
        name.setText(deck != null ? deck.name : "단어장 " + new SimpleDateFormat("M월 d일", Locale.KOREA).format(new Date()));
        top.addView(name);

        LinearLayout list = Ui.card(page);
        list.addView(Ui.heading(this, "단어"));
        rows = Ui.column(this);
        list.addView(rows);
        if (b != null && b.getStringArrayList("en") != null) {
            // 사진을 찍으러 간 사이에 화면이 닫혔다가 다시 만들어진 경우: 적어 둔 줄들을 되살린다
            photo = b.getParcelable("photo");
            name.setText(b.getString("name", ""));
            ArrayList<String> en = b.getStringArrayList("en"), ko = b.getStringArrayList("ko"), rel = b.getStringArrayList("rel");
            ArrayList<Integer> from = b.getIntegerArrayList("from");
            for (int i = 0; i < en.size(); i++) {
                Word o = null;
                int idx = from != null && i < from.size() ? from.get(i) : -1;
                if (deck != null && idx >= 0 && idx < deck.words.size()) o = deck.words.get(idx);
                else if (rel != null && i < rel.size() && !rel.get(i).isEmpty()) { o = new Word(en.get(i), ko.get(i)); o.rel = rel.get(i); }
                addRow(o, en.get(i), ko.get(i));
            }
        } else {
            for (Word w : src) addRow(w, w.en, w.ko);
            if (src.isEmpty()) addRow(null, "", "");
        }
        Ui.button(list, "뜻이 빈 줄 모두 지우기", Ui.BTN_PLAIN, () -> {
            for (int i = fields.size() - 1; i >= 0; i--) {
                if (!fields.get(i)[1].getText().toString().trim().isEmpty()) continue;
                rows.removeViewAt(i);
                fields.remove(i);
                origin.remove(i);
            }
        });
        Ui.button(list, "＋ 단어 한 줄 더하기", Ui.BTN_PLAIN, () -> {
            EditText[] f = addRow(null, "", "");
            f[0].requestFocus();
        });
        // 여러 쪽을 이어서 찍을 때: 다음 쪽을 찍으면 읽은 단어가 이 화면 아래에 이어 붙는다
        Ui.button(list, "＋ 사진으로 더하기 (다음 쪽 찍기)", Ui.BTN_PLAIN, this::addByPhoto);
        if (b == null && getIntent().getBooleanExtra("addPhoto", false)) page.post(this::addByPhoto);      // 단어장 화면의 [사진으로 단어 더하기]로 들어온 경우

        Ui.button(page, "저장", Ui.BTN_PRIMARY, this::save);

        // 사진에서 읽은 결과가 교재와 다를 때: 읽은 원문을 복사해 보내면 같은 상황을 다시 만들어 고칠 수 있다
        if (deck == null && !Lines.lastBoxes.isEmpty()) {
            TextView raw = Ui.note(this, "인식이 교재와 다르면: 사진에서 읽은 원문 복사하기");
            raw.setGravity(android.view.Gravity.CENTER);
            raw.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
            Ui.click(raw, () -> {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText("단어 탐정 인식 원문", Lines.dump()));
                Toast.makeText(this, "복사했어요. 대화창에 붙여 넣어 보내 주세요.", Toast.LENGTH_LONG).show();
            });
            page.addView(raw);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        ArrayList<String> en = new ArrayList<String>(), ko = new ArrayList<String>(), rel = new ArrayList<String>();
        ArrayList<Integer> from = new ArrayList<Integer>();
        for (int i = 0; i < fields.size(); i++) {
            en.add(fields.get(i)[0].getText().toString());
            ko.add(fields.get(i)[1].getText().toString());
            Word o = origin.get(i);
            rel.add(o == null ? "" : o.rel);
            from.add(o == null || deck == null ? -1 : deck.words.indexOf(o));
        }
        out.putStringArrayList("en", en);
        out.putStringArrayList("ko", ko);
        out.putStringArrayList("rel", rel);
        out.putIntegerArrayList("from", from);
        out.putString("name", name.getText().toString());
        out.putParcelable("photo", photo);
    }

    // ---------- 사진으로 더하기 ----------

    private void addByPhoto() {
        if (reading || isFinishing()) return;
        new AlertDialog.Builder(this)
                .setTitle("사진으로 단어 더하기")
                .setItems(new String[] {"사진 찍기", "사진첩에서 고르기"}, (dlg, which) -> { if (which == 0) camera(); else gallery(); })
                .setNegativeButton("취소", null)
                .show();
    }

    private void camera() {
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME, "wordlist_" + System.currentTimeMillis() + ".jpg");
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/WordDetective");
            photo = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            i.putExtra(MediaStore.EXTRA_OUTPUT, photo);
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(i, REQ_CAMERA);
        } catch (Exception e) {
            dropPhoto();
            Toast.makeText(this, "카메라를 열지 못했어요. '사진첩에서 고르기'를 써 주세요.", Toast.LENGTH_LONG).show();
        }
    }

    private void gallery() {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(i, REQ_GALLERY);
        } catch (Exception e) {
            Toast.makeText(this, "사진첩을 열지 못했어요.", Toast.LENGTH_LONG).show();
        }
    }

    /** 찍다가 그만둔 경우 빈 사진 자리를 지운다 */
    private void dropPhoto() {
        try { if (photo != null) getContentResolver().delete(photo, null, null); } catch (Exception e) { /* 무시 */ }
        photo = null;
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        Uri uri = null;
        if (req == REQ_CAMERA) {
            if (result == RESULT_OK) uri = photo; else dropPhoto();
        } else if (req == REQ_GALLERY && result == RESULT_OK && data != null) {
            uri = data.getData();
        }
        if (uri == null) return;
        reading = true;
        Toast.makeText(this, "사진에서 단어를 찾고 있어요…", Toast.LENGTH_SHORT).show();
        Ocr.read(this, uri, (words, why) -> {
            reading = false;
            if (isFinishing()) return;
            if (words == null || words.isEmpty()) {
                Toast.makeText(this, words == null ? why : "사진에서 단어를 찾지 못했어요. 글자가 크게 나오도록 다시 찍어 주세요.", Toast.LENGTH_LONG).show();
                return;
            }
            append(words);
        });
    }

    /** 사진에서 읽은 단어들을 아래에 이어 붙인다. 이미 있는 단어는 넣지 않는다. */
    private void append(List<Word> words) {
        // 비어 있는 줄만 있으면(빈 단어장에서 시작한 경우) 그 줄은 치운다
        for (int i = fields.size() - 1; i >= 0; i--) {
            if (!fields.get(i)[0].getText().toString().trim().isEmpty() || !fields.get(i)[1].getText().toString().trim().isEmpty()) continue;
            rows.removeViewAt(i);
            fields.remove(i);
            origin.remove(i);
        }
        int added = 0, skipped = 0;
        EditText first = null;
        for (Word w : words) {
            boolean dup = false;
            for (EditText[] f : fields) if (f[0].getText().toString().trim().equalsIgnoreCase(w.en)) dup = true;
            if (dup) { skipped++; continue; }
            EditText[] f = addRow(w, w.en, w.ko);
            if (first == null) first = f[0];
            added++;
        }
        Toast.makeText(this, "단어 " + added + "개를 더했어요." + (skipped > 0 ? " 이미 있는 " + skipped + "개는 넣지 않았어요." : "")
                + " 확인하고 [저장]을 눌러 주세요.", Toast.LENGTH_LONG).show();
        // 새로 붙은 첫 줄이 보이게 내린다
        final EditText target = first;
        if (target != null) page.post(() -> {
            if (!(page.getParent() instanceof ScrollView)) return;
            int y = 0;
            View v = (View) target.getParent();
            while (v != null && v != page) { y += v.getTop(); v = v.getParent() instanceof View ? (View) v.getParent() : null; }
            ((ScrollView) page.getParent()).smoothScrollTo(0, Math.max(0, y - Ui.dp(this, 80)));
        });
    }

    private EditText[] addRow(Word from, String en, String ko) {
        final LinearLayout row = Ui.line(this);
        final EditText e = Ui.input(this, "영어", true);
        e.setText(en);
        final EditText k = Ui.input(this, "뜻", false);
        k.setText(ko);
        row.addView(e, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams kp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f);
        kp.leftMargin = Ui.dp(this, 6);
        row.addView(k, kp);
        final EditText[] pair = {e, k};
        row.addView(Ui.chip(this, "✕", false, () -> {
            int i = fields.indexOf(pair);
            if (i >= 0) { fields.remove(i); origin.remove(i); }
            rows.removeView(row);
        }), Ui.after(this, 6));
        rows.addView(row, Ui.below(this, 6));
        fields.add(pair);
        origin.add(from);
        return pair;
    }

    private void save() {
        Data d = Store.get(this);
        List<Word> out = new ArrayList<Word>();
        for (int i = 0; i < fields.size(); i++) {
            String en = fields.get(i)[0].getText().toString().trim();
            String ko = fields.get(i)[1].getText().toString().trim();
            if (en.isEmpty()) continue;
            Word o = origin.get(i);
            Word w = new Word(en, ko);
            if (o != null && o.en.equalsIgnoreCase(en)) {   // 같은 단어면 공부 기록과, 교재에 함께 실린 낱말(파생어)을 잇는다
                w.rel = o.rel;
                if (deck != null) { w.right = o.right; w.wrong = o.wrong; w.miss = o.miss; }
            }
            out.add(w);
        }
        if (out.isEmpty()) {
            Toast.makeText(this, "단어를 하나 이상 넣어 주세요.", Toast.LENGTH_SHORT).show();
            return;
        }
        String title = name.getText().toString().trim();
        if (title.isEmpty()) title = "이름 없는 단어장";
        boolean fresh = deck == null;
        if (fresh) {
            deck = new Deck();
            deck.id = d.nextId++;
            d.decks.add(deck);
            Store.pending = new ArrayList<Word>();
        }
        deck.name = title;
        deck.words.clear();
        deck.words.addAll(out);
        Store.save(this);
        Toast.makeText(this, "단어 " + out.size() + "개를 저장했어요.", Toast.LENGTH_SHORT).show();
        // 새로 만든 단어장은 바로 그 단어장 화면으로 (거기서 [괴도의 문제 풀기]로 문제를 푼다)
        if (fresh) startActivity(new android.content.Intent(this, DeckActivity.class).putExtra("deck", deck.id).putExtra("fresh", true));
        finish();
    }
}
