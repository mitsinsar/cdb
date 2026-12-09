#!/usr/bin/env bash
set -Eeuo pipefail

readonly REPOSITORY_ROOT="$PWD"
readonly IMAGES_DIRECTORY="docs/images"
readonly SCRIPT_PATH="$IMAGES_DIRECTORY/make-images.sh"
readonly CDB="$REPOSITORY_ROOT/cli/build/install/cdb/bin/cdb"
readonly DEMO_JAR="${DEMO_JAR:-$REPOSITORY_ROOT/sample-apps/demo/build/install/tasks-demo/lib/sample-app-demo.jar}"
readonly TERMINAL_FRAMES="$REPOSITORY_ROOT/$IMAGES_DIRECTORY/TerminalFrames.java"
readonly CHROME="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
readonly INSPECTOR_PICTURE="$REPOSITORY_ROOT/$IMAGES_DIRECTORY/inspector.png"
readonly OUTPUT_PICTURES=(hero.gif marks.png dump.png run-report.png dark-mode.png inspector.png)

readonly HERO_FPS=10
readonly HERO_FALLBACK_FPS=8
readonly HERO_RECORDER_TIMEOUT="60s"
readonly HERO_END_PAUSE_SECONDS=1.5
readonly HERO_MAX_BYTES=$((5 * 1024 * 1024))
readonly HERO_COMMANDS=(
  'tap "Water the plants"'
  'type "Buy oat milk" --into Task'
  'key enter'
  'wait "Buy oat milk"'
  'state'
)
readonly TYPING_MS_PER_CHARACTER=30
readonly MS_PER_SECOND=1000
readonly BEFORE_RECORDING_MS=-1000000000000
readonly PANEL_PIXEL_HEIGHT=1200
readonly PALETTE_OPTIONS="stats_mode=diff"
readonly PALETTE_USE_OPTIONS="dither=bayer:bayer_scale=5:diff_mode=rectangle"
readonly PROBE_SECONDS=0.3
readonly PROBE_FRAME_RATE=10
readonly CROP_DETECT_OPTIONS="limit=0:round=2:skip=0"
readonly POLL_SECONDS=0.05
# The recorder writes a frame only once the window changes, so nothing on disk shows it is ready.
readonly RECORDER_WARMUP_SECONDS=2
readonly INSPECTOR_ADDRESS_ATTEMPTS=100
readonly INSPECTOR_SETTLE_MS=3000
readonly INSPECTOR_WIDTH=1400
readonly INSPECTOR_HEIGHT=740
readonly SCRATCH_PREFIX="cdb-images"
readonly CHECKOUT_SCRIPT_NAME="checkout.cdb"
readonly FRAME_FILE_PATTERN="frame-%05d.png"
readonly FRAME_FILE_GLOB="frame-*.png"

CDB_HOME=""
WORK_DIRECTORY=""
INSPECTOR_PID=""
WINDOW_CROP=""
CURRENT_STEP="start"
FAILURE_REPORTED=false
HERO_RECORDING=""
HERO_TIMELINE=""
HERO_ORIGIN_MS=0
HERO_TICK_COUNT=0
HERO_TERMINAL_FRAMES=""
HERO_SCALED_FRAMES=""
HERO_APP_FRAMES=""
RECORDER_PID=""

fail() {
  has_reported_failure || echo "error: $CURRENT_STEP failed: $1" >&2
  FAILURE_REPORTED=true
  exit 1
}

has_reported_failure() {
  [ "$FAILURE_REPORTED" = true ]
}

report_failed_step() {
  [ "$BASH_SUBSHELL" -eq 0 ] || return 0
  has_reported_failure || echo "error: $CURRENT_STEP failed" >&2
  FAILURE_REPORTED=true
}

run_step() {
  CURRENT_STEP="$1"
  "$2"
}

now_milliseconds() {
  perl -MTime::HiRes=time -e 'printf "%d", time * 1000'
}

cleanup() {
  [ -n "$RECORDER_PID" ] && kill "$RECORDER_PID" 2>/dev/null || true
  [ -n "$INSPECTOR_PID" ] && kill "$INSPECTOR_PID" 2>/dev/null || true
  [ -n "$CDB_HOME" ] && "$CDB" kill --all >/dev/null 2>&1 || true
  [ -n "$CDB_HOME" ] && rm -rf "${CDB_HOME:?}"
  [ -n "$WORK_DIRECTORY" ] && rm -rf "${WORK_DIRECTORY:?}"
  return 0
}

