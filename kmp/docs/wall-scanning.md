# Wall scanning with the lidar: how to test it

*Tools → Scan walls (lidar)* opens a camera with a crosshair in the middle, whose colour says how far to believe the distance under it: solid green is good, dashed orange is doubtful (little in range, an edge, or readings the lidar doubts), and red with short dashes is nothing in range. It updates twice a second, and ten times a second while drawing. On it you mark
survey stations, draw walls and water lines with an AR pen, and stamp symbols onto the rock. All
the while the lidar records the rock around you. Tap *Done* and the scan is placed in the survey and drawn
onto the plan and the extended elevation.

It needs an iPhone or iPad with lidar: iPhone 12 Pro or later Pro models, or an iPad Pro from 2020
on. On anything else the menu item says why it cannot scan.

> **Status, 1 November 2026.** Run on an iPhone 17 Pro, round and round a house and its garden:
> about thirty scans, from single laps to eight laps in one scan, with raw recordings of each.
> Eight laps (70 m, six minutes) close to 3 and 12 cm at the two stations, and stalactites
> stamped twice at the same three spots come back within 1 to 3 cm. Not yet taken underground.
> See section 9 for what the walks showed, and `docs/wall-scanning-trip-plan.md` for what to try
> before and on the first cave trip.
>
> The Simulator has no depth camera, so there the scanner reports itself unavailable and *Tools →
> Wall scans* offers simulated scans instead (see section 5).

## 1. Build it onto the phone

Follow *Onto your own phone, step by step* in `kmp/README.md`, checking out this branch first:

```bash
git clone https://github.com/paperclipmonkey/sexytopo.git
cd sexytopo
git checkout claude/upbeat-cerf-51ab3i
cd kmp/iosApp && xcodegen && open iosApp.xcodeproj
```

Then set your signing team and bundle identifier, plug the phone in, and press ⌘R. The first build
takes five to fifteen minutes.

The first time you open the scanner, iOS asks for the camera and for location. Allow both. ARKit
needs your location to work out which way north is.

## 2. Try it at home first (ten minutes)

You can test everything except the cave in a room, a corridor or a garden.

1. **Make a tiny survey.** In the app, create a new survey and use *Tools → Add a leg* to type in
   two legs, for example 1→2 4 m at 0°, and 2→3 4 m at 90°. Put a sticky note on the floor or wall
   for each of stations 1, 2 and 3, roughly where the legs say they are.
2. **Open the scanner.** Stand by station 1 and tap the scanner button in the app bar, beside
   *Plan* and *Elevation* (a viewfinder with a ring in it), or choose *Tools → Scan walls (lidar)*. The first
   time, a card explains the screen; *Got it* hides it and *?* brings it back.

The screen has three tabs above the bottom row: *Cancel*, then icons for undo, help, the hand
and the light, then *Done*. The hand says which hand holds the phone, its thumb pointing to the
side the big buttons go on, and tapping it swaps them; it is remembered. The torch icon turns the
phone's light on (yellow) and off.

3. **Stations tab: mark two stations.** The middle of the top row shows the selected station, and
   `<` and `>` change it. It starts at the station nearest the middle of the drawing as you left
   it, so scroll the plan to where you are before opening the scanner. As you walk, it picks the
   station you're nearest, or aiming at, for you (*Nearest station: 37*); with one mark it
   guesses from the compass, with two from the survey. Pick one by hand and it leaves you alone
   for fifteen seconds. The chosen station is ringed in orange on the map with its name, or, if
   it's off the map, pointed to from the edge with how far it is.
   - **Aim** (recommended): from about a metre away, put the crosshair on the sticky note and tap
     *Aim*.
   - **Touch corner**: put the phone's **bottom-left corner** on the mark (the yellow quarter-ring
     in the screen's corner shows which) and tap *Touch corner*, beside *Aim*. The corner's offset from the
     camera comes from the phone's published size plus 3 mm for a case, good to about a
     centimetre on iPhone 12 Pro to 17 Pro Max. On any other device it touches with the lens.
   - Walk to station 2 and mark it the same way. Two marked stations fix the scan's direction, so
     marking a couple before drawing anything is a good start.
   - **Once something is drawn, stamped or painted, marking a different station saves the leg as
     a scan of its own** (*Leg 1 to 2 saved*), as does marking one after more than 15 m of
     walking. The next leg starts with that station and the one before it already marked, so
     its direction is fixed from the start, and drift has no more than a leg to grow. Earlier
     legs stay on the map, dimmer, and the status counts what they hold. A line being drawn as
     you mark carries straight on into the next leg.
   - **Marking a station you've marked before says how far apart the two marks are**: *Marked 1
     by aiming: 4 cm from its last mark*. That's the live check of drift. Over 15 cm it buzzes:
     check the ring was on the mark, and *Undo* to aim again if not. A crosshair that slips past
     a mark onto the rock behind gives the same answer as drift, and on one walk did.
   - **Over 30 cm, tracking slipped**, and the marks made before it are set aside: they no
     longer place the scan, and aren't carried into the next leg, so mark another station. On
     one walk ARKit slipped a metre without saying so, and before this every leg after it was
     placed half by marks from before the slip and came out half a metre wrong. If the big
     difference was really a mis-aim, *Undo* that mark and the earlier ones are trusted again.
   - **Ahead of the instrument.** After the survey's stations, the picker offers the next three
     names the instrument will give (*38 (not shot yet)*). Mark one and the mark is kept but
     places nothing until its leg is shot; then the scan is placed again with it, by itself.
   - If a partner shoots a new leg on the instrument while you're scanning, the new station is
     selected for you with a buzz: *Station 4 added: mark it when you reach it*. Their splays
     appear on the map as they're shot, as faint red lines, so you can see where they measured
     the walls to be.
