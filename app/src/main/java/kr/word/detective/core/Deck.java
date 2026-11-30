package kr.word.detective.core;

import java.util.ArrayList;
import java.util.List;

/** 단어장 하나. 한 판에서 80% 이상 맞히면 단서 1개를 준다 (단어장마다 한 번만). */
public final class Deck {
    public long id;
    public String name = "";
    public final List<Word> words = new ArrayList<Word>();
    public boolean cleared;     // 이 단어장의 단서를 받았는지
    public int best;            // 가장 잘한 판의 점수(%)
    public int plays;           // 끝까지 푼 횟수

    /** 문제로 낼 수 있는 단어 수 (뜻이 들어 있는 것) */
    public int ready() {
        int n = 0;
        for (Word w : words) if (!w.en.isEmpty() && !w.ko.isEmpty()) n++;
        return n;
    }
}
