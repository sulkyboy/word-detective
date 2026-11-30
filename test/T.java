import java.util.*;
import kr.word.detective.core.*;

public class T {
    static int fails = 0;
    static void eq(String name, Object want, Object got) {
        if (!String.valueOf(want).equals(String.valueOf(got))) { fails++; System.out.println("FAIL " + name + "\n  want: " + want + "\n  got : " + got); }
    }
    static String show(List<Word> ws) { StringBuilder b = new StringBuilder(); for (Word w : ws) b.append(w.en).append('=').append(w.ko).append('|'); return b.toString(); }

    public static void main(String[] a) {
        // 붙여넣은 글
        eq("plain", "apple=사과|run=달리다, 뛰다|", show(Lines.fromText("1. apple 사과\n2. run  달리다, 뛰다\n")));
        eq("pron", "beautiful=아름다운|", show(Lines.fromText("03 beautiful [bjúːtəfəl] adj. 아름다운")));
        eq("two per line", "cat=고양이|dog=개|", show(Lines.fromText("cat 고양이   dog 개")));
        eq("next line", "library=도서관|", show(Lines.fromText("library\n도서관\n")));
        eq("phrase", "get up=일어나다|ice cream=아이스크림|", show(Lines.fromText("get up : 일어나다\nice cream - 아이스크림")));
        eq("header ignored", "book=책|", show(Lines.fromText("단어   뜻\nbook 책")));
        eq("garbled pron", "beautiful=아름다운|remember=기억하다|different=다른|", show(Lines.fromText("2 beautiful (bjuMtfXl) 아름다운\n6 remember [rimembrl 기억하다\n9 different [difXrXnt) 다른")));
        eq("title line", "apple=사과|", show(Lines.fromText("Day 1 영단어 테스트\n1 apple 사과")));
        eq("paren meaning", "drink=(물을) 마시다|", show(Lines.fromText("drink (물을) 마시다")));
        eq("korean only", "", show(Lines.fromText("이름:      반:")));
        eq("dup", "book=책|", show(Lines.fromText("book 책\nBook 책")));
        // 사진: 영어 칸과 뜻 칸이 따로 읽힌 경우
        List<Lines.Box> bx = new ArrayList<Lines.Box>();
        bx.add(new Lines.Box("사과", 400, 102, 480, 140));
        bx.add(new Lines.Box("apple", 100, 100, 220, 138));
        bx.add(new Lines.Box("banana", 100, 160, 240, 198));
        bx.add(new Lines.Box("바나나", 400, 163, 500, 200));
        bx.add(new Lines.Box("1", 40, 101, 60, 139));
        eq("boxes", "apple=사과|banana=바나나|", show(Lines.fromBoxes(bx)));

        // 사진: 예문이 딸린 교재 (왼쪽에 번호·문제 단어·발음기호, 오른쪽에 뜻·예문·해석)
        List<Lines.Box> tb = new ArrayList<Lines.Box>();
        tb.add(new Lines.Box("1051", 20, 540, 80, 570));
        tb.add(new Lines.Box("classroom", 105, 510, 360, 565));
        tb.add(new Lines.Box("n 교실", 500, 500, 630, 545));
        tb.add(new Lines.Box("[klæsrù:m]", 110, 575, 280, 610));
        tb.add(new Lines.Box("Two girls are cleaning the classroom.", 500, 560, 1240, 615));
        tb.add(new Lines.Box("두 명의 소녀가 교실을 청소하고 있다.", 500, 625, 1060, 665));
        tb.add(new Lines.Box("1052 chalk", 18, 745, 240, 800));
        tb.add(new Lines.Box("(n) 분필", 500, 735, 630, 780));
        tb.add(new Lines.Box("[tfo:k)", 108, 808, 196, 842));
        tb.add(new Lines.Box("The math teacher drew a triangle with chalk", 500, 800, 1430, 870));
        tb.add(new Lines.Box("a piece[stick] of chalk 분필 한 자루", 545, 990, 1210, 1040));
        tb.add(new Lines.Box("homework", 95, 1580, 380, 1635));
        tb.add(new Lines.Box("® 숙제 ⊟ assignment", 500, 1590, 950, 1635));
        tb.add(new Lines.Box("houmwark", 98, 1648, 300, 1680));
        tb.add(new Lines.Box("우리 영어 선생님은 항상 우리에게 숙제를 너무 많이 주신다.", 500, 1648, 1395, 1700));
        tb.add(new Lines.Box("Our English teacher always gives us too much", 500, 1660, 1440, 1640));
        tb.add(new Lines.Box("partner", 100, 1345, 290, 1395));
        tb.add(new Lines.Box("n 짝, 동료, 협력자", 500, 1345, 845, 1390));
        tb.add(new Lines.Box("Basic", 20, 420, 150, 470));
        tb.add(new Lines.Box("School", 345, 80, 670, 180));
        eq("textbook", "classroom=교실|chalk=분필|partner=짝, 동료, 협력자|homework=숙제|", show(Lines.fromBoxes(tb)));
        // 실제 사진에서 나온 모양: 체크 칸(□)이 '그'·'ㅁ' 으로 읽히고, 예문이 잘리고, 쪽 아래에 책 이름이 있다
        List<Lines.Box> ph = new ArrayList<Lines.Box>();
        ph.add(new Lines.Box("+ admission n 입장, 인정", 920, 70, 1440, 120));
        ph.add(new Lines.Box("Advanced", 390, 235, 660, 290));
        ph.add(new Lines.Box("그1036 evaluate", 355, 350, 725, 405));
        ph.add(new Lines.Box("0 평가하다", 910, 355, 1125, 400));
        ph.add(new Lines.Box("[ivæljuèit]", 488, 415, 655, 455));
        ph.add(new Lines.Box("The teacher used differ", 905, 430, 1450, 480));
        ph.add(new Lines.Box("reading skills.", 903, 495, 1185, 545));
        ph.add(new Lines.Box("그 교사는 학생들의 읽기 능력을 평", 900, 560, 1450, 610));
        ph.add(new Lines.Box("evaluation n 평가", 940, 635, 1310, 680));
        ph.add(new Lines.Box("ㅁ", 350, 742, 372, 764));
        ph.add(new Lines.Box("1037", 383, 738, 445, 768));
        ph.add(new Lines.Box("submit", 475, 728, 660, 780));
        ph.add(new Lines.Box("v 제출하다 · = hand in", 890, 742, 1345, 790));
        ph.add(new Lines.Box("[sabmit]", 478, 792, 612, 830));
        ph.add(new Lines.Box("I'm scheduled to submit a", 888, 812, 1440, 862));
        ph.add(new Lines.Box("나는 금요일까지 보고서를 제출할 예", 885, 878, 1450, 925));
        ph.add(new Lines.Box("□ 1040 absent", 322, 1560, 628, 1612));
        ph.add(new Lines.Box("@ 결석한 ↔ present 출석한", 852, 1578, 1378, 1630));
        ph.add(new Lines.Box("She was absent from school", 850, 1645, 1440, 1700));
        ph.add(new Lines.Box("be absent from ~에 결석하다", 888, 1772, 1440, 1830));
        ph.add(new Lines.Box("1039 instruct", 365, 1262, 660, 1312));
        ph.add(new Lines.Box("V 교수하다, 가르치다 learn", 865, 1285, 1450, 1345));
        ph.add(new Lines.Box("James 교수는 학생들에게 최선을 다하", 860, 1415, 1450, 1465));
        ph.add(new Lines.Box("216 Word Master 중등 실력", 275, 2372, 752, 2420));
        eq("photo", "evaluate=평가하다|submit=제출하다|instruct=교수하다, 가르치다|absent=결석한|", show(Lines.fromBoxes(ph)));
        eq("photo mode", "번호+단어+뜻", Lines.lastMode);
        // 번호 기준만으로: 예문이 한 줄뿐이라 교재로 보지 않는 경우에도 번호 줄은 찾는다
        List<Lines.Box> nb = new ArrayList<Lines.Box>();
        nb.add(new Lines.Box("D3040 empty", 237, 1584, 559, 1672)); nb.add(new Lines.Box("@비어 있는 + full 가득 찬", 798, 1607, 1333, 1671));
        nb.add(new Lines.Box("남3042", 217, 2223, 319, 2262)); nb.add(new Lines.Box("season", 349, 2240, 542, 2280)); nb.add(new Lines.Box("@ 계절", 775, 2236, 911, 2285));
        nb.add(new Lines.Box("[sí:zn]", 354, 2290, 454, 2323)); nb.add(new Lines.Box("216 My Word Book 중등 실력", 191, 2504, 806, 2570));
        nb.add(new Lines.Box("be empty of ~이 없다.", 842, 1811, 1275, 1872));
        eq("numbered", "empty=비어 있는|season=계절|", show(Lines.fromBoxes(nb)));
        eq("numbered mode", "번호+단어+뜻", Lines.lastMode);

        // 실제 글자 인식(ML Kit)이 시험 그림에서 돌려준 덩어리들 그대로
        eq("ocr photo-like", "measure=측정하다, 재다|deliver=배달하다|harbor=항구|protect=보호하다, 지키다|empty=비어 있는|repair=수리하다, 고치다|season=계절|", show(Lines.fromBoxes(load("boxes_photo_like.txt"))));
        eq("ocr textbook", "garden=정원, 뜰|bridge=다리|borrow=빌리다|quiet=조용한|neighbor=이웃, 이웃 사람|weekend=주말|", show(Lines.fromBoxes(load("boxes_textbook.txt"))));
        eq("textbook mode", "번호+단어+뜻", Lines.lastMode);
        Lines.fromBoxes(bx); eq("list mode", "목록", Lines.lastMode);
        eq("meaning only", "숙제", Lines.fromText("x").size() == 0 ? "숙제" : "");

        // 답 가리기
        eq("en", true, Judge.english("ice cream", Arrays.asList("Ice-cream")));
        eq("en wrong", false, Judge.english("apple", Arrays.asList("apply", "april")));
        eq("spell", true, Judge.spelling("apple", Arrays.asList("A P P L E")));
        eq("spell double", true, Judge.spelling("apple", Arrays.asList("a double p l e")));
        eq("spell wrong", false, Judge.spelling("apple", Arrays.asList("a p l e")));
        eq("ko", true, Judge.meaning("사과, 사죄", Arrays.asList("사죄")));
        eq("ko polite", true, Judge.meaning("달리다", Arrays.asList("달려", "달리다요")));
        eq("ko stem", true, Judge.meaning("행복한", Arrays.asList("행복하다")));
        eq("ko paren", true, Judge.meaning("(물을) 마시다", Arrays.asList("마시다")));
        eq("ko wrong", false, Judge.meaning("사과", Arrays.asList("배", "바나나")));
        eq("ko short", false, Judge.meaning("개", Arrays.asList("개나리")));
        eq("ko short ok", true, Judge.meaning("개", Arrays.asList("개")));

        // 문제 만들기: 단어 10개 → 30문제 (A·B·C 한 번씩, 중복 없음, 같은 단어가 바로 이어지지 않음)
        List<Word> pool = new ArrayList<Word>();
        String[][] src = {{"apple","사과"},{"book","책"},{"cat","고양이"},{"dog","개"},{"egg","달걀"},{"fish","물고기"},{"boy","소년"},{"girl","소녀"},{"run","달리다"},{"sky","하늘"},{"empty",""}};
        for (String[] s : src) pool.add(new Word(s[0], s[1]));
        for (int seed = 0; seed < 50; seed++) {
            List<Quiz.Q> qs = Quiz.forDeck(pool, new Random(seed));
            eq("30 questions", 30, qs.size());
            Set<String> seen = new HashSet<String>(); int sis = 0, adjacent = 0, sisRun = 0;
            for (int i = 0; i < qs.size(); i++) {
                Quiz.Q q = qs.get(i);
                if (!seen.add(q.word.en + q.type)) eq("no duplicate", "unique", q.word.en + q.type);
                if (i > 0 && qs.get(i - 1).word == q.word) adjacent++;
                if (q.asker == Quiz.SIS) { sis++; if (i > 0 && qs.get(i - 1).asker == Quiz.SIS) sisRun++; }
                if (q.asker != Quiz.SIS && i > 0 && qs.get(i - 1).asker != Quiz.SIS && qs.get(i - 1).asker == q.asker) eq("askers alternate", "alternate", "same twice at " + i);
            }
            eq("no same word in a row (seed " + seed + ")", 0, adjacent);
            eq("sis never twice in a row", 0, sisRun);
            eq("first is not sis", true, qs.get(0).asker != Quiz.SIS);
            if (sis > 10) eq("sis only sometimes", "<=10", sis);
        }
        // 힌트 수: 20%, 올림
        eq("hints 30", 6, Quiz.hints(30)); eq("hints 3", 1, Quiz.hints(3)); eq("hints 12", 3, Quiz.hints(12)); eq("hints 15", 3, Quiz.hints(15)); eq("hints 0", 0, Quiz.hints(0));
        // 통과 기준 80%
        eq("pass 24/30", true, Quiz.passed(24, 30)); eq("fail 23/30", false, Quiz.passed(23, 30)); eq("pct", 76, Quiz.percent(23, 30));
        // 힌트 내용
        Quiz.Q qa = null, qc = null;
        for (Quiz.Q q : Quiz.forDeck(pool, new Random(1))) { if (q.word.en.equals("apple") && q.type == Quiz.A) qa = q; if (q.word.en.equals("apple") && q.type == Quiz.C) qc = q; }
        eq("hint A", "사 ○", Quiz.hint(qa)); eq("hint C", "a _ _ _ _", Quiz.hint(qc));
        // 따로 공부하기: 틀린 문제만
        pool.get(0).miss = Quiz.bit(Quiz.A) | Quiz.bit(Quiz.C); pool.get(3).miss = Quiz.bit(Quiz.B);
        List<Quiz.Q> rv = Quiz.forReview(pool, new Random(2));
        eq("review size", 3, rv.size());
        // 마지막 대결: 30문제, 중복 없음, 틀린 문제 포함
        List<Word> many = new ArrayList<Word>();
        for (int i = 0; i < 40; i++) { Word w = new Word("word" + (char) ('a' + i % 26) + i, "뜻" + i); if (i < 5) w.miss = 7; many.add(w); }
        List<Quiz.Q> boss = Quiz.forBoss(many, Quiz.BOSS, new Random(3));
        Set<String> bs = new HashSet<String>(); int missed = 0;
        for (Quiz.Q q : boss) { bs.add(q.word.en + q.type); if ((q.word.miss & Quiz.bit(q.type)) != 0) missed++; }
        eq("boss size", 30, boss.size()); eq("boss unique", 30, bs.size()); eq("boss has missed ones", true, missed >= 10);
        eq("boss small pool", 6, Quiz.forBoss(pool.subList(0, 2), Quiz.BOSS, new Random(4)).size());

        // 저장하고 다시 읽기, 단서
        Data d = new Data(); d.hero = "민\"지"; d.named = true; d.intro = false;
        for (int i = 0; i < 3; i++) { Deck dk = new Deck(); dk.id = d.nextId++; dk.name = "Day " + (i + 1); dk.words.addAll(pool); dk.cleared = i < 2; dk.best = 70 + i * 10; dk.plays = i; d.decks.add(dk); }
        d.record(200, 30, 25); d.record(201, 30, 30); d.record(203, 30, 10);
        Data e = Data.fromJson(d.toJson());
        eq("roundtrip", d.toJson(), e.toJson());
        eq("clues", 2, e.clues()); eq("boss closed", false, e.bossOpen()); eq("streak", 1, e.streak); eq("live streak", 0, e.liveStreak(205));
        eq("ready", 10, e.decks.get(0).ready()); eq("miss count", 9, e.missCount());
        eq("default hero", "나은 탐정", new Data().heroName()); eq("old default name", "나은 탐정", Data.fromJson("{\"hero\":\"꼬마\"}").heroName());
        Data full = new Data(); for (int i = 0; i < Data.CLUES; i++) { Deck dk = new Deck(); dk.cleared = true; full.decks.add(dk); }
        eq("boss open", true, full.bossOpen());
        System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
    }
    static List<Lines.Box> load(String file) {
        List<Lines.Box> out = new ArrayList<Lines.Box>();
        try {
            for (String l : new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(file)), "UTF-8").split("\n")) {
                if (!l.startsWith("box: ")) continue;
                int bar = l.indexOf(" | ");
                String[] n = l.substring(5, bar).split(",");
                out.add(new Lines.Box(l.substring(bar + 3), Integer.parseInt(n[0]), Integer.parseInt(n[1]), Integer.parseInt(n[2]), Integer.parseInt(n[3])));
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }
}
