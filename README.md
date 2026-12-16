
# gerd - Java CLI Tool

`gerd` is a CLI written in Java to create, build, run and test a java project.
`gerd` does not need any configuration files (yet) and downloads JUnit for tests on its own.
In this version, `gerd` does not have the LibraryManager to automatically download dependencies.

## Required:
- Java Development Kit (JDK) must be installed and useable through terminal commands (`java` and `javac`)
- Internet is required to download Libraries such as JUnit when running `gerd test` or at the first use so `gerd` can download its dependencies

## Usage:

### First run:
> [!TIP]
> Setup.java will give you a command which you have to run in order to run `gerd` from anywhere. This is not a shortcut and `gerd` does not make a shortcut.
First, run `javac Gerd.java Log.java Setup.java` and `java Setup`
This requires Internet to download JUnit to test `gerd`.

### `gerd` commands:
> [!TIP]
> Running `gerd` without or invalid arguments will print a usage message. Don't forget to run the commands using the command `Setup.java` gave you.

```
gerd new <project|package> <name>  - Create a new project or package (see below)
gerd build                         - Builds the project's source files in src/
gerd run <main entry>              - Runs the project, requires main entry, the file that has the main method but without the .java extension (Main.java -> Main)
gerd test                          - Runs the test files in the test/ directory
gerd clean                         - Deletes the target/ directory
gerd selftest                      - Tests if `gerd` is working properly
```
`new` command:
```
new project     - Creates a new gerd project
new package     - Creates a new package
```

If you're in the project directory or src directory of your project,
`gerd` will create the package inside src and a `<name>.java` file inside the package directory

### Structure of a `gerd` project
A `gerd` project looks like this:

```
Gerd
├── lib
│   └── junit-platform-console-standalone-1.11.4.jar
├── src
│   └── HelloWorld.java
├── target
│   ├── HelloWorld.class
│   └── HelloWorldTest.class
└── test
    └── HelloWorldTest.java
```

Note that `gerd` searches src/ recursively to also catch packages.

## Future Features
- Download dependencies automatically via LibraryManager and a registry
- A cache so you don't need to download libraries every time

## Note
`gerd` is in early development. Commands assume a valid project structure
