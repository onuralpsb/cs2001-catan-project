# Execution evidence

The release code at acbc842 passed all 108 invocations in both full-build.txt and clean-build.txt. The latter was built from a fresh Git archive on Windows with OpenJDK 26.0.2 and Maven 3.9.16 using cached dependencies. Logs start at Maven project scanning and replace local paths with neutral labels.

Historical comparisons are included for reproducibility.

- upstream-baseline.txt records the original Windows failure at 86b9556.
- history-only.txt records the one-test control for the journal strategy exercise.
- before-fix.txt records three expected failures when the new GameFileStoreTest cases ran against the previous validator. Compare the 12-test class result in clean-build.txt.
- test-run.tsv lists the successful release invocations extracted from Surefire XML.
