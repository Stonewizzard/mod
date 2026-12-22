#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
record_workshop_mix() {
    export ALSOFT_CONF="$PWD/run/visual-qa/alsoft.conf"
    export ALSOFT_DRIVERS=wave,null
    printf '[general]\nfrequency = 48000\nchannels = stereo\nsample-type = int16\n[wave]\nfile = %s\n' \
        "$PWD/build/client-qa/$CLIENT_QA_SCOPE.wav" > "$ALSOFT_CONF"
}

mkdir -p build/client-qa run/visual-qa
glxinfo -B >build/client-qa/graphics.txt 2>&1 || true
for qa_lvp_icd in /usr/share/vulkan/icd.d/lvp_*.json; do
    if [ -f "$qa_lvp_icd" ]; then export VK_DRIVER_FILES="$qa_lvp_icd"; break; fi
done
vulkaninfo --summary >build/client-qa/vulkan.txt 2>&1 || true
rm -f build/client-qa/state.json build/client-qa/command.json
cat > run/visual-qa/options.txt <<'EOF'
onboardAccessibility:false
tutorialStep:none
startedCleanly:true
narrator:0
guiScale:3
maxFps:30
enableVsync:false
fullscreen:false
renderDistance:2
simulationDistance:5
EOF
# The pack route checks a full yard from beyond the default block entity range.
if [ "${CLIENT_QA_SCOPE:-}" = "workshop_pack" ]; then
    sed -i 's/renderDistance:2/renderDistance:10/' run/visual-qa/options.txt
fi
if [ "${CLIENT_QA_SCOPE:-}" = "thread_spool" ]; then
    echo "particles:2" >> run/visual-qa/options.txt
fi
# The aerial canopy needs more view distance than the close-up book routes.
if [ "${CLIENT_QA_SCOPE:-}" = "rune-audit-glass" ] || [ "${CLIENT_QA_SCOPE:-}" = "anvil-canopy" ] || [ "${CLIENT_QA_SCOPE:-}" = "anvil-tier6" ] || [ "${CLIENT_QA_SCOPE:-}" = "anvil-tier6-repair" ] || [ "${CLIENT_QA_SCOPE:-}" = "runestone-art" ] || [ "${CLIENT_QA_SCOPE:-}" = "forge-runes" ] || [ "${CLIENT_QA_SCOPE:-}" = "grand-pattern" ] || [ "${CLIENT_QA_SCOPE:-}" = "station" ]; then
    sed -i 's/renderDistance:2/renderDistance:5/' run/visual-qa/options.txt
fi
if [ "${CLIENT_QA_SCOPE:-}" = "vault" ]; then
    printf 'showSubtitles:true\nsoundCategory_music:0.0\n' >> run/visual-qa/options.txt
fi
# These routes need the unmodified OpenAL stereo mix for their individual clips.
case "${CLIENT_QA_SCOPE:-}" in
  bell|wash_archive|realms_willow|wyrm|bank_trip|spindle|cinderstamp|moonfall)
    echo 'soundCategory_music:0.0' >> run/visual-qa/options.txt
    record_workshop_mix
    ;;
  bank_repeat|cinder_native|moon_native)
    # The HUD footage should only show the actual control hints.
    printf 'showSubtitles:false\nsoundCategory_music:0.0\n' >> run/visual-qa/options.txt
    record_workshop_mix
    ;;
esac
if [ "${CLIENT_QA_SCOPE:-}" = "excavation-specimen" ] || [ "${CLIENT_QA_SCOPE:-}" = "vault" ]; then
    export ALSOFT_CONF="$PWD/run/visual-qa/alsoft.conf"
    export ALSOFT_DRIVERS=wave,null
    printf '[wave]\nfile = %s\n' "$PWD/run/visual-qa/crunch.wav" > "$ALSOFT_CONF"
fi
qa_args=()
if [[ "${PLAYER_VIEW:-}" = 1 ]]; then
    mkdir -p build/player-view
    cp -R src/main/java/. build/player-view/
    patch -d build/player-view -p1 --batch --fuzz=0 < tools/client_qa/standing/observe.patch
    if [[ "${FEED_STUDY:-}" = 1 ]]; then
        patch -d build/player-view -p1 --batch --fuzz=0 < tools/client_qa/standing/feeds.patch
    fi
    cp -R tools/client_qa/standing/com build/player-view/
    echo 'showSubtitles:false' >> run/visual-qa/options.txt
    echo 'autoJump:false' >> run/visual-qa/options.txt
    qa_args=(--no-configuration-cache -I tools/client_qa/standing/study.init.gradle)
fi
./gradlew "${qa_args[@]}" runClientVisualQa >build/client-qa/client.log 2>&1 &
client_pid=$!
export CLIENT_QA_PID="$client_pid"
video_pid=""
cleanup() {
    kill "$client_pid" 2>/dev/null || true
    if [ -n "$video_pid" ]; then kill -INT "$video_pid" 2>/dev/null || true; fi
}
trap cleanup EXIT
# The recording contains only this disposable development game window.
# Keep the five-minute crop recording compact while retaining the live gait at 10 fps.
preset=ultrafast
if [ "${CLIENT_QA_SCOPE:-}" = "rootsnout" ]; then preset=veryfast; fi
if [[ "${PLAYER_VIEW:-}" != 1 && "${CLIENT_QA_SCOPE:-}" != wash_archive && "${CLIENT_QA_SCOPE:-}" != realms_willow && "${CLIENT_QA_SCOPE:-}" != bank_trip && "${CLIENT_QA_SCOPE:-}" != bank_repeat ]]; then
    ffmpeg -nostdin -loglevel error -f x11grab -video_size 1280x720 -framerate 10 -i "$DISPLAY" -c:v libx264 -preset "$preset" -crf 30 -pix_fmt yuv420p -y build/client-qa/session.mp4 >build/client-qa/video.log 2>&1 &
    video_pid=$!
fi
set +e
python3 tools/client_qa/drive.py
qa_result=$?
if [ -n "$video_pid" ]; then
    kill -INT "$video_pid" 2>/dev/null
    wait "$video_pid" 2>/dev/null
fi
# The bridge requests a graceful native client shutdown, allowing Gradle to exit.
for attempt in $(seq 1 30); do
    if ! kill -0 "$client_pid" 2>/dev/null; then break; fi
    sleep 1
done
if kill -0 "$client_pid" 2>/dev/null; then kill "$client_pid" 2>/dev/null; fi
wait "$client_pid"
client_result=$?
if [ "${CLIENT_QA_SCOPE:-}" = "excavation-specimen" ] && [ -s run/visual-qa/crunch.wav ]; then
    ffmpeg -nostdin -loglevel error -sseof -20 -i run/visual-qa/crunch.wav -c:a libvorbis -y build/client-qa/bites.ogg
fi
if [ "${CLIENT_QA_SCOPE:-}" = "vault" ] && [ -s run/visual-qa/crunch.wav ]; then
    ffmpeg -nostdin -loglevel error -sseof -85 -i run/visual-qa/crunch.wav -c:a libvorbis -q:a 6 -y build/client-qa/vault.ogg
fi
set -e
if [ "$qa_result" -ne 0 ]; then tail -100 build/client-qa/client.log; exit "$qa_result"; fi
exit "$client_result"
