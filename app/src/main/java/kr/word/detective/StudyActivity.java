package kr.word.detective;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import kr.word.detective.core.Data;
import kr.word.detective.core.Deck;
import kr.word.detective.core.Judge;
import kr.word.detective.core.Quiz;
import kr.word.detective.core.Word;

/**
 * 문제 풀기. 세 가지로 쓰인다.
 *  - 단어장 한 판(deck): 단어마다 A·B·C 세 문제. 80% 이상 맞히면 그 단어장의 단서를 받는다 (단어장마다 한 번만)
 *  - 따로 공부하기(review): 틀렸던 문제들만
 *  - 마지막 대결(boss): 모든 단어장과 틀린 문제에서 30문제. 80% 이상이면 괴도를 무찌르고 쪼꼬를 찾는다
 * 화면은 질문 상자(괴도가 묻는다)와 답 상자(말하기·쓰기, 쪼꼬의 단어힌트)로 나뉜다.
 * 답은 스스로 말하거나 써야 한다 (보기에서 고르기 없음).
 */
public class StudyActivity extends SubActivity {
    private static final int MODE_DECK = 0, MODE_REVIEW = 1, MODE_BOSS = 2;

    private Data d;
    private long today;
    private int mode;
    private Deck deck;
    private List<Quiz.Q> qs = new ArrayList<Quiz.Q>();
    private int idx, right, hintsTotal, hintsLeft;
    private boolean finished;         // 결과를 이미 기록했는지
    private boolean hadClue;          // 이 판을 시작할 때 이미 단서를 받은 단어장이었는지

    // 지금 문제의 상태
    private int timedIdx = -1;
    private boolean answered, lastRight, hintShown, listening, timedOut;
    private int voiceTries, pendingVoice;
    private String note, heardText, draft = "";
    private String lastAnswer = "";       // 방금 답한 말 (뜻을 묻는 문제에서 정확한 뜻을 알려 줄 때 쓴다)
    private EditText typed;
    private TextView timerText;
    private android.widget.PopupWindow hintWindow;      // 떠 있는 단어힌트 창

