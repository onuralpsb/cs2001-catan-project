# Documented test cases

Observed results were obtained by running the submitted implementation. The complete 108-test run is recorded in test-results/test-run.tsv and the Maven logs.

| ID | JUnit method | Setup / input | Expected | Observed | Status |
| --- | --- | --- | --- | --- | --- |
| 01 | islandHasNineteenTilesFiftyFourVerticesAndSeventyTwoEdges | Create a new island | 19 hexes, 54 vertices and 72 edges | 19 / 54 / 72 | PASS |
| 02 | setupRoadMustTouchTheNewSettlement | Select a setup road away from the new settlement | Reject the disconnected road | Disconnected edge rejected | PASS |
| 03 | buildingsDifferInPointsProductionAndPlacementRule | Visit Road, Settlement and City through Building references | Points and production are 0, 1, 2 with three rule types | Values and rule types matched | PASS |
| 04 | settlementsProduceOneAndCitiesTwo | Place a settlement and city beside an 8. Roll 5 + 3 | Owners receive 1 and 2 resources, third player receives 0 | Hands 1 / 2 / 0 | PASS |
| 05 | theRobberBlocksItsTile | Put the robber on an 8. Roll 4 + 4 | Adjacent buildings produce nothing | Both hands stayed at 0 | PASS |
| 06 | aSevenMakesBigHandsDiscardHalfAndProducesNothing | Roll 3 + 4 with hands of 9, 8 and 7 cards | Hands become 5, 4, 7. Enter robber phase | 5 / 4 / 7 and MOVE_ROBBER | PASS |
| 07 | missingResourcesAreNamedAndNothingChanges | Try to build without sufficient resources | Name missing resources and preserve state | Error and unchanged state verified | PASS |
| 08 | theBankTradesFourForOne | Trade with the bank without a harbor | Give four cards and receive one | Resource counts matched | PASS |
| 09 | aDeclinedTradeChangesNothing | Have the partner decline a valid offer | Preserve both hands | Both hands unchanged | PASS |
| 10 | g03_rollButtonRollsOnceAndEnablesBuilding | Click Roll in the GUI | Disable a second roll and enable building | Button states matched | PASS |
| 11 | g05_unaffordableBuildShowsTheReasonAndCancelWorks | Open an unaffordable build and cancel placement | Explain the cost and exit placement mode | Message and cancellation verified | PASS |
| 12 | g06_clicksOutsideTheHighlightedTargetsAreIgnored | Click outside highlighted placement targets | Do not apply a move | Illegal click had no effect | PASS |
| 13 | g13_playersTableFiltersAndShowsDetails | Filter the table and open player details | Details belong to the selected visible player | Expected player matched | PASS |
| 14 | g14_saveThenLoadAndRejectABrokenFile | Save, reopen, then load a broken file through the GUI | Restore valid save and preserve game after bad load | Round trip and recovery passed | PASS |
| 15 | g16_theTenthPointEndsTheGameAndShowsTheStandings | Earn the tenth point through the GUI | End the game and show standings | End state and standings verified | PASS |
| 16 | invalidTimestampCannotReplaceAValidSave | Write invalid savedAt over a valid save | Reject the write and retain the previous save | Error and previous file verified | PASS |
| 17 | statisticsCountOnlyValidRollsAndIncludeEmptyBins | Supply totals 2, 7, 12, an incorrect sum and a text event | Count three rolls and show zero for empty bins | All 11 bins and count matched | PASS |
| 18 | computerAndScriptedPlayersShareTheAgentInterface | Ask two PlayerAgent implementations to discard four cards | Both return an affordable four-card selection | Both implementations met contract | PASS |
| 19 | missingEarnedAwardCannotLowerTheScore | Remove the earned Largest Army award from a seeded game | Reject load and write. Preserve the original score | Both operations rejected. Score preserved | PASS |
| 20 | setupRejectsRolledDice | Set both setup dice to six | Reject rolls before normal turns | Rejected with a dice error | PASS |
| 21 | setupRejectsDevelopmentCardEffects | Mark a card played in setup with two free roads, then zero | Reject both inconsistent states | Both loads rejected | PASS |