4. **Draw tab.** The switch in the map's corner says which drawing you're drawing in: **Plan**
   or **Elevation** (purple). A line goes on that drawing only. Pick what the line is: *Wall*,
   *Boulder* (an outline, closed when you let go), *Step*, *Pitch* or *Water*. A wall is the edge
   of the passage in whichever drawing you're in: its sides in plan, its floor and roof in
   elevation. Then press and *hold* the big button, or a
   **volume button**, and slowly sweep the crosshair along it. Let go to finish. The small map at
   the top is drawn like the survey's plan: on paper, north up, each kind of line in its own
   colour, areas shaded, your track grey and dashed. It follows you: the blue dot is the phone,
   with a line the way it faces, and the purple ring is where the crosshair meets the rock, where
   the next mark, line or symbol will go. **Once two stations are marked, the survey's
   centreline, stations and everything already drawn on the plan appear behind, faded**, so you
   can see what's covered and what's still to draw. In elevation the map shows the extended
   elevation once two stations are marked, with lines drawn in elevation solid and the rest
   dashed. It shows 3 m each way; tap it
   to magnify the same area, down to just above the crosshair. The *+* and *−* buttons or a pinch zoom it in steps, from ±3 m to ±50 m (shown in its corner),
   and it keeps that zoom for the next scan. Zoomed out, some station labels are left out so they stay readable.
5. **Try the slider.** While drawing, or straight after letting go, move *Smooth*:
   - At 0% you get exactly what the lidar hit, wobbles and all.
   - Higher values drop stray hits and smooth the line.
   - It only changes the last five metres of a line (or the last line finished). In review you
     can re-smooth a whole line.
6. **Annotate tab.** Tap a symbol to stamp it where the crosshair is; water flow and draught point
   the way the phone is facing. Or pick a sediment (*Sand*, *Mud*, *Pebbles*, *Boulders*,
   *Debris*, *Pool*) and hold the big button while sweeping the crosshair over the floor it
   covers: it becomes an area, outlined and filled with that sediment's symbol.
   **Undo** takes back the last mark, line, symbol or area in this leg, newest first, or drops
   what's being drawn. *Cancel* asks before it throws away what this leg has captured; legs
   already saved are kept.
7. **Tap Done.** You're back on the drawing, and a strip under the app bar says what happened, for
   example: *Anchored to 2 stations, worst 3 cm out. Drew 2 pen lines, 1 symbol.* Your lines and
   symbols appear on the plan and the extended elevation. Each leg is saved with the survey, rock
   and all, and in *Therion* export the lines and areas keep their types.
8. **Review it.** *Tools → Wall scans* opens a panel under the drawing where you can move a scan,
   fix its station marks, re-smooth its lines, or delete it with everything it drew. Anything you
   drew by hand stays. See section 6.

Things worth checking at home:

- **Do the lines land in the right place?** A line along a wall should sit about where that wall
  is relative to your stations.
- **Is anything mirrored or rotated?** Mark the stations in a different order and check the drawing
  still agrees.
- **What does the "worst … out" number say?** A few centimetres is good. A metre or more means a
  station was marked under the wrong name, or the legs you typed don't match the room.
- **With three or more marks, a mark that disagrees is left out and named:** *Mark 4 is 2.1 m
  from where the survey puts station 4, so it was left out: check the legs to 4.* That is
  usually a compass reading pulled by steel. Indoors, in concrete, check for shots your
  instrument flagged (the BRIC4 puts an E before them).

## 3. Fitted mode: an old survey with no marks

This is for the resurvey projects, where there's a centerline but no surviving station marks.

1. Open a survey that has a centerline, for example imported from Survex or Therion.
2. Make the station you're starting beside the **active station**: open its station menu on the
   plan and choose *Set Active*. It's drawn highlighted. That's the pin the scan is placed from,
   and the station the scanner's picker starts on.
3. Open the scanner and **don't mark any stations**. Just walk and scan: point the phone at the
   walls, roof and floor as you go, keeping the passage within five metres. Pen lines and symbols
   work here too.
