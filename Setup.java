import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public class Setup {
    private static final String JUNIT_JAR = "junit-platform-console-standalone-1.11.4.jar";
    private static final String JUNIT_URL = "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.11.4/"
            + JUNIT_JAR;

    public static void main(String[] args) {
        Log.Log("Initializing gerd setup...");

        try {
            Path libDir = Paths.get("lib");
            if (!Files.exists(libDir)) {
                Files.createDirectories(libDir);
                Log.Log("Created lib/ directory.");
            }

            Path jarPath = libDir.resolve(JUNIT_JAR);
            if (!Files.exists(jarPath)) {
                Log.Log("Downloading JUnit 5 standalone launcher from Maven Central...");
                try (InputStream in = URI.create(JUNIT_URL).toURL().openStream()) {
                    Files.copy(in, jarPath, StandardCopyOption.REPLACE_EXISTING);
                }
                Log.Log("Saved " + JUNIT_JAR + " to lib/");
            } else {
                Log.Log(JUNIT_JAR + " is already present in lib/");
            }
        } catch (IOException e) {
            Log.Warning("Could not download JUnit automatically:\n" + e.getMessage() + "\n");
            Log.Warning("    'gerd test' will attempt to download it later, or you can place it in lib/ manually.");
        }

        String gerdPath = Paths.get("").toAbsolutePath().normalize().toString();

        Log.Log("Running automatic selftest to verify gerd...");
        boolean selftestPassed = false;
        try {
            ProcessBuilder pb = new ProcessBuilder("java", "-cp", gerdPath, "Gerd", "selftest");
            pb.inheritIO();
            Process process = pb.start();
            int exitCode = process.waitFor();
            selftestPassed = (exitCode == 0);
        } catch (IOException | InterruptedException e) {
            Log.Error("Error running selftest: " + e.getMessage());
        }

        Log.Log("");
        Log.Log("==========================================================================");
        if (selftestPassed) {
            Log.Log("Setup and selftest complete! gerd is working properly.");
        } else {
            Log.Log("Setup finished, though selftest reported an issue (see output above).");
        }
        Log.Log("To use gerd, navigate into your project directory and run:");
        Log.Log("    java -cp \"" + gerdPath + "\" Gerd <command>");
        Log.Log("");
        Log.Log("Available commands (run inside your project directory):");
        Log.Log("    java -cp \"" + gerdPath + "\" Gerd new project <name>");
        Log.Log("    java -cp \"" + gerdPath + "\" Gerd build");
        Log.Log("    java -cp \"" + gerdPath + "\" Gerd run <main entry>");
        Log.Log("    java -cp \"" + gerdPath + "\" Gerd test");
        Log.Log("    java -cp \"" + gerdPath + "\" Gerd clean");
        Log.Log("==========================================================================\n");
    }
}
