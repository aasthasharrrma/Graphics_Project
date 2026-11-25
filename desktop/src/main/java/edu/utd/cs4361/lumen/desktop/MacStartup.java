package edu.utd.cs4361.lumen.desktop;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

/**
 * GLFW on macOS must run on the process's first thread, which needs the JVM flag
 * {@code -XstartOnFirstThread}. Gradle's run task adds it, but a player who
 * double-clicks the release jar or types {@code java -jar} would get a crash.
 * This helper relaunches the JVM with the flag when it is missing.
 */
final class MacStartup {
    private static final String MARKER = "lumen.relaunched";

    private MacStartup() { }

    /** @return true if a child JVM was started and this one should exit. */
    static boolean relaunchIfNeeded(String[] args) {
        if (!System.getProperty("os.name", "").toLowerCase().contains("mac")) return false;
        if (System.getProperty(MARKER) != null) return false;
        List<String> jvmArgs = ManagementFactory.getRuntimeMXBean().getInputArguments();
        if (jvmArgs.contains("-XstartOnFirstThread")) return false;

        String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
        List<String> cmd = new ArrayList<>();
        cmd.add(java);
        cmd.add("-XstartOnFirstThread");
        cmd.add("-D" + MARKER + "=true");
        cmd.addAll(jvmArgs);
        cmd.add("-cp");
        cmd.add(System.getProperty("java.class.path"));
        cmd.add(DesktopLauncher.class.getName());
        for (String a : args) cmd.add(a);
        try {
            Process child = new ProcessBuilder(cmd).inheritIO().start();
            child.waitFor();
            return true;
        } catch (Exception e) {
            System.err.println("Could not relaunch with -XstartOnFirstThread: " + e.getMessage());
            return false;
        }
    }
}