4. Tap *Done*. The scan is fitted to the centerline by shape. The message says *Fitted to the
   centerline*, and adds:
   - *Could be N m either way along the passage* when the passage was too straight and featureless
     to pin down. The LRUDs are still good; the position along the passage is a guess.
   - *N% of the centerline runs through scanned rock: check the old survey here* when the old
     survey disagrees with the rock.
5. A fitted scan also draws **walls along every leg** it covered, and adds **LRUD splays** to
   stations that had no splays of their own. Stations that already had splays are left alone, so a
   scan never overwrites what somebody measured.

Fitting takes a second or two on the phone after *Done*. The screen is busy during that time.

To try it at home: survey a corridor with typed legs, stand at station 1, make it the active
station with *Set Active*, and scan the corridor without marking anything.

## 4. In the cave: what to look at

**Done keeps everything; Cancel asks first.** A scan with no station marked is still kept, rock
and walk, and placed by fitting it to the centreline. Its message says so: *Kept 105,000 boxes of
rock and the walk, for Draw passage from rock*, and that with no stations marked its place is a
guess to check in *Tools → Wall scans*. It used to say only *Nothing to draw*, which meant no pen
lines or symbols but read as a scan lost. And rock swept after the last completed leg, with no new
mark, used to be dropped on Done without a word; now anything over about five square metres of
wall (2,000 boxes) is kept as a scan of its own. Cancel is the only button that throws a scan
away, and it asks before it does.

**The map shows the rock as you scan it.** Where the lidar has seen rock, the map fills in grey,
cell by 20 cm cell, so a passage fills in as you sweep it and a hole shows where you haven't
looked. The edge of what's been seen is dark where there's wall, and **orange** where the
passage was seen to go on but its side wasn't: the floor seen, the wall not. Point the phone at
the orange before you move on. A cell counts as wall once it holds three layers' worth of rock
boxes, as a wall standing in it does and floor and roof alone don't. That threshold was checked
on six Goat Church scans against the drawing from rock: at three layers 85% of the edge the
drawing called unseen came out orange, and 17% of real wall did too. At two layers twice as much
unseen edge came out dark, which is the mistake that matters, as it says a side is done when it
isn't; at four, a quarter of real wall came out orange. The grey and its edges are kept for each
stretch of tracking, across the legs handed over in it, so one leg's edge isn't drawn through
the middle of the next.

Every four seconds, with new rock, the scanner also draws the **outline** round you, with the same
drawing *Draw passage from rock* makes afterwards: walls as black lines, and where the passage
goes on unseen, orange dashes. It's worked out in the background from the rock held in memory,
about six metres either side of the phone, so it follows you rather than covering the whole
scan; behind you the grey and its edge stay. If a run takes over a second the gap before the next
doubles, up to 32 seconds, and the scanner says so once; quick runs bring it back to four. On a Mac a made-up 40 m passage takes about 150 to
280 ms; how long it takes on the phone goes in the raw log, as `outline:points:ms`. Both are on
the plan only: a cell of the plan has no one place on the elevation.

The scanner's status panel is one line until you tap it; tapped, it shows everything. It turns
**red** the moment the phone is unsure where it is, with a strong buzz, and says why:

- *TRACKING UNSURE: moving too fast*: hold still.
- *TRACKING UNSURE: too dark or plain*: light the rock or point at something with detail.
- *CAMERA CAN'T SEE*: it's dark, under about 40 lux by ARKit's estimate, and the camera sees
  almost nothing to track by. Uncover the lens, or light the rock. ARKit itself doesn't say so: with the lens covered it carried on reporting all was well
  on the motion sensors alone, then jumped nearly three metres (section 9).
- *TRACKING LOST: point back at somewhere you've already scanned*: it's trying to recognise
  where it is.

**When ARKit loses itself for good, it's restarted.** In a dark room, with the light on, ARKit
once kept saying tracking was normal while its idea of where the phone was ran off by more every
half second, to hundreds of metres, and never came back. Three jumps within four seconds is now
taken as that: the few seconds since it began are thrown away, ARKit's tracking is started again
from nothing, and the panel says *Tracking failed and was restarted*. Hold still on lit detail,
then mark two stations. What came before is kept, as after any break.

**When tracking is lost and comes back, or after a jump, the leg is cut there.** Everything
before is saved as it was, placed by the marks made before the break, and the scanner asks you
to *mark two stations* to place what comes next; marks from before the break aren't carried
over, because the frame they were made in may have moved. Without this, on one walk a wall line
drawn well before an interruption was dragged a metre off by the mark made after it. A brief
*moving too fast* or *too dark or plain* that clears by itself only turns the panel **orange**
and asks you to *mark a station you've marked before*. Do: the distance it reports is how far the phone
drifted, and the extra mark gives the placement another point to hold on to.

