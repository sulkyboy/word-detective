package kr.word.detective;

import android.app.Application;
import android.content.Context;

import java.io.PrintWriter;
import java.io.StringWriter;

import kr.word.detective.core.Data;
import kr.word.detective.core.Deck;
import kr.word.detective.core.Word;

/** 앱이 갑자기 멈추면 까닭을 적어 둔다. 다음에 켰을 때 첫 화면에 보여서, 그 화면을 찍어 보내면 고칠 수 있다. */
public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        if (testBuild(this)) {
            // 테스트용: 단서 2개면 마지막 대결이 열린다. 처음 켰을 때 단어장 2개를 넣어 둔다
            Data.CLUES = 2;
            if (!getSharedPreferences("wd", Context.MODE_PRIVATE).getBoolean("seeded", false)) seedTest(this, false);
        }
        final Thread.UncaughtExceptionHandler before = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try {
                StringWriter w = new StringWriter();
                error.printStackTrace(new PrintWriter(w));
                String text = w.toString();
                if (text.length() > 3000) text = text.substring(0, 3000);
                getSharedPreferences("wd", Context.MODE_PRIVATE).edit()
                        .putString("crash", "버전 " + Updater.currentName(this) + "\n" + text).commit();
            } catch (Throwable ignored) {
                // 적지 못해도 원래 하던 대로 멈춘다
            }
            if (before != null) before.uncaughtException(thread, error);
        });
    }

    static String lastCrash(Context c) { return c.getSharedPreferences("wd", Context.MODE_PRIVATE).getString("crash", ""); }
    static void clearCrash(Context c) { c.getSharedPreferences("wd", Context.MODE_PRIVATE).edit().remove("crash").apply(); }

    /** 화면 확인용 빌드(-PuiTest)인지: 시험 전용 화면이 함께 들어 있을 때만 참. 설치용 빌드에서는 항상 거짓. */
    static boolean uiTest() {
        try { Class.forName("kr.word.detective.OcrTestActivity"); return true; } catch (Throwable t) { return false; }
    }

    /** 테스트용 빌드인지 (앱 이름이 .test 로 끝난다). 정식 설치 파일에서는 항상 거짓. */
    static boolean testBuild(Context c) { return c.getPackageName().endsWith(".test"); }

    /** 테스트용: 단어장 2개(boy 소년 / apple 사과)를 넣는다. reset 이면 모든 기록을 지우고 처음 상태로 돌린다. */
    static void seedTest(Context c, boolean reset) {
        Data d = Store.get(c);
        if (reset) {
            d.decks.clear();
            d.history.clear();
            d.hero = "";
            d.named = false;
            d.bossWon = false;
            d.bossTries = 0;
            d.streak = 0;
            d.lastDay = 0;
            d.intro = true;
        }
        if (d.decks.isEmpty()) {
            String[][] words = {{"boy", "소년"}, {"apple", "사과"}};
            for (int i = 0; i < words.length; i++) {
                Deck k = new Deck();
                k.id = d.nextId++;
                k.name = "테스트 단어장 " + (i + 1);
                k.words.add(new Word(words[i][0], words[i][1]));
                d.decks.add(k);
            }
        }
        Store.save(c);
        c.getSharedPreferences("wd", Context.MODE_PRIVATE).edit().putBoolean("seeded", true).apply();
    }
}
