# Wall scanning: test plan for Tuesday

The first cave trip is Tuesday 3 November 2026, in Swildon's Hole, starting about a kilometre in
and surveying on from there. `wall-scanning.md` says how the scanner works. This says what to
test before then, what to check on the morning, how to work underground, and what comes after.

Every scan leaves a raw recording beside the survey. Copy the phone's data off after each
session, whether or not anything went wrong: the recordings are how problems get fixed.

## Where it stands

Tested round a house and garden, on an iPhone 17 Pro, over about forty scans:

- Loops close to between 1 and 13 cm, and eight laps in one scan to 3 and 12 cm.
- Symbols stamped twice at the same spot land within 1 to 3 cm of each other.
- Each leg is saved as you mark the station at its end, and starts with the last two stations
  already marked.
- A break in tracking (lost, interrupted, camera covered, a jump) cuts the leg there, so a
  break can't drag good work off.
- Stations and splays shot on the instrument while scanning reach the scanner as they're shot.
- The map is drawn like the plan, follows you, labels stations and suggests the nearest.
- The freezes are fixed, by drawing on the main thread.
- Built since, and not yet tried on the phone at all: the elevation view on the scanner's map,
  station stickers the camera recognises, marking stations before their legs are shot, bending a
  scan to fit its marks, review of line kinds and painted areas, and the scanner's button in the
  app bar.

Never yet tried: in the dark, in a pouch, underground, with the instrument live, or on a
survey of more than a handful of stations.

## How elevation works

The scanner draws in plan or in elevation, chosen by the switch in the corner of its map, and a
line goes on the drawing it was drawn in. A *Wall* drawn in plan is the passage's side; drawn in
elevation, it's the floor or the roof, as Therion has them.

On the extended elevation, each point of a line is placed by the leg it's nearest
to: how far along that leg it is, and how far above or below it. That's how the extended
elevation itself is built, so a floor line drawn along a passage unrolls with it. Where a line
crosses from one leg to the next and the two are unrolled to opposite sides of the page, the
line is broken there rather than drawn across the drawing.

To draw it: switch the map's corner to *Elevation*, choose *Wall*, hold the button and sweep
the crosshair along the floor or roof as you walk. Once two stations are marked the map shows
the extended elevation, with the survey's own elevation drawing behind.

What isn't there yet: a way to draw a passage's cross-section from where you stand (the review
panel can generate them from the rock afterwards).

## Before Tuesday

In order. The first nine are the ones that matter: about two and a half hours in all.

### Must do

1. **In the dark** (15 min). Lights off at home, headtorch only. Mark a station, walk a lap of
   a room or two drawing the walls, mark it again. Then again with the phone's light on
   (*Light*), and again with both.
   *Pass:* the lap closes within about 15 cm, and *CAMERA CAN'T SEE* doesn't keep coming up.
   *If it fails:* the recording says what the light and feature counts were, and the threshold
   can be set from them before Tuesday.
2. **In the pouch** (10 min). The same lap with the phone in its waterproof pouch, wet if you can.
   *Pass:* the crosshair reads real distances (not 0.0 m off the plastic), the touchscreen works
   with wet fingers, and the volume buttons draw.
   *If the lidar sees the plastic:* a different pouch, or the pouch open at the lens.
3. **Interrupted** (5 min). Mid-leg, with a line drawn, pull down Control Center and put it away
   again; then cover the lens for five seconds.
   *Pass:* the status turns red, then *Tracking was lost… Mark two stations*; the line drawn
   before is still on the map where it was; marking two stations carries on.
4. **With the instrument** (20 min). Your partner, or you, shoots three legs and some splays on
   the BRIC4 while the scanner is open.
   *Pass:* each new station is announced, and the chooser stays on the station you are at; splays appear on the map as faint red lines;
   the chosen station doesn't jump about when a splay comes in; nothing freezes.
5. **Mid-survey** (15 min). Load a survey with lots of stations (an import of the Swildon's
   survey itself, ideally). Scroll the plan to a station in the middle, set it active, open
   the scanner, and walk between two of its stations if the survey has any at home, or two
   you've added.
   *Pass:* the picker starts at the station in the middle of the drawing; marking two stations
   brings the survey's lines up on the map; walking towards a station picks it.
6. **Floor and roof** (15 min). A corridor or stairs: two stations, a wall line in plan, then
   switch to elevation and draw walls along the floor and the roof, and a step if there's one.
   *Pass:* on *Elevation*, the floor and roof sit below and above the centreline where they
   should, and nothing is drawn across the page.
7. **Stickers** (20 min). *Tools → Wall scans → Stickers*, print the PDF at 100% and check a
   code measures 46 mm. Stick two anywhere as stations, open the scanner, choose the first
   station in the picker and walk towards its sticker; then the second.
   *Pass:* *Sticker N is now station M* the first time each is seen, then three beeps, three
   buzzes and a green *✓ M* each time it comes back into view; the mark lands on the sticker on
   the map. *Find out:* the furthest and the steepest angle each is read from, in good light and
   in dim. Then *Free all stickers* and check the count goes.
