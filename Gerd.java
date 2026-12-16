import java.io.InputStream;
import java.net.URI;
import java.nio.file.StandardCopyOption;
import java.io.IOException;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;

public class Gerd {

    public static void main(String[] args) {

        if (args.length == 0) {
            Log.Log("No Arguments given");
            Log.printHelp();
            System.exit(1);
        }

        String command = args[0];
        String err;

        switch (command) {
            case "build":
                err = build();
                if (!err.isEmpty()) {
                    Log.Error(err);
                    System.exit(1);
                }
                break;

            case "run":
                if (args.length < 2) {
                    Log.Error("Too few Arguments given");
                    Log.printHelp();
                    System.exit(1);
                }
                err = run(args[1]);
                if (!err.isEmpty()) {
                    Log.Error(err);
                    System.exit(1);
                }
                break;

            case "test":
                err = test();
                if (!err.isEmpty()) {
                    Log.Error(err);
                    System.exit(1);
                }
                break;

            case "clean":
                try {
                    deleteDirectory("target");
                } catch (Exception e) {
                    Log.Error("Failed to delete target/");
                    System.exit(1);
                }
                break;

            case "new":
                System.exit(new_handler(args));
                break;

            case "selftest":
                err = selftest();
                if (!err.isEmpty()) {
                    Log.Error(err);
                    System.exit(1);
                }
                break;

            case "help":
                Log.printHelp();
                break;

            default:
                Log.Error("No such Argument");
                Log.printHelp();
                System.exit(1);
                break;
        }
    }

    /**
     * Builds the Project by searching Files and compiling with a terminal command
     *
     * @return error message or empty on success
     */
    private static String build() {
        try {
            createDirectory("lib");
            createDirectory("target");
        } catch (IOException e) {
            return "Could not create directories lib/, target/";
        }

        // Find all Libraries
        List<String> libFiles;
        libFiles = listFilesWithExtension("lib", ".jar");
        String libraries = "";
        // if NOT empty
        if (!libFiles.isEmpty()) {
            // Create useable String for command
            libraries = createPathFromList(libFiles);
        }

        // Find all source files
        List<String> sourceFiles;
        sourceFiles = listFilesWithExtension("src", ".java");
        if (sourceFiles.isEmpty()) {
            return "Could not list Files from src/";
        }

        // build the command
        List<String> command = new ArrayList<>();
        command.add("javac");
        command.add("-cp");
        if (libFiles.isEmpty()) {
            command.add("target");
        } else {
            command.add("target" + File.pathSeparator + libraries);
        }
        command.add("-d");
        command.add("target");
        command.addAll(sourceFiles);
        // execute the command
        int exitCode;
        try {
            exitCode = runProcess(command);
        } catch (Exception e) {
            return "Could not compile, process failed to run";
        }
        if (exitCode != 0) {
            return "Process exited with exit code: " + exitCode;
        }

        return "";
    }

    /**
     * Runs the Project compiled .class files from target/
     *
     * @param main main entry point
     * @return String error message or empty on success
     */
    private static String run(String main) {
        try {
            createDirectory("lib");
        } catch (IOException e) {
            return "Could not create directory lib/";
        }

        List<String> libFiles;
        libFiles = listFilesWithExtension("lib", ".jar");
        String libraries = createPathFromList(libFiles);

        String classPath = "target" + (libraries.isEmpty() ? "" : File.pathSeparator + libraries);

        // build the command
        List<String> command = new ArrayList<>();
        command.add("java");
        command.add("-cp");
        command.add(classPath);
        command.add(main);
        // execute the command
        int exitCode;
        try {
            exitCode = runProcess(command);
        } catch (Exception e) {
            return "Could not run project, process failed to run";
        }
        if (exitCode != 0) {
            return "Process exited with exit code: " + exitCode;
        }

        return "";
    }

    /**
     * Runs the test files in test/
     *
     * @return String error message or empty on success
     */
    private static String test() {

        try {
            createDirectory("lib");
            createDirectory("target");
        } catch (IOException e) {
            return "Could not create directories lib/, target/";
        }

        // Find all Libraries in the lib directory
        List<String> libFiles;
        libFiles = listFilesWithExtension("lib", ".jar");

        String junitJar = "";
        String libraries = "";
        if (!libFiles.isEmpty()) {

            libraries = createPathFromList(libFiles);

            // Find JUnit Launcher
            junitJar = libFiles.stream()
                    .filter(f -> f.contains("junit-platform-console-standalone"))
                    .findFirst()
                    .orElse("");
        }

        if (junitJar.isEmpty()) {
            Log.Log("JUnit standalone launcher jar not found in lib/. Attempting download...");
            if (downloadJUnit()) {
                junitJar = Path.of("lib", "junit-platform-console-standalone-1.11.4.jar").toString();
            } else {
                return "Could not find or download JUnit standalone launcher jar in lib/";
            }
        }
        libFiles = listFilesWithExtension("lib", ".jar");
        if (!libFiles.isEmpty()) {
            libraries = createPathFromList(libFiles);
        }

        // Find all Test Files in the test directory
        List<String> testFiles;
        testFiles = listFilesWithExtension("test", ".java");

        // build the command
        List<String> command = new ArrayList<>();
        command.add("javac");
        command.add("-cp");
        if (!libFiles.isEmpty()) {
            command.add("target" + File.pathSeparator + libraries);
        } else {
            command.add("target");
        }
        command.add("-d");
        command.add("target");
        command.addAll(testFiles);
        // execute the command
        int exitCode;
        try {
            exitCode = runProcess(command);
        } catch (Exception e) {
            return "Could not run tests, process failed to run";
        }
        if (exitCode != 0) {
            return "Process exited with exit code: " + exitCode;
        }

        // build the command
        List<String> runCommand = new ArrayList<>();
        runCommand.add("java");
        runCommand.add("-jar");
        runCommand.add(junitJar);
        runCommand.add("--class-path");
        runCommand.add("target");
        runCommand.add("--scan-class-path");
        // execute the command
        try {
            exitCode = runProcess(runCommand);
        } catch (Exception e) {
            return "Could not run JUnit, process failed to run";
        }
        if (exitCode != 0) {
            return "Process exited with exit code: " + exitCode;
        }

        return "";
    }

