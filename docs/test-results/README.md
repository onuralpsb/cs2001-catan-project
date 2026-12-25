# Execution evidence

The release code at acbc842 passed all 108 invocations in both full-build.txt and clean-build.txt. The latter was built from a fresh Git archive on Windows with OpenJDK 26.0.2 and Maven 3.9.16 using cached dependencies. Logs start at Maven project scanning and replace local paths with neutral labels.

Historical comparisons are included for reproducibility.

- upstream-baseline.txt records the original Windows failure at 86b9556.
- history-only.txt records the one-test control for the journal strategy exercise.
- before-fix.txt records three expected failures when the new GameFileStoreTest cases ran against the previous validator. Compare the 12-test class result in clean-build.txt.
- test-run.tsv lists the successful release invocations extracted from Surefire XML.

## Test timing change after acbc842

On a two-core Linux machine, GuiWorkflowTest failed intermittently with "Timed out waiting" messages (g02, g11 and g17). The test ran the computer players with a 1 ms Swing timer. The timer could fire again before the previous step had finished refreshing the window, and Swing can drop an event in that case. The test delay is now 50 ms. The application uses 650 ms, so the game itself is not affected, and its sources and JAR are unchanged. The logs in this folder were recorded at acbc842, before this change.
