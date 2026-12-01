package kr.word.detective;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import kr.word.detective.core.Data;
import kr.word.detective.core.Deck;
import kr.word.detective.core.Quiz;
import kr.word.detective.core.Word;

/** 단어장 하나: 단서를 받았는지, 단어 목록. 여기서 이 단어장의 문제를 풀거나 고칠 수 있다. */
public class DeckActivity extends SubActivity {
    private boolean armed;   // [지우기]를 한 번 누른 상태

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        final Data d = Store.get(this);
        final Deck deck = d.deck(getIntent().getLongExtra("deck", 0));
        if (deck == null) { finish(); return; }
        setTitle(deck.name);
        LinearLayout page = Ui.page(this);

        int ready = deck.ready();
        if (getIntent().getBooleanExtra("fresh", false)) {
            Ui.say(page, R.drawable.fig_jjokko_front, "쪼꼬가 몰래 보낸 쪽지", ready > 0
                    ? "멍! 단어장이 준비됐어요. 아래 [괴도의 문제 풀기]를 누르면 문제가 시작돼요!"
                    : "뜻이 들어 있는 단어가 없어요. [단어 고치기·더하기]에서 뜻을 넣어 주세요.", Ui.ACCENT);
        }
        LinearLayout top = Ui.card(page);
        top.addView(Ui.heading(this, deck.name));
        top.addView(Ui.note(this, "단어 " + ready + "개  ·  문제 " + ready * 3 + "개 (단어마다 뜻·영어·스펠링)  ·  언니의 단어힌트 " + Quiz.hints(ready * 3) + "개"));
        top.addView(Ui.text(this, deck.cleared ? "🔎 괴도의 위치 단서를 받았어요" : "괴도의 위치 단서를 아직 받지 못했어요 — " + Quiz.PASS + "% 이상 맞히면 받아요",
                14, true, deck.cleared ? Ui.GOOD : Ui.ACCENT), Ui.below(this, 6));
        if (deck.plays > 0) {
            Ui.bar(top, deck.best, deck.best >= Quiz.PASS ? Ui.GOOD : Ui.GOLD);
            top.addView(Ui.note(this, "가장 잘한 점수 " + deck.best + "점  ·  끝까지 푼 횟수 " + deck.plays + "번"));
        }
        if (ready > 0) {
            Ui.button(top, "괴도의 문제 풀기 (" + ready * 3 + "문제)", Ui.BTN_PRIMARY,
                    () -> startActivity(new Intent(this, StudyActivity.class).putExtra("deck", deck.id)));
        }
        Ui.button(top, "사진으로 단어 더하기 (다음 쪽 찍기)", Ui.BTN_PLAIN,
                () -> startActivity(new Intent(this, EditActivity.class).putExtra("deck", deck.id).putExtra("addPhoto", true)));
        Ui.button(top, "단어 고치기·더하기", Ui.BTN_PLAIN,
                () -> startActivity(new Intent(this, EditActivity.class).putExtra("deck", deck.id)));

        LinearLayout list = Ui.card(page);
        list.addView(Ui.heading(this, "단어 목록"));
        list.addView(Ui.note(this, "'따로 공부'는 틀려서 따로 공부하기에 들어 있는 단어예요."));
        for (Word w : deck.words) {
            LinearLayout row = Ui.line(this);
            LinearLayout col = Ui.column(this);
            col.addView(Ui.text(this, w.en, 16, true, Ui.INK));
            col.addView(Ui.text(this, w.ko.isEmpty() ? "(뜻이 비어 있어요 — 고치기에서 넣어 주세요)" : w.ko, 13, false, w.ko.isEmpty() ? Ui.DANGER : Ui.SUB));
            row.addView(col, Ui.fill());
            boolean missed = (w.miss & 7) != 0 && !w.ko.isEmpty();
            String mark = missed ? "따로 공부" : w.right + w.wrong == 0 ? "새 단어" : "맞음 " + w.right + " · 틀림 " + w.wrong;
            TextView st = Ui.text(this, mark, 13, true, missed ? Ui.DANGER : w.right + w.wrong == 0 ? Ui.ACCENT : Ui.SUB);
            row.addView(st, Ui.after(this, 8));
            row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            list.addView(row);
        }

        Ui.button(page, armed ? "정말 지울까요? 한 번 더 누르면 지워집니다" : "이 단어장 지우기", armed ? Ui.BTN_DANGER : Ui.BTN_PLAIN, () -> {
            if (!armed) { armed = true; render(); return; }
            d.decks.remove(deck);
            Store.save(this);
            finish();
        });
    }
}
