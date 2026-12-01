package kr.word.detective.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 사진에서 읽은 글자 줄(또는 붙여넣은 글)을 '영어 단어 – 한국어 뜻' 짝으로 바꾼다. */
public final class Lines {
    private Lines() {}

    /**
     * 사진 속 글자 한 줄과 그 위치.
     * left~bottom 은 줄을 감싸는 반듯한 네모다. 사진이 기울면 긴 줄일수록 이 네모가 위아래로 부풀어 다른 줄과 겹치므로,
     * 줄 묶기에는 글자 줄의 실제 기울기(slope)·가운데(cx, cy)·글자 높이(h)를 쓴다.
     */
    public static final class Box {
        public final String text;
        public final int left, top, right, bottom;
        /** 줄의 기울기: 오른쪽으로 1 갈 때 아래로 내려가는 양 */
        public final double slope;
        public final int cx, cy, h;
        double tilt;      // 이 줄 근처의 사진 기울기 (rows 에서 잰다)

        public Box(String text, int left, int top, int right, int bottom) {
            this(text, left, top, right, bottom, 0, (left + right) / 2, (top + bottom) / 2, bottom - top);
        }

        public Box(String text, int left, int top, int right, int bottom, double slope, int cx, int cy, int h) {
            this.text = text; this.left = left; this.top = top; this.right = right; this.bottom = bottom;
            this.slope = slope; this.cx = cx; this.cy = cy; this.h = h;
        }

        /** 네 꼭짓점(왼쪽 위, 오른쪽 위, 오른쪽 아래, 왼쪽 아래 — 글자가 읽히는 방향 기준)으로 만든다 */
        public static Box of(String text, int left, int top, int right, int bottom, int[] xs, int[] ys) {
            if (xs == null || ys == null || xs.length != 4 || ys.length != 4) return new Box(text, left, top, right, bottom);
            double dx = xs[1] - xs[0], dy = ys[1] - ys[0];
            if (dx <= 0 || Math.abs(dy) > dx * 0.5) return new Box(text, left, top, right, bottom);     // 세로로 선 글자 따위: 네모 그대로
            int h = (int) Math.round(Math.hypot(xs[3] - xs[0], ys[3] - ys[0]));
            if (h <= 0) return new Box(text, left, top, right, bottom);
            return new Box(text, left, top, right, bottom, dy / dx, (xs[0] + xs[1] + xs[2] + xs[3]) / 4, (ys[0] + ys[1] + ys[2] + ys[3]) / 4, h);
        }

        int mid() { return cy; }
    }

    /**
     * 사진에서 읽은 글자 덩어리들을 단어–뜻 짝으로.
     * 같은 높이에 있는 덩어리들을 한 줄로 모은 다음(영어 칸과 뜻 칸이 따로 읽히기 때문),
     *  - 첫 번째 기준: [번호] [영어 단어] … [한글 뜻] 줄 (지금 쓰는 교재의 모양)
     *  - 예문이 딸린 교재 모양이면: 왼쪽 칸의 문제 단어와 그 줄의 뜻도 가져온다 (예문·해석·발음기호는 버림)
     *  - 단어와 뜻만 나란히 적힌 목록이면: 줄마다 짝을 찾는다
     */
    public static List<Word> fromBoxes(List<Box> boxes) {
        lastBoxes = new ArrayList<Box>(boxes);
        List<List<Box>> rows = rows(boxes);
        List<String> lines = new ArrayList<String>();
        for (List<Box> row : rows) {
            StringBuilder s = new StringBuilder();
            for (Box b : row) s.append(s.length() > 0 ? "  " : "").append(b.text);
            lines.add(s.toString());
        }
        // 첫 번째 기준: 왼쪽부터 [번호] [영어 단어] 가 있고 그 오른쪽에 한글 뜻이 있는 줄
        List<Hit> hits = numbered(rows, boxes);
        boolean byNumber = hits.size() >= 2;
        // 두 번째 기준(예문이 딸린 교재): 왼쪽 칸의 문제 단어. 번호가 잘렸거나 안 읽힌 단어를 채운다
        if (hasSentences(boxes)) {
            List<Hit> more = headwords(rows, boxes);
            if (!byNumber && more.size() >= 2) hits.clear();
            if (byNumber || more.size() >= 2) {
                for (Hit h : more) {
                    boolean dup = false;
                    for (Hit o : hits) if (o.row == h.row || o.word.en.equalsIgnoreCase(h.word.en)) dup = true;
                    if (!dup) hits.add(h);
                }
            }
        }
        if (hits.size() >= 2) {
            Collections.sort(hits, new Comparator<Hit>() {
                public int compare(Hit x, Hit y) { return x.row - y.row; }
            });
            refineHeads(hits, rows);
            attachRelated(hits, rows);
            List<Word> w = new ArrayList<Word>();
            for (Hit h : hits) w.add(h.word);
            lastLines = lines;
            lastMode = byNumber ? "번호+단어+뜻" : "교재(왼쪽 단어만)";
            return uniq(w);
        }
        List<Word> out = fromLines(lines);
        lastMode = "목록";
        return out;
    }

