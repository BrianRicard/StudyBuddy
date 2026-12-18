# StudyBuddy Clubhouse

The same Three.js scene runs in a browser and in an Android WebView. The room, mini-games, fonts, and art are included in a single HTML file. No connection is needed for the room. Android supplies the full StudyBuddy lessons. The standalone browser version has shorter practice questions and all three TV games.

## Homework and daily play

By default each child practices **one dictée list and one times-tables drill per local day**. The two cards in the room launch the Android lessons. A child can do them in either order, including from the bookshelf and desk. The Garden and TV arcade open when the required sessions are complete. Tapping a lock brings up the remaining work. Study activities, the wardrobe, pets and decorating stay available.

- Open **Profile → Settings → Parent Zone → Daily plan** to choose a weekday, a French list, a multiplication table from 2 to 20 and session counts. The plan repeats weekly. Each subject defaults to one. Set one count to zero to skip it on that weekday. Other subjects still count toward the plan bonus. The room opens the assigned practice directly. Unassigned cards let the child choose.
- **Dictée** needs at least three distinct French words. Try each word to finish. A wrong answer counts as an attempt. A skipped word returns at the end of the round. Lists assigned for any weekday stay protected against editing and deletion until a parent removes the assignment. A different list can still be practiced.
- **Times tables** needs a completed multiplication drill. A selected table covers ×1 through ×20 in shuffled order. Review and surprise rounds each start with ten questions. A mixed drill with at least one multiplication fact also counts. Division-only and quick practice are optional. The selected buddy cheers for retries, streaks and finishing. The Android lesson portrait shows the species without room accessories.
- Leave a round and use **Continue** on the same day. Android saves unfinished practice on the device for each profile and exercise. The report in **Daily plan** separates practice from homework credit, shows first-try accuracy and lists words and facts to revisit. One completed drill counts as one session regardless of how many star awards it generates. The Garden and Arcade open without spending stars.
- The **standalone browser** uses its own daily set of three French words and five multiplication facts drawn from the same range through 20 × 20. **Listen** uses a local French voice when installed. Picture clues, accent keys and **Peek** also work offline. The browser saves the number of questions completed for the current local day. Typed answers stay out of browser storage and progress is separate from Android.

## Practise with your own list

1. Open **Dictée → +** and choose **Scan Camera** or **From Photo**. Frame the printed vocabulary section closely. Scanning runs on the tablet. It checks orientation, looks for gaps between columns and filters common workbook headings and grammar notes.
2. In **Detected Words**, tap a word to skip it or use **Edit Word List** to fix accents and separate entries. Keep one word or phrase per line. Check the result before adding it, especially if a photo includes handwritten notes. Duplicate entries are skipped.
3. Save the French list with at least three distinct words to assign it in **Parent Zone → Daily plan**.

Every one of the 484 distinct workbook spellings has three French sentence clues. Android rotates them with practice. **Another sentence** changes the context and keeps the child's input. Replay and slow speech follow the displayed sentence. A custom French word with no matching example uses plain word playback. Browser practice shares the [extra examples](../core/core-domain/src/main/resources/dictee_examples.json) and starts a tricky-word review with a fresh clue.

## French workbook in build 276

Open **Spelling → Dictée** or choose a unit in **Parent Zone → Daily plan**. Android and the standalone browser read the same [28 word lists](../core/core-data/src/main/res/raw/dictee_fr_default.json). The browser demo rotates through three different units each day. The Android lesson covers the selected list.

