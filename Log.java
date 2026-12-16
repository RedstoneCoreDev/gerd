
/**
 * Provides methods for printing log messages with specific style
 */
public class Log {

    public static final String RESET = "\u001B[0m";
    public static final String CYAN = "\u001B[36m";
    public static final String YELLOW = "\u001B[33m";
    public static final String RED = "\u001B[31m";

    /**
     * Prints a usage message
     */
    public static void printHelp() {
        System.out.println("Usage:");
        System.out.println("    gerd new <project|package> <name>    - Create a new project or package");
        System.out.println("    gerd build                           - Build the src directory");
        System.out.println("    gerd run <main entry>                - Run your project");
        System.out.println(
                "    gerd test                            - Run the tests for your projects. Will download JUnit automatically.");
        System.out.println("    gerd clean                           - Clean target folder");
        System.out.println("    gerd selftest                        - Test gerd");
        System.out.println("    gerd help                            - Prints this");

        // Log.Log(" gerd add library <library> - Adds Library to the local registry");
        // Log.Log(" gerd remove library <library> - Deletes Library from the local
        // registry");
    }

    /**
     * Prints a general log message
     *
     * @param message the message to print
     */
    public static void Log(String message) {
        System.out.println("[ > ] " + message);
    }

    /**
     * Prints a success message
     *
     * @param message the message to print
     */
    public static void Success(String message) {
        System.out.println(CYAN + "[ * ] " + message + RESET);
    }

    /**
     * Prints a warning message
     *
     * @param message the message to print
     */
    public static void Warning(String message) {
        System.out.println(YELLOW + "[ ! ] " + message + RESET);
    }

    /**
     * Prints a error message
     *
     * @param message the message to print
     */
    public static void Error(String message) {
        System.err.println(RED + "[ X ] " + message + RESET);
    }
}