Tapped open, the panel also shows **N boxes of rock** (how much has been measured, in 5 cm
boxes: if it stops rising while you sweep, the lidar isn't seeing anything), the stations marked,
and **Crosshair on rock 1.2 m away** (whether *Aim*, stamps and the pen will work right now).

**Keep the camera off glass, polished surfaces and still water** for more than a moment. ARKit
tracks by following detail in the picture, and a reflection moves as you move, so it follows
detail that isn't really there and can slip without saying so; the lidar, meanwhile, may see
through glass or bounce off it. Drawing a line up the plastic of a window was the likeliest
cause of a one-metre slip round a house. Underground, that means still pools and wet, shiny
flowstone: sweep past them, and mark a station again soon after.

The questions that matter most, in order:

1. **Does tracking survive** in a typical passage, with your lights? Note where it fails: water,
   dark rock, squeezes, turning on the spot.
2. **Do anchored scans land on the survey?** The "worst … out" figure is the check.
3. **Is the pen usable one-handed with a light?** And is about 50% smoothing right?
4. **On an old survey, does Fitted mode find the right place?** Compare it with where you know you
   were.
5. **How long can one scan run** before memory or battery becomes a problem? Long walks are meant
   to be fine: only the rock near you is kept in memory.

## 5. Without a lidar phone: simulated scans

On the iOS Simulator, the desktop build (`./gradlew :demo:run`), the browser build and any phone
without lidar, *Tools → Scan walls (lidar)* says so and opens *Tools → Wall scans* instead. That
panel has two extra buttons:

- **Add a simulated scan** makes up a scan of a 2 m by 1.6 m passage round the survey's own legs,
  walking about 40 m on from the **active station**, with three stations marked, a pen line along
  the foot of the left wall (with a few stray hits for the smoothing to remove) and two symbols.
  Its compass is deliberately 12° out, so you can see anchoring correct it.
- **…with no marks** makes the same scan with nothing marked, so it is placed by Fitted mode and
  draws walls, roof and floor and LRUD splays.

You need a survey with a few legs and its first station set active. Everything in section 6 works
on a simulated scan exactly as on a real one. This is also the quickest way to try review before
going underground.

## 6. Reviewing a scan: Tools → Wall scans

*Stickers*, at the top of the panel, saves a sheet of station stickers for the next 24 stations
to print (see *Station stickers* below).

The panel replaces the field bar and toolbar, so the drawing stays visible above it. Every change
is redrawn and saved straight away. Nothing here changes the captured scan: each edit is kept
beside it and can be taken back.

- **Placement.** Says whether the scan is *anchored to its marks*, *fitted to the centerline* or
  placed *by hand*.
  - *Turn* −5°, −1°, +1°, +5° turns the scan about the middle of its track.
  - *N*, *S*, *E*, *W*, *Up*, *Down* move it by the step shown (tap *Step* to switch between 10 cm
    and 1 m).
  - The first nudge switches the scan to *by hand*. *Automatic* puts it back to placing itself.
  - *Lock here* keeps an automatic placement as it is, so later changes to the survey don't move
    it.
  - *Fit from here* fits the scan to the centerline again, starting from where it is now and
    searching only 10° and 2 m around it. Use it when Fitted mode put a scan in the wrong passage:
    drag it roughly into place by hand, then fit.
- **Station marks.** Each mark shows how far it ended up from its station (*3 cm out*). A metre or
  more usually means it was marked under the wrong name. Tap the name to choose the right station,
  or *Remove* the mark.
- **Pen lines.** Each line is listed by its kind (*Wall 1*, *Step 2*…) with a smoothing slider
  that applies to the whole line, using every raw hit the pen kept. *Remove* takes the line out
  of the drawing.
- **Symbols.** *Remove* any you stamped by mistake.
- **Painted areas.** Each is listed by its sediment (*Sand 1*); *Remove* takes it, outline and
  fill, out of the drawing.
- **Drawn from the rock.** Switches for *Walls along the legs* (walls on the plan, roof and floor
  on the extended elevation), *LRUD splays* (on stations with no splays of their own), *Splay
  fans* (twelve splays round each such station, from the scan's cross-section there) and
  *Cross-sections at stations* (the outline of the rock, drawn in a cross-section beside each
  station the scan passed that has no cross-section yet). Walls and LRUDs are on by default for a
  fitted scan and off for an anchored one; fans and cross-sections are off until switched on.
  Edit one of those cross-sections by hand and it stops belonging to the scan: later changes in
  review leave it alone.
- **Bend to fit the marks**, for a scan placed by its marks. One rigid turn and shift seldom puts
  three or more marks all on their stations, because the phone drifts as it walks. This bends the
  scan so every mark lands exactly on its station, blending the correction smoothly between
  them, nearest mark most. It trusts every mark, so a mis-aimed one bends good work to meet it:
  check the marks (above) before switching it on. A mark the placement left out as disagreeing is
  never bent to.
- **Delete scan** removes the scan, everything it drew and every splay it added.

**Edit the scan's drawing by hand only once you're happy with its review.** Every change in the
panel redraws the scan's own lines and symbols, including any you have moved or partly rubbed
out since, so hand edits to them would be undone. Cross-sections are the exception: one you have
drawn in by hand stops belonging to the scan and is left alone.

**The 3D view** shows the rock of every placed scan as a faint brown cloud round the centreline.

### Station stickers

Micro QR codes the scanner reads by itself, numbered 1 to 42 with the number printed beneath
each. Micro QR is the QR code's small cousin, thirteen squares across rather than twenty-one,
so a sticker the same reading range as a QR code takes less than half the area. **A sticker's
number is the sticker's own, not a station's**, so one laminated set does for every trip.
*Stickers* in *Tools → Wall scans* saves the PDF, twenty to an A4 page. **Print it at 100%**, so
each code is 46 mm across, and cut round the grey outline, keeping the white border: readers
need it to find the code's edge. The first, bigger QR stickers are still read.

Underground, whoever is on the instrument sticks any sticker from the bag on a station, as many
or as few stations as you like, in any order. While scanning, the camera picture is read for QR
codes twice a second, and the lidar measures how far away a code's middle is:

- **A sticker seen for the first time** is paired with the station chosen in the picker (which
  follows you to the nearest station) and marks it: *Sticker 17 is now station 38*. But only if
  it fits: its distance to each station already marked in this scan must be within 1 m, or a
  tenth, of the legs' distance between them. If it doesn't, the phone buzzes once and asks
  *Which station is sticker 17 on?*, saying how far it is from which mark, and offers the
  stations that do fit, a box to type one, or *Not now*. If it was the wrong station anyway,
  *Undo* unpairs it; choose the right one and show the sticker again.
- **A paired sticker that doesn't fit** the stations marked, by the same test, was paired wrongly
  earlier. It marks nothing, and the phone asks the same question, with *Free sticker 17* as well,
  which unpairs it so it's paired afresh when next seen.
- **A paired sticker** marks its station wherever it's seen: three rising beeps, three strong
  buzzes and the station's name in green in the middle of the screen (a mark made by hand gets
  two). It marks again each time it comes back into view, no more than every 30 seconds, and
  each time says how far the phone has drifted.
- **A paired sticker seen more than 5 m from its station** has been stuck somewhere new, so it's
  paired afresh with the chosen station rather than marking the old one.

Found in Goat Church Cavern: a sticker on station 10, never seen before, came into view with the
chooser on 12 and was paired to it. From then on it marked 12 wherever it was seen, and each scan
placed by it was turned round. Placing a scan now checks for this too. A scan is rigid, so the
distance between two marks in it must be the legs' distance between their stations. A mark more
than a metre (or a tenth) out against the others is left out, the one out against most, or the
later on a tie, and the review says so: *A mark of 12 is 3.2 m from the mark of 11, where the legs
say 10.7 m*. With only two stations marked, leaving one out would leave the compass to turn the
scan, so one is left out only if it is far wrong, 3 m or half the distance. Replayed on the Goat
Church scans, the scan turned by the wrong sticker is placed 6 cm out rather than 9 m, and the
marks of 9 there, 1.7 m out against every other in three scans, point at the legs to 9.

**The chooser stays put when a leg comes in.** It used to jump to each new station as the
instrument shot it. Whoever scans is usually behind the instrument, still at the station before,
and in Goat Church that station was marked under the new name: three marks and a sticker were one
station along, 1.7 to 1.8 m out, which drew the passage between 6 and 10 twice, as a loop that
isn't there. Now the new station is said and added, and the chooser moves on only by the nearest-
station suggestion or by hand. And a mark made with *Aim* or *Touch* is checked as a sticker is:
if it doesn't fit the stations marked and another station does, the phone buzzes once and asks
*Is this 8, not 9?*, with *9 anyway* and *Cancel*. Replayed on the Goat Church marks, it would
have asked at each of the four wrong ones, offering the right station, and not once at the rest.

**Deleting a station** sets its marks aside. Marks and pairings name their station, and a station
deleted and shot again gets the same name back, the first number not in use. In Goat Church
stations 8 to 10 were deleted and shot again, and the marks and the sticker made on the old ones
went on to mean the new ones, metres away: two scans drew one passage twice, side by side, as a
loop that isn't there. Now, after every edit and every new station, the app compares the survey's
stations with how they were, by the station itself rather than its name. A deleted station's marks
are renamed, say to *9 (deleted)*, which no station can be called, so they place nothing. Any
sticker on it is freed, and a note says so. Its marks show in *Tools → Wall scans* as *its station
was deleted*: choose the station a mark was on if it was right, or leave it. A renamed station's
marks and stickers follow it. Undo of the last leg counts as a deletion. Scans saved before this
change keep what they had: in Goat Church, set the marks of 9 and 10 in scans 9 to 11 aside by hand.

You needn't sticker every station: a scan only needs two marked stations, however they were
marked, so stickers every two or three legs are fine, with drift growing a little over the
longer stretch between them. Missing one, or marking 1, then 3, then 2, makes no difference:
a mark says where a named station is, not which came next.

The pairings are kept with the survey, and *Tools → Wall scans* says how many there are. At the
end of a trip, *Free all stickers* clears them for next time. Scans keep station names, never
sticker numbers, so freeing stickers changes nothing already scanned.

How far away a sticker can be read depends on the light and how steady the phone is: about a
metre and a half in a lit room.

## 7. What is saved, and where

- Each scan is two files beside the survey's own: `Survey.scan-1.json` (the track, marks, every raw
  pen hit, the stamps, the review edits and how it was last placed) and `Survey.scan-1.points`
  (the rock, 12 bytes a point). *Share* puts both in the zip, and importing a survey folder copies
  them.
