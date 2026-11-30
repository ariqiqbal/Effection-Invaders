# Player Profiles – Design (WBS 3.9.1)

Owner: Ariq · Jira: VFX-145 (design), VFX-146 (implement), VFX-147 (test) · Depends on: 3.3.1 (single `save.txt`)

## 1. Goal

More than one player can play on the same computer. Each player has a **profile** with a name and **their own save data**: coins, diamonds, shop purchases, equipment, stats and achievements. The player can create, rename, switch and delete profiles.

This extends the first-time profile screen from VFX-98 (#25). The first launch still asks for one name.

## 2. Scope

| In scope | Out of scope |
|---|---|
| Create, rename, switch, delete a profile | Passwords or online accounts |
| Own save data per profile | Profile pictures |
| Active profile is kept after a restart | Moving data between profiles |
| Old `save.txt` becomes the first profile (no lost progress) | Changes to game play |

## 3. Rules

| Rule | Value | Why |
|---|---|---|
| Name characters | `A–Z`, `0–9`, shown in upper case | Same as VFX-98, fits the pixel font |
| Name length | 1 to 8 | Same as VFX-98, fits the HUD |
| Duplicate name | Not allowed (`ARIQ` = `ariq`) | The high score table shows names only |
| Maximum profiles | 4 | All rows fit on one screen with the key hints |
| Delete | Not the active profile, not the last profile | The game always has one active profile |
| Delete confirm | `Y` deletes, `N` or `ESC` cancels | Delete cannot be undone |
| Rename | Data stays with the profile | Data is stored by profile ID, not by name |

## 4. Screens

### 4.1 First launch (no profile) – unchanged from VFX-98

```
                INVADERS
             WELCOME, PILOT
            ENTER YOUR NAME
               >  ARIQ_  <
       UP TO 8 LETTERS OR NUMBERS

        TYPE NAME, ENTER TO START
```

### 4.2 Profile list – new, opened from main menu item `Profiles`

```
                PROFILES

          > ARIQ        ★ ACTIVE <      ← green highlight bar (MenuLayout)
            SUFI
            DIAN
            + NEW PROFILE                ← hidden when 4 profiles exist

     COINS 120   DIAMONDS 7   BEST 4520  ← data of the selected row

  ↑↓ select  ENTER play as  R rename
  DEL delete  ESC back
```

### 4.3 Name input – create and rename (reuse of 4.1 input)

```
              NEW PROFILE                 (or: RENAME ARIQ)
               >  SUFI_  <
       UP TO 8 LETTERS OR NUMBERS
          NAME ALREADY USED               ← red, only on error

        ENTER save   ESC cancel
```

### 4.4 Delete confirm

```
           DELETE PROFILE SUFI?
     ALL COINS, ITEMS AND STATS ARE LOST

           Y delete   N cancel
```

### 4.5 Messages (2 s, then back to the list)

| Event | Message |
|---|---|
| Created | `PROFILE CREATED` |
| Renamed | `PROFILE RENAMED` |
| Switched | `PLAYING AS ARIQ` |
| Deleted | `PROFILE DELETED` |
| Save failed | `COULD NOT SAVE` (red), stay on the screen (same as the #25 fix) |

## 5. Controls

| Key | List (4.2) | Name input (4.3) | Confirm (4.4) |
|---|---|---|---|
| `↑` `↓` | Select row (skip nothing) | – | – |
| `ENTER` | Selected profile: make active. `+ NEW`: open input | Save | – |
| `R` | Rename selected | Type `R` | – |
| `DEL` / `BACKSPACE` | Delete selected (opens 4.4) | Delete last character | – |
| `Y` / `N` | – | Type letter | Delete / cancel |
| `ESC` | Back to main menu | Cancel | Cancel |
| Mouse | Hover selects, click = `ENTER` | – | – |

The main menu shows the active name under the title: `PLAYER: ARIQ`.

## 6. Save Format (`save.txt`)

Each profile has a fixed ID (`p1`, `p2`, …). Rename changes only the name, so the data does not move.

| Section | Before (3.3.1) | After | Scope |
|---|---|---|---|
| Player list | `player.name=ARIQ` | `player.active=p1`, `player.ids=p1,p2`, `player.p1.name=ARIQ` | Global |
| High scores | `scores.*` | `scores.*` (unchanged, names are profile names) | Global, shared table |
| Stats + achievements | `profile.*` | `p1.profile.*` | Per profile |
| Coins + diamonds | `currency.*` | `p1.currency.*` | Per profile |
| Shop purchases | `shop.*` | `p1.shop.*` | Per profile |
| Equipment | `equipment.*` | `p1.equipment.*` | Per profile |

Example:

```
player.active=p1
player.ids=p1,p2
player.p1.name=ARIQ
player.p2.name=SUFI
p1.currency.coins=120
p1.currency.diamonds=7
p1.shop.extraSlots=1
p2.currency.coins=0
scores.0.name=ARIQ
scores.0.score=4520
```

### 6.1 How the code finds a section

`FileManager.loadSection(name)` and `saveSection(name, …)` add the active ID in front of per-profile sections (`profile`, `currency`, `shop`, `equipment`). `PurchaseManager`, `ItemSystem` and the currency managers do not change.

### 6.2 Old save file (migration)

When `player.ids` is missing and `player.name` exists:

1. Create `p1` with that name, set it active.
2. Move `profile.*`, `currency.*`, `shop.*`, `equipment.*` to `p1.*`.
3. Write the file once.

The player keeps all progress (lesson from #17).

### 6.3 Switch and delete

- **Switch:** set `player.active`, then reload the singletons that cache data: `CurrencyManager`, `DiamondManager`, `PurchaseManager`, `ItemSystem` equipment, `PlayerProfile`.
- **Delete:** remove `player.<id>.name`, remove the ID from `player.ids`, remove every `<id>.*` key. High scores stay.

## 7. Code Plan (for VFX-146)

| File | Change |
|---|---|
| `engine/FileManager.java` | Profile list API: `listProfiles`, `createProfile`, `renameProfile`, `deleteProfile`, `setActiveProfile`; per-profile prefix in `loadSection` / `saveSection`; migration |
| `engine/PlayerProfiles.java` (new) | Name rules (valid, unique, max 4), no Swing, easy to test |
| `screen/ProfileScreen.java` | Add list, rename and delete modes to the existing input |
| `screen/MenuItem.java`, `TitleScreen` | New item `Profiles`; show `PLAYER: <name>` |
| `engine/Core.java` | Open the profile list from the menu; reload managers after a switch |
| `engine/DrawManager.java` | `drawProfileList`, `drawProfileConfirm` |

Complexity: keep each new method at CC ≤ 10. One mode per method in `ProfileScreen` (list / input / confirm).

## 8. Test Cases (for VFX-147)

| # | Case | Expected |
|---|---|---|
| T1 | Create with empty name | ENTER does nothing |
| T2 | Create `ariq` when `ARIQ` exists | `NAME ALREADY USED`, not saved |
| T3 | Create the 5th profile | `+ NEW PROFILE` not shown |
| T4 | Rename `ARIQ` → `KAI` | Same coins and items under the new name |
| T5 | Rename to own name | Allowed (no duplicate error) |
| T6 | Switch to `SUFI`, buy an item, switch back | `ARIQ` does not have the item |
| T7 | Delete active or last profile | Not allowed |
| T8 | Delete `SUFI`, then `Y` | All `p2.*` keys removed, high scores stay |
| T9 | Delete, then `N` / `ESC` | Nothing changes |
| T10 | Restart the game | Same active profile and data |
| T11 | Old `save.txt` with `player.name` | Becomes `p1`, coins and shop kept |
| T12 | `save.txt` read-only | `COULD NOT SAVE`, game keeps running |

Unit tests: T1–T5, T7, T8, T11 in `test/engine/PlayerProfilesTest.java` and `FileManagerProfilesTest.java`. Play-test: T6, T9, T10, T12, with results in the PR.

## 9. Change History

| Date | Change |
|---|---|
| 2026-11-30 | First version (VFX-145) |