run_cdb_line() {
  eval "\"$CDB\" $1"
}

check_repository_root() {
  [ -x ./gradlew ] && [ -f "$SCRIPT_PATH" ] || fail "run this from the repository root: bash $SCRIPT_PATH"
}

check_ffmpeg() {
  command -v ffmpeg >/dev/null || fail "ffmpeg is needed to make the pictures; install it with: brew install ffmpeg"
}

announce_window() {
  echo "A window of the demo app will open on your screen while the pictures are made." >&2
}

remove_old_pictures() {
  local picture
  for picture in "${OUTPUT_PICTURES[@]}"; do
    rm -f "${IMAGES_DIRECTORY:?}/${picture:?}"
  done
}

build_everything() {
  ./gradlew :cli:installDist :hooks:jar >&2
  ./gradlew -p sample-apps/demo installDist >&2
}

prepare_scratch_space() {
  CDB_HOME="$(mktemp -d "${TMPDIR:-/tmp}/$SCRATCH_PREFIX-home.XXXXXX")"
  WORK_DIRECTORY="$(mktemp -d "${TMPDIR:-/tmp}/$SCRATCH_PREFIX-work.XXXXXX")"
  export CDB_HOME
}

launch_demo() {
  [ -f "$DEMO_JAR" ] || fail "the demo jar is missing: $DEMO_JAR"
  "$CDB" launch --jar "$DEMO_JAR" --until window >&2
}

restart_demo() {
  "$CDB" restart >&2
}

measure_window_crop() {
  local probe="$WORK_DIRECTORY/probe.png"
  "$CDB" screenshot -o "$probe" >/dev/null
  WINDOW_CROP="$(ffmpeg -loop 1 -t "$PROBE_SECONDS" -r "$PROBE_FRAME_RATE" -i "$probe" \
    -vf "alphaextract,cropdetect=$CROP_DETECT_OPTIONS" -f null - 2>&1 \
    | grep -o 'crop=[0-9:]*' | tail -1 || true)"
  [ -n "$WINDOW_CROP" ] || fail "could not find the window's title bar band in a screenshot"
}

crop_window_picture() {
  ffmpeg -v error -y -i "$1" -vf "$WINDOW_CROP" "$2"
}

milliseconds_since_origin() {
  echo "$(($(now_milliseconds) - HERO_ORIGIN_MS))"
}

log_typing() {
  printf '%d\ttype\t%s\n' "$(milliseconds_since_origin)" "$1" >>"$HERO_TIMELINE"
}

log_output() {
  local elapsed_ms line
  elapsed_ms="$(milliseconds_since_origin)"
  while IFS= read -r line; do
    printf '%d\tout\t%s\n' "$elapsed_ms" "$line" >>"$HERO_TIMELINE"
  done <<<"$1"
}

typing_seconds() {
  awk -v count="$1" -v per="$TYPING_MS_PER_CHARACTER" -v unit="$MS_PER_SECOND" 'BEGIN { print count * per / unit }'
}

