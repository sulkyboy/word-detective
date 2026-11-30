package kr.word.detective.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** 앱에 저장하는 모든 것: 단어장, 단서, 공부 기록, 설정. JSON 한 덩어리로 읽고 쓴다. */
public final class Data {
    /** 괴도의 위치를 찾으려면 모아야 하는 단서 수 (테스트용 빌드는 앱을 켤 때 2로 바꾼다) */
    public static int CLUES = 100;
    public static final String DEFAULT_HERO = "나은";

    public String hero = "";            // 탐정 이름 (비어 있으면 기본값 '나은'). 화면에는 "○○ 탐정"으로 쓴다
    public boolean named;               // 처음에 이름을 정했는지 (기본값 그대로 두었어도 true)
    public boolean bossWon;             // 마지막 대결에서 이겨 쪼꼬를 찾았는지
    public int bossTries;               // 마지막 대결에 도전한 횟수
    public int streak;                  // 연속 출석 일수
    public long lastDay;                // 마지막으로 공부한 날
    public boolean timer;               // 시간 제한
    public boolean sound = true;        // 답을 확인한 뒤 단어를 소리로 읽어 주기
    public boolean intro = true;        // 앱을 열 때 인트로 만화 보기
    public long nextId = 1;
    public final List<Deck> decks = new ArrayList<Deck>();
    /** 날짜 번호 → {푼 문제 수, 맞힌 수} */
    public final TreeMap<Long, int[]> history = new TreeMap<Long, int[]>();

    public String heroName() { return (hero.isEmpty() ? DEFAULT_HERO : hero) + " 탐정"; }

    public Deck deck(long id) {
        for (Deck d : decks) if (d.id == id) return d;
        return null;
    }

    public List<Word> allWords() {
        List<Word> all = new ArrayList<Word>();
        for (Deck d : decks) all.addAll(d.words);
        return all;
    }

    /** 지금까지 모은 단서 = 단서를 받은 단어장 수 */
    public int clues() {
        int n = 0;
        for (Deck d : decks) if (d.cleared) n++;
        return n;
    }

    /** 마지막 대결에 나올 문제 수: 30문제, 단어가 적으면 있는 만큼 (단어마다 3문제) */
    public int bossQuestions() {
        int n = 0;
        for (Word w : allWords()) if (!w.en.isEmpty() && !w.ko.isEmpty()) n += 3;
        return Math.min(Quiz.BOSS, n);
    }

    /** 괴도를 만나러 갈 수 있는지 */
    public boolean bossOpen() { return clues() >= CLUES; }

    /** '따로 공부하기'에 들어 있는 문제 수 */
    public int missCount() {
        int n = 0;
        for (Word w : allWords()) if (!w.ko.isEmpty()) n += Integer.bitCount(w.miss & 7);
        return n;
    }

    /** 오늘 공부한 결과를 더한다. 연속 출석도 여기서 센다. */
    public void record(long today, int asked, int right) {
        int[] h = history.get(today);
        if (h == null) { h = new int[2]; history.put(today, h); }
        h[0] += asked;
        h[1] += right;
        if (lastDay != today) {
            streak = lastDay == today - 1 ? streak + 1 : 1;
            lastDay = today;
        }
    }

    /** 오늘 기준으로 이어지고 있는 연속 출석 일수 (어제까지 했으면 유지, 하루 넘게 쉬었으면 0) */
    public int liveStreak(long today) {
        return lastDay >= today - 1 ? streak : 0;
    }

    // ---------- 저장 ----------

