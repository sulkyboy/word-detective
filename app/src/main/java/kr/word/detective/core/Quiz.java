package kr.word.detective.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 문제 만들기. 단어 하나에 문제가 셋이다.
 *   A: 영어 단어를 보여 주고 한글 뜻을 묻는다
 *   B: 한글 뜻을 보여 주고 영어 단어를 묻는다
 *   C: "'소년'에 해당하는 영어의 스펠링을 써 봐" — 스펠링을 묻는다
 * 한 판에서 같은 문제(단어+유형)는 한 번만 나오고, 순서는 무작위로 섞는다.
 */
public final class Quiz {
    private Quiz() {}

    public static final int A = 1, B = 2, C = 3;
    /** 출제자 */
    public static final int DAD = 0, MOM = 1, SIS = 2;
    /** 통과 기준(%) — 단어장의 단서, 마지막 대결 모두 */
    public static final int PASS = 80;
    /** 마지막 대결의 문제 수 */
    public static final int BOSS = 30;

    public static final class Q {
        public final Word word;
        public final int type;
        public int asker;       // 누가 묻는지 (DAD, MOM, SIS)
        Q(Word word, int type) { this.word = word; this.type = type; }
    }

    /** Word.miss 에서 그 유형의 자리 */
    public static int bit(int type) { return 1 << (type - 1); }

    /** 단어장 한 판: 뜻이 있는 단어마다 A·B·C (단어 10개면 30문제) */
    public static List<Q> forDeck(List<Word> words, Random rnd) {
        List<Q> out = new ArrayList<Q>();
        for (Word w : words) {
            if (w.en.isEmpty() || w.ko.isEmpty()) continue;
            for (int t = A; t <= C; t++) out.add(new Q(w, t));
        }
        return mix(out, rnd);
    }

    /** 따로 공부하기: 틀렸던 문제들만 */
    public static List<Q> forReview(List<Word> all, Random rnd) {
        List<Q> out = new ArrayList<Q>();
        for (Word w : all) {
            if (w.en.isEmpty() || w.ko.isEmpty()) continue;
            for (int t = A; t <= C; t++) if ((w.miss & bit(t)) != 0) out.add(new Q(w, t));
        }
        return mix(out, rnd);
    }

    /** 마지막 대결: 모든 단어장과 틀린 문제들에서 count 문제. 틀렸던 문제를 먼저 넣고 나머지를 무작위로 채운다. */
    public static List<Q> forBoss(List<Word> all, int count, Random rnd) {
        List<Q> missed = new ArrayList<Q>(), rest = new ArrayList<Q>();
        for (Word w : all) {
            if (w.en.isEmpty() || w.ko.isEmpty()) continue;
            for (int t = A; t <= C; t++) ((w.miss & bit(t)) != 0 ? missed : rest).add(new Q(w, t));
        }
        Collections.shuffle(missed, rnd);
        Collections.shuffle(rest, rnd);
        List<Q> out = new ArrayList<Q>();
        // 틀렸던 문제는 절반까지만 (나머지는 전체에서 고루)
        for (Q q : missed) if (out.size() < count / 2) out.add(q); else rest.add(q);
        Collections.shuffle(rest, rnd);
        for (Q q : rest) if (out.size() < count) out.add(q);
        return mix(out, rnd);
    }

    /** 무작위로 섞되, 같은 단어의 문제가 바로 이어지지 않게 한다 (앞 문제가 답을 알려 주지 않도록) */
    static List<Q> mix(List<Q> qs, Random rnd) {
        Collections.shuffle(qs, rnd);
        for (int pass = 0; pass < 6; pass++) {
            boolean moved = false;
            for (int i = 1; i < qs.size(); i++) {
                if (qs.get(i).word != qs.get(i - 1).word) continue;
                for (int j = 0; j < qs.size(); j++) {      // 자리를 바꿔도 양쪽 모두 이웃과 겹치지 않는 곳을 찾는다
                    if (j == i || j == i - 1) continue;
                    Collections.swap(qs, i, j);
                    if (clash(qs, i) || clash(qs, j)) { Collections.swap(qs, i, j); continue; }
                    moved = true;
                    break;
                }
            }
            if (!moved) break;
        }
        cast(qs, rnd);
        return qs;
    }

    /** 그 자리의 문제가 앞뒤 문제와 같은 단어인지 */
    private static boolean clash(List<Q> qs, int i) {
        return (i > 0 && qs.get(i - 1).word == qs.get(i).word) || (i + 1 < qs.size() && qs.get(i + 1).word == qs.get(i).word);
    }

    /** 출제자: 괴도아빠와 괴도엄마가 번갈아 묻고, 가끔 갑자기 괴도언니가 끼어든다 */
    static void cast(List<Q> qs, Random rnd) {
        int turn = rnd.nextInt(2);
        boolean lastSis = true;      // 첫 문제는 언니가 아니다
        for (Q q : qs) {
            if (!lastSis && rnd.nextInt(7) == 0) { q.asker = SIS; lastSis = true; continue; }
            q.asker = turn == 0 ? DAD : MOM;
            turn = 1 - turn;
            lastSis = false;
        }
    }

    /** 쓸 수 있는 힌트(쪼꼬의 단어힌트) 수: 문제 수의 20%, 정수가 아니면 올림 */
    public static int hints(int questions) { return (questions * 20 + 99) / 100; }

    public static int percent(int right, int total) { return total == 0 ? 0 : right * 100 / total; }

    public static boolean passed(int right, int total) { return total > 0 && right * 100 >= total * PASS; }

    /** 힌트 내용: 영어는 첫 글자와 글자 수("b _ _"), 한글 뜻은 첫 글자와 글자 수("소 ○") */
    public static String hint(Q q) {
        if (q.type == A) {
            List<String> ms = Judge.meanings(q.word.ko);
            String k = ms.isEmpty() ? q.word.ko : ms.get(0);
            if (k.isEmpty()) return "";
            StringBuilder b = new StringBuilder(k.substring(0, 1));
            for (int i = 1; i < k.length(); i++) b.append(" ○");
            return b.toString();
        }
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < q.word.en.length(); i++) {
            char c = q.word.en.charAt(i);
            if (i > 0) b.append(' ');
            b.append(i == 0 || !Character.isLetter(c) ? c : '_');
        }
        return b.toString();
    }
}
