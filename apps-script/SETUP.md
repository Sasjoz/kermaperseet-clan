# Clan sheet setup

The plugin loads everything from a Google Sheet through a small Apps Script web app.
SOTW and BOTW standings are pulled from the clan's Wise Old Man group automatically.

## 1. Create the sheet

1. Create a new Google Sheet, e.g. "Kermaperseet Clan".
2. **Extensions → Apps Script**. Delete the starter code and paste in `Code.gs`. Save.
3. Pick `setup` in the function dropdown and press **Run**. Accept the permission prompt.
   This creates all the tabs with example pages.

## 2. Fill it in

| Tab | What goes there |
| --- | --- |
| Settings | `womGroupId` (the number in your WOM group URL), theme colours, optional chat message wording |
| Pages | Panel pages. `rank` can be a clan rank title (e.g. `Admin`) to hide a page from lower ranks |
| Blocks | What each page shows, in order. `settings` is `key=value; key=value` |
| Events | Clan events. Leave the time off for all-day events. Optional `host` and `description` columns show on the Next up card |
| Links | Buttons on the home page. Only Discord, Wise Old Man, the OSRS wiki and runescape.com links are shown |
| Bingo | Leave `name` empty when no bingo is running. `state` is worked out from the dates unless you set it (`upcoming`, `running`, `tallying`, `final`) |
| BingoTiles | One row per tile. `itemId` is the OSRS item shown on the tile, `needed` is how many are required |
| BingoTeams / BingoMembers | Teams with a hex colour, and which RSN is on which team |
| BingoLog | One row per drop/submission. A tile is done once the logged amounts reach `needed` |

SOTW/BOTW: create the competitions in your WOM group as normal. A competition counts as SOTW if its title
contains "SOTW" or its metric is a skill, otherwise BOTW.

Weekly EHP/EHB: the script also pulls the group's top EHP and EHB gains over the last 7 days.
Use them in Blocks with `competition=weekly_ehp` or `competition=weekly_ehb` on a `leaderboard` block
(the standings) or a `player` block (your own place). A `my_ranks` block shows the logged-in player's place
in several at once, e.g. `competitions=weekly_ehp,weekly_ehb; title=Your week`.

Wise Old Man limits how often Google's servers may call it, and Apps Script shares those servers with
many other scripts, so WOM sometimes answers "429 Too Many Requests". The script then keeps using the last
good data (kept in a hidden `_wom` tab). For a higher limit, ask for a free API key in the Wise Old Man
Discord and add it as the Script Property `WOM_API_KEY`.

Events tab: a `next_event` block shows the next (or currently running) event with a countdown, its host and
description. Give the `events` block below it `offset=1` so the same event isn't listed twice, and
`kind=event,bingo` to keep SOTW/BOTW out of the list.

Home page: a `week` block lists the clan events and Skill/Boss of the Week for one week, like a calendar.
`week=this` shows what is running now and what is still to come this week; `week=next` shows what starts
next week. Running competitions show your place and the leader. Other settings: `kind` (e.g. `event,bingo`),
`limit` (default 8), `first_day` (default `monday`), `title`, `ranks=false` to hide places,
`reminders=false` to hide the reminder bells. Example rows for the Blocks tab:

| page | type | settings |
| --- | --- | --- |
| home | week | `week=this; skill_page=competitions; boss_page=competitions; event_page=events; bingo_page=bingo` |
| home | week | `week=next; limit=5` |

Every titled block can be collapsed in the panel by clicking its title; the plugin remembers it per player.
Upcoming events in `events`, `next_event` and `week` blocks have a bell to turn on a reminder for just that event.

Chat message wording can use `{skill}`, `{boss}`, `{timeLeft}`, `{who}` (You, or the clanmate who asked),
`{you}` (their place and gain) and `{leader}`. Leave it empty for the defaults. Don't write "You:" in the
command wording, because clanmates' commands are answered too: use `{who}:` instead.

The script also sends competitions that ended in the last 7 days, so the plugin can show a one-time
week-end summary with the top 3.

## Events from Raid-Helper

Events can also come from Raid-Helper, in addition to the Events tab. In Apps Script open
**Project Settings → Script Properties** and add:

| Property | Value |
| --- | --- |
| `EVENTS_URL` | A URL returning Raid-Helper's events JSON (`postedEvents`), e.g. an endpoint on kermaperseet.com, or Raid-Helper's own server events URL |
| `EVENTS_API_KEY` | Optional. Sent as the `Authorization` header (the Raid-Helper API key when calling Raid-Helper directly) |

Discord emoji codes are removed from titles, and common bosses/raids (ToA, CoX, ToB, Callisto...) get an icon.
Events are cached for 10 minutes. Don't add the same events to the Events tab too, or they show twice.

## 3. Deploy

1. In Apps Script: **Deploy → New deployment → Web app**.
2. Execute as **Me**, who has access **Anyone**. Deploy.
3. Copy the web app URL (ends in `/exec`).

Put that URL in `ENDPOINT` in `src/main/java/com/kermaperseet/data/ClanDataClient.java`.

The URL stays the same as long as you update with **Deploy → Manage deployments → Edit → New version**
instead of making a new deployment. Sheet edits show up within about a minute without redeploying;
only changes to the script itself need a new version.

To test before changing the code, run the plugin with `./gradlew run` and paste the URL into
the plugin's **Debug → Endpoint override** setting.
