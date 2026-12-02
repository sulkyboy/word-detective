#!/bin/bash
# 에뮬레이터에서 화면들을 띄워 찍는다 (GitHub Actions 의 screens 작업이 부른다).
# 결과는 shots/ 에 모이고, 작업이 screens 브랜치로 올린다.  공부 기록은 시험용 가짜 값을 넣는다.
set -u
PKG=kr.word.detective
OUT=shots
mkdir -p $OUT

adb wait-for-device
adb shell wm density 480              # 1080 px / 3 = 폭 360 dp : 갤럭시 기본 화면 폭과 같게
adb shell settings put system font_scale 1.0
adb shell settings put secure show_ime_with_hard_keyboard 0
adb shell settings put global hide_error_dialogs 1     # 에뮬레이터의 다른 앱이 멈췄다는 안내창이 화면을 가리지 않게
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb root || true                      # 내보내지 않은 화면을 직접 띄우려면 필요
sleep 4
adb wait-for-device
adb logcat -c || true

unblock() {   # '응답 없음' 안내창이 떠 있으면 [Wait] 를 눌러 치운다
  for k in 1 2 3; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    adb exec-out cat /sdcard/ui.xml > "$OUT/ui.xml" 2>/dev/null
    grep -q "isn't responding\|keeps stopping" "$OUT/ui.xml" || return 0
    echo "dismissing system dialog"
    tap_now "Wait" || tap_now "Close app"
    sleep 1.5
  done
}