| Unit | Focus | Words | Separate verb practice |
| --- | --- | ---: | --- |
| 1.1 | Les sons « oin » et « oi » | 16 | |
| 1.2 | Les lettres x, y et z | 15 | |
| 1.3 | Les voyelles et le h muet | 15 | |
| 1.4 | Les accents | 16 | *aimer* au présent |
| 2.1 | Le féminin et le masculin | 22 | *finir* au présent |
| 2.2 | Le féminin des noms et des adjectifs | 19 | *avoir*, *être* au présent |
| 2.3 | Le s entre deux voyelles | 17 | *aller* au présent |
| 2.4 | Les sons [s] et [z] | 15 | *aimer*, *finir*, *avoir*, *être*, *aller* au présent |
| 3.1 | Le m devant b ou p | 17 | *aimer* à l’imparfait |
| 3.2 | Les sons « o », « eu » et « ou » | 21 | *finir* à l’imparfait |
| 3.3 | Le g dur, le g doux et le gn | 19 | *avoir*, *être* à l’imparfait |
| 3.4 | Les formes particulières du féminin | 17 | *aller* à l’imparfait |
| 3.5 | Le pluriel en « s » ou en « aux » | 23 | *aimer*, *finir*, *avoir*, *être*, *aller* à l’imparfait |
| 4.1 | Le c dur et le c doux | 18 | *aimer* au futur simple |
| 4.2 | Les graphies « en » et « an » | 18 | *finir* au futur simple |
| 4.3 | Les sons « in » et « ien » | 18 | *avoir*, *être* au futur simple |
| 4.4 | Les lettres « ai », « et » et « eille » | 15 | *aller* au futur simple |
| 4.5 | Les lettres muettes en fin de mot | 19 | *aimer*, *finir*, *avoir*, *être*, *aller* au futur simple |
| 5.1 | Les lettres « qu » et « age » | 16 | *aimer* au conditionnel présent |
| 5.2 | Les mots qui indiquent le temps | 16 | *finir* au conditionnel présent |
| 5.3 | Le féminin et les mots invariables | 15 | *avoir*, *être* au conditionnel présent |
| 5.4 | Les classes de mots | 18 | *aller* au conditionnel présent |
| 5.5 | Les familles de mots | 23 | *aimer*, *finir*, *avoir*, *être*, *aller* au conditionnel présent |
| 6.1 | Les changements d’accent | 21 | *aimer*, *finir*, *avoir*, *être*, *aller* au futur proche |
| 6.2 | Les verbes en -er et en -ir et le son « ure » | 19 | *aimer*, *finir*, *avoir*, *être*, *aller* au participe présent |
| 6.3 | Les finales « er », « é » et « ée » | 17 | *aimer* in all six tenses |
| 6.4 | Les consonnes doubles | 19 | *finir* in all six tenses |
| 6.5 | Les mois de l’année et les verbes en -re | 19 | *avoir*, *être*, *aller* in all six tenses |

The app keeps the printed unit numbers. All 28 units from 1.1 to 6.5 are included. A word in several grammatical categories on the same page counts once. For instance, 6.3 includes *lancer* once and gives *premier* and *première* their own entries.

In 6.1, practise the *futur proche* by combining the present of *aller* with an infinitive, as in *nous allons finir*. In 6.2, type the *participe présent* as one word, as in *finissant*. It stays the same for every subject. These writing exercises are separate from the spelling score.

In 6.3 and 6.4, choose a tense for *aimer* or *finir*. In 6.5, tap **Choisir un verbe à conjuguer**, choose a verb, then a tense. Use **Changer de verbe** to return to the first step. Android offers the *présent*, *futur simple*, *imparfait*, *passé composé*, *conditionnel présent* and *futur proche*. These verb exercises include subject pronouns.

Each entry has a sentence with a gap and a spoken prompt. The sentence helps a child choose between *court* and *cours*, *champ* and *chant*, or *quelqu’une* and *quelques-unes*. The workbook accepts *boîte / boite*, *clé / clef*, *fraîche / fraiche*, *paraître / paraitre* and *août / aout*, even with **Accents stricts** enabled. Each pair counts as one entry.

Type a straight or curly apostrophe for *d’abord* or *quelqu’un*. Keep the hyphen in *après-midi* or *quelques-uns* and the space in *dès que* or *sans que*. With letter tiles, the ␣ tile adds a space.

The 503 entries cover 484 distinct words and expressions. Nineteen words return for review in another unit. Practice records stay separate for each unit.

In earlier units, tap the verb on the Android dictée card to start the drill. For units with several verbs, tap **Choisir un verbe à conjuguer** first.

To update an existing **Clubhouse Dictée** installation from builds 270–275, use an APK built with the same application ID and signing key. Opening **Dictée** or **Daily plan** adds the missing units for that profile. Previous lists, assignments and attempts keep their IDs.

For a tablet with the GitHub build of **Clubhouse Dictée 276**, use `-PclubhouseArm64=true -PclubhouseTables=true` to install **Clubhouse ×20** alongside it. Keep 276 installed. Export a JSON backup in its Parent Zone, then restore it in the new app before starting any work. Existing fact reviews carry over. Full mastery now requires all 20 multipliers per table.

