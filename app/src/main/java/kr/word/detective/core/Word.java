package kr.word.detective.core;

/** 단어 하나와 그 단어의 공부 기록. */
public final class Word {
    public String en = "";      // 영어 단어
    public String ko = "";      // 한글 뜻 (여러 개면 쉼표로)
    public int right, wrong;    // 맞힌 횟수, 틀린 횟수
    /** 틀려서 '따로 공부하기'에 들어 있는 문제 유형 (비트: A=1, B=2, C=4) */
    public int miss;
    /** 교재에서 이 단어 밑에 함께 실린 낱말들(파생어 따위): "satisfaction=만족|satisfactory=만족스러운". 없으면 빈 글 */
    public String rel = "";

    public Word() {}
    public Word(String en, String ko) { this.en = en; this.ko = ko; }
}