- Lines and symbols a scan drew are ordinary sketch strokes with a `"scan": "1"` tag, so the app
  can find and replace them. The Android app ignores the tag, so a survey with scans opens there
  with the drawing intact. If Android saves the survey again, the tags are dropped and the drawing
  becomes ordinary hand drawing.
- Splays a scan added have the comment *wall scan 1*, which shows in the table on both apps.
- Renaming a survey, or *Save As*, takes its scans along.
- **If the app stops mid-scan** (a crash, a flat battery), the scanner has written its work down
  every five seconds. The next time you open the scanner or *Tools → Wall scans* in the survey you
  were scanning, that scan is added with the message *Recovered a wall scan…*. In any other survey
  the scanner won't start, and says which survey to open first, so the unfinished scan isn't
  overwritten. If saving the recovered scan fails, it is kept for next time.
- While scanning, the rock behind you is written to files and only the rock near you is kept in
  memory, so a long walk shouldn't run the phone out of memory. The whole scan is read back into
  memory once, when you tap *Done*.

## 8. Known limits of this version

- **Not yet run underground.** Every walk so far was round a house in daylight and dusk.
- **The touch corner is from published sizes**, and the camera's position in its bump is
  estimated, so a touch is good to about a centimetre. *Aim* is still the more accurate.
