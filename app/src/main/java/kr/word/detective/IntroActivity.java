package kr.word.detective;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.BounceInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import kr.word.detective.core.Data;
import kr.word.detective.core.Quiz;

/**
 * 만화 장면. mode 로 어떤 이야기인지 고른다.
 *  - (없음) 인트로: 괴도 가족이 쪼꼬를 데려가고, 울던 나은이 괴도의 편지를 받고 탐정이 되기로 한다.
 *  - clue : 단어장을 80% 이상 맞혀 단서를 받는다. 쪼꼬도 잠깐 만난다.
 *  - dup  : 이미 단서를 받은 단어장을 다시 통과했을 때. 받고 보니 이미 가진 단서라 필요 없다.
 *  - found: 단서 100개로 괴도의 위치를 찾아 만나러 간다 → 마지막 대결로 이어진다.
 *  - win  : 마지막 대결에서 이겨 쪼꼬를 되찾는다.
 * 장면은 저절로 넘어가고, 화면을 누르면 바로 다음 장면으로 간다. [넘기기]는 언제든 끝낸다.
 */
public class IntroActivity extends Activity {
    private static final int NIGHT = 0xFF16203A, GROUND = 0xFF24345C;
    private static final int INTRO = 0, CLUE = 1, DUP = 2, FOUND = 3, WIN = 4;

    private int mode;
    private Data d;
    private FrameLayout stage;
    private TextView caption, next, bubble, bang, card, title;
    private ImageView hero, heroHappy, thief, mom, sis, dog, photo, env;
    private View moon;
    private int W, H, scene = -1, last;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Animator> loops = new ArrayList<Animator>();
    private final Runnable auto = new Runnable() { public void run() { go(scene + 1); } };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        d = Store.get(this);
        String m = getIntent().getStringExtra("mode");
        mode = "clue".equals(m) ? CLUE : "dup".equals(m) ? DUP : "found".equals(m) ? FOUND : "win".equals(m) ? WIN : INTRO;
        last = mode == INTRO ? 6 : mode == DUP ? 1 : 2;

        LinearLayout root = Ui.column(this);
        root.setBackgroundColor(NIGHT);
        int p = Ui.dp(this, 16);
        root.setPadding(p, Ui.dp(this, 36), p, Ui.dp(this, 20));

        LinearLayout top = Ui.line(this);
        title = Ui.text(this, "", 14, true, 0xFFB9C4E4);
        top.addView(title, Ui.fill());
        TextView skip = Ui.text(this, "넘기기  ▶▶", 14, true, 0xFFFFFFFF);
        GradientDrawable sg = Ui.round(this, 0x33FFFFFF, 18);
        skip.setBackground(sg);
        skip.setPadding(Ui.dp(this, 16), Ui.dp(this, 9), Ui.dp(this, 16), Ui.dp(this, 9));
        Ui.click(skip, () -> { if (mode == FOUND) leave(); else finish(); });
        top.addView(skip);
        root.addView(top);

        stage = new FrameLayout(this);
        stage.setClipChildren(true);
        Ui.click(stage, () -> { if (scene < last) go(scene + 1); });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        sp.topMargin = Ui.dp(this, 12);
        root.addView(stage, sp);

        caption = Ui.text(this, "", 17, true, 0xFFFFFFFF);
        caption.setGravity(Gravity.CENTER);
        caption.setMinLines(3);
        caption.setLineSpacing(Ui.dp(this, 4), 1f);
        root.addView(caption, Ui.below(this, 12));

        next = Ui.button(root, "다음  ▶", Ui.BTN_PRIMARY, () -> { if (scene >= last) leave(); else go(scene + 1); });
        setContentView(root);

