# 3.10.6 – Two-player versus test pass

Tester: <name> · Date: <date> · Branch: feat/VFX-140_versus-results

## Rules under test (WBS 3.10)
- P1: A / D move, SPACE shoot. P2: LEFT / RIGHT move, ENTER shoot. ESC quits.
- Both players fight one wave (level 3 settings); player bullets never hit the other player.
- A kill scores for the player whose bullet made it. Each player has 3 lives; 0 lives = out.
- The match ends when the wave is cleared or both players are out.
- Higher score wins; equal scores go to more lives left; otherwise DRAW.

## Automated
- [ ] `bash scripts/test.sh` passes (VersusMatchTest, VersusResultTest, PlayerControlsTest, BulletOwnerTest)

## Manual
| # | Check | Result |
|---|---|---|
| 1 | Main menu shows "2P VERSUS" under PLAY, and all items up to EXIT are visible | |
| 2 | Selecting it opens the versus screen with two ships: P1 green (left), P2 blue (right) | |
| 3 | The controls hint shows in the middle for the first seconds, then disappears | |
| 4 | Both players move and shoot at the same time (hold A + LEFT, SPACE + ENTER together) | |
| 5 | A P1 kill raises only the P1 score; a P2 kill raises only the P2 score | |
| 6 | An enemy hit takes a life only from the ship that was hit; HUD lives update | |
| 7 | A player at 0 lives disappears and the HUD shows "OUT"; the other keeps playing | |
| 8 | Clearing the wave ends the match and opens the results screen | |
| 9 | Both players out ends the match and opens the results screen | |
| 10 | Results show the right winner (or DRAW), score, kills, lives and accuracy | |
| 11 | SPACE on results starts a rematch with fresh scores and lives | |
| 12 | ESC on results goes back to the main menu | |
| 13 | ESC during a match goes straight back to the main menu (no results) | |
| 14 | Single-player PLAY still works as before (HUD, items, coins, cash-out) | |

## Bugs found
| # | Description | Jira | Fixed in |
|---|---|---|---|
| | | | |
