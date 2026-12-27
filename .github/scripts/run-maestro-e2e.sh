#!/usr/bin/env bash
set -euo pipefail

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n

echo "Installing Maestro CLI..."
curl -Ls "https://get.maestro.mobile.dev" | bash
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APK=$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)
if [ -z "$APK" ]; then
  echo "ERROR: No fossDebug APK found under app/build/outputs/apk/foss/debug" >&2
  exit 1
fi

APP_ID=$(python3 - <<'PY' "$APK"
import json, pathlib, sys
meta = pathlib.Path(sys.argv[1]).parent / "output-metadata.json"
if meta.exists():
    data = json.loads(meta.read_text(encoding="utf-8"))
    print(data.get("applicationId", "io.appfactory.cratepin"))
else:
    print("io.appfactory.cratepin")
PY
)
echo "Installing $APK (package: $APP_ID)..."
adb install -r "$APK"
adb shell pm path "$APP_ID"

dismiss_anr() {
  for TRY in 1 2 3; do
    rm -f /tmp/ui_dump.xml
    adb shell uiautomator dump /sdcard/ui_dump.xml >/dev/null 2>&1 || true
    adb pull /sdcard/ui_dump.xml /tmp/ui_dump.xml >/dev/null 2>&1 || true
    ANR_COORDS=$(python3 - <<'PY'
import re, sys, xml.etree.ElementTree as ET
from pathlib import Path

dump_path = Path("/tmp/ui_dump.xml")
if not dump_path.exists():
    sys.exit(0)
try:
    root = ET.parse(dump_path).getroot()
except ET.ParseError:
    sys.exit(0)

has_anr = False
wait_bounds = None
for node in root.iter("node"):
    txt = node.attrib.get("text", "").strip()
    pkg = node.attrib.get("package", "")
    if "isn't responding" in txt and pkg == "android":
        has_anr = True
    if txt in ("Wait", "Close app") and pkg == "android" and wait_bounds is None:
        wait_bounds = node.attrib.get("bounds", "")

if has_anr and wait_bounds:
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", wait_bounds)
    if m:
        x1, y1, x2, y2 = map(int, m.groups())
        print(f"{(x1 + x2) // 2} {(y1 + y2) // 2}")
PY
    )
    if [ -n "$ANR_COORDS" ]; then
      read -r AX AY <<< "$ANR_COORDS"
      echo "Dismissing Android ANR dialog at ($AX, $AY)..."
      adb shell input tap "$AX" "$AY"
      sleep 2
    else
      break
    fi
  done
}

# Suppress background ANR dialogs & dismiss any emulator boot ANR dialog
adb wait-for-device
adb shell settings put secure show_first_crash_dialog 0 || true
adb shell settings put global anr_show_background 0 || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true
adb shell input keyevent KEYCODE_BACK || true
sleep 2

# Warm up app & clear stale instrumentation processes before Maestro
adb shell am force-stop dev.mobile.maestro || true
adb shell am force-stop dev.mobile.maestro.test || true
adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1 >/dev/null || true
sleep 4
dismiss_anr
adb shell am force-stop "$APP_ID" || true
sleep 1

# Start background screen recording (max 180s) for PR visual review
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
FLOW_FILES=$(find .maestro -maxdepth 1 \( -name '*.yaml' -o -name '*.yml' \) | LC_ALL=C sort)
if [ -n "$FLOW_FILES" ]; then
  for FLOW in $FLOW_FILES; do
    FLOW_NAME=$(basename "${FLOW%.*}")
    echo "=== Running Maestro flow: $FLOW ==="
    FLOW_PASSED=0
    for ATTEMPT in 1 2; do
      dismiss_anr
      if [ "$ATTEMPT" -gt 1 ]; then
        echo "Retrying Maestro flow $FLOW (attempt $ATTEMPT) after driver reset..."
        adb shell am force-stop dev.mobile.maestro || true
        adb shell am force-stop dev.mobile.maestro.test || true
        sleep 3
      fi
      if maestro test "$FLOW" \
        --format junit \
        --output "maestro-artifacts/maestro-report-${FLOW_NAME}.xml" \
        --test-output-dir "maestro-artifacts/maestro-raw/${FLOW_NAME}" \
        --debug-output "maestro-artifacts/debug/${FLOW_NAME}" < /dev/null; then
        FLOW_PASSED=1
        break
      fi
    done
    if [ "$FLOW_PASSED" -ne 1 ]; then
      echo "ERROR: Maestro flow failed: $FLOW" >&2
      MAESTRO_EXIT=1
    fi
  done
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

