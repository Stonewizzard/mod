import java.lang.reflect.Modifier;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import jdk.jfr.consumer.*;

// Offline only. No event payloads, thread names, source locations, paths or absolute times.
class DropSummary {
    record Span(long drop, long extract, long flip, List<String> rows) {}
    static final Pattern SAFE = Pattern.compile("(?:java|jdk|sun|net\\.minecraft|net\\.neoforged|org\\.lwjgl|org\\.objectweb|org\\.spongepowered|com\\.mojang|com\\.google|com\\.example\\.examplemod|cpw\\.mods)\\.[A-Za-z0-9_.$]{1,160}");

    static boolean visible(RecordedClass type) {
        return type != null && Modifier.isPublic(type.getModifiers()) && SAFE.matcher(type.getName()).matches()
                && !type.getName().contains(".0x");
    }

    static String sample(RecordedEvent e) {
        if (e.getStackTrace() == null) return "";
        var methods = new LinkedHashSet<String>();
        for (var frame : e.getStackTrace().getFrames()) {
            var m = frame.getMethod();
            if (m == null || !visible(m.getType()) || !Modifier.isPublic(m.getModifiers())
                    || !m.getName().matches("[A-Za-z0-9_$]{1,96}|<init>|<clinit>")) continue;
            // The native trampoline and both JNI wrappers can otherwise fill
            // the entire sample. Keep the public graphics calls that invoked them.
            if (m.getType().getName().startsWith("org.lwjgl.system.JNI")
                    || m.getType().getName().startsWith("jdk.internal.foreign.")) continue;
            var name = m.getType().getName() + "." + m.getName();
            if (methods.isEmpty() || name.startsWith("net.") || name.startsWith("com.") || name.startsWith("org."))
                methods.add(name);
            if (methods.size() == 3) break;
        }
        return String.join(" <- ", methods);
    }

    public static void main(String[] args) throws Exception {
        var spans = new ArrayList<Span>();
        var view = Pattern.compile("PAIR_VIEW DROP (\\d+)");
        var next = Pattern.compile("PAIR_FRAME .*extractMs=(\\d+) .*flipMs=(\\d+)");
        // Flight Recorder can retain the initial JVM thread name after Minecraft renames it.
        long renderId = -1;
        long drop = 0;
        for (var line : Files.readAllLines(Path.of(args[1]))) {
            if (line.startsWith("PAIR_RENDER_THREAD ")) renderId = Long.parseLong(line.substring("PAIR_RENDER_THREAD ".length()));
            var v = view.matcher(line);
            if (v.find()) drop = Long.parseLong(v.group(1));
            var f = next.matcher(line);
            if (drop > 0 && f.find()) {
                spans.add(new Span(drop, Long.parseLong(f.group(1)), Long.parseLong(f.group(2)), new ArrayList<>()));
                drop = 0;
            }
        }
        if (spans.isEmpty() || renderId <= 0) throw new IllegalStateException();
        try (var file = new RecordingFile(Path.of(args[0]))) {
            while (file.hasMoreEvents()) {
                var e = file.readEvent();
                long start = e.getStartTime().toEpochMilli(), end = e.getEndTime().toEpochMilli();
                for (var s : spans) {
                    if (end < s.drop - 40 || start > s.flip + 20) continue;
                    var kind = e.getEventType().getName();
                    String label;
                    if (kind.equals("jdk.GCPhasePause")) label = "GC";
                    else {
                        boolean cpu = kind.equals("jdk.ExecutionSample") || kind.equals("jdk.NativeMethodSample");
                        var thread = cpu ? e.getThread("sampledThread") : e.getThread();
                        if (thread == null || renderId != thread.getJavaThreadId()) continue;
                        if (kind.equals("jdk.ClassLoad")) {
                            var c = e.getClass("loadedClass");
                            if (!visible(c)) continue;
                            label = "load " + c.getName();
                        } else if (cpu || kind.equals("jdk.JavaMonitorEnter") || kind.equals("jdk.ThreadPark")) {
                            label = kind.substring(4) + " " + sample(e);
                        } else continue;
                    }
                    s.rows.add("%+05d ms %6.2f ms %s".formatted(start - s.drop, e.getDuration().toNanos() / 1e6, label));
                }
            }
        }
        var out = new ArrayList<String>();
        out.add("Render thread samples and loads, JVM GC. Offset from DROP, duration, event. Sparse samples may miss short work.");
        int round = 0;
        for (var s : spans) {
            out.add("Drop " + ++round + "   extract +" + (s.extract - s.drop) + " ms   flip +" + (s.flip - s.drop) + " ms");
            s.rows.sort(Comparator.comparingInt(row -> Integer.parseInt(row.split(" ", 2)[0])));
            int loads = 0, kept = 0;
            for (var row : s.rows) {
                if (row.contains(" ms load ") && ++loads > 20) continue;
                if (kept++ < 150) out.add(row);
            }
            out.add(s.rows.size() + " matching events, " + loads + " public class loads");
        }
        Files.write(Path.of(args[2]), out);
    }
}
