# Kermaperseet Clan

RuneLite sidebar panel for the Kermaperseet clan.

The plugin only works for members of the Kermaperseet clan. Until you log in on an account in the clan, the panel shows a short message, no clan data is loaded, and nothing is synced.

## Features

- Skill and Boss of the Week with live standings and your own place
- Weekly EHP and EHB leaderboards for the clan, with your own place
- "This week" and "Next week" on the home page, with your place and the leader on running competitions
- Upcoming and current clan events, with the next one and a countdown on its own tab
- Notifications before and when events start, with a toggle per event type, and a reminder bell per event
- Click a section's title to collapse or expand it
- Links to the clan Discord and Wise Old Man
- `!sotw`, `!botw`, `!next` and `!bingo` chat commands. Like `!kc`, the command's chat line is replaced by the answer, so everyone with the plugin sees it. Clanmates' commands in clan chat are answered too. Players without the plugin just see the command
- Optional login message with this week's challenges
- A one-time summary in chat when Skill or Boss of the Week ends
- Bingo drop hints: a chat message when a drop counts for one of your team's unfinished tiles
- Bingo boards, team standings and tile details
- Bingo team dots in chat and above heads, plus a team/UTC time overlay for screenshot proof

## Settings

| Setting | Default |
| --- | --- |
| Show times in UTC | Off |
| Login message | Off |
| Answer clanmates' commands | On |
| Week-end summary | On |
| Update Wise Old Man on logout | Off |
| Team icons in chat | On |
| Team icons above heads | On |
| Bingo team overlay | On |
| Bingo drop hints | On |
| Notify for clan events / Bingo | On |
| Notify for SOTW / BOTW | Off |
| Notify before start (minutes) / when it starts | On (30) / On |

## Network

- Clan data is loaded from the clan's Google Apps Script (`script.google.com`). No player data is sent.
- Boss icons are loaded from `raw.githubusercontent.com`.
- With **Update Wise Old Man on logout** enabled, your username is sent to `api.wiseoldman.net` (clan members only).

The last loaded clan data is cached in RuneLite's plugin data folder so the panel works when the endpoint is down.

## License

BSD 2-Clause, see `LICENSE`.