# Collect all takeScreenshot button PNGs regardless of Maestro output nesting
for SEARCH_DIR in maestro-artifacts/maestro-raw maestro-artifacts/debug "$HOME/.maestro/tests" .maestro; do
  if [ -d "$SEARCH_DIR" ]; then
    find "$SEARCH_DIR" -type f -name '[0-9][0-9]_*.png' -exec cp -f {} maestro-artifacts/buttons/ \; || true
  fi
done
echo "Collected $(find maestro-artifacts/buttons -maxdepth 1 -name '*.png' | wc -l) button screenshots."

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

# --- 13-Language Emulator Screenshot Sweep ---
echo "Running 13-language KVM emulator visual sweep for $APP_ID..."
dismiss_anr
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)
I18N_EXIT=0

for LOCALE in "${LOCALES[@]}"; do
  echo "=== Capturing locale: $LOCALE ==="
  adb logcat -c
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am force-stop "$APP_ID"
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1 >/dev/null

  TAP_COORDS=""
  for WAIT_TRY in $(seq 1 12); do
    sleep 1.5
    if [ "$WAIT_TRY" -eq 4 ] || [ "$WAIT_TRY" -eq 8 ]; then
      dismiss_anr
    fi
    rm -f /tmp/ui_dump.xml
    adb shell uiautomator dump /sdcard/ui_dump.xml >/dev/null 2>&1 || true
    adb pull /sdcard/ui_dump.xml /tmp/ui_dump.xml >/dev/null 2>&1 || true
    TAP_COORDS=$(python3 - <<'PY' "$LOCALE"
import re, sys, xml.etree.ElementTree as ET
from pathlib import Path

loc = sys.argv[1]
qual_map = {"pt-BR": "pt-rBR", "zh-CN": "zh-rCN", "id": "in", "en": ""}
qual = qual_map.get(loc, loc)
res_dir = Path("app/src/main/res")
strings_path = res_dir / (f"values-{qual}" if qual else "values") / "strings.xml"
cd_target = "Settings"
if strings_path.exists():
    for el in ET.parse(strings_path).findall("string"):
        if el.attrib.get("name") == "vault_cd_settings" and el.text:
            cd_target = el.text.strip()
            break

dump_path = Path("/tmp/ui_dump.xml")
if not dump_path.exists():
    sys.exit(0)

try:
    root = ET.parse(dump_path).getroot()
except ET.ParseError:
    sys.exit(0)

for node in root.iter("node"):
    cd = node.attrib.get("content-desc", "").strip()
    if cd == cd_target:
        m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
        if m:
            x1, y1, x2, y2 = map(int, m.groups())
            print(f"{(x1 + x2) // 2} {(y1 + y2) // 2}")
            sys.exit(0)
PY
    )
    if [ -n "$TAP_COORDS" ]; then
      break
    fi
  done

  sleep 1
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  if [ -n "$TAP_COORDS" ]; then
    read -r TX TY <<< "$TAP_COORDS"
    adb shell input tap "$TX" "$TY"
    sleep 2.5
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
    adb shell input keyevent KEYCODE_BACK
    sleep 1
  else
    echo "WARNING: Could not locate Settings button for locale $LOCALE" >&2
  fi

  CRASH_LOG=$(adb logcat -d | grep -E "FATAL EXCEPTION" || true)
  if [ -n "$CRASH_LOG" ]; then
    echo "ERROR: FATAL EXCEPTION detected for locale $LOCALE:" >&2
    echo "$CRASH_LOG" >&2
    I18N_EXIT=1
  fi
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "" || true

# --- Generate Contact Sheets (preserving all full-res individual PNGs) ---
if ! python3 -c "import PIL" >/dev/null 2>&1; then
  python3 -m pip install --quiet pillow || sudo apt-get install -y python3-pil || true
fi

python3 - <<'PY'
from pathlib import Path
import math

try:
    from PIL import Image, ImageDraw
except ImportError as exc:
    print(f"Skipping contact sheets (Pillow unavailable): {exc}")
    raise SystemExit(0)

