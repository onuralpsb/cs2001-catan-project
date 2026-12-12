# Catan demonstration video script (about 10 minutes)

Show the application running and explain the rules, design and tests as you demonstrate them.
**[O]** is Onur Alp Sabuncu and **[Ç]** is Çağrı Oyar; adjust the speaker split to match your
contributions.

## Preparation

- Build and start the app: `mvn package && java -jar target/catan.jar`.
- Keep the README, in-app rules and source files open for reference.
- Use **New game** to set up one human and computer players on the standard map.

| Time | Speaker | Demonstration |
|---|---|---|
| 0:00–1:00 | O + Ç | Introduce the project and explain that it is a Java 21/Swing implementation of Catan for 3–4 players. |
| 1:00–2:00 | Ç | Show the welcome screen and new-game dialog. Point out the player/controller choices, standard and random maps, and optional reproducible seed. Demonstrate a validation error, then start the game. |
| 2:00–4:00 | O | Play the setup rounds by placing settlements and adjacent roads on highlighted board locations. Explain the distance rule and the starting resources from the second settlement. |
| 4:00–6:00 | Ç | Roll the dice, identify producing terrain and resources, then demonstrate a bank trade and a build. Show a development-card purchase or play if the current hand allows it. |
| 6:00–7:00 | O | Explain robber movement on a 7, the hand limit and stealing. Show the player summary, game log and hot-seat hand privacy. |
| 7:00–8:00 | Ç | Save a game, make a move, then load the save. Open a malformed example from `sample-data/malformed/` to show validation without losing the current game. |
| 8:00–9:00 | O | Walk through `Board`, `Player`, `GameState`, `GameEngine` and `ComputerTurnPlanner`. Show how rules are checked by the same engine for human and computer turns, and how the board is drawn by `BoardPanel`. |
| 9:00–10:00 | Ç | Run `mvn test -Dheadless=true`. Explain that domain, persistence, board and simulation tests run headlessly; GUI workflow tests require a desktop display. Close with each student's contribution. |

Before recording, confirm the on-screen labels and behavior match the current build. For a fresh
game, the player count is 3 or 4, the win target is 10 points, and the map can be standard or
random.