    /**
     * 같은 높이의 덩어리끼리 한 줄로 묶는다. 줄 안에서는 왼쪽부터.
     * 사진이 기울어 있으면 오른쪽 칸이 왼쪽 칸보다 위나 아래로 밀리므로, 근처 긴 줄들의 기울기만큼 편 높이로 견준다:
     * 한 덩어리의 가운데를 그 기울기대로 옆으로 옮겼을 때, 다른 덩어리의 가운데와 글자 높이의 절반 안에 있으면 같은 줄.
     */
    static List<List<Box>> rows(List<Box> boxes) {
        measureTilt(boxes);
        List<Box> sorted = new ArrayList<Box>(boxes);
        Collections.sort(sorted, new Comparator<Box>() {
            public int compare(Box a, Box b) { return Double.compare(a.cy - a.tilt * a.cx, b.cy - b.tilt * b.cx); }
        });
        List<List<Box>> rows = new ArrayList<List<Box>>();
        for (Box b : sorted) {
            List<Box> hit = null;
            for (int i = rows.size() - 1; i >= 0 && i >= rows.size() - 3 && hit == null; i--) {
                for (Box o : rows.get(i)) {
                    boolean apart = b.right <= o.left || o.right <= b.left;     // 옆으로 나란한 것만 (위아래로 겹친 글은 다른 줄)
                    if (apart && level(b, o) * 2 <= Math.max(b.h, o.h) && Math.max(b.h, o.h) > 0) { hit = rows.get(i); break; }
                }
            }
            if (hit == null) { hit = new ArrayList<Box>(); rows.add(hit); }
            hit.add(b);
        }
        for (List<Box> row : rows) {
            Collections.sort(row, new Comparator<Box>() {
                public int compare(Box a, Box b) { return a.left - b.left; }
            });
        }
        return rows;
    }

    /** 두 덩어리의 높이 차이 (사진의 기울기를 편 뒤) */
    private static double level(Box a, Box b) {
        double s = (a.tilt + b.tilt) / 2;
        return Math.abs(b.cy - (a.cy + s * (b.cx - a.cx)));
    }

    /** 덩어리마다 그 근처의 사진 기울기를 잰다: 세로로 가까운 긴 줄 일곱 개의 기울기 가운데값 (짧은 덩어리의 기울기는 믿을 수 없다) */
    private static void measureTilt(List<Box> boxes) {
        final List<Box> longs = new ArrayList<Box>();
        for (Box b : boxes) if (b.h > 0 && b.right - b.left >= b.h * 4) longs.add(b);
        for (final Box b : boxes) {
            if (longs.isEmpty()) { b.tilt = 0; continue; }
            List<Box> near = new ArrayList<Box>(longs);
            Collections.sort(near, new Comparator<Box>() {
                public int compare(Box x, Box y) { return Math.abs(x.cy - b.cy) - Math.abs(y.cy - b.cy); }
            });
            List<Double> ss = new ArrayList<Double>();
            for (int i = 0; i < near.size() && i < 7; i++) ss.add(near.get(i).slope);
            Collections.sort(ss);
            b.tilt = ss.get(ss.size() / 2);
        }
    }

    /** 영어 문장(낱말 5개 이상)이 두 줄 넘게 있으면 예문이 딸린 교재로 본다 */
    private static boolean hasSentences(List<Box> boxes) {
        int n = 0;
        for (Box b : boxes) {
            int words = 0;
            Matcher m = Pattern.compile("[A-Za-z]{2,}|\\b[aI]\\b").matcher(b.text);
            while (m.find()) words++;
            if (words >= 5) n++;
        }
        return n >= 2;
    }

    /** 찾은 단어와 그 단어가 있던 줄 (사진의 위에서 아래 순서를 지키려고) */
    private static final class Hit {
        final Word word;
        final int row;
        final Box head;      // 문제 단어가 적힌 덩어리
        final String raw;    // 번호 뒤에 읽힌 글자 그대로 (잘못 읽힌 단어를 예문과 견줘 바로잡을 때 쓴다)
        Hit(Word word, int row, Box head, String raw) { this.word = word; this.row = row; this.head = head; this.raw = raw; }
    }