    /**
     * Runs an automated end-to-end self-test of gerd commands in a temporary
     * directory.
     *
     * @return error message or empty on success
     */
    public static String selftest() {
        String testProjName = "gerd_selftest_tmp";
        Path testProjPath = Path.of(testProjName).toAbsolutePath().normalize();

        String rootDir = System.getProperty("user.dir");

        try {
            deleteDirectory(testProjName);

            Log.Log("[1/5] Testing 'new project'...");
            if (new_project(testProjName) != 0) {
                return "Selftest failed at: new project";
            }

            String mainCode = """
                    public class HelloWorld {
                        public static int add(int a, int b) { return a + b; }
                        public static void main(String[] args) {
                            System.out.println("Selftest Main Output: " + add(2, 3));
                        }
                    }
                    """;
            String testCode = """
                    import org.junit.jupiter.api.Test;
                    import static org.junit.jupiter.api.Assertions.assertEquals;

                    public class HelloWorldTest {
                        @Test
                        void testAdd() {
                            assertEquals(5, HelloWorld.add(2, 3));
                        }
                    }
                    """;

            Files.writeString(testProjPath.resolve("src").resolve("HelloWorld.java"), mainCode);
            Files.writeString(testProjPath.resolve("test").resolve("HelloWorldTest.java"), testCode);

            java.util.function.Function<List<String>, Integer> runGerdInTemp = (gerdArgs) -> {
                try {
                    List<String> command = new ArrayList<>();
                    command.add("java");
                    command.add("-cp");
                    command.add(rootDir);
                    command.add("Gerd");
                    command.addAll(gerdArgs);

                    ProcessBuilder pb = new ProcessBuilder(command);
                    pb.directory(testProjPath.toFile());
                    pb.inheritIO();
                    return pb.start().waitFor();

                } catch (Exception e) {
                    return -1;
                }
            };

            Log.Log("[2/5] Testing 'build'...");
            if (runGerdInTemp.apply(List.of("build")) != 0) {
                return "Selftest failed at: build";
            }
            if (!Files.exists(testProjPath.resolve("target").resolve("HelloWorld.class"))) {
                return "Selftest failed: HelloWorld.class was not created in target/";
            }

            Log.Log("[3/5] Testing 'run'...");
            if (runGerdInTemp.apply(List.of("run", "HelloWorld")) != 0) {
                return "Selftest failed at: run";
            }

            Log.Log("[4/5] Testing 'test'...");
            if (runGerdInTemp.apply(List.of("test")) != 0) {
                return "Selftest failed at: test";
            }

            Log.Log("[5/5] Testing 'clean'...");
            if (runGerdInTemp.apply(List.of("clean")) != 0) {
                return "Selftest failed at: clean";
            }
            if (Files.exists(testProjPath.resolve("target"))) {
                return "Selftest failed: target/ was not deleted by clean";
            }

            Log.Log("ALL SELFTESTS PASSED!");
            return "";

        } catch (Exception e) {
            return "Selftest crashed with exception: " + e.getMessage();
        } finally {
            try {
                deleteDirectory(testProjName);
            } catch (IOException ignored) {
            }
        }
    }

    /**
     * Handles the new command from the CLI
     *
     * @param args all arguments given to the CLI
     */
    private static int new_handler(String[] args) {

        String command;
        String argument;
        try {
            command = args[1];
            argument = args[2];
        } catch (Exception e) {
            Log.Error("Invalid Argument");
            Log.printHelp();
            return 1;
        }

        int err;
        switch (command) {
            case "project":
                err = new_project(argument);
                if (err == 1) {
                    Log.Error("Failed to create new project");
                    return 1;
                }
                break;

            case "package":
                err = new_package(argument);
                if (err == 1) {
                    Log.Error("Failed to create new package");
                }
                break;

            default:
                break;
        }
        return 0;
    }