tap_now() {   # 방금 받아 둔 화면 정보에서 글자를 찾아 누른다
  xy=$(python3 - "$OUT/ui.xml" "$1" <<'PY'
import re, sys
x = open(sys.argv[1], encoding="utf-8", errors="replace").read()
for m in re.finditer(r'<node[^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x):
    if m.group(1).strip() == sys.argv[2]:
        print((int(m.group(2)) + int(m.group(4))) // 2, (int(m.group(3)) + int(m.group(5))) // 2)
        break
PY
)
  [ -n "$xy" ] || return 1
  adb shell input tap $xy
}

shot() {   # 화면 찍기 + 화면에 보이는 글자 목록
  sleep "${2:-2.5}"
  unblock
  adb exec-out screencap -p > "$OUT/$1.png"
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb exec-out cat /sdcard/ui.xml > "$OUT/ui.xml" 2>/dev/null
  python3 - "$OUT/ui.xml" > "$OUT/$1.txt" <<'PY'
import re, sys
try:
    x = open(sys.argv[1], encoding="utf-8", errors="replace").read()
except Exception as e:
    print("no ui dump", e); sys.exit(0)
for m in re.finditer(r'<node[^>]*?text="([^"]*)"[^>]*?class="([^"]*)"[^>]*?bounds="([^"]*)"', x):
    if m.group(1).strip():
        print(m.group(3), m.group(2).split(".")[-1], m.group(1))
PY
}

tap() {    # 화면에 보이는 글자를 찾아 누른다
  unblock
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb exec-out cat /sdcard/ui.xml > "$OUT/ui.xml" 2>/dev/null
  xy=$(python3 - "$OUT/ui.xml" "$1" <<'PY'
import re, sys
x = open(sys.argv[1], encoding="utf-8", errors="replace").read()
for m in re.finditer(r'<node[^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x):
    if m.group(1).strip() == sys.argv[2]:
        print((int(m.group(2)) + int(m.group(4))) // 2, (int(m.group(3)) + int(m.group(5))) // 2)
        break
PY
)
  if [ -n "$xy" ]; then adb shell input tap $xy; echo "tap '$1' at $xy"; else echo "tap '$1': not found"; fi
}

scroll_to() {   # 그 글자가 화면에 보일 때까지 위로 올린다 (최대 8번)
  for k in 1 2 3 4 5 6 7 8; do
    adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
    adb exec-out cat /sdcard/ui.xml > "$OUT/ui.xml" 2>/dev/null
    grep -q "text=\"$1\"" "$OUT/ui.xml" && return 0
    adb shell input swipe 540 1800 540 1100 400
    sleep 1
  done
  echo "scroll_to '$1': not found"
}

tap_desc() {   # 그림 단추를 설명 글(content-desc)로 찾아 누른다
  unblock
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb exec-out cat /sdcard/ui.xml > "$OUT/ui.xml" 2>/dev/null
  xy=$(python3 - "$OUT/ui.xml" "$1" <<'PY'
import re, sys
x = open(sys.argv[1], encoding="utf-8", errors="replace").read()
for m in re.finditer(r'<node[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x):
    if m.group(1).strip() == sys.argv[2]:
        print((int(m.group(2)) + int(m.group(4))) // 2, (int(m.group(3)) + int(m.group(5))) // 2)
        break
PY
)
  if [ -n "$xy" ]; then adb shell input tap $xy; echo "tap desc '$1' at $xy"; else echo "tap desc '$1': not found"; fi
}

tap_in_row() {   # $1 글자가 있는 줄에서 $2 단추(▲ ▼ 등)를 누른다
  unblock
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb exec-out cat /sdcard/ui.xml > "$OUT/ui.xml" 2>/dev/null
  xy=$(python3 - "$OUT/ui.xml" "$1" "$2" <<'PY'
import re, sys
x = open(sys.argv[1], encoding="utf-8", errors="replace").read()
nodes = [(m.group(1).strip(), int(m.group(2)), int(m.group(3)), int(m.group(4)), int(m.group(5)))
         for m in re.finditer(r'<node[^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)]
label, button = sys.argv[2], sys.argv[3]
rows = [n for n in nodes if n[0] == button]
for t, x1, y1, x2, y2 in nodes:
    if t != label:
        continue
    cy = (y1 + y2) // 2
    # 같은 줄(세로로 겹치는)에서 가장 가까운 단추
    best = sorted(rows, key=lambda r: abs((r[2] + r[4]) // 2 - cy))
    if best and abs((best[0][2] + best[0][4]) // 2 - cy) < 90:
        b = best[0]
        print((b[1] + b[3]) // 2, (b[2] + b[4]) // 2)
    break
PY
)
  if [ -n "$xy" ]; then adb shell input tap $xy; echo "tap '$2' in row '$1' at $xy"; else echo "tap '$2' in row '$1': not found"; fi
}


seed() {   # 저장 파일 써넣기 ($1 = 파일, 없으면 빈 상태)
  adb shell am force-stop $PKG
  adb shell "run-as $PKG rm -f files/data.json"
  [ -n "${1:-}" ] && adb shell "run-as $PKG sh -c 'mkdir -p files && cat > files/data.json'" < "$1"
  true
}
start() { adb shell am start -W -n $PKG/.$1 "${@:2}" >/dev/null; }
swipe_up() { adb shell input swipe 540 1900 540 ${1:-700} 400; }
has() { grep -q "text=\"$1\"" "$OUT/ui.xml"; }

TODAY=$(python3 -c "
import sys, time
z = sys.argv[1].strip() or '+0000'
off = (int(z[1:3]) * 3600 + int(z[3:5]) * 60) * (-1 if z[0] == '-' else 1)
print((int(time.time()) + off) // 86400)" "$(adb shell date +%z | tr -d '\r')")
python3 - "$TODAY" "$OUT" <<'PY'
import json, sys
t = int(sys.argv[1]); out = sys.argv[2]
src = [("apple","사과"),("beautiful","아름다운"),("library","도서관"),("run","달리다, 뛰다"),("vegetable","채소"),
       ("remember","기억하다"),("get up","일어나다"),("weather","날씨"),("different","다른"),("important","중요한")]
def base(cleared_fillers, intro=0):
    words = [{"en": en, "ko": ko, "right": [1,2,3,4,6,0,1,0,0,0][i], "wrong": [3,1,0,1,0,2,0,0,0,0][i], "miss": [5,2,0,0,0,7,0,0,0,0][i]} for i, (en, ko) in enumerate(src)]
    decks = [{"id": 1, "name": "Day 1 (3단원)", "cleared": 0, "best": 63, "plays": 2, "words": words},
             {"id": 2, "name": "학원 단어 11월 4주", "cleared": 0, "best": 0, "plays": 0,
              "words": [{"en": "bridge", "ko": "다리"}, {"en": "quiet", "ko": "조용한"}, {"en": "borrow", "ko": ""}]}]
    for i in range(cleared_fillers):
        decks.append({"id": 10 + i, "name": "Day %d" % (i + 2), "cleared": 1, "best": 80 + i % 21, "plays": 1 + i % 3,
                      "words": [{"en": "word%s" % chr(97 + i % 26) + chr(97 + i // 26), "ko": "낱말", "right": 3}]})
    return {"intro": intro, "hero": "", "named": 1, "streak": 3, "lastDay": t - 1, "timer": 0, "sound": 1, "nextId": 200,
            "history": [{"d": t - 3, "a": 30, "r": 19}, {"d": t - 2, "a": 36, "r": 30}, {"d": t - 1, "a": 30, "r": 27}], "decks": decks}
for name, d in [("seed", base(3)), ("seed_intro", base(3, 1)), ("seed_99", base(99)), ("seed_100", base(100))]:
    open("%s/%s.json" % (out, name), "w", encoding="utf-8").write(json.dumps(d, ensure_ascii=False))
PY

tap_edit() {   # 글자 넣는 칸을 누른다
  unblock
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1
  adb exec-out cat /sdcard/ui.xml > "$OUT/ui.xml" 2>/dev/null
  xy=$(python3 - "$OUT/ui.xml" <<'PY'
import re, sys
x = open(sys.argv[1], encoding="utf-8", errors="replace").read()
m = re.search(r'<node[^>]*?class="android.widget.EditText"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)
if m: print((int(m.group(1)) + int(m.group(3))) // 2, (int(m.group(2)) + int(m.group(4))) // 2)
PY
)
  if [ -n "$xy" ]; then adb shell input tap $xy; echo "tap edit at $xy"; else echo "tap edit: not found"; fi
}

english_answer() {   # 지금 문제가 영어를 묻는 문제(B·C)면 정답을, 뜻을 묻는 문제(A)면 빈 줄을 낸다
  python3 - "$OUT/ui.xml" <<'PY'
import re, sys
pairs = {"apple":"사과","beautiful":"아름다운","library":"도서관","run":"달리다, 뛰다","vegetable":"채소","remember":"기억하다","get up":"일어나다","weather":"날씨","different":"다른","important":"중요한","bridge":"다리","quiet":"조용한"}
x = open(sys.argv[1], encoding="utf-8", errors="replace").read()
texts = [m.group(1) for m in re.finditer(r'text="([^"]*)"', x) if m.group(1).strip()]
print(next((k.replace(" ", "%s") for k, v in pairs.items() if v in texts), ""))
PY
}

giveup() { scroll_to "모르겠어요"; tap "모르겠어요"; }

scenes() {   # 만화 장면을 [다음]으로 넘기며 찍는다 ($1 = 파일 이름 머리, $2 = 마지막 단추 글자)
  for k in 0 1 2 3 4 5 6 7; do
    shot "$1_scene$k" 1.8
    if has "$2"; then return 0; fi
    tap "다음  ▶"
  done
}

# ---- 1) 처음 깔았을 때: 인트로 → 탐정 이름(기본값 그대로) → 빈 첫 화면
seed
start HomeActivity
scenes 00_intro "수사 시작!"
tap "수사 시작!";        shot 01_first_run_name 3
tap "정했어요";          shot 02_home_empty 2
start DecksActivity;     shot 03_decks_empty
tap "직접 입력하거나 붙여넣기";            shot 04_type_in 2
adb shell input keyevent KEYCODE_BACK; adb shell input keyevent KEYCODE_BACK

# ---- 2) 단어장과 공부 기록이 있을 때
seed "$OUT/seed.json"
start HomeActivity;      shot 10_home
swipe_up;                shot 11_home_bottom 1.5
start DecksActivity;     shot 12_decks
swipe_up;                shot 12b_decks_bottom 1.5
start DeckActivity --el deck 1;   shot 13_deck
swipe_up;                shot 14_deck_bottom 1.5
start EditActivity --el deck 1;   shot 15_edit
scroll_to "＋ 사진으로 더하기 (다음 쪽 찍기)";   shot 15b_edit_bottom 1.5
tap "＋ 사진으로 더하기 (다음 쪽 찍기)";         shot 15c_edit_photo_choice 1.5
adb shell input keyevent KEYCODE_BACK
adb shell input keyevent KEYCODE_BACK
start RecordActivity;    shot 16_record
swipe_up;                shot 17_record_bottom 1.5
start SettingsActivity;  shot 18_settings
swipe_up;                shot 19_settings_bottom 1.5
adb shell input keyevent KEYCODE_BACK

# ---- 3) 단어장 한 판 (단어 2개 → 6문제): 영어를 묻는 문제는 써서 맞히고, 뜻을 묻는 문제는 모른다고 한다 → 66% 로 단서 실패
adb shell pm grant $PKG android.permission.RECORD_AUDIO
start StudyActivity --el deck 2
n=0
for step in $(seq 1 16); do
  n=$((n+1)); shot "20_study_$(printf %02d $n)" 2
  if has "돌아가기"; then break; fi
  if has "다음 문제"; then tap "다음 문제"; continue; fi
  if has "결과 보기"; then tap "결과 보기"; continue; fi
  ans=$(english_answer)
  if [ $n -eq 1 ]; then tap "언니의 단어힌트"; n=$((n+1)); shot "20_study_$(printf %02d $n)" 1.5; fi
  if [ -n "$ans" ]; then
    tap_edit; sleep 0.6; adb shell input text "$ans"; n=$((n+1)); shot "20_study_$(printf %02d $n)" 1.2; tap "확인"
  else giveup
  fi
done
swipe_up;                shot 21_result_fail_bottom 1.5
adb shell input keyevent KEYCODE_BACK

# ---- 4) 틀린 문제 따로 공부하기
start StudyActivity --ez review true;   shot 30_review 2
adb shell input keyevent KEYCODE_BACK

# ---- 5) 80% 이상으로 통과 → 단서 + 쪼꼬 만남 (마지막 문제로 건너뛰는 시험용 길)
seed "$OUT/seed.json"
start StudyActivity --el deck 2 --ei testRight 5;   shot 40_last_question 2
giveup; sleep 1.5; tap "결과 보기"
scenes 41_clue "좋아, 다음 단서도 찾자!"
tap "좋아, 다음 단서도 찾자!";   shot 42_result_pass 2.5
swipe_up;                shot 42b_result_pass_bottom 1.5
adb shell input keyevent KEYCODE_BACK
start HomeActivity;      shot 43_home_after_clue 2.5
# 같은 단어장을 다시 통과 → 받고 보니 이미 가진 단서
start StudyActivity --el deck 2 --ei testRight 5;   sleep 2
giveup; sleep 1.5; tap "결과 보기"
scenes 44_dup "다른 단어장으로 가자!"
tap "다른 단어장으로 가자!";     shot 45_result_dup 2.5
adb shell input keyevent KEYCODE_BACK

# ---- 6a) 100번째 단서 → 괴도의 위치를 찾는다 → 아지트 → 마지막 대결
seed "$OUT/seed_99.json"
start HomeActivity;      shot 50_home_99 2.5
start StudyActivity --el deck 2 --ei testRight 5;   sleep 2
giveup; sleep 1.5; tap "결과 보기"
scenes 51_clue100 "괴도를 찾으러 가기!"
tap "괴도를 찾으러 가기!"
scenes 52_found "대결 시작!"
tap "대결 시작!";        shot 53_boss_question 2.5
adb shell input keyevent KEYCODE_BACK; adb shell input keyevent KEYCODE_BACK
# ---- 6b) 단서 100개인 첫 화면, 대결에서 지고 이기는 경우
seed "$OUT/seed_100.json"
start HomeActivity;      shot 54_home_100 2.5
swipe_up;                shot 54b_home_100_bottom 1.5
start StudyActivity --ez boss true --ei testRight 10;   sleep 2
giveup; sleep 1.5; tap "결과 보기";   shot 55_boss_lost 2.5
adb shell input keyevent KEYCODE_BACK
start StudyActivity --ez boss true --ei testRight 29;   sleep 2
giveup; sleep 1.5; tap "결과 보기"
scenes 56_win "쪼꼬야, 집에 가자!"
tap "쪼꼬야, 집에 가자!";  shot 57_boss_won 2.5
adb shell input keyevent KEYCODE_BACK
start HomeActivity;      shot 58_home_won 2.5

# ---- 7) 휴대폰 글자를 크게 해 둔 경우, 인트로 넘기기
seed "$OUT/seed.json"
adb shell settings put system font_scale 1.3
start HomeActivity;      shot 60_home_sysfont_13 3
start StudyActivity --el deck 1;   shot 61_study_sysfont_13 3
swipe_up;                shot 61b_study_sysfont_13_bottom 1.5
adb shell settings put system font_scale 1.0
adb shell am force-stop $PKG
seed "$OUT/seed_intro.json"
start HomeActivity;      shot 62_intro_again 2
tap "넘기기  ▶▶";        shot 63_after_skip 2
rm -f "$OUT"/seed_*.json

# ---- 8) 글자 인식: 시험용 단어장 그림을 실제 인식에 넣어 본다
adb shell mkdir -p /sdcard/Android/data/$PKG/files
adb push tools/ocr_test.png /sdcard/Android/data/$PKG/files/test.png
start OcrTestActivity;   shot 50_ocr 20
adb push tools/ocr_test2.jpg /sdcard/Android/data/$PKG/files/test2.jpg
adb shell am force-stop $PKG
start OcrTestActivity --es file test2.jpg --es out out2.txt;   shot 51_ocr_textbook 20
adb exec-out cat /sdcard/Android/data/$PKG/files/out2.txt > "$OUT/51_ocr_textbook_full.txt"
# 실제 사진에서 문제가 된 것들(체크 칸, 형광펜, 잘린 예문, 책 이름, 기울어짐)을 넣은 그림
adb push tools/ocr_test3.jpg /sdcard/Android/data/$PKG/files/test3.jpg
adb shell am force-stop $PKG
start OcrTestActivity --es file test3.jpg --es out out3.txt;   shot 52_ocr_photo_like 20
adb exec-out cat /sdcard/Android/data/$PKG/files/out3.txt > "$OUT/52_ocr_photo_like_full.txt"
# 5.5도 기울여 찍은 것 같은 그림 (오른쪽 칸이 왼쪽 칸보다 아래로 밀린다) + Idioms 구역
adb push tools/ocr_test4.jpg /sdcard/Android/data/$PKG/files/test4.jpg
adb shell am force-stop $PKG
start OcrTestActivity --es file test4.jpg --es out out4.txt;   shot 53_ocr_tilted 20
adb exec-out cat /sdcard/Android/data/$PKG/files/out4.txt > "$OUT/53_ocr_tilted_full.txt"
# 굵은 단어 글씨, 품사 표시가 둘인 뜻, 설명 상자(Voca tip)가 끼어 있는 쪽 — 실제로 잘못 읽힌 모양을 흉내 낸 그림
adb push tools/ocr_test5.jpg /sdcard/Android/data/$PKG/files/test5.jpg
adb shell am force-stop $PKG
start OcrTestActivity --es file test5.jpg --es out out5.txt;   shot 54_ocr_page_like 20
adb exec-out cat /sdcard/Android/data/$PKG/files/out5.txt > "$OUT/54_ocr_page_like_full.txt"

# ---- 9) 새 단어장을 저장하면 바로 그 단어장 화면으로
seed "$OUT/seed.json"
start DecksActivity;     sleep 2
tap "직접 입력하거나 붙여넣기"; sleep 1.5
adb shell input text "river"; sleep 0.5
tap "다음";              shot 70_new_deck_edit 2
tap "이대로 저장";       shot 71_after_save 2.5

# ---- 기록: 앱이 죽은 흔적
adb logcat -d > "$OUT/logcat_all.txt" 2>/dev/null
grep -E "AndroidRuntime|FATAL|kr\.word|MLKit|mlkit" "$OUT/logcat_all.txt" | tail -300 > "$OUT/logcat.txt"
rm -f "$OUT/logcat_all.txt" "$OUT/ui.xml" "$OUT/pick.txt"

ls -la $OUT
exit 0