    private static final Pattern NUMBER_HEAD = Pattern.compile("^[^0-9]{0,8}?\\d{3,4}[\\)\\].:]?\\s*(.*)$");

    /**
     * 번호 기준: 줄의 왼쪽부터 [번호 3~4자리] [영어 단어] 가 오고, 그 오른쪽 덩어리에 한글 뜻이 있다.
     *   "3036 measure   ⓥ 측정하다, 재다"  →  measure = 측정하다, 재다
     * 번호 앞의 체크 칸(□)이 '그'·'ㅁ'·'D' 따위로 읽힌 것은 건너뛴다. 예문·해석·발음기호·파생어 줄에는 번호가 없어서 걸리지 않는다.
     */
    private static List<Hit> numbered(List<List<Box>> rows, List<Box> all) {
        List<Hit> out = new ArrayList<Hit>();
        for (int r = 0; r < rows.size(); r++) {
            List<Box> row = rows.get(r);
            int i = 0;
            while (i < row.size()) {        // 번호 앞의 짧은 잡티(체크 칸)는 건너뛴다
                String t = row.get(i).text.trim();
                if (t.matches(".*[0-9].*") || t.length() > 3 || (hasLatin(t) && t.length() > 2)) break;     // 'D'·'ㅁ'·'그' 같은 한두 글자는 잡티
                i++;
            }
            if (i >= row.size()) continue;
            Matcher m = NUMBER_HEAD.matcher(row.get(i).text.trim());
            if (!m.find()) continue;
            String after = m.group(1).trim();
            int headBox = i;
            if (after.isEmpty()) {          // 번호와 단어가 따로 읽힌 경우
                headBox = i + 1;
                if (headBox >= row.size()) continue;
                after = row.get(headBox).text.trim();
            }
            if (isPronunciation(after)) continue;
            int[] hw = headWord(after);
            // 단어의 첫 글자가 숫자로 읽힌 경우("9ap" ← gap)는 받아 두었다가 예문과 견줘 바로잡는다 (refineHeads)
            boolean digitHead = hw != null && hw[0] > 0 && hw[0] <= 2 && after.substring(0, hw[0]).matches("[0-9]+");
            if (hw == null || (hw[0] != 0 && !digitHead)) continue;
            String en = english(after.substring(digitHead ? hw[0] : 0, hw[1]));
            if (digitHead && en.isEmpty()) en = after.substring(hw[0], hw[1]).trim();
            if (en.isEmpty() || en.split(" ").length > 3) continue;
            if (firstHangul(after.substring(hw[1])) >= 0) continue;   // 단어에 한글이 바로 붙은 줄은 뜻 칸이 아니다 (쪽 번호 + 책 이름)
            StringBuilder rest = new StringBuilder();
            for (int k = headBox + 1; k < row.size(); k++) rest.append("  ").append(row.get(k).text);
            String ko = meaningOnly(rest.toString());
            Box head = row.get(headBox), first = null;      // first: 같은 줄에서 한글이 든 첫 덩어리
            for (int k = headBox + 1; k < row.size() && first == null; k++) if (firstHangul(row.get(k).text) >= 0) first = row.get(k);
            boolean wrong = first != null && sentence(first.text);                  // 예문의 해석이 걸렸다
            boolean weak = first != null && !wrong && !meaningLike(first.text);     // 영어 낱말 뒤에 한글이 오는 덩어리(파생어 줄 따위)
            if (ko.isEmpty() || wrong || weak) {
                // 같은 줄에서 뜻을 못 찾았거나 엉뚱한 줄이 걸렸다: 단어 오른쪽에서 높이가 가장 가까운 '뜻 모양' 줄을 찾는다
                Box best = null;
                double bestGap = 0;
                for (Box b : all) {
                    if (b.left < head.right || !meaningLike(b.text) || sentence(b.text) || meaningOnly(b.text).isEmpty()) continue;
                    double gap = level(head, b);
                    if (gap > Math.max(head.h, b.h)) continue;
                    if (best == null || gap < bestGap) { best = b; bestGap = gap; }
                }
                ko = best != null ? meaningOnly(best.text) : wrong ? "" : ko;
            }
            if (!ko.isEmpty()) out.add(new Hit(new Word(en, ko), r, head, after));
        }
        return out;
    }

