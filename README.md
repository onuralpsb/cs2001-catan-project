# Catan | CS2001 Topic 50

**Team** — Çağrı OYAR (230201017) and Onur Alp Sabuncu (230201045)

Repository — https://github.com/onuralpsb/cs2001-catan-project

The release is based on commit 86b9556 and includes the local changes documented in the report and docs/design-evaluation/source-changes.patch.

## Open and inspect the shared archive

1. Extract the complete ZIP using **Extract All**. Open the extracted **Project** folder.
2. On Windows, double-click **Launch-Game.cmd**. It searches JAVA_HOME, the user's .jdks folder and PATH for a compatible installation.
3. Java 21 or newer is required. The JAR has no external runtime dependency. An IDE and Maven are optional for playing.
4. On any supported desktop system, open a terminal next to catan.jar and run:

~~~
java -jar catan.jar
~~~

The tested environment used Windows, OpenJDK 26.0.2 and Maven 3.9.16. The compiler targets Java 21. The JAR can run offline.

## Open in IntelliJ IDEA

1. Select **Open** and choose the folder containing pom.xml, or open pom.xml as a Maven project.
2. Under **File → Project Structure → Project**, select a JDK version 21 or newer. **SDK default** is suitable for the language level.
3. Allow Maven import to finish. If necessary, use **Reload All Maven Projects** in the Maven tool window. Initial dependency resolution needs internet.
4. Open src/main/java/edu/cs2001/catan/app/Main.java.
5. Run Main.main using the green Run button.
6. To repeat tests, use **Maven → Lifecycle → test**. GUI tests open and close Swing windows.

## Build and test from a terminal

Install a JDK (21+) and Apache Maven (3.9+). Open a terminal in the folder containing pom.xml:

~~~
java -version
mvn -version
mvn package
java -jar target/catan.jar
~~~

Run mvn test for the full suite. GUI workflows require a desktop display. In a headless environment, run mvn -Dheadless=true test, which skips GUI workflows. Run mvn -Dtest=JournalViewTest test for the journal strategy exercise.

JUnit Jupiter 5.11.4 is test-only. Build plugin and dependency versions are specified in pom.xml.

## Sample workflow

1. Select **New game**, choose 3 or 4 players and their human/computer controllers, then select a standard or seeded random map.
2. Place a settlement on a highlighted vertex and a road on an adjacent highlighted edge. The second setup round runs in reverse order.
3. Roll once per turn. Collect production, resolve the robber when required, trade, build or use development cards.
4. The first active player to reach 10 victory points on their own turn wins.
5. To inspect a game immediately, use **Open saved game** with sample-data/02-midgame.json. Explore **Board**, **Players** and **Game log → Dice statistics**.
6. Use **Save as**, reopen the saved file, then try sample-data/malformed/truncated.json. The error must leave the current game intact.

## Storage, examples and limitations

The default save folder is ~/Catan/saves. Version-1 saves are UTF-8 JSON up to 2 MiB. Four valid examples and six invalid fixtures are in sample-data/. The format and validation rules are documented in docs/save-format.md.

Dice statistics count valid rolls in the latest 500 retained journal lines. Loading restores the unfinished game state but does not restore the future random-number sequence. Full GUI verification requires a desktop display. The minimum application window is 1000 × 700.

To regenerate demonstration fixtures in a separate folder:

~~~
mvn test-compile
java -cp "target/test-classes;target/classes" edu.cs2001.catan.tools.SampleDataGenerator generated-samples
~~~

On Linux/macOS, use a colon between the classpath entries. The generator validates the four valid files and checks that the six invalid files are rejected.

## Submission documents

- docs/report/Catan_Technical_Report.pdf — 10-page report and two-page test appendix.
- docs/report/Report.md — editable report text.
- docs/Requirements_Audit.pdf — assessment against the general course requirements.
- docs/test-cases.md and docs/test-results/ — documented cases and actual execution evidence.
- docs/uml/, docs/screenshots/ and docs/design-evaluation/ — diagram, real application captures and controlled extension evidence.
- docs/contributions.md and docs/ai-use-statement.md — contribution plan and AI disclosure.
- docs/video-script.md — 18-minute two-person demonstration plan.

The demonstration recording and confirmation of individual contributions are pending. Both students must understand the complete system and be prepared for individual questioning and a small live change.

This educational implementation is unaffiliated with the Catan publisher. JUnit license and rule references are identified in the AI statement and report.