If you installed only builds 264 or 269, build with `-PclubhouseArm64=true -PclubhouseWorkbook=true` to install **Clubhouse Dictée** alongside both 264 and 269. Export a JSON backup in 269 before starting, and restore it in the new app before doing any new work. Restoring replaces the covered data in the receiving app. Keep the original installation until you have checked the imported profiles and room.

The previous 17 default lists leave active practice. Their records stay in the backup alongside personal lists and study history. An assignment for a retired list keeps its weekday and session count and accepts any eligible French list until the parent picks a new one. Assignments for personal lists remain unchanged.

## Guided practice in build 269

Try these activities on Android. The optional exercises don't award points or change homework credit.

- **Dictée** — After a mistake, the buddy marks the part to check. For example, typing *maizon* prompts a clue about the sound of a single *s* between vowels. Tap **Show the spelling** to reveal the word. Results separate first tries, corrections, words still in progress and skipped words. Choose **Practise my tricky words** to revisit them. Back returns to the original results.
- **Times tables** — After a miss, tap **Build with stars** or **Share treats**. Tap or drag to add a row or give each pet a treat, then answer the original question. For untimed practice, open **Explore at your pace** from the tables screen. Change the numbers or choose **Teach your buddy** to check a proposed answer and correct it when needed.
- **Word games → Verb Workshop** — Choose **Teach your buddy the passé composé**. Use the subject to fix the auxiliary, participle and ending in six sentences.
- **Reading** — After a missed question in a bundled story, choose **Show me the clue** to find the relevant sentence in context and listen to it. Try **Put the story in order** from results when three suitable sentences are available. These activities skip scanned texts.
- **Parent Zone → Daily plan** — The seven-day report shows first-try counts for dictée and tables. It suggests up to two prompts per subject, prioritizing recurring difficulties and then recent ones. **Guide a 2-minute warm-up** gives a parent instructions to practise them together.
- **My room** — **Optional warm-up** appears when recent practice has flagged words or facts from unfinished homework. A specific assignment restricts suggestions to that list or table. The child can try up to four cards, mix missing letters with math facts, and leave at any time. The plan and unlock requirements stay the same.

The standalone browser demo includes spelling clues, a review round and an interactive multiplication board for its shorter daily practice. The parent report and assignment-based warm-up run on Android.

## Qwen3-TTS voice auditions