    /** 뜻이 적힌 줄의 모양: 품사 표시(ⓝ ⓥ 가 '@', '(n)' 따위로 읽힌 것) 몇 글자 뒤에 바로 한글이 온다. 영어 낱말이 먼저 나오면 아니다 */
    private static boolean meaningLike(String text) {
        int h = firstHangul(text);
        return h >= 0 && h <= 4 && !Pattern.compile("[A-Za-z]{2,}").matcher(text.substring(0, h)).find();
    }

    /**
     * 파생어 줄("⊕ satisfaction ⓝ 만족  satisfactory ⓐ 만족스러운")에서 낱말–뜻 짝들을 떼어 낸다. 그런 줄이 아니면 빈 목록.
     * 예문(영어 낱말이 여럿이고 한글이 없음)과 해석(한글이 먼저)은 걸리지 않는다.
     */
    public static List<Word> related(String raw) {
        List<Word> out = new ArrayList<Word>();
        String t = raw.trim();
        int[] hw = headWord(t);
        if (hw == null || hw[0] > 3 || firstHangul(t) < 0) return out;
        List<String> keep = lastLines;
        List<String> one = new ArrayList<String>();
        one.add(t.substring(hw[0]).replaceFirst("^[A-Za-z0-9]\\s+(?=[A-Za-z]{2,})", ""));      // ⊕ 가 'O'·'e' 한 글자로 읽힌 것
        List<Word> ws = fromLines(one);
        lastLines = keep;
        for (Word w : ws) {
            // 뜻이 세 낱말을 넘거나, 이름 뒤에 '○○은/는/이/가' 가 오면 낱말 뜻이 아니라 문장이다 (이름으로 시작하는 해석: "Miller 선장은 겨울마다 …")
            String[] kw = w.ko.split(" ");
            if (w.ko.isEmpty() || w.en.split(" ").length > 3 || kw.length > 3) continue;
            if (Character.isUpperCase(w.en.charAt(0)) && kw.length >= 2 && kw[0].matches(".*[은는이가]$")) continue;
            w.en = w.en.replaceAll("\\s+[A-Za-z]$", "");      // 품사 표시(ⓥ)가 'O' 같은 한 글자로 읽혀 붙은 것
            if (w.en.matches(".*[a-z][A-Z].*")) w.en = w.en.toLowerCase(java.util.Locale.US);      // "meaSurement" 처럼 잘못 읽힌 대문자
            out.add(w);
        }
        return out;
    }

    private static final String STOP = "|the|and|for|are|was|were|will|with|that|this|have|has|had|his|her|she|him|they|them|you|not|but|all|can|its|from|who|what|when|there|their|our|out|one|any|very|into|only|more|most|some|than|then|been|being|would|should|could|about|after|before|between|where|which|while|your|is|a|an|in|of|to|on|at|it|he|be|as|by|or|we|do|so|if|no|up|my|me|i|";