run_hero_command() {
  local shown="cdb $1" output
  log_typing "$shown"
  sleep "$(typing_seconds "${#shown}")"
  output="$(run_cdb_line "$1")"
  log_output "$output"
}

type_hero_commands() {
  local arguments
  for arguments in "${HERO_COMMANDS[@]}"; do
    run_hero_command "$arguments"
  done
  sleep "$HERO_END_PAUSE_SECONDS"
}

stop_recorder() {
  kill -TERM "$RECORDER_PID" 2>/dev/null || true
  wait "$RECORDER_PID" 2>/dev/null || true
}

require_running_recorder() {
  kill -0 "$RECORDER_PID" 2>/dev/null || fail "the recorder exited right after starting; its message is above"
}

count_recorded_frames() {
  find "$HERO_RECORDING" -name "$FRAME_FILE_GLOB" | wc -l | tr -d ' '
}

require_recorded_frames() {
  [ "$(count_recorded_frames)" -gt 0 ] || fail "the recorder wrote no frames to $HERO_RECORDING"
}

record_hero_session() {
  "$CDB" record --frames "$HERO_RECORDING" --fps "$HERO_FPS" --timeout "$HERO_RECORDER_TIMEOUT" >&2 &
  RECORDER_PID=$!
  sleep "$RECORDER_WARMUP_SECONDS"
  require_running_recorder
  HERO_ORIGIN_MS="$(now_milliseconds)"
  : >"$HERO_TIMELINE"
  type_hero_commands
  HERO_TICK_COUNT="$(($(milliseconds_since_origin) * HERO_FPS / MS_PER_SECOND))"
  stop_recorder
  require_recorded_frames
}

crop_and_scale_app_frames() {
  mkdir -p "$HERO_SCALED_FRAMES"
  ffmpeg -v error -y -framerate "$HERO_FPS" -i "$HERO_RECORDING/$FRAME_FILE_PATTERN" \
    -vf "$WINDOW_CROP,scale=-2:$PANEL_PIXEL_HEIGHT" "$HERO_SCALED_FRAMES/$FRAME_FILE_PATTERN"
}

# Recorded frame k+1 starts when frame k's file is written, and frame 1 starts
# at the beginning, so each steady-rate tick shows the last frame that started.
print_frame_number_for_each_tick() {
  env HERO_ORIGIN_MS="$HERO_ORIGIN_MS" HERO_FPS="$HERO_FPS" HERO_TICK_COUNT="$HERO_TICK_COUNT" \
    MS_PER_SECOND="$MS_PER_SECOND" BEFORE_RECORDING_MS="$BEFORE_RECORDING_MS" \
    perl -MTime::HiRes=stat - "$HERO_RECORDING" "$FRAME_FILE_PATTERN" "$FRAME_FILE_GLOB" <<'PERL'
    my ($directory, $name_pattern, $name_glob) = @ARGV;
    my ($origin_ms, $fps, $ticks, $ms_per_second, $before_recording_ms) =
      @ENV{qw(HERO_ORIGIN_MS HERO_FPS HERO_TICK_COUNT MS_PER_SECOND BEFORE_RECORDING_MS)};
    my $frame_count = () = glob "$directory/$name_glob";
    my @start_ms = ($before_recording_ms);
    for my $frame (1 .. $frame_count - 1) {
      my $file = "$directory/" . sprintf($name_pattern, $frame);
      push @start_ms, (stat $file)[9] * $ms_per_second - $origin_ms;
    }
    for my $tick (0 .. $ticks - 1) {
      my $tick_ms = $tick * $ms_per_second / $fps;
      my @started = grep { $start_ms[$_] <= $tick_ms } 0 .. $#start_ms;
      printf "%s\n", sprintf($name_pattern, $started[-1] + 1);
    }
PERL
}

resample_app_frames() {
  local tick=0 frame_file
  mkdir -p "$HERO_APP_FRAMES"
  while read -r frame_file; do
    tick=$((tick + 1))
    cp "$HERO_SCALED_FRAMES/$frame_file" "$HERO_APP_FRAMES/$(printf "$FRAME_FILE_PATTERN" "$tick")"
  done < <(print_frame_number_for_each_tick)
}

render_hero_frames() {
  java "$TERMINAL_FRAMES" frames "$HERO_TIMELINE" "$HERO_FPS" "$HERO_TICK_COUNT" "$HERO_TERMINAL_FRAMES"
  crop_and_scale_app_frames
  resample_app_frames
}

encode_hero() {
  local frame_rate="$1" output="$2"
  ffmpeg -v error -y -framerate "$HERO_FPS" -i "$HERO_TERMINAL_FRAMES/$FRAME_FILE_PATTERN" \
    -framerate "$HERO_FPS" -i "$HERO_APP_FRAMES/$FRAME_FILE_PATTERN" \
    -filter_complex "[0][1]hstack,fps=$frame_rate,split[colors][pixels];[colors]palettegen=$PALETTE_OPTIONS[palette];[pixels][palette]paletteuse=$PALETTE_USE_OPTIONS" \
    "$output"
}

is_over_hero_limit() {
  [ "$(stat -f %z "$1")" -gt "$HERO_MAX_BYTES" ]
}

encode_hero_within_limit() {
  local hero="$IMAGES_DIRECTORY/hero.gif"
  encode_hero "$HERO_FPS" "$hero"
  is_over_hero_limit "$hero" || return 0
  echo "hero.gif is over $HERO_MAX_BYTES bytes; using $HERO_FALLBACK_FPS fps" >&2
  encode_hero "$HERO_FALLBACK_FPS" "$hero"
  is_over_hero_limit "$hero" && fail "hero.gif is still over $HERO_MAX_BYTES bytes at $HERO_FALLBACK_FPS fps"
  return 0
}

prepare_hero_paths() {
  HERO_RECORDING="$WORK_DIRECTORY/recording"
  HERO_TIMELINE="$WORK_DIRECTORY/hero.tsv"
  HERO_TERMINAL_FRAMES="$WORK_DIRECTORY/terminal"
  HERO_SCALED_FRAMES="$WORK_DIRECTORY/scaled"
  HERO_APP_FRAMES="$WORK_DIRECTORY/app"
}

make_hero() {
  prepare_hero_paths
  record_hero_session
  render_hero_frames
  encode_hero_within_limit
}

make_marks() {
  local raw="$WORK_DIRECTORY/marks-raw.png"
  "$CDB" screenshot --marks -o "$raw" >/dev/null
  crop_window_picture "$raw" "$IMAGES_DIRECTORY/marks.png"
}

make_terminal_still() {
  local command_line="$1" output_name="$2" input="$WORK_DIRECTORY/$2.txt"
  {
    echo "\$ cdb $command_line"
    run_cdb_line "$command_line" | sed "s|$(pwd -P)/||"
  } >"$input"
  java "$TERMINAL_FRAMES" still "$input" "$REPOSITORY_ROOT/$IMAGES_DIRECTORY/$output_name.png"
}

make_dump() {
  (cd "$WORK_DIRECTORY" && make_terminal_still "dump --compact" dump)
}

write_checkout_script() {
  cat >"$WORK_DIRECTORY/$CHECKOUT_SCRIPT_NAME" <<'SCRIPT'
wait "Water the plants"
tap "Call the bank"
type "Buy stamps" --into Task
key enter
wait "Buy stamps"
assert "10 open"
screenshot -o checkout.png
SCRIPT
}

make_run_report() {
  write_checkout_script
  (cd "$WORK_DIRECTORY" && make_terminal_still "run $CHECKOUT_SCRIPT_NAME" run-report)
}

make_dark_mode() {
  local raw="$WORK_DIRECTORY/dark-raw.png"
  "$CDB" tap "Settings" >/dev/null
  "$CDB" tap "Dark mode" >/dev/null
  "$CDB" tap "Done" >/dev/null
  "$CDB" wait "Dark mode" --gone >/dev/null
  "$CDB" hover "Tasks" --role label >/dev/null
  "$CDB" screenshot -o "$raw" >/dev/null
  crop_window_picture "$raw" "$IMAGES_DIRECTORY/dark-mode.png"
}

read_inspector_address() {
  local attempt address
  for attempt in $(seq "$INSPECTOR_ADDRESS_ATTEMPTS"); do
    address="$(grep -o 'http://[^ ]*' "$1" | head -1 || true)"
    [ -n "$address" ] && { echo "$address"; return; }
    sleep "$POLL_SECONDS"
  done
  return 1
}

capture_inspector_page() {
  local chrome_log="$WORK_DIRECTORY/chrome.log"
  "$CHROME" --headless --disable-gpu --hide-scrollbars \
    --window-size="$INSPECTOR_WIDTH,$INSPECTOR_HEIGHT" \
    --virtual-time-budget="$INSPECTOR_SETTLE_MS" \
    --screenshot="$INSPECTOR_PICTURE" "$1" >"$chrome_log" 2>&1 && [ -s "$INSPECTOR_PICTURE" ] && return
  cat "$chrome_log" >&2
  fail "Chrome did not write $INSPECTOR_PICTURE"
}

make_inspector() {
  local log="$WORK_DIRECTORY/inspector.log" address
  if [ ! -x "$CHROME" ]; then
    echo "Chrome not found; skipping inspector.png" >&2
    return
  fi
  "$CDB" inspect --no-open >"$log" &
  INSPECTOR_PID=$!
  address="$(read_inspector_address "$log")" || fail "the inspector printed no address"
  capture_inspector_page "$address"
}

main() {
  trap report_failed_step ERR
  run_step "checking the repository root" check_repository_root
  run_step "checking ffmpeg" check_ffmpeg
  announce_window
  run_step "building" build_everything
  run_step "removing the old pictures" remove_old_pictures
  trap cleanup EXIT
  run_step "preparing scratch space" prepare_scratch_space
  run_step "launching the demo" launch_demo
  run_step "measuring the title bar" measure_window_crop
  run_step "making hero.gif" make_hero
  run_step "restarting the demo" restart_demo
  run_step "making marks.png" make_marks
  run_step "making dump.png" make_dump
  run_step "making run-report.png" make_run_report
  run_step "restarting the demo" restart_demo
  run_step "making dark-mode.png" make_dark_mode
  run_step "restarting the demo" restart_demo
  run_step "making inspector.png" make_inspector
}

main "$@"