- **Review redraws the whole scan on every change.** On a long scan with walls, LRUDs, fans or
  cross-sections switched on, each tap does work in proportion to all its points, so expect a
  pause on a phone. An unmarked scan isn't fitted again on each tap, only when it's first placed
  and when you press *Automatic*.
- **Each leg is placed as one rigid piece.** A scan is now handed over a leg at a time, each
  anchored at both ends, but within a leg, and in Fitted mode with no marks at all, ARKit's drift
  ends up in the placement. Keep fitted scans to a few tens of metres.
- **Tracking jumps are taken out, turns are not.** ARKit sometimes moves the phone metres in a
  moment without saying anything is wrong. A move faster than 1.5 m/s is taken as one of these
  and cancelled as it happens, and the status panel says *Tracking jumped N m: put back*. On the
  first lap of a house this brought the ends of a traced line from 5.3 m apart to 2.1 m. A jump
  that also turns the scan is only half fixed, and slow drift isn't fixed at all: mark your first
  station again at the end of a loop, and the "worst … out" figure tells you how far it drifted.
- **What the camera saw while tracking was lost stays in the leg before the break**, and may be
  out. It's usually a few seconds' worth.
- **Freezes.** Three times the app stopped responding and had to be killed: once after a long
  scan, twice while erasing lines. Each time the phone's report showed the same deadlock between
  Kotlin's garbage collector, the Objective-C runtime's lock on weak references, and Compose's
  separate rendering thread. Compose now draws on the main thread, which can't deadlock that way;
  the compass reports a degree's change rather than dozens of readings a second; and the scanner
  forces collections twice a second rather than ten times. If it happens again, the report is
  under *Settings → Privacy & Security → Analytics & Improvements → Analytics Data*, named
  *SexyTopo KMP-…*.
- **Fitted mode can't place stations that sit right on the floor.** It finds height by keeping the
  legs in open passage, and a leg ten centimetres above the floor can't be told from one through
  it. Within a tall passage it puts the legs as low as the rock allows, because stations usually
  are low; so height in Fitted mode is good to a few decimetres, not centimetres.
- **Review can't yet trim a scan, erase stray points, or stamp a symbol on the captured rock.**
  Only what is listed in section 6.
- **The live slider only reaches the last five metres**, of the line being drawn or the last one
  finished. In review, each line's slider covers the whole line.
- **No lidar capture on Android.** Android and desktop users can open and edit the drawings a scan
  made, and review scans other people took.

## 9. What the walks have shown so far

All on an iPhone 17 Pro, round a house and garden, each recorded raw; the ones in
`shared/src/jvmTest/resources/scans` are replayed by `RecordedLoopsTest`.

- **Single laps** of about a minute close to between half a centimetre and 13 cm. ARKit on its
  own is good for this.
- **Eight laps in one scan**, 70 m in six minutes, close to 3 cm at station 1 and 12 cm at
  station 2: no worse than one lap. ARKit recognises where it has already been.
- **Stamps repeat.** Three stalactites stamped twice each in that scan come back within 1 to 3
  cm. In a separate scan, placed from one station and the compass, the same three are within
  about 11 cm.
- **An erratic walk drifts smoothly**: backwards, back and forth over the same bits of wall, it
  ended 37 cm out, with nothing in it that looked like a jump. Spreading the error back along the
  walk, by time or by distance, didn't help.