    /**
     * 문제 단어를 그 단어의 예문·파생어 줄과 견줘 바로잡는다. 교재에서는 예문에 그 단어가 그대로 나오기 때문이다.
     *  - 소문자를 대문자로 읽은 것: "Vote", "Crime" → 예문에 소문자로 나오면 소문자로
     *  - 글자를 잘못 읽은 것: "9a?"(gap) → 예문·파생어 줄에서 가장 비슷한 낱말로
     */
    private static void refineHeads(List<Hit> hits, List<List<Box>> rows) {
        for (int i = 0; i < hits.size(); i++) {
            Hit h = hits.get(i);
            if (h.head == null || h.word.en.contains(" ")) continue;
            int end = i + 1 < hits.size() ? hits.get(i + 1).row : Math.min(rows.size(), h.row + 7);
            List<String> words = new ArrayList<String>();      // 이 단어 칸(오른쪽)에 나온 영어 낱말들, 읽힌 대소문자 그대로
            for (int r = h.row; r < end; r++) {
                for (Box b : rows.get(r)) {
                    if (b == h.head || b.left < h.head.right) continue;
                    Matcher m = Pattern.compile("[A-Za-z]{2,}").matcher(b.text);
                    while (m.find()) words.add(m.group());
                }
            }
            if (words.isEmpty()) continue;
            String en = h.word.en, low = en.toLowerCase(java.util.Locale.US);
            // 잘못 읽힌 낱말인지: 한두 글자뿐이거나, 읽힌 글자에 숫자·다른 글자가 섞여 있다
            String token = h.raw == null ? "" : h.raw.trim().split("\\s+")[0];
            boolean odd = en.length() <= 2 || (token.matches(".*[A-Za-z].*") && token.matches(".*[^A-Za-z'\\-].*"));
            if (odd) {
                String pat = pattern(token);
                String best = null;
                double bestScore = 0;
                for (String w : words) {
                    String lw = w.toLowerCase(java.util.Locale.US);
                    if (lw.length() < 3 || STOP.contains("|" + lw + "|")) continue;
                    double d = pat.isEmpty() ? 9 : distance(pat, lw);
                    if (d > (lw.length() <= 4 ? 1 : 2)) continue;
                    int count = 0;
                    for (String o : words) if (o.equalsIgnoreCase(lw)) count++;
                    double score = 10 - d * 3 + count;      // 더 비슷하고, 더 여러 번 나온 낱말
                    if (best == null || score > bestScore) { best = lw; bestScore = score; }
                }
                if (best == null && en.length() <= 2) {
                    // 견줄 글자가 거의 없으면: 예문과 파생어 줄에 두 번 넘게 나오는 낱말
                    int top = 1;
                    for (String w : words) {
                        String lw = w.toLowerCase(java.util.Locale.US);
                        if (lw.length() < 3 || STOP.contains("|" + lw + "|")) continue;
                        int count = 0;
                        for (String o : words) if (o.equalsIgnoreCase(lw)) count++;
                        if (count > top) { top = count; best = lw; }
                    }
                }
                if (best != null) { h.word.en = best; continue; }
            }
            // 대문자로 읽힌 첫 글자: 예문에 소문자로 나오면 소문자가 맞다
            if (Character.isUpperCase(en.charAt(0)) && en.substring(1).equals(en.substring(1).toLowerCase(java.util.Locale.US))) {
                boolean lower = false, upper = false;
                for (int k = 0; k < words.size(); k++) {
                    String w = words.get(k);
                    if (!w.toLowerCase(java.util.Locale.US).startsWith(low)) continue;
                    if (Character.isLowerCase(w.charAt(0))) lower = true; else upper = true;
                }
                if (lower || !upper) h.word.en = lower ? low : en;
            }
        }
    }

    /** 잘못 읽힌 글자를 견주기 좋게: 글자처럼 생긴 숫자는 글자로(9→g, 0→o, 1→l, 5→s …), 그 밖의 글자는 '?'(아무 글자) */
    private static String pattern(String token) {
        StringBuilder b = new StringBuilder();
        String digits = "olzeasbtbg";      // 0 1 2 3 4 5 6 7 8 9
        for (char c : token.toLowerCase(java.util.Locale.US).toCharArray()) {
            if (c >= 'a' && c <= 'z') b.append(c);
            else if (c >= '0' && c <= '9') b.append(digits.charAt(c - '0'));
            else if (c != '\'' && c != '-' && c != '.' && c != ',') b.append('?');
        }
        return b.toString();
    }