[Try the offline voice studio](audition/README.md) to compare three voices per buddy and save favourites separately for English and French. [Compare the old and new French recordings](docs/voice-studio-fr-comparison.mp3) with the original first for each character. The [bilingual sample](docs/voice-studio.mp3) features Clover as Bunny, Finn as Fox and Mochi as Panda. The [selected cast](voices/README.md#selected-cast) has 24 picks. You can still audition three candidates per language for the other nine buddies. Hear their reading lines in [English](docs/crew-en.mp3) or [French](docs/crew-fr.mp3). The studio saves choices separately from the game.

## Buddy voices

[Hear the 12 buddies](docs/buddy-voices.mp3) in English and French. Select a buddy in **Avatar studio** and try **Wave**, **Cheer** or **Dance**. In **My room**, tap **Reading** to hear the selected buddy at the bed. Clover invites you to read, Finn looks for clues and Mochi asks for a story before a nap. Visit again for a second greeting. A homework suggestion can take priority.

The app includes 49 short lines per buddy in each language. The 3D buddy moves its mouth in time with each recording unless reduced motion is on. Android practice uses the same buddy for encouragement and gives lesson audio and the microphone priority. See the [voice guide](voices/README.md) for how the audio is made and packaged.

## Homework reminders and idle sayings

On Android, set today’s activities in **Parent Zone → Daily plan**. Try assigning Reading, then visit the desk. Tap the buddy’s suggestion to open a story or choose any of the usual math activities. The buddy recognizes every unfinished activity in the plan, even when the child chooses a different order. An assigned list or multiplication table also has a direct shortcut at its station.

- A gentle reminder can appear when choosing another activity, dressing up or decorating. The same suggestion has a one-minute cooldown. Automatic review suggestions and completed tasks do not prompt detours.
- The Garden and Arcade still use the two daily practice requirements. A locked door points to practice that helps unlock it. Reading, poems and other assigned activities can still earn the plan bonus after the doors open.
- Leave **My room** open for 35 seconds to see a little health tip or saying. Another appears every 90 seconds while the room stays idle. A tap clears the bubble. These idle sayings pause during lessons, editing, games and background use.
- The speaker controls the voice and effects. Captions stay readable with sound off. The standalone browser version includes idle sayings and reminders at locks. Some browsers require a tap before the first sound. Parent plans are Android features.

## Learning in build 267

**French verbs** — Open the bookshelf and choose **Jeux de mots → L’Atelier des Verbes**. Read the infinitive, tense and highlighted subject. For *aller* in the passé composé, the prompt can be *Hier, elle ___ au parc.* Type **est allée**. The speaker reads the instructions before the answer and the completed form afterwards. For *je*, both *suis allé* and *suis allée* work. Daily Mix uses the person and tense due for review.

**Dictée** — Sentence clues help distinguish sound-alike words such as *leur* and *leurs*. Imported regional tags such as `fr-CA` select French speech. If the voice is unavailable, the child can still get help and answer. The accent setting controls whether accents are required. A corrected retry leaves the first mistake in the parent's review. Word Garden mastery requires three or more attempts, at least 80% correct and a correct latest answer. When returning to a list skipped before the update, tap the assigned list once to resume it.

**Math** — Custom ranges accept whole numbers from 0 to 999 with the lower bound below the upper bound. Speed Math pauses on an unattended first question or two consecutive timeouts. Math Challenge needs at least one submitted answer for credit. The multiplier shown matches the points awarded. A division mistake appears as division in the parent review.

**Reading and poetry** — Reading and Poems start in the app language and remember a separate study language for each child and activity. Oral scoring ignores standalone punctuation. Reading history and best scores are specific to each child. The update preserves older reading results in storage without counting them for any child, since older versions did not record who read the passage. The app refreshes corrected bundled questions while preserving scanned passages.

**Parent Zone** — Daily Mix, Grammar, Verb Workshop and the five Math Labs each have their own assignment type. A Daily Mix award leaves the parent bonus available. Older completed sessions keep their original labels. The separate dictée and multiplication requirements for the Garden and Arcade are unchanged.

**Standalone browser** — Quick practice rotates through stories, patterns, spelling clues and sums. If audio is off or unavailable, French dictée supplies a first letter and word length. Tabs sharing the same browser storage merge rewards and purchases. Browsers with Web Locks serialize simultaneous saves.

## Living buddies

After a few quiet seconds in **My room**, the buddy starts visiting furniture and its pet. Look for writing at the desk, a greeting on the rug and reading under the quilt. Visits follow the current layout and keep the camera in place. Once homework is complete the TV joins the routine. Tap the floor or a station to take over. **Auto roam** remembers your preference. Roaming pauses during lessons and editing, when a dialog is open or the app is in the background, and while reduced motion is on.

## Try it on a Pixel Tablet

1. If your tablet already has a Clubhouse build from another source, use **Clubhouse Preview** for a separate installation with a fresh profile. Keep the original installed to preserve its data. On the tablet, open the desired APK from Files and accept Android's install prompt. If prompted, temporarily permit installations from that app. The standard package is `com.studybuddy.app.clubhouse` and the preview adds `.preview`. Both install separately from StudyBuddy.
2. Open **StudyBuddy Clubhouse**, create a profile, and turn the tablet to landscape. The large screen is the primary layout. The room also adapts to portrait.
3. Tap the suggested lesson or a piece of furniture. The buddy walks there. Tap again or choose **Skip walk** to go there immediately. Tap the floor for free movement, including the garden deck after you unlock it.
4. Open the profile icon for progress, profile switching, trophies, **Classic rewards**, settings and **Classic home**. The classic screen offers **3D Clubhouse** to return. The same switch is available if WebGL 2 startup fails and the app opens classic Home.
5. Tap the speaker to mute the room and games. In Android this updates the child's sound setting. Reduced motion skips automatic gestures, travel and camera moves. The child can still select reactions, rotate a character and play.

| Place | What to try |
| --- | --- |
| Desk | Sit on the chair, tap **Write**, then choose math, tables, math labs or a math challenge. |
| Bed | Climb under the quilt, turn a page, then choose reading or poetry. |
| Bookshelf | Open dictation, word garden, conjugation, **Verb Workshop** or grammar. |
| TV | Try **Jump** on the miniature screen. **Play mini-games** takes the camera through the seated buddy's point of view and opens the arcade. |
| Wardrobe | Choose a buddy, pet, hat, outfit, shoes, backpack, glasses and charm. Drag to rotate or use the turntable. |
| Plant | Change the rug, wall art, plants, furniture and sky, expand the room or move decorations between surfaces. |

In the arcade, **Cloud Hop** uses sums and differences, **Word Picnic** uses picture clues and spelling, and **Jelly Jam** uses musical sequences with visible cues. Pause to replay, change games, mute or leave. Android Back and Escape return to the picker and then the room.

## Explore the garden

After finishing homework, choose **Garden** in the main navigation. If your room has a garden deck, you can also tap its garden sign or planters. The lessons work offline and are free with every room layout.

1. Pick one of three plots and preview a sunflower, climbing pea, pumpkin vine or radish. Select **Plant** to begin. The cutaway shows the root below the soil and the shoot above it.
2. Tap the watering can, identify the root and help the seedling make sugar. When aphids arrive, find an insect that eats them. An incorrect guess gives a hint. Plants wait for you between sessions.
3. Explore how pollen moves. Drag pollen to a flower, tap the flower or use the labeled answer buttons. A pumpkin has male and female flowers. A pea often pollinates itself. The radish visitor brings pollen from another plant.
4. Follow the flower to its fruit and find the seeds. The first completed cycle for each species earns 5 Clubhouse stars and a miniature. Choose **Decorate with gifts** to put it on a surface. You can replant a finished plot for free.
5. Open **Field guide** at any time. Select a crop and tap the six pictures to revisit its life cycle. **Insects** magnifies the bee, butterfly, aphid and ladybug. In **Plant types**, match a sunflower, pine and fern to flowers, cones and spores. Use Back to return to your plot.

The models condense real growth into a few actions. The plots, gifts and stars belong to the local profile and share its storage and backup limits. Visiting the guide never advances a plot. The garden uses the same sound and reduced-motion settings as the room.

### Plant lab

Open **Garden → Plant lab** and choose the same crop for two seedlings. A stays in bright light and moist soil. Try changing just B’s soil to **Dry**. Predict which will be taller, advance one day at a time, and compare the roots, leaves and height chart. Then repeat with **Soaked** soil. What changes when the roots have less air?

Try **Deep shade** with **Moist** soil next. A taller shoot can have weaker leaves. Try **Hot sun** and look for brown tips. This is a teaching simulation with illustrative heights. Experiments leave saved plots, harvests and stars alone.

[![Day seven comparison of a well-watered sunflower and a wilting sunflower in dry soil](docs/plant-lab.png)](docs/plant-lab.png)

## Redesign a room

Choose **Decorate room → Build** from the room or tap the plant. The walls lift away to reveal a grid of 44 by 34 squares. New rooms start with the desk under the window, the bed along the left wall and the plant beside the bookcase on the right. The rug stays in the middle with space around it for moving furniture.

1. Choose **Layout 1**, **2** or **3**. To try the new arrangement while keeping an existing design, choose an unused layout. Each plan saves furniture locations, rotations, colours and shelf placements automatically. Purchased items and stars stay with the child across plans.
2. Drag a piece onto the grid. A green outline shows a valid drop. A red outline explains why that spot won't work. Let go to cancel a blocked move. You can also tap a piece in the list and then the floor, or use the four arrows for small adjustments. Tap near a wall and the piece slides just inside it. Try the plant in a corner. Your buddy can approach from another side as long as the path stays clear.
3. The curved arrows turn furniture in 90° steps. The editor can slide a piece to an open spot to complete the turn. Try the other direction if it's crowded. Tap the white swatch to restore the original colour.
4. **Undo**, **Redo** and **Reset** work on the active plan. Reset returns the furniture to its starting positions along the walls and restores the original angles and colours. Undo history lasts until the room is reloaded. **Done** takes the buddy back into the room.
5. **Gifts** holds eight collectible miniatures alongside the original four decorations. Select a surface, then preview an item and confirm before spending stars. Changing a display returns the previous item to your shelf. Drag between two pins or tap two surfaces to swap. Undoing a placement keeps the purchase.

The starting layout in Build mode and after tapping **Done**

| Build mode | My room |
| --- | --- |
| [![Furniture along the edges of the grid with the central rug selected](docs/plant-placement.png)](docs/plant-placement.png) | [![The buddy and pet on the rug with an open path to the desk, bed and TV](docs/expanded-room.png)](docs/expanded-room.png) |

The desk, chair and workbook move as a unit. The reading quilt, live TV, light sources, shelf items, activity cameras and pet perches follow their furniture. The desk, bed, TV, bookcase, plant, wardrobe, bedside table and rug can all move within the main room. The deck stays open for the buddy and pets.

## Growing a room

**Avatar studio** has 95 wearables, including 20 additions across four themes. Use **Mine** for items you can equip immediately. **Shop** shows the remaining items in price order and highlights affordable prices in green. Pick any item to try it on. Confirm an unlock to spend stars. [See the shop in French](docs/shop-fr.png).

[![Buddies wearing the garden, deep sea, school and winter accessories](docs/wardrobe-sets.png)](docs/wardrobe-sets.png)

Paid wearables cost 30–275 stars, pets cost 80–240 and buddies cost 320–1,200. Existing balances and purchases carry over. For example, three perfect 20-word typed dictées and two perfect 20-fact drills earn 185 stars before daily bonuses. A child can buy several small items or save toward a buddy.

| Android activity | Stars |
| --- | ---: |
| Perfect typed dictée, 10 / 20 words | 17 / 33 |
| Table drill, 10 / 20 first-try answers including completion | 23 / 43 |
| Perfect eight-question math lab or grammar workshop | 19 |
| Perfect eight-card Daily Mix | 20 |
| Default daily plan completion bonus, adjustable by a parent | 10 |
| Daily streak, one per day in the run | 1–14 |

* Every profile begins with 20 clubhouse stars. The six starting buddies, Kitten, Egg and 16 wearables are free. A priced item can be previewed before spending. Unlocking it makes future changes free. A character-specific charm goes back in the wardrobe when the child switches to a different species.
* Native lesson earnings add to the room once per newly earned point. The app remembers the highest imported total. The room has its own spending balance. Its purchases and mini-game scores do not change the Android lesson ledger. Quick practice and the three TV games each pay once per local day.
* **Style** changes the theme and decorations. **Shop** upgrades the three activity stations and unlocks the garden deck.
* **Sky** uses local time, a Northern Hemisphere seasonal calendar and simulated weather that changes every four hours. Each can be overridden. The app does not use location or weather services.
* Android keeps each child's room separate by profile ID and creation time. **When upgrading from a version before 266**, open the Clubhouse once for each existing profile before exporting a backup. This imports its previous WebView save. The Android JSON backup now includes weekly assignments, completed practice, rooms, pets, purchases, stars and garden progress. It omits unfinished drills, the parent PIN, device preferences, poems and reading history. A restore validates the file and replaces the covered data together. A legacy file without room or plan data preserves those records for matching profiles on that device. Keep a backup outside the app before clearing storage or uninstalling.
* The room, Garden and TV games use French when the Android app or standalone browser is set to French. Other locales use English for the 3D interface. The Android lessons keep their own language settings.

## Build and test

Use JDK 17, Android SDK 35 and Node.js 22.12+ with npm. From the repository root, run the following commands.

```sh
./gradlew :app:assembleDebug testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

For the **Clubhouse Voices** Pixel Tablet playtest, run the following command. Omit the arm64 property to include all supported architectures.

```sh
./gradlew :app:assemblePlaytest -PclubhouseArm64=true -PclubhouseVoices=true
```

The APK is in `app/build/outputs/apk/playtest/`. Android accepts updates signed with the same development key as the installed APK. GitHub build 277 used a temporary key. **Clubhouse Voices** uses its own package and installs alongside **Clubhouse ×20**. Keep the old app installed. Finish any active drills, save a JSON with **Parent Zone → Backup & Export → Backup Now** in the old app, then select **Restore from Backup** in the new app. Check that the profiles, rooms and daily plan transferred. The two apps save changes separately. This variant disables debugging and omits the crash sender and development inspectors.

Gradle installs the pinned npm packages if needed and runs Vite in Android mode. It packages the page at `assets/clubhouse/index.html` and individual audio clips under `assets/clubhouse/voices/`. No development server or Blender installation is needed on the device. The embedded module is authorized by SHA-256. The host blocks network loading, file and content access, external navigation and arbitrary Android routes.

For the browser build, start in this directory.

```sh
npm ci
npm run dev
npm run build
npm test
CHROMIUM_PATH=/usr/bin/chromium npm run smoke
CHROMIUM_PATH=/usr/bin/chromium npm run test:homework
CHROMIUM_PATH=/usr/bin/chromium npm run test:bridge
CHROMIUM_PATH=/usr/bin/chromium node tests/closet.mjs
CHROMIUM_PATH=/usr/bin/chromium node tests/fr.mjs
CHROMIUM_PATH=/usr/bin/chromium node tests/buddyTalk.mjs
CHROMIUM_PATH=/usr/bin/chromium node tests/practiceTutor.mjs
CHROMIUM_PATH=/usr/bin/chromium node tests/tabs.mjs
CHROMIUM_PATH=/usr/bin/chromium npm run test:build-mode
CHROMIUM_PATH=/usr/bin/chromium npm run test:garden
```

Open `dist/index.html` in a WebGL 2 browser or use `npm run preview` if the browser restricts local pages. The homework test covers taps, interrupted practice, retries, saved progress, play access and rollover. The tabs test exercises concurrent rewards and purchases in two browser tabs. The smoke test exercises the room, rewards, saved choices, touch layout, reduced motion and fallback. The build mode test exercises touch drags, rejected drops, rotations, colour selection, undo, redo, three saved plans, decoration purchases and the three moved activity stations. The garden test covers hints, pollen dragging, tap alternatives, field guide activities, rewards, reloading and portrait use. The bridge test uses a mock Android interface with two isolated origins and the native content policy. It covers lesson launches, profile names, reward imports, dressing, the garden deck, camera travel and Back. It cannot measure Android WebView performance.

The active characters and equipment are procedural rigs in `src/`. After changing geometry, run `CHROMIUM_PATH=/usr/bin/chromium npm run thumbs` to regenerate the little catalogue images, then rebuild. The [standalone Blender and GLB exports](models/README.md) cover the original Bunny and Fox pilot.

## Device checks before wider use

- Miss a word, fix it and finish the list. Revisit the word from results and back out halfway. Verify that the original first-try count, score and homework credit are unchanged.
- Open the practice board in both orientations. Compare tapping and dragging for multiplication and division. Try a warm-up with sound off, then check that the same homework is still due.
- Open the app offline. Verify room rendering, sound, touch targets, gesture navigation, and returning from the background.
- Repeatedly tap the floor. Check for a tap highlight or text selection. Let the buddy visit the desk, then interrupt a pet greeting by tapping the bed.
- Try entering a feminine passé composé answer and a masculine answer for *je*. Replay the prompt, select text backwards and tap an accent. Draw a stylus answer and advance before recognition finishes. Confirm the next card starts blank.
- Read a French poem aloud, including a line with *donc*. Complete a passage and switch to another profile. Check the second child’s reading best and parent report.
- Try a skipped word, a completed list with a mistake, and a multiplication drill. Check both locks, change the weekday counts in Parent Zone, and recheck them after waking the tablet the next day.
- Leave an assigned list or table halfway through. Return from the room, complete it and check first-try accuracy in Parent Zone. Go back to the room and verify that Parent Zone asks for the PIN again.
- Try a JSON export and restore on a spare test profile. Confirm the room and schedule match, then verify an unrelated JSON file is rejected.
- Finish an actual native lesson, return to the room and check the stars. Switch profiles twice and verify independent balances, pets and wardrobes.
- Try both portrait and landscape, plus the tablet taskbar and split-screen. Check the camera transition and frame rate when the room is fully furnished.
- From the profile menu, open Settings, Progress and Classic rewards. Check for a full screen in portrait, landscape and split screen. Use Back to return to the room. Open Settings from a reading or poem detail and verify that Back returns to the same detail.
- Move the plant near each corner and tap **Done**. Check that the buddy can still visit the plant, reach all activities and walk to the garden deck. Reopen each saved layout after restarting.
- Verify the classic fallback, the sound switch and reduced motion on the device's current Android System WebView.
