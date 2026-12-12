# AI-use statement

**Team:** Onur Alp Sabuncu (230201045) · Çağrı Oyar (230201017)
**Project:** Hearthland, CS2001 Topic 50

## Tools used

| Tool | Main purposes |
|---|---|
| **Claude Code** (Anthropic; model Claude Opus 5.5), used in the Claude desktop app | Reading the course requirements and the scanned rulebook; checking the rules against an online summary; designing the class structure; generating Java source code, JUnit tests, the in-app rules text, sample data, UML (PlantUML) and documentation drafts; running the build and tests; debugging |
| *(add any other tool you used, e.g. ChatGPT, GitHub Copilot, a translator)* | |

We used AI output as a draft. We are responsible for every submitted line, and both of us must
be able to explain, trace, debug and modify any part of the program.

## How outputs were checked

* **Rules:** every rule in `GameEngine`, the event effects and the metropolis powers was compared
  with the Turkish rulebook (pages 1–16) and with an English rules summary of *CATAN – On the
  Road*. Points the rulebook leaves open are listed in the Rules tab under "Interpretations and
  limits".
* **Automated tests:** 74 JUnit tests, including 15 GUI workflow tests and a 60-game simulation
  that validates every game invariant after every action. Raw output:
  `docs/test-results/mvn-test-output.txt`.
* **Screens:** every screenshot in the report was rendered from the real application and looked
  at, not assumed.
* **Documentation:** each claim in the README, report and save-format description was checked
  against the code (class names, button labels, messages, limits).

## Representative examples of AI output that was checked and corrected

The first five examples are wrong or incomplete AI-generated outputs that were caught by tests,
by rendering the GUI, or by reviewing the code during development. Each was then corrected.

| # | What the AI produced | How it was detected | Correction |
|---|---|---|---|
| 1 | The card factory test assumed **118** playable cards | Counting the box contents in the rulebook: 120 cards − 2 special cards − **4 rule-summary cards** | Expected count changed to 114; javadoc and Rules tab updated |
| 2 | `CardComponent` called `getAccessibleContext().setAccessibleName(...)` on a plain `JComponent` | `NullPointerException` the first time the table was rendered (screenshot tool) | Call removed (a plain `JComponent` has no accessible context) |
| 3 | `CardPainter` restored the clip with `g.setClip(null)` | At the minimum window size, cards painted over the action panel and the hand bar | Intersect with and restore the parent clip; regression test `CardPainterTest` (fails on the old code) |
| 4 | A Robber test placed knights directly without updating the awards | The test failed with "Largest Army held by wrong player" from `StateValidator` | The test now calls `engine.updateAwards()`, like the real engine does after a build |
| 5 | Saved files were created with owner-only permissions (`rw-------`) | Checking the sample files | `GameFileStore` copies the old file's permissions, or uses `rw-r--r--` for a new file |
| 6 | The game ended with a plain message "use Game ▸ New game" | Review against the topic guide ("result screen, restart") | Result screen with *Play again (same players)* / *New game…* / *Close*; GUI test `g15` |
| 7 | *(Student example: something you checked or changed yourself, e.g. a rule you verified in the rulebook, a test you added, a message you rewrote)* | | |
| 8 | *(Student example)* | | |

## What we did ourselves

*(Each student completes this in their own words before submission: for example, which parts
you reviewed line by line, which tests you ran or wrote, which rule questions you settled, and
what you changed.)*

* Onur Alp Sabuncu: …
* Çağrı Oyar: …

A complete transcript of the AI sessions is available on request.
