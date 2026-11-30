package kr.word.detective;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

import kr.word.detective.core.Data;
import kr.word.detective.core.Deck;
import kr.word.detective.core.Word;

/** 수사 기록 (부모님용): 얼마나 공부했고 어떤 단어를 자주 틀리는지. */
public class RecordActivity extends SubActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Data d = Store.get(this);
        long today = Store.today();
        LinearLayout page = Ui.page(this);

        List<Word> all = d.allWords();
        int tried = 0;
        for (Word w : all) if (w.right + w.wrong > 0) tried++;
        int played = 0;
        for (Deck k : d.decks) if (k.plays > 0) played++;
        LinearLayout sum = Ui.card(page);
        sum.addView(Ui.heading(this, "한눈에 보기"));
        row(sum, "모은 괴도의 위치 단서", d.clues() + " / " + Data.CLUES + "개");
        row(sum, "연속 출석", d.liveStreak(today) + "일");
        row(sum, "단어장", d.decks.size() + "개 (풀어 본 단어장 " + played + "개)");
        row(sum, "전체 단어", all.size() + "개");
        row(sum, "한 번 이상 풀어 본 단어", tried + "개");
        row(sum, "따로 공부하기에 남은 문제", d.missCount() + "개");
        row(sum, "괴도와의 마지막 대결", d.bossWon ? "이겼어요 (쪼꼬를 찾았어요)" : d.bossTries > 0 ? "도전 " + d.bossTries + "번" : d.bossOpen() ? "열렸어요" : "위치 단서 " + Data.CLUES + "개를 모으면 열려요");

        LinearLayout dk = Ui.card(page);
        dk.addView(Ui.heading(this, "단어장별 점수"));
        if (d.decks.isEmpty()) dk.addView(Ui.note(this, "아직 단어장이 없어요."));
        for (int i = d.decks.size() - 1; i >= 0 && i >= d.decks.size() - 30; i--) {
            Deck k = d.decks.get(i);
            row(dk, k.name, k.plays == 0 ? "아직 안 풀었어요" : (k.cleared ? "단서 받음 · " : "") + "최고 " + k.best + "점 · " + k.plays + "번");
        }

        LinearLayout days = Ui.card(page);
        days.addView(Ui.heading(this, "최근 2주 공부"));
        SimpleDateFormat f = new SimpleDateFormat("M월 d일 (E)", Locale.KOREA);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));     // 날짜 번호는 이미 휴대폰 시간대로 센 것
        boolean any = false;
        for (long day = today; day > today - 14; day--) {
            int[] h = d.history.get(day);
            if (h == null) continue;
            any = true;
            String what = h[0] == 0 ? "-" : "문제 " + h[0] + "개 · 정답 " + h[1] + "개 (" + (100 * h[1] / h[0]) + "%)";
            row(days, f.format(new Date(day * 86400000L)), what);
        }
        if (!any) days.addView(Ui.note(this, "아직 공부한 기록이 없어요."));

        List<Word> hard = new ArrayList<Word>();
        for (Word w : all) if (w.wrong > 0) hard.add(w);
        Collections.sort(hard, new Comparator<Word>() {
            public int compare(Word a, Word c) { return c.wrong != a.wrong ? c.wrong - a.wrong : a.right - c.right; }
        });
        LinearLayout hc = Ui.card(page);
        hc.addView(Ui.heading(this, "자주 틀리는 단어"));
        if (hard.isEmpty()) hc.addView(Ui.note(this, "아직 틀린 단어가 없어요."));
        for (int i = 0; i < hard.size() && i < 15; i++) {
            Word w = hard.get(i);
            row(hc, w.en + "  —  " + w.ko, "틀림 " + w.wrong + " · 맞음 " + w.right);
        }
    }

    private void row(LinearLayout parent, String left, String right) {
        LinearLayout r = Ui.line(this);
        r.addView(Ui.text(this, left, 14, false, Ui.INK), Ui.fill());
        TextView v = Ui.text(this, right, 14, true, Ui.INK);
        r.addView(v, Ui.after(this, 10));
        r.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));
        parent.addView(r);
    }
}