- **Covering the lens is the worst case.** ARKit kept saying tracking was normal, dead-reckoned on
  the motion sensors, and snapped 2.8 m in a tenth of a second when it could see again. The jump
  guard halved the loop's error, from 2 m to 1, but couldn't undo the drift. Hence the
  *CAMERA CAN'T SEE* alarm, which watches ARKit's light estimate and feature points rather than
  its tracking state. A covered lens drops the light estimate from about 1,000 to 4 at once,
  seconds before ARKit says anything. The feature count alone is no use: held still in good
  light, ARKit reports two or three features a frame, and an alarm on that went off constantly.
  Every scan records both (as SEEING events), so the 40 lux line can be checked in a cave, where
  a headtorch on dark rock may read lower than any room.
- **One station isn't enough.** With a single mark the scan is pinned there but turned by the
  phone's compass, which round a house was tens of degrees out. Two marks fix it.
- **Concrete pulls compasses.** Shots the BRIC4 flagged with an E, near the house, were the ones
  out, not the transcription.

## Auto: marking a station without saying which

A prototype, off until the *Auto* button beside the station picker is lit. With it on, *Aim*,
*Touch corner* and any sticker not yet paired say only that a station is here, so the surveyor
needn't remember which one it was. Tippex and stickers mix freely: a sticker already paired counts
as a station that's known, and helps work out the marks around it. With *Auto* off, everything
goes by the picker as before.

Each unnamed mark gets a letter (*A?*, *B?*) on the map. A second mark within 50 cm of an earlier
one is taken as the same station, which is another check of drift.

Once there are three marks of different stations, `StationIdentifier` tries each way of naming
them: the marks are turned about the vertical and moved to fit those stations as well as they can,
and each naming is scored by how far they are left from them. It uses no order, names or compass.
Stations near the one last chosen or shot are tried first, then the whole survey if none fit.

- **Sure** (fits within 35 cm, at least 10 cm better than the next): the marks are named, with four
  beeps and the stations on the green banner. Undo of the mark that settled it takes the naming back.
- **Several fit**: it waits for another mark, and at four asks, offering the likeliest answers or a
  station to type. Tapping the letters in the picker asks at any time, and *Done* asks about any left.
- **None fit**: most likely a station whose leg isn't shot yet. It tries again as legs arrive.

A leg stays open while it has unnamed marks, so legs are saved with real station names. Marks left
unnamed by a tracking break or at *Done* are saved as they are, and can be named in review; marks
from before a break or slip can't be used, as their frame has gone.

Tested on the marks of `swildons3` (19 stations): all seven three-station sets were named correctly
without asking, in any order, and none was named wrongly when its real stations were left out of
the survey. Simulated with 10 cm of error, 199 of 200 were right and none wrong. Those marks are
what the thresholds were checked against, and which station each really was is only what the
surveyor chose at the time, so this still needs trying with fresh marks. Two marks are not enough:
four of eight real pairs ranked the right answer first.

## The scanner tour

Before the scanner opens, the app shows a short illustrated tour (`ScannerTour`) of the pages the
person hasn't seen yet: all eight the first time, and after that only what has changed. Each page
has a picture of a few seconds that loops: walking a leg while the rock fills in, legs and splays
arriving, marking a tippex mark and a sticker, the three crosshairs, turning on the spot for a
section, a rough sweep snapping to a ledge's lip, painting a floor and stamping, and the drawing
built up after the trip with the contours behind. Skip counts as seen. *How to scan* in Tools →
Wall scans, and *Show the tour* behind the scanner's *?*, show the whole of it.

When a change alters how the scanner is used, change or add the page that says so and give it the
next version in `since`. `ScannerTour.CURRENT` follows, and the next person to open the scanner is
shown that page alone, headed *New in the scanner*. The version seen is kept in the app's
preferences as `scannerTourSeen`.

## Drawing the passage from the rock (prototype)

*Tools → Wall scans → Draw passage from rock* draws the passage from the rock of every placed scan
at once, onto the survey's own sketches, and *Remove it* takes that drawing off again. Drawing again
replaces the last drawing. Hand drawing and each scan's own pen lines are never touched.

The split is between what the rock can say alone and what needs a caver's judgement. A drawn-up
survey is mostly the second: in the Swildon's plan from the entrance to Water Chamber, nearly
everything inside the walls (borders, steps, pits, boulders, flowstone, water, about 230 lines,
areas and symbols) is a choice about what is worth showing. So the drawing from the rock is only
the passage's shape, and the rest is either swept and painted underground, where the rock makes
it accurate, or traced afterwards from a reference drawn behind.

**In the drawing**, typed for Therion:

- **The plan's outline, at the passage's widest**, as a surveyor draws it: everything the scans saw
  from above, floor, roof and walls alike, up to a metre above the phone (higher is a rift or aven),
  joined into one shape. Bays and spurs narrower than 50 cm are smoothed off, holes under 1.5 m²
  where the floor wasn't seen are filled, and the edge is simplified to within 12 cm and rounded.
