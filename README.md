# Kermaperseet Clan

RuneLite sidebar panel for the Kermaperseet clan.

The plugin only works for members of the Kermaperseet clan. Until you log in on an account in the clan (with **Load clan data** on), the panel shows a short message, no clan data is loaded, and nothing is synced.

## Features

- Skill and Boss of the Week with live standings and your own place
- Weekly EHP and EHB leaderboards for the clan, with your own place
- "This week" and "Next week" on the home page, with your place and the leader on running competitions
- Upcoming and current clan events, with the next one and a countdown on its own tab
- Notifications before and when events start, with a toggle per event type, and a reminder bell per event
- Click a section's title to collapse or expand it
- Links to the clan Discord and Wise Old Man
- `!sotw`, `!botw`, `!next` and `!bingo` chat commands (see below)
- Optional login message with this week's challenges
- A one-time summary in chat when Skill or Boss of the Week ends
- Bingo drop hints: a chat message when a drop counts for one of your team's unfinished tiles
- Bingo boards, team standings and tile details
- Bingo team dots in chat and above heads, plus a team/UTC time overlay for screenshot proof

## Chat commands

Like `!kc`, the plugin replaces the command's chat line with the answer, so everyone with the plugin sees it. Players without the plugin just see the command. Your own commands work in any chat. Clanmates' commands are answered in clan, public, friends and private chat (setting **Answer clanmates' commands**). Outside clan chat, only players on the clan's member list get an answer.

| Command | Shows |
| --- | --- |
| `!sotw` | Skill of the Week, time left, the asker's place and the leader |
| `!botw` | Boss of the Week, time left, the asker's place and the leader |
| `!next` | The clan event that's on now, or the next one and when it starts. Skips SOTW, BOTW and bingo |
| `!bingo` | The asker's bingo team, its place, points and tiles done |

Example: `!sotw` turns into `Construction | 2d 0h left | You: 2nd, 20 xp | 1st: britsi (12.3M xp)`.

Each player's plugin works the answer out from its own copy of the clan data. Nothing is sent to any server. The `!sotw` and `!botw` wording can be changed on the sheet's Settings tab (`sotwCommand`, `botwCommand`; see `apps-script/SETUP.md`).

## Settings

| Setting | Default |
| --- | --- |
| Load clan data | On |
| Show times in UTC | Off |
| Login message | Off |
| Answer clanmates' commands | On |
| Week-end summary | On |
| Update Wise Old Man on logout | On |
| Team icons in chat | On |
| Team icons above heads | On |
| Bingo team overlay | On |
| Bingo drop hints | On |
| Notify for clan events / Bingo | On |
| Notify for SOTW / BOTW | Off |
| Notify before start (minutes) / when it starts | On (30) / On |

## Network

- With **Load clan data** enabled, clan data is loaded from the clan's Google Apps Script (`script.google.com`), clan members only. This sends your IP address to Google. No player data is sent. The panel, chat commands, bingo features and notifications need it, so it is on by default and the Plugin Hub shows a warning when installing.
- Boss icons are loaded from `raw.githubusercontent.com`.
- With **Update Wise Old Man on logout** enabled (on by default), your username is sent to `api.wiseoldman.net` (clan members only).

The last loaded clan data is cached in RuneLite's plugin data folder so the panel works when the endpoint is down.

## License

BSD 2-Clause, see `LICENSE`.