def build_sheet(src_dir: Path, out_path: Path, cols: int = 4, thumb_w: int = 340) -> None:
    files = sorted(src_dir.glob("*.png"))
    if not files:
        print(f"No PNGs in {src_dir}, skipping {out_path}")
        return
    sample = Image.open(files[0])
    aspect = sample.height / max(sample.width, 1)
    thumb_h = int(thumb_w * aspect)
    pad = 16
    label_h = 28
    rows = math.ceil(len(files) / cols)
    sheet_w = cols * thumb_w + (cols + 1) * pad
    sheet_h = rows * (thumb_h + label_h) + (rows + 1) * pad
    canvas = Image.new("RGB", (sheet_w, sheet_h), (240, 244, 249))
    draw = ImageDraw.Draw(canvas)
    for idx, f in enumerate(files):
        r = idx // cols
        c = idx % cols
        x = pad + c * (thumb_w + pad)
        y = pad + r * (thumb_h + label_h + pad)
        with Image.open(f) as im:
            resized = im.convert("RGB").resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
        canvas.paste(resized, (x, y))
        draw.rectangle([x, y + thumb_h, x + thumb_w, y + thumb_h + label_h], fill=(15, 23, 42))
        draw.text((x + 8, y + thumb_h + 7), f.stem[:42], fill=(241, 245, 249))
    canvas.save(out_path, optimize=True)
    print(f"Saved contact sheet: {out_path} ({len(files)} images)")

build_sheet(Path("maestro-artifacts/buttons"), Path("maestro-artifacts/buttons_contact_sheet.png"), cols=4, thumb_w=340)
build_sheet(Path("maestro-artifacts/i18n"), Path("maestro-artifacts/i18n_contact_sheet.png"), cols=4, thumb_w=340)
PY

# Capture full logcat and assert zero fatal crashes for our app package
adb logcat -d > maestro-artifacts/logcat.txt || true
CRASH_HITS=$(grep -E "FATAL EXCEPTION|Process: $APP_ID|ANR in $APP_ID" maestro-artifacts/logcat.txt || true)
if echo "$CRASH_HITS" | grep -q "$APP_ID"; then
  echo "::error::Logcat 0-crash assertion FAILED for $APP_ID!"
  grep -A 25 -E "FATAL EXCEPTION|ANR in $APP_ID" maestro-artifacts/logcat.txt | head -n 80
  exit 1
fi
echo "PASS: Logcat 0-crash assertion verified for $APP_ID."

# Verify signed PlayRelease APK cold-launches cleanly on KVM google_apis emulator with 0 crashes
PLAY_REL_APK=$(find app/build/outputs/apk/play/release -name "*.apk" ! -name "*unsigned*" | head -n 1 || true)
if [ -n "$PLAY_REL_APK" ]; then
  PLAY_PKG="com.cratepin"
  echo "=== Verifying signed PlayRelease cold-launch on KVM emulator: $PLAY_REL_APK ($PLAY_PKG) ==="
  adb install -r "$PLAY_REL_APK"
  adb logcat -c
  adb shell am start -W -n "${PLAY_PKG}/io.appfactory.cratepin.MainActivity"
  sleep 6
  adb exec-out screencap -p > maestro-artifacts/play-release-launch.png || true
  adb shell uiautomator dump /sdcard/play_ui.xml >/dev/null 2>&1 || true
  if ! adb shell cat /sdcard/play_ui.xml 2>/dev/null | grep -q "$PLAY_PKG"; then
    echo "::error::PlayRelease UI did not render active window for $PLAY_PKG!"
    adb logcat -d | tail -n 120
    exit 1
  fi
  PLAY_CRASH=$(adb logcat -d | grep -E "FATAL EXCEPTION|Process: $PLAY_PKG|ANR in $PLAY_PKG" || true)
  if echo "$PLAY_CRASH" | grep -q "$PLAY_PKG"; then
    echo "::error::PlayRelease cold-launch CRASHED for $PLAY_PKG!"
    adb logcat -d | grep -A 30 -E "FATAL EXCEPTION|ANR in $PLAY_PKG" | head -n 80
    exit 1
  fi
  echo "PASS: PlayRelease cold-launch & 0-crash assertion verified for $PLAY_PKG."
  adb uninstall "$PLAY_PKG" >/dev/null 2>&1 || true
fi

if [ "$MAESTRO_EXIT" -ne 0 ] || [ "$I18N_EXIT" -ne 0 ]; then
  echo "CI failure: MAESTRO_EXIT=$MAESTRO_EXIT, I18N_EXIT=$I18N_EXIT" >&2
  exit 1
fi