    /** 두 낱말이 얼마나 다른지 (고쳐야 하는 글자 수). '?' 는 어떤 글자와도 같다고 본다 */
    private static double distance(String a, String b) {
        double[][] d = new double[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) d[i][0] = i;
        for (int j = 0; j <= b.length(); j++) d[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                double same = a.charAt(i - 1) == b.charAt(j - 1) || a.charAt(i - 1) == '?' ? 0 : 1;
                d[i][j] = Math.min(d[i - 1][j - 1] + same, Math.min(d[i - 1][j], d[i][j - 1]) + 1);
            }
        }
        return d[a.length()][b.length()];
    }

    /** 찾은 단어마다, 그 아래(다음 단어 전까지)에 실린 파생어들을 붙여 둔다 — 답을 확인할 때 "'만족'은 satisfaction" 처럼 알려 주려고 */
    private static void attachRelated(List<Hit> hits, List<List<Box>> rows) {
        for (int i = 0; i < hits.size(); i++) {
            Hit h = hits.get(i);
            int end = i + 1 < hits.size() ? hits.get(i + 1).row : Math.min(rows.size(), h.row + 7);
            StringBuilder rel = new StringBuilder();
            for (int r = h.row; r < end; r++) {
                for (Box b : rows.get(r)) {
                    if (b == h.head || (h.head != null && b.left < h.head.right)) continue;
                    for (Word w : related(b.text)) {
                        if (w.en.equalsIgnoreCase(h.word.en)) continue;
                        rel.append(rel.length() > 0 ? "|" : "").append(w.en.replace('|', ' ').replace('=', ' ')).append('=').append(w.ko.replace('|', ' ').replace('=', ' '));
                    }
                }
            }
            h.word.rel = rel.toString();
        }
    }

    /** 낱말 뜻이 아니라 문장(예문의 해석)처럼 보이는지: 세 낱말 이상이고 마침표·물음표·느낌표로 끝난다 */
    private static boolean sentence(String raw) {
        String t = raw.trim();
        return t.matches(".*[.?!。][\"'”’)]*$") && t.split("\\s+").length >= 3;
    }

    /** 교재 모양: 왼쪽 칸에서 시작하는 짧은 영어(문제 단어)와, 같은 줄 오른쪽의 한글 뜻 */
    private static List<Hit> headwords(List<List<Box>> rows, List<Box> boxes) {
        List<Integer> lefts = new ArrayList<Integer>();
        int maxRight = 0;
        for (Box b : boxes) {
            if (firstHangul(b.text) < 0 && !hasLatin(b.text)) continue;    // 숫자·기호만 있는 덩어리는 빼고 잰다
            lefts.add(b.left);
            maxRight = Math.max(maxRight, b.right);
        }
        if (lefts.isEmpty()) return new ArrayList<Hit>();
        Collections.sort(lefts);
        int minLeft = lefts.get(lefts.size() / 10);      // 맨 왼쪽 몇 개(쪽 번호, 잘못 읽힌 얼룩)에 휘둘리지 않게
        int limit = minLeft + (maxRight - minLeft) * 28 / 100;       // 왼쪽 칸의 범위
        List<Hit> out = new ArrayList<Hit>();
        Box above = null;      // 바로 앞에서 찾은 문제 단어의 자리
        for (int r = 0; r < rows.size(); r++) {
            List<Box> row = rows.get(r);
            for (int i = 0; i < row.size(); i++) {
                Box b = row.get(i);
                if (!hasLatin(b.text)) {
                    if (b.left > limit) break;      // 오른쪽 칸에서 시작하는 줄(해석 따위)
                    continue;                       // 번호, 체크 칸(□ 가 '그'·'ㅁ'·'남' 으로 읽히기도 한다)
                }
                if (b.text.trim().length() <= 2 && !b.text.matches(".*[0-9].*")) continue;      // 체크 칸이 'D' 따위 한두 글자로 읽힌 것
                if (b.left > limit || isPronunciation(b.text)) break;
                // 문제 단어 바로 밑에 붙어 있는 줄은 발음기호다 (대괄호가 안 읽혀 영어처럼 보일 때)
                if (above != null && b.top - above.bottom < (above.bottom - above.top) * 8 / 10
                        && b.top > above.top && b.left < above.right && above.left < b.right) break;
                String text = clean(b.text);
                int[] hw = headWord(text);
                if (hw == null) break;
                String en = english(text.substring(hw[0], hw[1]));
                if (en.isEmpty() || isHeader(en) || en.split(" ").length > 3) break;
                if (SECTIONS.contains("|" + en.toLowerCase(java.util.Locale.US) + "|")) break;      // 구역 이름 (Idioms, Advanced …)
                // 뜻: 같은 줄에서 오른쪽 칸에 있는 덩어리들의 처음 한글부터 (왼쪽 칸에 붙어 있는 한글은 쪽 아래 책 이름 따위)
                StringBuilder rest = new StringBuilder();
                for (int k = i + 1; k < row.size(); k++) if (row.get(k).left > limit) rest.append("  ").append(row.get(k).text);
                String ko = meaningOnly(rest.toString());
                if (!ko.isEmpty()) { out.add(new Hit(new Word(en, ko), r, b, text)); above = b; }
                break;
            }
        }
        return out;
    }

    private static boolean hasLatin(String s) {
        for (int i = 0; i < s.length(); i++) if (latin(s.charAt(i))) return true;
        return false;
    }

    /** 발음기호 줄인지: 대괄호·빗금으로 시작하거나 발음기호 글자(æ ə ː 따위)가 들어 있다 */
    private static boolean isPronunciation(String s) {
        String t = s.trim();
        if (t.startsWith("[") || t.startsWith("/") || t.startsWith("(") || t.endsWith("]") || t.endsWith(")")) return true;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if ((c >= 0x00C0 && c <= 0x024F) || (c >= 0x0250 && c <= 0x036F) || c == 0x03B8) return true;
        }
        return false;
    }

    /** "ⓝ 숙제 ⊟ assignment" → "숙제": 처음 한글부터, 영어 낱말이나 기호가 나오기 전까지 */
    static String meaningOnly(String s) {
        int h = firstHangul(s);
        if (h < 0) return "";
        if (h > 0 && s.charAt(h - 1) == '(') h--;
        String t = s.substring(h);
        Matcher m = Pattern.compile("[A-Za-z]{2,}|[⊟⊕⊖⊜☰≡=↔←→▶◀■□●◎]|\\s{2,}[^\\uAC00-\\uD7A3(\\s]").matcher(t);
        if (m.find()) t = t.substring(0, m.start());
        return twin(korean(t));
    }

    /** "투표 투표하다" → "투표, 투표하다": 품사 표시(ⓝ ⓥ)가 안 읽혀 두 뜻이 붙은 것. 둘째 낱말이 첫째 낱말로 시작할 때만 나눈다 */
    public static String twin(String ko) {
        String[] p = ko.split(" ");
        if (p.length == 2 && p[0].length() >= 2 && p[1].length() > p[0].length() && p[1].startsWith(p[0])) return p[0] + ", " + p[1];
        return ko;
    }

    private static List<Word> uniq(List<Word> in) {
        List<Word> out = new ArrayList<Word>();
        for (Word w : in) {
            boolean dup = false;
            for (Word u : out) if (u.en.equalsIgnoreCase(w.en)) { dup = true; if (u.ko.isEmpty()) u.ko = w.ko; }
            if (!dup) out.add(w);
        }
        return out;
    }

    public static List<Word> fromText(String text) {
        lastBoxes = new ArrayList<Box>();      // 사진에서 읽은 것이 아니다
        lastMode = "";
        List<String> lines = new ArrayList<String>();
        for (String l : text.split("\\r?\\n")) lines.add(l);
        return fromLines(lines);
    }

    /** 마지막 사진에서 읽은 덩어리들을 글로 적는다 (인식이 틀렸을 때 복사해서 보내면 같은 상황을 다시 만들어 볼 수 있다) */
    public static String dump() {
        StringBuilder sb = new StringBuilder("mode ").append(lastMode).append('\n');
        for (Box x : lastBoxes) {
            sb.append("box: ").append(x.left).append(',').append(x.top).append(',').append(x.right).append(',').append(x.bottom)
                    .append(',').append(Math.round(x.slope * 10000)).append(',').append(x.cx).append(',').append(x.cy).append(',').append(x.h)
                    .append(" | ").append(x.text.replace('\n', ' ')).append('\n');
        }
        return sb.toString();
    }

    /** 마지막으로 사진에서 모은 줄들 (시험 화면에서 확인용) */
    public static List<String> lastLines = new ArrayList<String>();
    public static List<Box> lastBoxes = new ArrayList<Box>();
    /** 마지막으로 사진을 어떤 모양으로 보았는지 (시험 화면에서 확인용) */
    public static String lastMode = "";

    // 교재에서 단어들 사이에 끼어 있는 구역 이름 (번호가 없는 줄일 때만 건너뛴다)
    private static final String SECTIONS = "|idioms|idiom|advanced|basic|intermediate|essential|review|phrases|";
    // 단어장 맨 위에 흔히 있는 제목 줄의 첫 낱말
    private static final String HEADERS = "|day|unit|lesson|chapter|part|step|name|class|date|score|no|word|words|test|voca|vocabulary|english|korean|meaning|";

    static List<Word> fromLines(List<String> lines) {
        lastLines = new ArrayList<String>(lines);
        List<Word> out = new ArrayList<Word>();
        Word open = null;   // 뜻이 아직 없는 단어 (뜻이 다음 줄에 있는 경우)
        for (String raw : lines) {
            String line = clean(raw);
            if (line.isEmpty()) continue;
            boolean any = false;
            // 한 줄에서 '영어 … 뜻' 을 차례로 떼어 낸다 (한 줄에 두 짝이 있어도 됨)
            String rest = line;
            while (!rest.isEmpty()) {
                int[] head = headWord(rest);
                if (head == null) break;
                String en = english(rest.substring(head[0], head[1]));
                String after = rest.substring(head[1]);
                int h = firstHangul(after);
                if (h < 0) {
                    // 뜻이 없는 줄: 영어만 있는 줄이면 다음 줄의 뜻을 기다린다
                    if (!any && !en.isEmpty() && !isHeader(en) && firstHangul(rest) < 0) {
                        open = new Word(en, "");
                        out.add(open);
                        any = true;
                    }
                    break;
                }
                // 영어와 뜻 사이(발음기호·품사가 잘못 읽힌 글자)는 버린다. 뜻은 다음 영어 낱말이 나오기 전까지
                if (h > 0 && after.charAt(h - 1) == '(') h--;     // "(물을) 마시다" 의 여는 괄호는 뜻의 일부
                String tail = after.substring(h);
                int next = nextPair(tail);
                String ko = korean(next < 0 ? tail : tail.substring(0, next));
                if (!en.isEmpty() && !ko.isEmpty() && !isHeader(en)) {
                    out.add(new Word(en, ko));
                    open = null;
                }
                any = true;
                rest = next < 0 ? "" : tail.substring(next);
            }
            if (!any && open != null && firstHangul(line) >= 0 && headWord(line) == null) {
                open.ko = korean(line);
                open = null;
            }
        }
        return uniq(out);
    }

    private static boolean isHeader(String en) {
        String first = en.toLowerCase(java.util.Locale.US).split(" ")[0];
        return HEADERS.contains("|" + first + "|");
    }

    private static boolean latin(char c) { return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z'); }
    private static boolean hangul(char c) { return c >= 0xAC00 && c <= 0xD7A3; }

    private static int firstHangul(String s) {
        for (int i = 0; i < s.length(); i++) if (hangul(s.charAt(i))) return i;
        return -1;
    }

    /** 줄 맨 앞의 영어 낱말(띄어 쓴 숙어 포함)의 {시작, 끝}. 한글이 먼저 나오면 null */
    private static int[] headWord(String s) {
        int i = 0;
        while (i < s.length() && !latin(s.charAt(i))) {
            if (hangul(s.charAt(i))) return null;
            i++;
        }
        if (i >= s.length()) return null;
        int j = i;
        while (j < s.length()) {
            char c = s.charAt(j);
            if (latin(c) || c == ' ' || c == '\'' || c == '-') j++; else break;
        }
        return new int[] {i, j};
    }

    /** 뜻 뒤에 또 다른 '영어 … 뜻' 이 이어지면 그 시작 위치, 아니면 -1 */
    private static int nextPair(String tail) {
        Matcher m = Pattern.compile("\\s[A-Za-z]{2,}").matcher(tail);
        while (m.find()) {
            if (firstHangul(tail.substring(m.end())) >= 0) return m.start() + 1;
        }
        return -1;
    }

    /** 번호, 발음기호, 체크 표시 따위를 지운다 */
    static String clean(String s) {
        String t = s.replace('\t', ' ').replace('|', ' ');
        t = t.replaceAll("\\[[^\\]]*\\]|/[^/]*/", " ");                 // [ǽpl], /æpl/
        t = t.replaceAll("\\([^\\)\\uAC00-\\uD7A3]*\\)", " ");            // (ǽpl) — 한글이 든 괄호는 뜻이므로 둔다
        t = t.replaceAll("^[^0-9]{0,6}\\d{3,4}[\\)\\].:]?\\s*(?=[A-Za-z])", "");   // 체크 칸(□ 가 '그'·'ㅁ' 으로 읽힘) + 번호: "그1036 evaluate"
        t = t.replaceAll("^\\s*[\\(\\[]?\\d{1,4}[\\)\\].:]?\\s+", "");   // 1.  (2)  03
        t = t.replaceAll("^[\\s□■☐✓✔●○•·\\-*]+", "");
        return t.trim();
    }

    static String english(String s) {
        String t = s.replaceAll("[^A-Za-z '\\-]", " ");
        // 끝에 붙은 품사 표시(n. v. adj. …)는 뗀다
        t = t.replaceAll("\\s+(n|v|a|adj|adv|prep|conj|pron|vt|vi)\\s*$", "");
        t = t.replaceAll("\\s+", " ").trim();
        t = t.replaceAll("^[\\-' ]+|[\\-' ]+$", "");
        if (t.length() < 2 && !t.equalsIgnoreCase("a") && !t.equals("I")) return "";
        if (t.length() > 40) return "";
        return t;
    }

    static String korean(String s) {
        String t = s.replaceAll("^[\\s\\.:=\\-–—>~\\)\\]]+", "");
        t = t.replaceAll("(?<=[\\uAC00-\\uD7A3])\\s*[.．]\\s+(?=[\\uAC00-\\uD7A3])", ", ");     // "보호하다 . 지키다" → 쉼표가 점으로 읽힌 것
        t = t.replaceAll("[^\\uAC00-\\uD7A3\\)\\]~]+$", "");                                  // 끝에 남은 기호(+ ↔ · 따위)
        return t.replaceAll("\\s+", " ").trim();
    }
}