    public String toJson() {
        StringBuilder b = new StringBuilder(4096);
        b.append("{\"hero\":").append(Json.quote(hero))
                .append(",\"named\":").append(named ? 1 : 0)
                .append(",\"bossWon\":").append(bossWon ? 1 : 0)
                .append(",\"bossTries\":").append(bossTries)
                .append(",\"streak\":").append(streak)
                .append(",\"lastDay\":").append(lastDay)
                .append(",\"timer\":").append(timer ? 1 : 0)
                .append(",\"sound\":").append(sound ? 1 : 0)
                .append(",\"intro\":").append(intro ? 1 : 0)
                .append(",\"nextId\":").append(nextId)
                .append(",\"history\":[");
        boolean first = true;
        for (Map.Entry<Long, int[]> e : history.entrySet()) {
            if (!first) b.append(',');
            first = false;
            b.append("{\"d\":").append(e.getKey()).append(",\"a\":").append(e.getValue()[0]).append(",\"r\":").append(e.getValue()[1]).append('}');
        }
        b.append("],\"decks\":[");
        for (int i = 0; i < decks.size(); i++) {
            Deck d = decks.get(i);
            if (i > 0) b.append(',');
            b.append("\n{\"id\":").append(d.id).append(",\"name\":").append(Json.quote(d.name))
                    .append(",\"cleared\":").append(d.cleared ? 1 : 0).append(",\"best\":").append(d.best).append(",\"plays\":").append(d.plays)
                    .append(",\"words\":[");
            for (int k = 0; k < d.words.size(); k++) {
                Word w = d.words.get(k);
                if (k > 0) b.append(',');
                b.append("\n{\"en\":").append(Json.quote(w.en)).append(",\"ko\":").append(Json.quote(w.ko))
                        .append(",\"right\":").append(w.right).append(",\"wrong\":").append(w.wrong)
                        .append(",\"miss\":").append(w.miss);
                if (!w.rel.isEmpty()) b.append(",\"rel\":").append(Json.quote(w.rel));
                b.append('}');
            }
            b.append("]}");
        }
        return b.append("]}").toString();
    }

    @SuppressWarnings("unchecked")
    public static Data fromJson(String text) {
        Data x = new Data();
        Object root = Json.parse(text);
        if (!(root instanceof Map)) return x;
        Map<String, Object> m = (Map<String, Object>) root;
        x.hero = Json.str(m, "hero");
        if (x.hero.equals("꼬마")) x.hero = "";            // 예전 버전의 기본 이름
        x.named = num(m, "named", x.hero.isEmpty() ? 0 : 1) == 1;
        x.bossWon = num(m, "bossWon", 0) == 1;
        x.bossTries = num(m, "bossTries", 0);
        x.streak = num(m, "streak", 0);
        x.lastDay = num(m, "lastDay", 0);
        x.timer = num(m, "timer", 0) == 1;
        x.sound = num(m, "sound", 1) == 1;
        x.intro = num(m, "intro", 1) == 1;
        x.nextId = Math.max(1, num(m, "nextId", 1));
        for (Map<String, Object> h : Json.list(m.get("history")))
            x.history.put((long) num(h, "d", 0), new int[] {num(h, "a", 0), num(h, "r", 0)});
        for (Map<String, Object> dm : Json.list(m.get("decks"))) {
            Deck d = new Deck();
            d.id = num(dm, "id", 0);
            d.name = Json.str(dm, "name");
            d.cleared = num(dm, "cleared", 0) == 1;
            d.best = num(dm, "best", 0);
            d.plays = num(dm, "plays", 0);
            for (Map<String, Object> wm : Json.list(dm.get("words"))) {
                Word w = new Word(Json.str(wm, "en"), Json.str(wm, "ko"));
                w.right = num(wm, "right", 0);
                w.wrong = num(wm, "wrong", 0);
                w.miss = num(wm, "miss", 0) & 7;
                w.rel = Json.str(wm, "rel");
                if (!w.en.isEmpty()) d.words.add(w);
            }
            x.decks.add(d);
            if (d.id >= x.nextId) x.nextId = d.id + 1;
        }
        return x;
    }

    private static int num(Map<String, Object> m, String k, int def) {
        Integer v = Json.integer(m, k);
        return v == null ? def : v;
    }
}