    private Speaker speaker;
    private Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int timeLeft;
    private final Runnable tick = new Runnable() {
        public void run() {
            if (answered || isFinishing()) return;
            if (!listening) timeLeft--;      // 듣는 동안에는 시간을 멈춘다
            if (timeLeft <= 0) { timedOut = true; answer(false); return; }
            if (timerText != null) timerText.setText("남은 시간 " + timeLeft + "초");
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = Store.get(this);
        today = Store.today();
        speaker = new Speaker(this);
        listener = new Listener(this);
        Random rnd = new Random();
        if (getIntent().getBooleanExtra("boss", false)) {
            mode = MODE_BOSS;
            setTitle("괴도와의 마지막 대결");
            qs = Quiz.forBoss(d.allWords(), Quiz.BOSS, rnd);
        } else if (getIntent().getBooleanExtra("review", false)) {
            mode = MODE_REVIEW;
            setTitle("틀린 문제 따로 공부하기");
            qs = Quiz.forReview(d.allWords(), rnd);
        } else {
            mode = MODE_DECK;
            deck = d.deck(getIntent().getLongExtra("deck", 0));
            if (deck != null) {
                setTitle(deck.name);
                hadClue = deck.cleared;
                qs = Quiz.forDeck(deck.words, rnd);
            }
        }
        hintsTotal = hintsLeft = Quiz.hints(qs.size());
        // 화면 확인용 빌드에서만: 마지막 문제로 건너뛰어 결과 화면을 시험한다 (설치용 빌드에는 없는 길)
        if (App.uiTest() && getIntent().hasExtra("testRight") && !qs.isEmpty()) {
            idx = qs.size() - 1;
            right = Math.min(getIntent().getIntExtra("testRight", 0), idx);
        }
        render();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(tick);
        speaker.close();
        listener.close();
        super.onDestroy();
    }

    @Override
    protected void onPause() {
        super.onPause();
        hideHint();
        if (listening) { listener.cancel(); listening = false; }
        speaker.stop();
    }

    // ---------- 출제자 ----------

    private static String askerName(int who) { return who == Quiz.DAD ? "괴도아빠" : who == Quiz.MOM ? "괴도엄마" : "괴도언니"; }

    /** mood: 0 평소, 1 탐정이 맞혔을 때(분해한다), 2 탐정이 틀렸을 때(놀린다) */
    private static int askerFace(int who, int mood) {
        if (who == Quiz.DAD) return mood == 1 ? R.drawable.face_dad_angry : mood == 2 ? R.drawable.face_dad_tease : R.drawable.face_dad;
        return who == Quiz.MOM ? R.drawable.face_mom : R.drawable.face_sis;
    }

    private static String ask(Quiz.Q q) {
        String ko = q.word.ko;
        if (q.type == Quiz.A) {
            return q.asker == Quiz.DAD ? "이 영어 단어의 뜻을 말해 보거라!"
                    : q.asker == Quiz.MOM ? "호호, 이 영어 단어는 무슨 뜻일까요~?"
                    : "짠! 갑자기 나타난 괴도언니다. 이 단어 뜻, 알아?";
        }
        if (q.type == Quiz.B) {
            return q.asker == Quiz.DAD ? "'" + ko + "' — 영어로는 무엇이라 하지?"
                    : q.asker == Quiz.MOM ? "'" + ko + "', 영어 단어로 말해 볼래요~?"
                    : "짠! 괴도언니다. '" + ko + "', 영어로 뭐게?";
        }
        return q.asker == Quiz.DAD ? "'" + ko + "'에 해당하는 영어의 스펠링을 써 보거라!"
                : q.asker == Quiz.MOM ? "'" + ko + "'에 해당하는 영어의 스펠링을 써 봐요~"
                : "짠! 괴도언니다. '" + ko + "'에 해당하는 영어의 스펠링을 써 봐!";
    }

    private static String react(int who, boolean ok) {
        if (ok) return who == Quiz.DAD ? "크윽… 맞혔군!" : who == Quiz.MOM ? "어머, 맞혔네요?" : "오, 제법인데?";
        return who == Quiz.DAD ? "하하하! 틀렸다. 정답은 이것이다." : who == Quiz.MOM ? "호호, 아쉽네요~ 정답은 이거랍니다." : "땡! 정답은 이거야.";
    }

    // ---------- 화면 ----------

    private void render() {
        if (typed != null) draft = typed.getText().toString();
        typed = null;
        timerText = null;
        LinearLayout page = Ui.page(this);

        if (qs.isEmpty()) {
            Ui.say(page, R.drawable.face_naeun, d.heroName(), mode == MODE_REVIEW
                    ? "따로 공부할 틀린 문제가 없어!"
                    : "풀 수 있는 단어가 없어. 단어장에 영어 단어와 뜻을 넣어 줘!", Ui.ACCENT);
            Ui.button(page, "돌아가기", Ui.BTN_PLAIN, this::finish);
            return;
        }
        if (idx >= qs.size()) { renderEnd(page); return; }

        final Quiz.Q q = qs.get(idx);
        final Word w = q.word;
        page.addView(Ui.text(this, "문제 " + (idx + 1) + " / " + qs.size() + "   ·   맞힌 문제 " + right + "개", 13, true, Ui.SUB));
        Ui.bar(page, 100 * idx / qs.size(), Ui.ACCENT);
        if (answered) { renderFeedback(page, q); return; }     // 정답과 [다음 문제]가 한 화면에 보이도록 질문 상자는 접는다

        // ── 질문 상자 ──
        LinearLayout qb = Ui.box(page, "질문", Ui.DANGER);
        Ui.say(qb, askerFace(q.asker, 0), askerName(q.asker), ask(q), Ui.DANGER);
        TextView big = Ui.big(this, q.type == Quiz.A ? w.en : w.ko, q.type == Quiz.A ? 34 : 28, Ui.INK);
        qb.addView(big, Ui.below(this, 12));
        if (q.type == Quiz.C) {
            TextView sub = Ui.note(this, "스펠링 문제 — 듣기를 누르면 영어 발음을 들려줘요");
            sub.setGravity(Gravity.CENTER);
            qb.addView(sub);
        }
        LinearLayout lr = Ui.line(this);
        lr.setGravity(Gravity.CENTER);
        lr.addView(Ui.chip(this, "🔊 듣기", false, () -> listen(q)));
        qb.addView(lr, Ui.below(this, 10));

        // ── 답 상자 ──
        LinearLayout ab = Ui.box(page, "답", Ui.ACCENT);
        if (d.timer) {
            if (timedIdx != idx) {
                timedIdx = idx;
                timeLeft = q.type == Quiz.C ? 30 : 20;
                handler.removeCallbacks(tick);
                handler.postDelayed(tick, 1000);
            }
            timerText = Ui.text(this, "남은 시간 " + timeLeft + "초", 13, true, Ui.DANGER);
            timerText.setGravity(Gravity.CENTER);
            ab.addView(timerText, Ui.below(this, 6));
        }
        if (note != null) {
            TextView n = Ui.text(this, note, 14, true, Ui.ACCENT);
            n.setGravity(Gravity.CENTER);
            ab.addView(n, Ui.below(this, 8));
        }

        if (listening) {
            Ui.say(ab, R.drawable.face_naeun, d.heroName(), "듣고 있어… 또박또박 말해 줘!", Ui.ACCENT);
            Ui.button(ab, "그만 듣기", Ui.BTN_PLAIN, () -> { listener.cancel(); listening = false; render(); });
            return;
        }

        boolean english = q.type != Quiz.A;
        typed = Ui.input(this, q.type == Quiz.A ? "한글 뜻을 써 주세요" : q.type == Quiz.B ? "영어 단어를 써 주세요" : "스펠링을 써 주세요", english);
        typed.setText(draft);
        typed.setSelection(draft.length());
        typed.setImeOptions(EditorInfo.IME_ACTION_DONE);
        typed.setOnEditorActionListener((v, action, ev) -> { check(q); return true; });
        LinearLayout r = Ui.line(this);
        r.addView(typed, Ui.fill());
        r.addView(Ui.chip(this, "확인", false, () -> check(q)), Ui.after(this, 8));
        ab.addView(r, Ui.below(this, 10));
        if (q.type != Quiz.C) {
            Ui.button(ab, q.type == Quiz.A ? "🎤 말로 답하기" : "🎤 영어로 말하기", Ui.BTN_PRIMARY, () -> voice(q.type == Quiz.B));
        }

        // 쪼꼬의 단어힌트: 편지 그림 위에 이름과 남은 수를 적는다. 누르면 힌트가 화면 위쪽에 작은 창으로 뜬다
        FrameLayout letter = new FrameLayout(this);
        final ImageView env = new ImageView(this);
        env.setImageResource(R.drawable.letter);
        env.setScaleType(ImageView.ScaleType.FIT_XY);
        boolean canHint = hintsLeft > 0 && !hintShown;
        env.setAlpha(canHint ? 1f : 0.45f);
        letter.addView(env, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout lt = Ui.column(this);
        lt.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView l1 = Ui.big(this, "쪼꼬의 단어힌트", 16, 0xFF7A4A12);
        final TextView l2 = Ui.big(this, hintShown ? "이 문제의 단어힌트를 봤어요" : hintsLeft > 0 ? "눌러서 보기" : "단어힌트를 다 썼어요", 12, 0xFF9A6A2A);
        lt.addView(l1);
        lt.addView(l2);
        FrameLayout.LayoutParams ltp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        ltp.topMargin = Ui.dp(this, 7);
        letter.addView(lt, ltp);
        // 남은 수는 봉투 아래쪽(도장 밑)에 적는다
        final TextView l3 = Ui.big(this, "남은 단어힌트 " + hintsLeft + "개 / " + hintsTotal + "개", 13, Ui.DANGER);
        FrameLayout.LayoutParams l3p = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        l3p.bottomMargin = Ui.dp(this, 9);
        letter.addView(l3, l3p);
        Ui.click(letter, () -> {
            if (!hintShown) {
                if (hintsLeft <= 0) return;
                hintsLeft--;
                hintShown = true;
                // 화면을 다시 그리면 맨 위로 올라가 버리므로, 편지 단추의 글자만 바꾼다
                l2.setText("이 문제의 단어힌트를 봤어요");
                l3.setText("남은 단어힌트 " + hintsLeft + "개 / " + hintsTotal + "개");
                env.setAlpha(0.45f);
            }
            showHint(q);       // 이미 본 힌트는 다시 눌러도 수가 줄지 않는다
        });
        LinearLayout tools = Ui.line(this);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        float fs = Math.max(1f, getResources().getConfiguration().fontScale);      // 글자를 크게 쓰는 휴대폰에서는 편지도 그만큼 키운다
        tools.addView(letter, new LinearLayout.LayoutParams(0, (int) (Ui.dp(this, 122) * fs), 1f));
        tools.addView(Ui.chip(this, "모르겠어요", false, () -> answer(false)), Ui.after(this, 10));
        ab.addView(tools, Ui.below(this, 12));
    }

    private void renderFeedback(LinearLayout page, Quiz.Q q) {
        final Word w = q.word;
        LinearLayout fb = Ui.box(page, lastRight ? "정답" : "오답", lastRight ? Ui.GOOD : Ui.DANGER);
        if (lastRight) {
            Ui.say(fb, R.drawable.face_naeun_happy, d.heroName(), "정답!", Ui.GOOD);
            Ui.say(fb, askerFace(q.asker, 1), askerName(q.asker), react(q.asker, true), Ui.DANGER);
        } else {
            String said = heardText != null ? "(\"" + heardText + "\" 라고 들렸어요)  " : timedOut ? "시간이 다 됐어요!  " : "";
            Ui.say(fb, askerFace(q.asker, 2), askerName(q.asker), said + react(q.asker, false), Ui.DANGER);
        }
        fb.addView(Ui.big(this, w.en, 30, lastRight ? Ui.GOOD : Ui.DANGER), Ui.below(this, 12));
        fb.addView(Ui.big(this, w.ko, 20, Ui.INK), Ui.below(this, 6));
        LinearLayout lr = Ui.line(this);
        lr.setGravity(Gravity.CENTER);
        lr.addView(Ui.chip(this, "🔊 다시 듣기", false, () -> speaker.say(w.en, null)));
        fb.addView(lr, Ui.below(this, 10));
        if (q.type == Quiz.A && !lastAnswer.isEmpty()) {
            String said = lastAnswer.replaceAll("\\s+", " ").trim();
            StringBuilder tip = new StringBuilder();
            // "만족"이라고 답해도 맞게 쳐 주되, 정확한 뜻을 알려 준다
            if (lastRight && !Judge.exact(w.ko, said)) tip.append("'").append(said).append("'도 맞은 것으로 했어요. 정확한 뜻은 '").append(w.ko).append("'예요.");
            // 답한 말이 교재에 함께 실린 다른 낱말의 뜻이면 그것도 알려 준다
            List<String> rel = Judge.relatedFor(w, said);
            if (!rel.isEmpty() && !Judge.exact(w.ko, said)) {
                StringBuilder names = new StringBuilder();
                for (String r : rel) names.append(names.length() > 0 ? " 또는 " : "").append(r);
                tip.append(tip.length() > 0 ? "\n" : "").append(Ui.josa("'" + said + "'", "은 ", "는 ")).append(names).append("의 뜻이에요.");
            }
            if (tip.length() > 0) {
                TextView tv = Ui.text(this, tip.toString(), 14, true, 0xFF8A5A00);
                tv.setBackground(Ui.round(this, 0xFFFFF4D6, 12));
                tv.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
                tv.setLineSpacing(Ui.dp(this, 3), 1f);
                fb.addView(tv, Ui.below(this, 10));
            }
        }
        if (!lastRight) {
            TextView keep = Ui.note(this, "이 문제는 '틀린 문제 따로 공부하기'에 넣어 뒀어요.");
            keep.setGravity(Gravity.CENTER);
            fb.addView(keep, Ui.below(this, 8));
        }
        Ui.button(page, idx + 1 >= qs.size() ? "결과 보기" : "다음 문제", lastRight ? Ui.BTN_GOOD : Ui.BTN_PRIMARY, this::next);
    }

    /** 한 판이 끝났을 때: 결과를 적고, 단서·대결 장면으로 넘긴다 */
    private void renderEnd(LinearLayout page) {
        int total = qs.size(), pct = Quiz.percent(right, total);
        boolean pass = Quiz.passed(right, total);
        if (!finished) {
            finished = true;
            if (mode == MODE_DECK) {
                deck.plays++;
                deck.best = Math.max(deck.best, pct);
                if (pass && !deck.cleared) {
                    deck.cleared = true;
                    Store.save(this);
                    startActivity(new Intent(this, IntroActivity.class).putExtra("mode", "clue"));
                } else if (pass) {
                    Store.save(this);
                    startActivity(new Intent(this, IntroActivity.class).putExtra("mode", "dup"));     // 받고 보니 이미 받았던 단서
                }
            } else if (mode == MODE_BOSS) {
                d.bossTries++;
                if (pass) {
                    d.bossWon = true;
                    Store.save(this);
                    startActivity(new Intent(this, IntroActivity.class).putExtra("mode", "win"));
                }
            }
            Store.save(this);
        }

        if (mode == MODE_REVIEW) {
            setTitle("따로 공부하기 결과");
            page.addView(Ui.big(this, "틀린 문제 " + total + "개 중 " + right + "개를 맞혔어요", 22, Ui.INK));
            int left = d.missCount();
            Ui.say(page, right == total ? R.drawable.face_naeun_happy : R.drawable.face_naeun, d.heroName(),
                    left == 0 ? "틀렸던 문제를 모두 풀었어!" : "아직 " + left + "문제가 남았어. 한 번 더 해 보자!", Ui.ACCENT);
            if (left > 0) Ui.button(page, "남은 문제 다시 풀기", Ui.BTN_PRIMARY, this::recreate);
            Ui.button(page, "돌아가기", Ui.BTN_PLAIN, this::finish);
            return;
        }

        setTitle(mode == MODE_BOSS ? "대결 결과" : "결과");
        page.addView(Ui.big(this, pass ? "통과!  " + pct + "점" : "아쉬워요  " + pct + "점", 28, pass ? Ui.GOOD : Ui.DANGER));
        LinearLayout card = Ui.card(page);
        LinearLayout row = Ui.line(this);
        row.addView(Ui.image(this, pass ? R.drawable.face_naeun_happy : R.drawable.face_naeun, 104));
        LinearLayout col = Ui.column(this);
        col.addView(Ui.text(this, "문제 " + total + "개 중 " + right + "개 정답", 17, true, Ui.INK));
        col.addView(Ui.text(this, Quiz.PASS + "% 이상이면 통과 (" + ((total * Quiz.PASS + 99) / 100) + "개 이상)", 13, false, Ui.SUB));
        col.addView(Ui.text(this, "쓴 쪼꼬의 단어힌트 " + (hintsTotal - hintsLeft) + "개 / " + hintsTotal + "개", 13, false, Ui.SUB));
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.leftMargin = Ui.dp(this, 10);
        row.addView(col, lp);
        card.addView(row);

        if (mode == MODE_BOSS) {
            if (pass) {
                Ui.say(page, R.drawable.face_dad_angry, "괴도아빠", "크으윽… 우리가 졌다! 쪼꼬를 돌려주마!", Ui.DANGER);
            } else {
                Ui.say(page, R.drawable.face_dad_tease, "괴도아빠", "하하하! 아직 멀었구나. " + Quiz.PASS + "%를 넘겨야 우리를 이길 수 있다. 다시 덤벼 보거라!", Ui.DANGER);
                Ui.button(page, "다시 대결하기", Ui.BTN_DANGER, this::recreate);
            }
        } else {
            int clues = d.clues();
            String status;
            if (!pass) status = "이번에는 괴도의 위치 단서를 받지 못했어요. " + Quiz.PASS + "% 이상 맞히면 받을 수 있어요.";
            else if (hadClue) status = "이 단어장의 괴도의 위치 단서는 이미 받았어요. 단어장마다 한 번만 받을 수 있어요.";
            else status = "괴도의 위치 단서 1개를 받았어요!";
            card.addView(Ui.text(this, status, 14, true, pass && !hadClue ? Ui.GOOD : Ui.ACCENT), Ui.below(this, 10));
            Ui.bar(card, 100 * Math.min(clues, Data.CLUES) / Data.CLUES, Ui.GOLD);
            card.addView(Ui.note(this, "괴도의 위치 단서 " + clues + " / " + Data.CLUES + "개"));
            if (pass) {
                Ui.say(page, R.drawable.face_dad_angry, "괴도아빠", pct == 100 ? "크윽… 하나도 안 틀리다니!" : "제법이군, " + d.heroName() + "!", Ui.DANGER);
                Ui.button(page, "한 판 더 풀기", Ui.BTN_PLAIN, this::recreate);
            } else {
                Ui.say(page, R.drawable.face_dad_tease, "괴도아빠", "하하하! 그 정도로는 우리 위치 단서를 줄 수 없지. 다시 도전해 보거라!", Ui.DANGER);
                Ui.button(page, "다시 도전하기", Ui.BTN_PRIMARY, this::recreate);
            }
        }
        final int miss = d.missCount();
        if (miss > 0) {
            Ui.button(page, "틀린 문제 따로 공부하기 (" + miss + "문제)", Ui.BTN_GOOD, () -> {
                startActivity(new Intent(this, StudyActivity.class).putExtra("review", true));
                finish();
            });
        }
        Ui.button(page, "돌아가기", Ui.BTN_PLAIN, this::finish);
    }

    // ---------- 진행 ----------

    /** 듣기 버튼: A·C 는 영어 발음, B 는 한글 뜻을 읽어 준다 */
    private void listen(Quiz.Q q) {
        if (q.type == Quiz.B) speaker.say(null, q.word.ko);
        else speaker.say(q.word.en, null);
    }

    /** 단어힌트를 화면 위쪽에 작은 창으로 띄운다. 답을 쓰는 것을 막지 않고, 창을 누르거나 다음 문제로 가면 닫힌다. */
    private void showHint(Quiz.Q q) {
        hideHint();
        LinearLayout box = Ui.line(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.GradientDrawable bg = Ui.round(this, 0xFFFFF4D6, 16);
        bg.setStroke(Ui.dp(this, 2), Ui.GOLD);
        box.setBackground(bg);
        box.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10));
        box.addView(Ui.image(this, R.drawable.fig_jjokko_front, 56));
        LinearLayout col = Ui.column(this);
        col.addView(Ui.text(this, "쪼꼬의 단어힌트", 13, true, 0xFF7A4A12));
        col.addView(Ui.text(this, Quiz.hint(q), 24, true, Ui.INK));
        col.addView(Ui.text(this, "남은 단어힌트 " + hintsLeft + "개  ·  누르면 닫혀요", 11, false, 0xFF9A6A2A));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.leftMargin = Ui.dp(this, 10);
        box.addView(col, cp);
        hintWindow = new android.widget.PopupWindow(box, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, false);
        hintWindow.setElevation(Ui.dp(this, 10));
        Ui.click(box, this::hideHint);
        try {
            hintWindow.showAtLocation(getWindow().getDecorView(), Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, Ui.dp(this, 92));
        } catch (Exception e) {
            hintWindow = null;      // 창을 띄울 수 없는 상태(화면이 닫히는 중)
        }
    }

    private void hideHint() {
        try { if (hintWindow != null) hintWindow.dismiss(); } catch (Exception e) { /* 무시 */ }
        hintWindow = null;
    }

    private void next() {
        hideHint();
        speaker.stop();
        handler.removeCallbacks(tick);
        idx++;
        answered = lastRight = hintShown = listening = timedOut = false;
        voiceTries = 0;
        note = heardText = null;
        draft = "";
        lastAnswer = "";
        render();
    }

    /** 글자로 쓴 답 확인 */
    private void check(Quiz.Q q) {
        String text = typed == null ? draft : typed.getText().toString();
        if (text.trim().isEmpty()) return;
        lastAnswer = text.trim();
        List<String> one = Arrays.asList(text);
        boolean ok = q.type == Quiz.A ? Judge.meaning(q.word.ko, one)
                : q.type == Quiz.B ? Judge.english(q.word.en, one)
                : Judge.spelling(q.word.en, one);
        answer(ok);
    }

    /** 말로 답하기. english: 영어로 들을지(B) 한국어로 들을지(A) */
    private void voice(boolean english) {
        if (!listener.ensurePermission()) { pendingVoice = english ? 1 : 2; return; }
        speaker.stop();
        if (typed != null) draft = typed.getText().toString();
        listening = true;
        note = null;
        final int at = idx;
        render();
        listener.listen(english, (heard, why) -> {
            if (isFinishing() || at != idx || answered) return;
            listening = false;
            if (heard.isEmpty()) {
                note = why != null ? why : "잘 못 들었어요. 다시 한 번 말해 볼까요?";
                render();
                return;
            }
            Quiz.Q q = qs.get(idx);
            boolean ok = q.type == Quiz.A ? Judge.meaning(q.word.ko, heard) : Judge.english(q.word.en, heard);
            lastAnswer = heard.get(0);
            if (ok && q.type == Quiz.A) {       // 여러 후보 가운데 맞은 것을 답한 말로 본다 (정확히 맞은 후보가 있으면 그것)
                for (String h : heard) if (Judge.meaning(q.word.ko, Arrays.asList(h))) { lastAnswer = h; break; }
                for (String h : heard) if (Judge.exact(q.word.ko, h)) { lastAnswer = h; break; }
            }
            if (ok) { answer(true); return; }
            // 음성 인식이 잘못 들었을 수 있으니 한 번은 다시 말할 기회를 준다
            if (voiceTries == 0) {
                voiceTries = 1;
                note = "\"" + heard.get(0) + "\" 라고 들렸어요. 한 번 더 말해 볼까요?";
                render();
            } else {
                heardText = heard.get(0);
                answer(false);
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req != Listener.REQ_MIC) return;
        int want = pendingVoice;
        pendingVoice = 0;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            if (want != 0 && !answered) voice(want == 1);
        } else {
            note = "마이크를 허용하지 않으면 말로 답할 수 없어요. 글자로 써 주세요.";
            render();
        }
    }

    private void answer(boolean ok) {
        if (answered || idx >= qs.size()) return;
        Quiz.Q q = qs.get(idx);
        answered = true;
        lastRight = ok;
        hideHint();
        handler.removeCallbacks(tick);
        if (listening) { listener.cancel(); listening = false; }
        int bit = Quiz.bit(q.type);
        if (ok) {
            right++;
            q.word.right++;
            q.word.miss &= ~bit;         // 맞혔으면 '따로 공부하기'에서 뺀다
        } else {
            q.word.wrong++;
            q.word.miss |= bit;          // 틀린 문제는 '따로 공부하기'에 모은다
        }
        d.record(today, 1, ok ? 1 : 0);
        Store.save(this);
        if (d.sound) speaker.say(q.word.en, q.word.ko);
        render();
    }
}
