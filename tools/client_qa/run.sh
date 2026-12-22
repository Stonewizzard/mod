#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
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
  bell|wash_archive|realms_willow|wyrm|bank_trip|spindle|cinderstamp|moonfall|moon_reentry)
    echo 'soundCategory_music:0.0' >> run/visual-qa/options.txt
    export ALSOFT_CONF="$PWD/run/visual-qa/alsoft.conf"
    export ALSOFT_DRIVERS=wave,null
    printf '[general]\nfrequency = 48000\nchannels = stereo\nsample-type = int16\n[wave]\nfile = %s\n' \
        "$PWD/build/client-qa/$CLIENT_QA_SCOPE.wav" > "$ALSOFT_CONF"
    ;;
esac
if [ "${CLIENT_QA_SCOPE:-}" = "excavation-specimen" ] || [ "${CLIENT_QA_SCOPE:-}" = "vault" ]; then
    export ALSOFT_CONF="$PWD/run/visual-qa/alsoft.conf"
    export ALSOFT_DRIVERS=wave,null
    printf '[wave]\nfile = %s\n' "$PWD/run/visual-qa/crunch.wav" > "$ALSOFT_CONF"
fi
study_args=()
if [[ "${CINDER_CONTACT:-}" = 1 && "${CLIENT_QA_SCOPE:-}" = cinderstamp ]]; then
    mkdir -p build/cinder-contact
    cp -R src/main/java/. build/cinder-contact/
    patch -d build/cinder-contact -p1 --batch --fuzz=0 < tools/client_qa/cinder_contact.patch
    patch -d build/cinder-contact -p1 --batch --fuzz=0 < tools/client_qa/cinder_extents.patch
    study_args=(--no-configuration-cache -I tools/client_qa/cinder_contact.init.gradle)
fi
if [[ "${BANK_NEIGHBORS:-}" = 1 && "${CLIENT_QA_SCOPE:-}" = bank_trip ]]; then
    mkdir -p build/neighbors
    cp -R src/main/java/. build/neighbors/
    patch -d build/neighbors -p1 --batch --fuzz=0 < tools/client_qa/neighbors.patch
    study_args=(--no-configuration-cache -I tools/client_qa/neighbors.init.gradle)
fi
if [[ "${BANK_WALK:-}" = 1 && "${CLIENT_QA_SCOPE:-}" = bank_trip ]]; then
    mkdir -p build/bank-walk
    cp -R src/main/java/. build/bank-walk/
    patch -d build/bank-walk -p1 --batch --fuzz=0 < tools/client_qa/bank_walk.patch
    cp tools/client_qa/checks/BankWalkQa.java build/bank-walk/com/example/examplemod/client/
    study_args=(--no-configuration-cache -I tools/client_qa/bank_walk.init.gradle)
fi
if [[ "${MOON_MATCH:-}" = 1 && "${CLIENT_QA_SCOPE:-}" = moon_reentry ]]; then
    source_copy=build/moon-probe
    client=com/example/examplemod/client
    mkdir -p "$source_copy"
    cp -R src/main/java/. "$source_copy/"
    patch -d "$source_copy" -p1 --batch --fuzz=0 < tools/client_qa/moon_probe.patch
    patch -d "$source_copy" -p1 --batch --fuzz=0 < tools/client_qa/moon_trace.patch
    cp tools/client_qa/checks/MoonReturnProbe.java "$source_copy/$client/"
    study_args=(--no-configuration-cache -I tools/client_qa/moon_probe.init.gradle)
fi
if [[ "${WYRM_TRACE:-}" = 1 && "${CLIENT_QA_SCOPE:-}" = wyrm ]]; then
    mkdir -p build/wyrm-trace
    cp -R src/main/java/. build/wyrm-trace/
    patch -d build/wyrm-trace -p1 --batch --fuzz=0 < tools/client_qa/wyrm_trace.patch
    if [[ "${WYRM_RELOAD:-}" = 1 ]]; then
        patch -d build/wyrm-trace -p1 --batch --fuzz=0 < tools/client_qa/wyrm_reload.patch
        cp tools/client_qa/checks/WyrmReloadProbe.java build/wyrm-trace/com/example/examplemod/client/
    fi
    study_args=(--no-configuration-cache -I tools/client_qa/wyrm_trace.init.gradle)
fi
./gradlew "${study_args[@]}" runClientVisualQa >build/client-qa/client.log 2>&1 &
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
if [[ "${CLIENT_QA_SCOPE:-}" != wash_archive && "${CLIENT_QA_SCOPE:-}" != realms_willow && "${CLIENT_QA_SCOPE:-}" != bank_trip ]]; then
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
if [[ "$client_result" = 0 && "${MOON_MATCH:-}" = 1 ]]; then
    python3 tools/client_qa/moon_trace.py
fi
if [[ "$client_result" = 0 && "${WYRM_GAP:-}" = 1 ]]; then
    python3 tools/client_qa/wyrm_trace.py
fi
exit "$client_result"