- **Wall or not seen:** a stretch of the outline is wall where rock stands upright near it (30 cm of
  rock without a break, at any height) within 4.2 m of where the phone went. Elsewhere it is a dashed
  *unseen* wall (Therion's `wall -subtype presumed`). Stretches shorter than 80 cm of either inside
  the other are taken as the other. Unseen runs over a metre get a magenta *?*.
- **A cross-section at each station** a scan went within 3 m of and that has none yet, where the
  rock closes round. Stations are marks on the rock, so the outline isn't measured from the station
  (that gave a star of spikes): it's measured from where the phone was in the section's plane, the
  nearest place with 40 cm of room round it. In a 30 cm slice of every scan's rock, a ray every
  2 degrees goes out to the first rock within 4 m, a ray far out of line with its neighbours is taken
  for a gap, and the outline is straightened to within 10 cm and rounded. It's drawn only if it
  closes (no more than 10 degrees unseen, and 70% of rays finding rock) and is at least 0.75 m²,
  a crawl, since pieces of wall or a pocket among clutter aren't a section. It's put off to one side
  of the passage, clear of its walls and the other sections. A section drawn by hand is kept. On
  `swildons3` this gives one section, at station 4. Most stations there were scanned along the
  walls rather than round, so a slice holds only pieces of wall, or rock the slice cuts obliquely
  at a bend. A slow turn on the spot at each station, floor to roof, would give each a section.
- **Floor and roof on the extended elevation:** slices every 25 cm along each leg, from the rock
  inside the plan's outline, smoothed and broken where they jump more than 0.7 m.

**Behind the drawing**, a reference to trace from, on the plan in colour but left out of the plan's
XVI and its Therion lines, so neither sketch2therion nor Therion takes it for part of the drawing.
It's written to an XVI of its own, `Name-floor.plan.xvi`, which the plan's `.th2` puts behind the
scrap with the drawing's own XVI:

- **Floor contours** every 25 cm, violet (low) to red (high). Contours bunched along the passage are
  a ledge's face, across it a step.
- **Ledges, steps and pitches the rock suggests**, in grey: a slice every 25 cm along each leg,
  looking out from the floor's lowest point for a rise of 25 cm within 40 cm and a shelf beyond.
  On `swildons3` only about a third of the canyon slices show a clean lip, as the shelves are
  narrow, slope at 30 to 45 degrees and were mostly seen from below.
- **Boulders and pillars**, rock standing free in the passage, 0.25 to 6 m².

**Swept underground: steps and pitches snap to the edge.** A *Step* or *Pitch* line swept in plan
roughly along a ledge, from on top of it or from below, is put on the ledge's lip when the scan is
drawn (`LipSnap`). Every 10 cm along the sweep the floor is profiled 80 cm either side, in 5 cm
strips, and the edge is where it drops most, 15 cm or more; its lip is the last strip still at the
top. One side is low along the whole line, so profiles that disagree are left out, and the line
keeps to the sweep where none is found. With an edge along less than 30% of it, the sweep is drawn
as it was. The drop decides the line, by the house style: under 20 cm a `border`, to 2 m a
`floor-step`, deeper a `pit`, whichever was chosen; and it runs with its low side on its left,
whichever way it was swept, so Therion's ticks land on the low side. Steps and pitches are grey
on the survey, as the house style draws them; orange and red mean an overlapping passage to a
converter. The scanner's map keeps them bright to tell apart while drawing.

**Painted underground: areas.** A painted patch is outlined round what was painted: each hit with
a 20 cm brush (wider where the hits are further apart, up to a metre), gaps between sweeps closed,
holes filled, simplified to within 6 cm. It follows a patch round a corner, where the convex hull
used before filled the corner in, and two patches painted apart stay two. Each is a Therion area of
its sediment (`sand`, `clay`, `pebbles`, `blocks`, `debris`, `water`) behind an invisible border.
The fill symbols stamped across it show it in the app; the `.th2` leaves them out, since Therion
fills an area with its own pattern. The scanner's live map still shows the hull while painting.

So, to get a drawing like a drawn-up survey with the least drawing by hand: scan the walls, sweep
the edges worth drawing as *Step* or *Pitch*, paint boulder floors, sediment and pools, stamp
flowstone and the like, then *Draw passage from rock*.

On `swildons3` (15 scans, 1.5 million points) it takes about a second on a Mac. Between stations 1
and 14, 1% of the points of the lines drawn by hand underground lie outside the outline, half are
within 30 cm of it, 80% within 63 cm. Around 18 and 19, several scans overlap without lining up, so
the outline takes in all of them. The thresholds were set on this one survey.

`SurveyDrawingLook` and `RockDrawingLook` (JVM tests, run only with `SEXYTOPO_SURVEY_DIR` set to a
survey folder copied off the phone) draw PNGs of the rock, the hand drawing and what is generated,
into `SEXYTOPO_PICTURES`, for working on it away from the phone.