        build();
        stage.post(() -> {
            W = stage.getWidth();
            H = stage.getHeight();
            go(0);
        });
    }

    /** 마지막 장면의 단추: 이야기가 이어지는 곳으로 간다 */
    private void leave() {
        if (mode == CLUE && d.bossOpen() && !d.bossWon) {
            startActivity(new android.content.Intent(this, IntroActivity.class).putExtra("mode", "found"));
        } else if (mode == FOUND) {
            startActivity(new android.content.Intent(this, StudyActivity.class).putExtra("boss", true));
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        stopLoops();
        super.onDestroy();
    }

    // ---------- 무대 ----------

    private void build() {
        // 밤하늘: 달과 별, 아래쪽 땅
        moon = new View(this);
        GradientDrawable mg = new GradientDrawable();
        mg.setShape(GradientDrawable.OVAL);
        mg.setColor(0xFFFFE9A6);
        moon.setBackground(mg);
        FrameLayout.LayoutParams mp = new FrameLayout.LayoutParams(Ui.dp(this, 54), Ui.dp(this, 54), Gravity.TOP | Gravity.RIGHT);
        mp.topMargin = Ui.dp(this, 18);
        mp.rightMargin = Ui.dp(this, 26);
        stage.addView(moon, mp);
        int[][] stars = {{8, 10}, {22, 26}, {37, 8}, {52, 20}, {66, 6}, {14, 40}, {45, 36}, {78, 34}, {90, 46}, {30, 52}};
        for (int[] s : stars) {
            View v = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(0xCCFFFFFF);
            v.setBackground(g);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(this, 4), Ui.dp(this, 4));
            v.setLayoutParams(lp);
            v.setTag(s);
            stage.addView(v);
        }
        View ground = new View(this);
        ground.setBackground(Ui.round(this, GROUND, 18));
        stage.addView(ground, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 70), Gravity.BOTTOM));

        // 우는 장면(한 장짜리 그림). 등장인물보다 뒤에 둔다
        photo = new ImageView(this);
        photo.setImageResource(R.drawable.scene_cry);
        photo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        photo.setAlpha(0f);
        stage.addView(photo, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 등장인물 (피규어 그림의 가로:세로 비율과 화면에서의 키)
        hero = actor(R.drawable.fig_naeun, 282, 900, 196);
        heroHappy = actor(R.drawable.fig_naeun_happy, 312, 900, 196);
        mom = actor(R.drawable.fig_mom, 246, 900, 228);
        dog = actor(R.drawable.fig_jjokko, 428, 520, 96);
        sis = actor(R.drawable.fig_sis, 325, 900, 184);
        thief = actor(R.drawable.fig_dad, 308, 900, 196);
        env = new ImageView(this);
        env.setImageResource(R.drawable.letter);
        env.setScaleType(ImageView.ScaleType.FIT_XY);
        env.setAlpha(0f);
        stage.addView(env, new FrameLayout.LayoutParams(Ui.dp(this, 130), Ui.dp(this, 90)));

        bubble = label(15, 0xFF1F2A44, 0xFFFFFFFF, 0xFF1F2A44);
        bang = Ui.text(this, "!", 40, true, 0xFFFFD54A);
        bang.setAlpha(0f);
        stage.addView(bang, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card = label(15, 0xFF5A4300, 0xFFFFFDF2, 0xFFC9A227);
        card.setGravity(Gravity.CENTER);
        card.setLineSpacing(Ui.dp(this, 4), 1f);
    }

    /** 등장인물 그림. 그림의 가로:세로 비율과 화면에서의 높이(dp)를 받아 크기를 정한다. */
    private ImageView actor(int res, int vw, int vh, int heightDp) {
        ImageView v = new ImageView(this);
        v.setImageResource(res);
        v.setScaleType(ImageView.ScaleType.FIT_XY);
        int h = Ui.dp(this, heightDp);
        stage.addView(v, new FrameLayout.LayoutParams(h * vw / vh, h));
        v.setAlpha(0f);
        return v;
    }

    private TextView label(float sp, int ink, int fill, int edge) {
        TextView t = Ui.text(this, "", sp, true, ink);
        GradientDrawable g = Ui.round(this, fill, 12);
        g.setStroke(Ui.dp(this, 2), edge);
        t.setBackground(g);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        t.setAlpha(0f);
        stage.addView(t, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    // ---------- 움직임 도우미 (위치는 무대 폭에 대한 비율: 0 왼쪽 끝 ~ 1 오른쪽 끝, 그림의 가운데 기준) ----------

    private float xOf(View v, float fx) { return W * fx - v.getLayoutParams().width / 2f; }
    private float floorOf(View v) { return H - Ui.dp(this, 40) - v.getLayoutParams().height; }

    /** 그 자리에 세운다 */
    private void put(View v, float fx) {
        v.animate().cancel();
        v.setRotation(0f);
        v.setScaleX(1f);
        v.setScaleY(1f);
        v.setX(xOf(v, fx));
        v.setY(floorOf(v));
        v.setAlpha(1f);
    }

    private void hide(View v) { v.animate().cancel(); v.setAlpha(0f); }

    /** 걸어서(미끄러져) 옮긴다 */
    private void walk(View v, float fx, long delay, long dur) {
        v.animate().x(xOf(v, fx)).setStartDelay(delay).setDuration(dur).setInterpolator(new DecelerateInterpolator()).start();
    }

    /** 달아난다: 빠르게 화면 밖으로 */
    private void dash(View v, float fx, long delay) {
        v.animate().x(xOf(v, fx)).setStartDelay(delay).setDuration(650).setInterpolator(new AccelerateInterpolator()).start();
    }

    /** 제자리에서 통통 뛰기 / 살금살금 (되풀이) */
    private void bob(View v, float dyDp, long period, long delay) {
        ObjectAnimator a = ObjectAnimator.ofFloat(v, "translationY", v.getTranslationY(), v.getTranslationY() - Ui.dp(this, dyDp));
        a.setDuration(period);
        a.setStartDelay(delay);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.start();
        loops.add(a);
    }

    /** 부들부들 (되풀이) */
    private void shake(View v, long delay) {
        ObjectAnimator a = ObjectAnimator.ofFloat(v, "rotation", -7f, 7f);
        a.setDuration(90);
        a.setStartDelay(delay);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setRepeatMode(ValueAnimator.REVERSE);
        a.start();
        loops.add(a);
    }

    /** 같은 그림에 움직임을 이어 붙일 때: 잠시 뒤에 실행한다 (그 사이 장면이 바뀌었으면 하지 않는다) */
    private void later(long delay, final Runnable r) {
        final int at = scene;
        handler.postDelayed(() -> { if (scene == at && !isFinishing()) r.run(); }, delay);
    }

    private void stopLoops() {
        for (Animator a : loops) a.cancel();
        loops.clear();
    }

    /** 말풍선·느낌표를 그 인물 머리 위에 띄운다 */
    private void above(final TextView t, final View who, final float fx, String text, long delay) {
        t.animate().cancel();
        t.setText(text);
        t.setAlpha(0f);
        t.setScaleX(0.3f);
        t.setScaleY(0.3f);
        t.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.AT_MOST), View.MeasureSpec.UNSPECIFIED);
        float x = Math.max(Ui.dp(this, 4), Math.min(W - t.getMeasuredWidth() - Ui.dp(this, 4), W * fx - t.getMeasuredWidth() / 2f));
        t.setX(x);
        t.setY(floorOf(who) - t.getMeasuredHeight() - Ui.dp(this, 6));
        t.animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(delay).setDuration(260).setInterpolator(new DecelerateInterpolator()).start();
    }

    // ---------- 장면 ----------

    private void go(int n) {
        if (n > last || W == 0) return;
        scene = n;
        handler.removeCallbacksAndMessages(null);
        stopLoops();
        for (View v : new View[] {hero, heroHappy, thief, mom, sis, dog, bubble, bang, card, env}) { hide(v); v.setTranslationY(0f); }
        hide(photo);
        photo.setScaleX(1f);
        photo.setScaleY(1f);
        for (int i = 0; i < stage.getChildCount(); i++) {       // 별 자리 잡기
            View v = stage.getChildAt(i);
            if (v.getTag() instanceof int[]) {
                int[] s = (int[]) v.getTag();
                v.setX(W * s[0] / 100f);
                v.setY(H * s[1] / 100f * 0.8f);
            }
        }
        long hold;
        String end;
        switch (mode) {
            case CLUE: hold = clueScene(n); end = d.bossOpen() && !d.bossWon ? "괴도를 찾으러 가기!" : "좋아, 다음 단서도 찾자!"; break;
            case DUP: hold = dupScene(n); end = "다른 단어장으로 가자!"; break;
            case FOUND: hold = foundScene(n); end = "대결 시작!"; break;
            case WIN: hold = winScene(n); end = "쪼꼬야, 집에 가자!"; break;
            default: hold = kidnapScene(n); end = "수사 시작!";
        }
        next.setText(n >= last ? end : "다음  ▶");
        Ui.style(next, n >= last ? Ui.BTN_GOOD : Ui.BTN_PRIMARY);
        if (n < last && !App.uiTest()) handler.postDelayed(auto, hold);     // 화면 확인용 빌드에서는 저절로 넘기지 않는다
    }

    /** 이름 뒤에 붙는 조사: 받침이 있으면 a, 없으면 b ("나은"+"은", "민지"+"는") */
    private static String josa(String name, String a, String b) {
        if (name.isEmpty()) return a;
        char c = name.charAt(name.length() - 1);
        boolean tail = c >= 0xAC00 && c <= 0xD7A3 ? (c - 0xAC00) % 28 != 0 : true;
        return name + (tail ? a : b);
    }

    private void dropCard(String text, float fx, long delay) { dropCard(text, fx, 0.42f, delay); }

    /** 쪽지가 위에서 떨어져 (fx, fy) 자리에 놓인다 */
    private void dropCard(String text, float fx, float fy, long delay) {
        card.animate().cancel();
        card.setText(text);
        card.setMaxWidth((int) (W * 0.62f));
        card.measure(View.MeasureSpec.makeMeasureSpec((int) (W * 0.62f), View.MeasureSpec.AT_MOST), View.MeasureSpec.UNSPECIFIED);
        card.setX(W * fx - card.getMeasuredWidth() / 2f);
        card.setY(-card.getMeasuredHeight());
        card.setRotation(-8f);
        card.setScaleX(1f);
        card.setScaleY(1f);
        card.setAlpha(1f);
        card.animate().y(H * fy - card.getMeasuredHeight() / 2f).rotation(3f).setStartDelay(delay).setDuration(1100).setInterpolator(new BounceInterpolator()).start();
    }

    /** 편지 봉투가 하늘에서 떨어진다 */
    private void dropLetter(float fx, float fy, long delay) {
        env.animate().cancel();
        int w = env.getLayoutParams().width, h = env.getLayoutParams().height;
        env.setX(W * fx - w / 2f);
        env.setY(-h);
        env.setRotation(-14f);
        env.setScaleX(1f);
        env.setScaleY(1f);
        env.setAlpha(1f);
        env.animate().y(H * fy - h / 2f).rotation(6f).setStartDelay(delay).setDuration(1200).setInterpolator(new BounceInterpolator()).start();
    }

    /** 인트로: 납치 → 모르고 운다 → 괴도의 편지 → "탐정이 되어 찾겠어!" → 탐정 모드 */
    private long kidnapScene(int n) {
        String kid = d.hero.isEmpty() ? Data.DEFAULT_HERO : d.hero;
        title.setText("쪼꼬 납치 사건");
        switch (n) {
            case 0:
                caption.setText("어느 조용한 밤…\n" + josa(kid, "이와", "와") + " 강아지 쪼꼬가 함께 쉬고 있었다.");
                put(hero, 0.30f);
                put(dog, 0.60f);
                bob(dog, 6, 700, 0);
                return 4200;
            case 1:
                caption.setText(josa(kid, "이", "가") + " 잠깐 자리를 비운 사이…\n살금살금, 괴도아빠와 괴도엄마가 나타났다!");
                put(dog, 0.50f);
                put(thief, 1.25f);
                put(mom, -0.25f);
                walk(thief, 0.86f, 200, 1800);
                walk(mom, 0.10f, 600, 1800);
                bob(thief, 5, 220, 200);
                bob(mom, 5, 220, 600);
                above(bang, dog, 0.50f, "?", 2000);
                return 4600;
            case 2:
                caption.setText("\"쪼꼬는 우리가 데려간다, 후후후!\"");
                put(dog, 0.50f);
                put(thief, 0.86f);
                put(mom, 0.10f);
                walk(thief, 0.70f, 0, 500);
                walk(mom, 0.32f, 0, 700);
                shake(dog, 500);
                above(bubble, dog, 0.50f, "멍멍! 멍!", 600);
                later(2300, () -> {
                    stopLoops();
                    dog.setRotation(0f);
                    bubble.animate().alpha(0f).setStartDelay(0).setDuration(200).start();
                    dash(thief, 1.5f, 0);
                    dash(dog, 1.4f, 60);
                    dash(mom, 1.3f, 120);
                });
                return 4800;
            case 3:
                // 우는 장면: 누가 데려갔는지도 모른 채 전단지를 들고 울고 있다
                caption.setText("돌아와 보니 쪼꼬가 없다…\n" + josa(kid, "은", "는") + " 영문도 모른 채 울기만 했다.");
                photo.setAlpha(1f);
                photo.animate().scaleX(1.06f).scaleY(1.06f).setStartDelay(0).setDuration(6000).start();
                return 6000;
            case 4:
                caption.setText("그때, 편지 한 통이 날아왔다.\n괴도 가족이 보낸 편지였다!");
                // 아직 울고 있는 모습 위로 편지가 날아온다 (얼굴이 가려지지 않게 편지 내용은 아래쪽에)
                photo.setAlpha(1f);
                dropLetter(0.78f, 0.12f, 200);
                later(1700, () -> dropCard("쪼꼬는 우리가 데리고 있다!\n우리 문제를 맞히면\n위치 단서를 하나씩 주마.\n단서 " + Data.CLUES + "개를 모으면\n우리를 찾을 수 있을 거다.\n— 괴도 가족", 0.5f, 0.74f, 0));
                return 7500;
            case 5:
                caption.setText(josa(kid, "은", "는") + " 눈물을 닦았다.\n\"탐정이 되어 쪼꼬를 찾겠어!\"");
                put(heroHappy, 0.5f);
                bob(heroHappy, 10, 380, 0);
                above(bubble, heroHappy, 0.5f, "탐정이 되어 찾겠어!", 300);
                return 5000;
            default:
                caption.setText(d.heroName() + " 탄생!\n" + Quiz.PASS + "% 이상 맞혀 괴도의 위치 단서를 모으자.\n단서 " + Data.CLUES + "개면 괴도를 찾을 수 있다!");
                put(hero, 0.5f);
                bob(hero, 8, 420, 0);
                above(bubble, hero, 0.5f, "쪼꼬야, 기다려!", 300);
                return 0;
        }
    }

    /** 단서를 받는다. 쪼꼬도 잠깐 만난다. */
    private long clueScene(int n) {
        int clues = d.clues();
        title.setText("괴도의 위치 단서  ·  " + clues + " / " + Data.CLUES);
        switch (n) {
            case 0:
                caption.setText("괴도엄마: \"호호, " + Quiz.PASS + "%를 넘겼네요.\n약속대로 우리 위치 단서를 하나 줄게요~\"");
                put(thief, 0.66f);
                put(mom, 0.90f);
                put(hero, -0.25f);
                walk(hero, 0.16f, 200, 1300);
                bob(mom, 5, 300, 0);
                dropCard("🔎 괴도의 위치 단서\n" + clues + "번", 0.42f, 1200);
                return 5200;
            case 1:
                caption.setText("그리고 쪼꼬를 잠깐 만났다!\n쪼꼬가 꼬리를 흔들며 달려온다.");
                put(heroHappy, 0.24f);
                put(thief, 0.78f);
                put(mom, 0.94f);
                put(dog, 0.66f);
                walk(dog, 0.46f, 200, 900);
                bob(dog, 14, 190, 200);
                bob(heroHappy, 8, 320, 900);
                above(bubble, dog, 0.50f, "멍멍! 멍!", 1100);
                above(bang, heroHappy, 0.24f, "♥", 1300);
                return 6000;
            default:
                if (d.bossOpen()) {
                    caption.setText("괴도의 위치 단서 " + Data.CLUES + "개를 모두 모았다!\n\"단서를 참고로 괴도의 위치를 찾을 수 있어!\"");
                    put(heroHappy, 0.5f);
                    bob(heroHappy, 10, 360, 0);
                    above(bang, heroHappy, 0.5f, "!", 300);
                    return 0;
                }
                caption.setText("괴도아빠: \"여기까지! 단서를 더 모아 오너라.\"\n괴도의 위치 단서 " + clues + " / " + Data.CLUES + "  (앞으로 " + (Data.CLUES - clues) + "개)");
                put(hero, 0.20f);
                put(dog, 0.46f);
                put(thief, 0.80f);
                above(bubble, dog, 0.46f, "멍…", 300);
                walk(thief, 0.60f, 300, 700);
                later(1900, () -> {
                    bubble.animate().alpha(0f).setStartDelay(0).setDuration(200).start();
                    dash(dog, 1.4f, 0);
                    dash(thief, 1.5f, 60);
                });
                return 0;
        }
    }

    /** 이미 단서를 받은 단어장을 다시 통과했을 때: 단서를 받고 보니 이미 가진 것이다 */
    private long dupScene(int n) {
        title.setText("괴도의 위치 단서 확인");
        switch (n) {
            case 0:
                caption.setText("괴도엄마: \"호호, 통과했네요.\n자, 우리 위치 단서를 받아요~\"");
                put(mom, 0.86f);
                put(hero, 0.18f);
                bob(mom, 5, 300, 0);
                dropCard("🔎 괴도의 위치 단서", 0.48f, 500);
                return 4200;
            default:
                caption.setText(d.heroName() + ": \"어? 이건 이미 받았던 단서잖아.\n이건 필요 없어!\"");
                put(hero, 0.20f);
                dropCard("🔎 이미 가지고 있는 단서", 0.70f, 0);
                above(bubble, hero, 0.20f, "어? 이건…", 900);
                return 0;
        }
    }

    /** 단서 100개로 괴도의 위치를 찾아 만나러 간다 */
    private long foundScene(int n) {
        title.setText("괴도의 위치를 찾았다");
        switch (n) {
            case 0:
                caption.setText(d.heroName() + ": \"단서 " + Data.CLUES + "개를 모두 모았어.\n단서를 참고로 괴도의 위치를 찾을 수 있어!\"");
                put(hero, 0.28f);
                dropCard("🔎 괴도의 위치 단서\n" + Data.CLUES + "개", 0.68f, 300);
                above(bang, hero, 0.28f, "!", 1300);
                return 5200;
            case 1:
                caption.setText("단서가 가리킨 곳은…\n괴도 가족의 비밀 아지트!");
                put(thief, 0.36f);
                put(sis, 0.55f);
                put(dog, 0.76f);
                put(mom, 0.93f);
                put(hero, -0.25f);
                walk(hero, 0.10f, 300, 1400);
                bob(dog, 12, 220, 1500);
                above(bubble, dog, 0.76f, "멍멍!", 1700);
                above(bang, thief, 0.36f, "?!", 1900);
                return 5600;
            default:
                caption.setText("괴도아빠: \"여기까지 찾아오다니!\n마지막 대결이다. " + Quiz.BOSS + "문제를 " + Quiz.PASS + "% 이상 맞히면\n쪼꼬를 돌려주마!\"");
                put(hero, 0.10f);
                put(thief, 0.36f);
                put(sis, 0.55f);
                put(dog, 0.76f);
                put(mom, 0.93f);
                bob(thief, 6, 170, 0);
                bob(sis, 6, 170, 60);
                bob(mom, 6, 170, 120);
                above(bubble, thief, 0.36f, "덤벼라!", 300);
                return 0;
        }
    }

    /** 마지막 대결에서 이겼다: 쪼꼬를 되찾는다 */
    private long winScene(int n) {
        title.setText("사건 해결!");
        switch (n) {
            case 0:
                caption.setText("괴도 가족: \"크으윽… 우리가 졌다!\"");
                put(hero, 0.10f);
                put(thief, 0.36f);
                put(sis, 0.55f);
                put(dog, 0.76f);
                put(mom, 0.93f);
                shake(thief, 0);
                shake(sis, 40);
                shake(mom, 80);
                above(bubble, thief, 0.36f, "이럴 수가!", 300);
                return 4600;
            case 1:
                caption.setText("쪼꼬가 달려온다!\n\"멍멍! 멍!\"");
                put(heroHappy, 0.24f);
                put(thief, 0.70f);
                put(sis, 0.84f);
                put(mom, 0.96f);
                put(dog, 0.60f);
                walk(dog, 0.44f, 200, 900);
                bob(dog, 14, 190, 200);
                bob(heroHappy, 8, 320, 900);
                above(bang, heroHappy, 0.24f, "♥", 1200);
                later(2200, () -> {
                    dash(thief, 1.5f, 0);
                    dash(sis, 1.45f, 60);
                    dash(mom, 1.4f, 120);
                });
                return 5600;
            default:
                caption.setText(d.heroName() + "이 괴도 가족을 무찌르고\n쪼꼬를 되찾았다! 사건 해결!");
                put(heroHappy, 0.38f);
                put(dog, 0.62f);
                bob(heroHappy, 10, 360, 0);
                bob(dog, 14, 200, 80);
                above(bubble, dog, 0.62f, "멍멍! ♥", 300);
                return 0;
        }
    }
}