8. **Ahead of the instrument** (10 min). In a survey ending at station N, open the scanner, pick
   *N+1 (not shot yet)* and mark it, draw a line, then shoot or type the leg to N+1.
   *Pass:* the scan is placed again when the leg arrives, and the line moves to where it should
   be.
9. **Endurance** (30 min). One scan, several legs, without stopping. Then *Done*, open *Tools →
   Wall scans* and step through every leg, and save.
   *Pass:* no freeze; battery used is noted (expect 20 to 30% an hour); the phone is warm, not
   hot.

### Should do

10. **Bend to the marks.** On a scan with three or more marks, switch *Bend to fit the marks* on
    in review and compare the plan before and after: every mark should sit on its station.
11. **Aim and touch accuracy** (15 min). Two marks a measured distance apart. Mark each five times
   by aiming from different places and five times with *Touch corner*.
   *Find out:* how far the aims scatter, and how far touches sit from aims (that's the corner
   offset's error, which can be corrected for your phone).
12. **A long loop outside** (30 min). 100 m with three or four stations, ending on the first.
   *Find out:* drift over a real distance, outdoors with leaves moving.

### Nice to have

13. **Out and back.** 50 m out along a line of marks and back, re-marking each as you pass it
    again, to see drift grow with distance rather than close round a loop.

### Auto stations

14. **Mixed marks, Auto on.** Tippex and stickers on stations already in the survey, in any order.
    Note what the phone said for each set against what you know they were.
    *Pass:* named correctly after three, never confidently wrong; a question when unsure; Undo of the
    settling mark takes the naming back; with Auto off, everything behaves as it did.

### Drawing for the drawn-up survey

15. **Sweep and paint with intent** (on the next trip, a few legs). On each leg, after the walls:
    turn slowly on the spot at each station, floor to roof, for its cross-section; sweep the ledge
    and pitch edges worth drawing as *Step* or *Pitch*, from above or below; paint
    boulder floors, sediment and pools; stamp flowstone and the like. Afterwards, *Draw passage
    from rock*.
    *Pass:* each swept edge lands on its lip with the ticks on the low side, typed by its drop;
    painted areas follow what was painted; the plan reads like the drawn-up survey's.
    *Find out:* how long it adds to a leg.

## On the morning

- The phone charged, a battery pack and cable, the pouch.
- The phone's data copied off and the old test scans deleted, so there's room: an hour of
  scanning makes about 400 MB of raw recordings.
- The Swildon's survey on the phone, with the centreline to where you'll start. Open it, scroll
  to the starting station and set it active.
- Hand setting (*Right* or *Left*), and *?* read once more.
- A pre-numbered roll of stickers, if you're using them.
- At the entrance, in daylight: a one-minute scan between two stations or two rocks, *Done*, and
  check it saved. Then start.

## Underground

- **Roles.** Instrument and stickers in front, scanning behind. The scanner can mark the next
  few stations before their legs are shot, and with stickers it marks them by itself.
- **Mark every station twice**: arriving and leaving. It costs a second, and each one says how
  far the phone has drifted.
- **Draw, then mark.** A leg is saved when you mark the next station after drawing something in
  it. Marking two stations before drawing is a good way to start.
- **When the status goes red**, stop, hold still on lit rock until it clears, then mark two
  stations. What came before is saved as it was.
- **When a re-mark says more than 15 cm**, check the ring was on the mark; *Undo* and aim again
  if not.
- **Note where things went wrong**: water, mud on the lens, squeezes, dark rock. A photo of the
  screen at the time is enough.
- **Keep it light**: the first trip is to find out what works, not to finish the survey. If the
  scanner gets in the way of surveying, stop scanning.

## What we'll learn

- Whether tracking survives a real passage with caving lights.
- Whether 40 lux is the right line for *CAMERA CAN'T SEE* on dark rock.
- How the drift readings at each station compare with the house: they're the closest thing to a
  measure of accuracy underground.
- How long a leg takes to scan and draw, and whether it slows the survey down.
- What's awkward one-handed, gloved and muddy.

## After Tuesday

In rough order, to be reshuffled by what the trip shows:

1. **Set the thresholds from the cave**: the light level for *CAMERA CAN'T SEE*, the jump
   guard's, how often a sticker re-marks, and the touch corner's offset.
2. **Drawing a cross-section where you stand**, from the rock in front of the phone.
3. **The scanner inside the main screen**, rather than over it: today the app-bar button opens
   it on top of the drawing.
4. **Spreading drift across legs, not only within one**: bending a leg uses its own marks; a
   station marked in several legs could tie them together.
5. **Report the deadlock** to JetBrains, with the phone's reports, so drawing can go back to its
   own thread.
