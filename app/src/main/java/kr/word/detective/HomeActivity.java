package kr.word.detective;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import kr.word.detective.core.Data;
import kr.word.detective.core.Deck;
import kr.word.detective.core.Quiz;

/** 첫 화면: 탐정 사무소. 모은 단서와 메뉴(단어장 수사, 따로 공부하기, 괴도와 대결)를 보여 준다. */
public class HomeActivity extends Activity {
    private boolean asked;
    private boolean introUp;     // 인트로 만화를 막 띄웠다 (그 뒤에 가려진 동안에는 이름을 묻지 않는다)

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b == null) {
            if (Store.get(this).intro) {
                introUp = true;
                startActivity(new Intent(this, IntroActivity.class));
            }
        }
        // 새 버전이 있는지 조용히 확인 (결과는 다음에 화면을 그릴 때 보인다)
        new Thread(() -> {
            if (Updater.check(getApplicationContext()) != null) runOnUiThread(this::render);
        }).start();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
        Data d = Store.get(this);
        if (introUp) { introUp = false; return; }
        if (!d.named && !asked) { asked = true; askName(); }
    }

    private void render() {
        final Data d = Store.get(this);
        long today = Store.today();
        LinearLayout page = Ui.page(this);
        setTitle("단어 탐정 사무소");

        // 지난번에 앱이 갑자기 멈췄다면 그 까닭을 보여 준다 (화면을 찍어 보내면 고칠 수 있다)
        final String crash = App.lastCrash(this);
        if (!crash.isEmpty()) {
            LinearLayout cc = Ui.card(page);
            cc.addView(Ui.heading(this, "지난번에 앱이 갑자기 멈췄어요"));
            cc.addView(Ui.note(this, "아래 내용을 화면째 찍어 보내 주시면 고칠 수 있습니다."));
            TextView ct = Ui.text(this, crash.length() > 900 ? crash.substring(0, 900) : crash, 10, false, Ui.SUB);
            cc.addView(ct);
            Ui.button(cc, "확인했어요 (지우기)", Ui.BTN_PLAIN, () -> { App.clearCrash(this); render(); });
        }

        final int clues = d.clues();
        int ready = 0;
        for (Deck k : d.decks) if (k.ready() > 0) ready++;

        // 탐정 카드: 모은 단서
        LinearLayout card = Ui.card(page);
        LinearLayout row = Ui.line(this);
        row.addView(Ui.image(this, d.bossWon ? R.drawable.face_naeun_happy : R.drawable.face_naeun, 112));
        LinearLayout info = Ui.column(this);
        info.addView(Ui.text(this, d.heroName(), 20, true, Ui.INK));
        info.addView(Ui.text(this, d.bossWon ? "쪼꼬를 되찾았어요!" : "쪼꼬를 찾는 중", 14, true, d.bossWon ? Ui.GOOD : Ui.ACCENT));
        info.addView(Ui.text(this, "괴도의 위치 단서 " + clues + " / " + Data.CLUES, 15, true, 0xFFB57F00));
        LinearLayout.LayoutParams ip = Ui.fill();
        ip.leftMargin = Ui.dp(this, 10);
        row.addView(info, ip);
        card.addView(row);
        Ui.bar(card, 100 * Math.min(clues, Data.CLUES) / Data.CLUES, Ui.GOLD);
        card.addView(Ui.note(this, "단어장 한 판에서 " + Quiz.PASS + "% 이상 맞히면 괴도의 위치 단서 1개 (단어장마다 한 번)"));
        card.addView(Ui.note(this, "연속 출석 " + d.liveStreak(today) + "일  ·  단어장 " + d.decks.size() + "개"));

        // 지금 이야기가 어디까지 왔는지
        if (d.bossWon) {
            Ui.say(page, R.drawable.fig_jjokko_front, "쪼꼬", "멍멍! 찾아 줘서 고마워요. 이제 단어 공부도 같이 해요!", Ui.ACCENT);
        } else if (d.bossOpen()) {
            Ui.say(page, R.drawable.face_naeun, d.heroName(), "괴도의 위치 단서 " + Data.CLUES + "개를 모두 모았어. 단서를 참고로 괴도의 위치를 찾을 수 있어!", Ui.ACCENT);
        } else if (ready == 0) {
            Ui.say(page, R.drawable.face_dad_tease, "괴도아빠", "쪼꼬를 찾고 싶으냐? 먼저 단어장을 가져오너라. 우리가 문제를 내 주마!", Ui.DANGER);
        } else {
            Ui.say(page, R.drawable.face_dad_tease, "괴도아빠", "우리 위치 단서 " + Data.CLUES + "개를 모으면 우리를 찾을 수 있을 거다. 앞으로 " + (Data.CLUES - clues) + "개 남았다, 하하하!", Ui.DANGER);
        }

        Ui.button(page, "단어장 수사하기 (단어장 " + d.decks.size() + "개)", Ui.BTN_PRIMARY, () -> open(DecksActivity.class));
        final int miss = d.missCount();
        Ui.button(page, miss > 0 ? "틀린 문제 따로 공부하기 (" + miss + "문제)" : "틀린 문제 따로 공부하기 (지금은 없어요)", miss > 0 ? Ui.BTN_GOOD : Ui.BTN_PLAIN, () -> {
            if (miss == 0) { Toast.makeText(this, "틀린 문제가 없어요. 문제를 풀다가 틀리면 여기에 모여요.", Toast.LENGTH_SHORT).show(); return; }
            startActivity(new Intent(this, StudyActivity.class).putExtra("review", true));
        });
        if (d.bossOpen()) {
            Ui.button(page, d.bossWon ? "괴도와 다시 대결하기" : "괴도를 만나러 가기 (마지막 대결)", Ui.BTN_DANGER,
                    () -> startActivity(new Intent(this, IntroActivity.class).putExtra("mode", "found")));
        } else {
            Ui.button(page, "🔒 괴도와 대결 (단서 " + Data.CLUES + "개 필요)", Ui.BTN_PLAIN,
                    () -> Toast.makeText(this, "괴도의 위치 단서 " + Data.CLUES + "개를 모으면 열려요. 아직 " + (Data.CLUES - clues) + "개 모자라요.", Toast.LENGTH_SHORT).show());
        }
        Ui.button(page, "수사 기록 (부모님용)", Ui.BTN_PLAIN, () -> open(RecordActivity.class));
        Ui.button(page, Updater.hasUpdate(this) ? "설정  ·  새 버전이 있어요" : "설정", Ui.BTN_PLAIN, () -> open(SettingsActivity.class));

        TextView ver = Ui.note(this, "버전 " + Updater.currentName(this));
        ver.setGravity(Gravity.CENTER);
        page.addView(ver, Ui.below(this, 14));
    }

    private void open(Class<?> c) { startActivity(new Intent(this, c)); }

    /** 이름에서 뒤에 붙은 '탐정'을 떼어 낸다 ("나은 탐정" → "나은") */
    static String cleanName(String s) {
        String n = s.trim();
        if (n.endsWith("탐정")) n = n.substring(0, n.length() - 2).trim();
        return n;
    }

    /** 처음 켰을 때 탐정 이름을 정한다. 기본값(나은)이 들어 있어 그대로 두어도 된다. */
    private void askName() {
        final Data d = Store.get(this);
        final EditText e = Ui.input(this, Data.DEFAULT_HERO, false);
        e.setText(d.hero.isEmpty() ? Data.DEFAULT_HERO : d.hero);
        e.setSelection(e.getText().length());
        LinearLayout box = Ui.column(this);
        int p = Ui.dp(this, 20);
        box.setPadding(p, Ui.dp(this, 8), p, 0);
        box.addView(Ui.note(this, "쪼꼬를 찾을 탐정의 이름이에요. 그대로 두면 '" + Data.DEFAULT_HERO + " 탐정'이 됩니다. 나중에 설정에서 바꿀 수 있어요."));
        LinearLayout r = Ui.line(this);
        r.addView(e, Ui.fill());
        r.addView(Ui.text(this, "탐정", 17, true, Ui.INK), Ui.after(this, 8));
        box.addView(r);
        new AlertDialog.Builder(this)
                .setTitle("탐정 이름")
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("정했어요", (dlg, w) -> {
                    String name = cleanName(e.getText().toString());
                    d.hero = name.equals(Data.DEFAULT_HERO) ? "" : name;
                    d.named = true;
                    Store.save(this);
                    render();
                })
                .show();
    }
}
