# Catan

A Java Swing implementation of the classic Catan board game for 3–4 players. Players settle a
hexagonal island, roll dice to collect resources, trade with each other or the bank, build roads,
settlements and cities, and play development cards. The first player to reach 10 victory points
on their own turn wins.

The game supports human and computer players, hot-seat play, standard and randomized maps, saving
and loading, and a built-in rules guide. Computer turns use the same game rules as human turns.

This is a non-commercial student project for CS2001 Topic 50. Catan is a trademark of its owner;
this project is not affiliated with or endorsed by the Catan publisher.

## Requirements

- Java 21 or newer
- Apache Maven 3.9 or newer
- A desktop display to run the Swing interface

The application has no runtime dependencies. JUnit Jupiter is used for tests.

## Build and run

From the directory containing `pom.xml`:

```bash
mvn package
java -jar target/catan.jar
```

Run tests with:

```bash
mvn test
```

The GUI workflow tests need a working desktop display. To run the remaining tests in a headless
environment, use `mvn test -Dheadless=true`.

## Play

1. Choose **New game**, select 3 or 4 players, set each player's name and controller, then choose
   the standard or random map. An optional seed makes a random map reproducible.
2. Each player places two settlements and adjacent roads in the setup rounds. The second
   settlement gives its owner starting resources.
3. On each turn, roll the dice. Matching terrain produces resources for adjacent settlements and
   cities. A 7 activates the robber; move it and steal from an eligible opponent.
4. Trade with another player or the bank, build roads/settlements/cities, or buy and play
   development cards. The board highlights legal placement locations.
5. End the turn. Human players can share the computer; a handover screen hides the next player's
   hand until they reveal it. Computer players take turns automatically.

Use **Help → Rules** for the full rules and building costs. The keyboard shortcuts are shown in
the **Game** menu.

## Save files and sample data

Save and open games from the **Game** menu. Saves use UTF-8 JSON and the `catan-save` format;
details are in [docs/save-format.md](docs/save-format.md). The current game is validated before a
loaded save replaces it.

`sample-data/` contains fresh, mid-game, three-player and random-map saves, plus malformed files
for demonstrating load errors. Regenerate them with:

```bash
mvn -Dheadless=true test-compile
java -cp target/test-classes:target/classes edu.cs2001.catan.tools.SampleDataGenerator
```

## Project layout

```text
src/main/java/edu/cs2001/catan/
  app/          Application entry point
  model/        Board, players, resources, buildings and development cards
  logic/        Rules engine, map setup, road network and computer player
  persistence/  JSON save format and file handling
  gui/          Swing interface, board drawing and dialogs
src/main/resources/  In-app rules
src/test/java/       Unit and GUI workflow tests, sample-data generator
docs/                Design, report, diagrams and test documentation
sample-data/         Example saves and malformed files
```

## Project documents

- [Technical report source](docs/report/report-template.html) and [generated HTML](docs/report/report.html)
- [Save-file format](docs/save-format.md)
- [Test cases](docs/test-cases.md)
- [Demo script](docs/video-script.md)
- [UML diagrams](docs/uml/)