    /**
     * Creates a new project
     *
     * @param name of the project
     * @return 0 on success, 1 on failure
     */
    private static int new_project(String name) {
        Path projectDirectory;
        try {
            projectDirectory = createDirectory(name);
            createDirectory(projectDirectory.resolve("src"));
            createDirectory(projectDirectory.resolve("test"));
            createDirectory(projectDirectory.resolve("target"));
            createDirectory(projectDirectory.resolve("lib"));
            return 0;
        } catch (Exception e) {
            return 1;
        }
    }

    /**
     * Creates a new package folder and java file
     *
     * @param name of the package
     * @return 0 on success, 1 on failure
     */
    private static int new_package(String name) {

        Path cwd = Path.of(System.getProperty("user.dir"));
        String lowerPkg = name.toLowerCase();
        boolean isSrc = cwd.getFileName() != null && cwd.getFileName().toString().equals("src");

        try {
            if (isSrc) {
                Path pkgDir = createDirectory(lowerPkg);
                Files.createFile(pkgDir.resolve(name + ".java"));
            } else {
                Path pkgDir = createDirectory(Path.of("src", lowerPkg));
                Files.createFile(pkgDir.resolve(name + ".java"));
            }
        } catch (IOException e) {
            return 1;
        }

        return 0;
    }

    /**
     * Creates a directory
     *
     * @param name is the directory name
     * @return Path which was created
     *
     * @throws IOException              if an IO Error occurs
     * @throws IllegalArgumentException if Path is invalid
     */
    private static Path createDirectory(String name) throws IOException {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Directory name must not be blank");
        }

        return createDirectory(Path.of(name));
    }

    /**
     * Creates a directory
     *
     * @param path is the directory path
     * @return Path which was created
     *
     * @throws IOException              if an IO Error occurs
     * @throws IllegalArgumentException if Path is invalid
     */
    private static Path createDirectory(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("Path must not be null");
        }

        Path cwd = Path.of("").toAbsolutePath().normalize();
        Path directory = (path.isAbsolute() ? path : cwd.resolve(path)).normalize();

        if (!directory.startsWith(cwd) || directory.equals(cwd)) {
            throw new IllegalArgumentException("Path must be inside the current directory");
        }

        Files.createDirectories(directory);
        return directory;
    }

    /**
     * Deletes a directory
     *
     * @param directory which to delete
     * @return number of failed deletions
     *
     * @throws IOException if an IO Error occurs
     */
    private static int deleteDirectory(String directory) throws IOException {
        Path path = Path.of(directory);
        if (!Files.exists(path))
            return 0;

        int fails = 0;

        for (int attempts = 0; attempts < 3; attempts++) {
            fails = 0;

            try (var paths = Files.walk(path)) {
                var iterator = paths.sorted(Comparator.reverseOrder()).iterator();

                while (iterator.hasNext()) {
                    try {
                        Files.delete(iterator.next());
                    } catch (IOException e) {
                        fails++;
                    }
                }
            }

            if (fails == 0) {
                break;
            }

            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return fails;
    }

    /**
     * Lists all Files with a specific Extension
     *
     * @param directory to search in
     * @param extension to search for
     * @return List<String> with all Files as individual items
     */
    private static List<String> listFilesWithExtension(String directory, String extension) {
        try {
            List<String> sourceFiles = Files.walk(Paths.get(directory))
                    .filter(p -> p.toString().endsWith(extension))
                    .map(Path::toString)
                    .collect(Collectors.toList());
            return sourceFiles;

        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /**
     * Converts a List to a Path
     *
     * @param list to create the String from
     * @return the Path as String
     */
    private static String createPathFromList(List<String> list) {
        String result = "";
        boolean firstTime = true;
        for (String item : list) {
            if (firstTime) {
                result += item;
                firstTime = false;
            } else {
                result += File.pathSeparator + item;
            }
        }
        return result;
    }

    /**
     * Executes a command as a seperate process
     *
     * @param command seperated by space in individual items
     * @return exit code
     *
     * @throws IOException
     * @throws InterruptedException
     */
    private static int runProcess(List<String> command) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.inheritIO();
        Process process = pb.start();
        int exitCode = process.waitFor();
        return exitCode;
    }

    /**
     * Downloads the JUnit Platform Console Standalone JAR from Maven Central into
     * lib/
     *
     * @return true if downloaded successfully, false otherwise
     */
    private static boolean downloadJUnit() {
        String version = "1.11.4";
        String jarName = "junit-platform-console-standalone-" + version + ".jar";
        String mavenUrl = "https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/"
                + version + "/" + jarName;

        try {
            createDirectory("lib");
            Path destination = Path.of("lib", jarName);

            Log.Log("Downloading " + jarName + " from Maven Central...");
            try (InputStream in = URI.create(mavenUrl).toURL().openStream()) {
                Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            Log.Log("Saved to lib/" + jarName);
            return true;

        } catch (IOException e) {
            Log.Error("Failed to download JUnit: " + e.getMessage());
            Log.Log("Download JUnit from " + mavenUrl + " and put it in the lib/ folder");
            return false;
        }
    }
}
