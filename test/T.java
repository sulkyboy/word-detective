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
        // 실제 인식기가 준 기울기·꼭짓점이 든 자료 (시험 그림 ocr_test3, ocr_test4 를 가상 휴대폰에서 읽은 것)
        eq("ocr photo-like (with line geometry)", "measure=측정하다, 재다|deliver=배달하다|harbor=항구|protect=보호하다, 지키다|empty=비어 있는|repair=수리하다, 고치다|season=계절|", show(Lines.fromBoxes(load("boxes_photo_like_geo.txt"))));
        eq("ocr tilted 5.5 degrees", "feeling=느낌, 기분|kindness=친절, 다정함|pleased=기쁜, 만족한|worried=걱정하는|excited=신이 난, 들뜬|cheer up=기운을 내다, 격려하다|give up=포기하다|", show(Lines.fromBoxes(load("boxes_tilted.txt"))));
        eq("tilted related", "feeling:feel=느끼다|kindness:|pleased:pleasure=기쁨|worried:|excited:excitement=흥분|cheer up:|give up:|", rels(Lines.fromBoxes(load("boxes_tilted.txt"))));
        eq("photo-like geo related", "measure:measurement=측정|deliver:delivery=배달|harbor:|protect:protection=보호, 방어|empty:be empty of=이 없다|repair:repairman=수리공|season:|", rels(Lines.fromBoxes(load("boxes_photo_like_geo.txt"))));
        eq("name-first translation is not a related word", 0, Lines.related("Tom은 학교에 갔다").size());
        // 굵은 단어 글씨·품사 표시 둘·설명 상자가 있는 쪽 (ocr_test5): "Vote", "Victim" 으로 읽힌 것과 붙어 버린 "투표 투표하다" 를 바로잡는다
        eq("ocr page-like", "vote=투표, 투표하다|party=정당|gap=틈, 차이|justice=정의|crime=범죄|murder=살인|victim=희생자|", show(Lines.fromBoxes(load("boxes_page_like.txt"))));
        System.out.println("  (page-like 의 파생어) " + rels(Lines.fromBoxes(load("boxes_page_like.txt"))));
        // 기울여 찍은 사진: 줄의 기울기를 알면 반듯한 사진과 같은 결과가 나와야 한다
        String straightA = show(Lines.fromBoxes(load("boxes_photo_like.txt"))), straightB = show(Lines.fromBoxes(load("boxes_textbook.txt")));
        for (double deg : new double[] {-7, -4, -2, 2, 4, 7}) {
            eq("ocr photo-like tilted " + deg, straightA, show(Lines.fromBoxes(tilted(load("boxes_photo_like.txt"), deg, true))));
            eq("ocr textbook tilted " + deg, straightB, show(Lines.fromBoxes(tilted(load("boxes_textbook.txt"), deg, true))));
        }
        System.out.println("  (기울기 정보 없이 4도) " + show(Lines.fromBoxes(tilted(load("boxes_photo_like.txt"), 4, false))));
        // 꼭짓점으로 만든 덩어리: 기울기와 글자 높이
        Lines.Box cb = Lines.Box.of("abc", 0, 0, 200, 60, new int[] {0, 198, 196, -2}, new int[] {0, 20, 60, 40});
        eq("corner slope", 101, (int) Math.round(cb.slope * 1000)); eq("corner height", 40, cb.h);
        // 예문 해석이 뜻 자리에 걸린 경우: 가까운 뜻 줄을 고른다
        List<Lines.Box> mix = new ArrayList<Lines.Box>();
        mix.add(new Lines.Box("3041 worried", 100, 300, 420, 350)); mix.add(new Lines.Box("그는 그 시험을 많이 걱정했다.", 600, 305, 1200, 345));
        mix.add(new Lines.Box("@ 걱정하는", 600, 262, 820, 302)); mix.add(new Lines.Box("He was worried about the big test today.", 600, 350, 1300, 390));
        mix.add(new Lines.Box("3042 excited", 100, 520, 420, 570)); mix.add(new Lines.Box("@ 신이 난, 들뜬", 600, 522, 900, 566));
        mix.add(new Lines.Box("She was excited about the school picnic.", 600, 572, 1300, 612)); mix.add(new Lines.Box("그녀는 학교 소풍 때문에 들떠 있었다.", 600, 618, 1250, 654));
        eq("sentence is not a meaning", "worried=걱정하는|excited=신이 난, 들뜬|", show(Lines.fromBoxes(mix)));
        // 파생어 줄이 뜻 자리에 걸린 경우(satisfied 에 '만족'): 뜻 줄을 고르고, 파생어는 따로 붙여 둔다
        List<Lines.Box> der = new ArrayList<Lines.Box>();
        der.add(new Lines.Box("3051 satisfied", 100, 300, 430, 350)); der.add(new Lines.Box("O satisfaction n 만족  satisfactory @ 만족스러운", 600, 296, 1300, 340));
        der.add(new Lines.Box("@ 만족한", 600, 262, 800, 304)); der.add(new Lines.Box("3052 excited", 100, 520, 420, 570)); der.add(new Lines.Box("@ 신이 난, 들뜬", 600, 522, 900, 566));
        der.add(new Lines.Box("She was excited about the school picnic.", 600, 572, 1300, 612)); der.add(new Lines.Box("+ excitement (n) 흥분", 600, 660, 1000, 700));
        List<Word> dw = Lines.fromBoxes(der);
        eq("derived line is not the meaning", "satisfied=만족한|excited=신이 난, 들뜬|", show(dw));
        eq("related words", "satisfaction=만족|satisfactory=만족스러운", dw.get(0).rel); eq("related words 2", "excitement=흥분", dw.get(1).rel);
        eq("textbook related", "garden:|bridge:cross a bridge=다리를 건너다|borrow:|quiet:|neighbor:next-door neighbor=옆집 사람|weekend:|", rels(Lines.fromBoxes(load("boxes_textbook.txt"))));
        eq("photo-like related", "measure:measurement=측정|deliver:delivery=배달|harbor:|protect:protection=보호, 방어|empty:be empty of=이 없다|repair:repairman=수리공|season:|", rels(Lines.fromBoxes(load("boxes_photo_like.txt"))));
        // 단어를 예문과 견줘 바로잡기: 대문자로 읽힌 첫 글자, 숫자로 읽힌 글자, 붙어 버린 두 뜻
        List<Lines.Box> fx = new ArrayList<Lines.Box>();
        fx.add(new Lines.Box("ㅁ 4111 Vote", 80, 60, 300, 110)); fx.add(new Lines.Box("투표 투표하다", 520, 62, 800, 104));
        fx.add(new Lines.Box("The vote results will be shown on the board.", 520, 112, 1300, 152)); fx.add(new Lines.Box("그 투표 결과는 게시판에 나올 것이다.", 520, 160, 1100, 196));
        fx.add(new Lines.Box("O voter n 투표자", 520, 204, 800, 244));
        fx.add(new Lines.Box("4113 9aㅁ", 80, 360, 300, 410)); fx.add(new Lines.Box("@ 틈, 차이", 520, 362, 760, 404));
        fx.add(new Lines.Box("Mind the gap between the train and the platform.", 520, 412, 1320, 452)); fx.add(new Lines.Box("열차와 승강장 사이의 틈을 조심하세요.", 520, 460, 1100, 496));
        fx.add(new Lines.Box("+ age gap 나이 차이", 520, 504, 860, 544));
        fx.add(new Lines.Box("4115 Crime", 80, 660, 320, 710)); fx.add(new Lines.Box("@ 범죄 = sin", 520, 662, 800, 704));
        fx.add(new Lines.Box("Stealing is a serious crime in every country.", 520, 712, 1300, 752)); fx.add(new Lines.Box("도둑질은 어느 나라에서나 중대한 범죄이다.", 520, 760, 1150, 796));
        fx.add(new Lines.Box("4116 Korea", 80, 960, 320, 1010)); fx.add(new Lines.Box("@ 한국", 520, 962, 700, 1004));
        fx.add(new Lines.Box("My uncle lives in Korea with his family.", 520, 1012, 1250, 1052)); fx.add(new Lines.Box("내 삼촌은 가족과 함께 한국에 산다.", 520, 1060, 1100, 1096));
        fx.add(new Lines.Box("4117 a", 80, 1260, 260, 1310)); fx.add(new Lines.Box("@ 지도", 520, 1262, 700, 1304));
        fx.add(new Lines.Box("We looked at the map to find the station.", 520, 1312, 1250, 1352)); fx.add(new Lines.Box("우리는 역을 찾으려고 지도를 보았다.", 520, 1360, 1100, 1396));
        fx.add(new Lines.Box("O world map 세계 지도", 520, 1404, 860, 1444));
        eq("heads fixed from the example sentences", "vote=투표, 투표하다|gap=틈, 차이|crime=범죄|Korea=한국|map=지도|", show(Lines.fromBoxes(fx)));
        eq("twin meanings", "투표, 투표하다", Lines.twin("투표 투표하다")); eq("not twin", "이웃 사람", Lines.twin("이웃 사람"));

        // 정확한 답과, 함께 실린 낱말
        Word sat = dw.get(0);
        eq("loose answer ok", true, Judge.meaning(sat.ko, Arrays.asList("만족"))); eq("but not exact", false, Judge.exact(sat.ko, "만족")); eq("exact", true, Judge.exact(sat.ko, "만족한"));
        eq("related for", "[satisfaction]", Judge.relatedFor(sat, "만족").toString()); eq("related none", "[]", Judge.relatedFor(sat, "기쁨").toString());
        Data rd = new Data(); Deck rk = new Deck(); rk.id = 1; rk.words.add(sat); rd.decks.add(rk);
        eq("rel saved", sat.rel, Data.fromJson(rd.toJson()).decks.get(0).words.get(0).rel);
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
            Set<String> seen = new HashSet<String>(); int adjacent = 0;
            for (int i = 0; i < qs.size(); i++) {
                Quiz.Q q = qs.get(i);
                if (!seen.add(q.word.en + q.type)) eq("no duplicate", "unique", q.word.en + q.type);
                if (i > 0 && qs.get(i - 1).word == q.word) adjacent++;
                if (q.asker != Quiz.DAD && q.asker != Quiz.MOM) eq("only dad and mom ask", "dad or mom", "" + q.asker);
                if (i > 0 && qs.get(i - 1).asker == q.asker) eq("askers alternate", "alternate", "same twice at " + i);
            }
            eq("no same word in a row (seed " + seed + ")", 0, adjacent);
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
    /** 사진을 deg 도 기울여 찍은 것처럼: 줄마다 가운데를 돌리고, 감싸는 네모는 부풀린다. geometry=false 면 기울기 정보 없이 네모만 */
    static List<Lines.Box> tilted(List<Lines.Box> in, double deg, boolean geometry) {
        double t = Math.toRadians(deg), c = Math.cos(t), s = Math.sin(t);
        List<Lines.Box> out = new ArrayList<Lines.Box>();
        for (Lines.Box b : in) {
            double w = b.right - b.left, h = b.bottom - b.top, cx = (b.left + b.right) / 2.0, cy = (b.top + b.bottom) / 2.0;
            double nx = cx * c - cy * s + 400, ny = cx * s + cy * c + 50;
            double bw = Math.abs(w * c) + Math.abs(h * s), bh = Math.abs(w * s) + Math.abs(h * c);
            int l = (int) (nx - bw / 2), tp = (int) (ny - bh / 2), r = (int) (nx + bw / 2), bt = (int) (ny + bh / 2);
            out.add(geometry ? new Lines.Box(b.text, l, tp, r, bt, Math.tan(t), (int) nx, (int) ny, (int) h) : new Lines.Box(b.text, l, tp, r, bt));
        }
        return out;
    }

    static String rels(List<Word> ws) {
        StringBuilder b = new StringBuilder();
        for (Word w : ws) b.append(w.en).append(':').append(w.rel).append('|');
        return b.toString();
    }

    static List<Lines.Box> load(String file) {
        List<Lines.Box> out = new ArrayList<Lines.Box>();
        try {
            for (String l : new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(file)), "UTF-8").split("\n")) {
                if (!l.startsWith("box: ")) continue;
                int bar = l.indexOf(" | ");
                String[] n = l.substring(5, bar).split(",");
                int x0 = Integer.parseInt(n[0]), y0 = Integer.parseInt(n[1]), x1 = Integer.parseInt(n[2]), y1 = Integer.parseInt(n[3]);
                if (n.length >= 8) out.add(new Lines.Box(l.substring(bar + 3), x0, y0, x1, y1, Integer.parseInt(n[4]) / 10000.0, Integer.parseInt(n[5]), Integer.parseInt(n[6]), Integer.parseInt(n[7])));
                else out.add(new Lines.Box(l.substring(bar + 3), x0, y0, x1, y1));
            }
        } catch (Exception e) { throw new RuntimeException(e); }
        return out;
    }
}
