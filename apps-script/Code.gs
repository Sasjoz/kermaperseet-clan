const WOM_API = 'https://api.wiseoldman.net/v2';
const CACHE_SECONDS = 60;
const WOM_CACHE_SECONDS = 120;
const EVENTS_CACHE_SECONDS = 600;

const SKILLS = [
  'overall', 'attack', 'defence', 'strength', 'hitpoints', 'ranged', 'prayer', 'magic', 'cooking',
  'woodcutting', 'fletching', 'fishing', 'firemaking', 'crafting', 'smithing', 'mining', 'herblore',
  'agility', 'thieving', 'slayer', 'farming', 'runecrafting', 'hunter', 'construction', 'sailing'
];

function doGet() {
  const cache = CacheService.getScriptCache();
  let json = cache.get('panel');
  if (!json) {
    try {
      json = JSON.stringify(build());
      if (json.length < 100000) {
        cache.put('panel', json, CACHE_SECONDS);
      }
    } catch (e) {
      json = JSON.stringify({ error: String(e) });
    }
  }
  return ContentService.createTextOutput(json).setMimeType(ContentService.MimeType.JSON);
}

function build() {
  const ss = SpreadsheetApp.getActive();
  const settings = keyValues(ss, 'Settings');
  const competitions = loadCompetitions(settings.womGroupId);
  competitions.weekly = loadWeekly(settings.womGroupId);

  return {
    version: 1,
    theme: {
      name: 'Kermaperseet',
      header: settings.headerColour || '',
      accent: settings.accentColour || '',
      value: settings.valueColour || '',
      muted: settings.mutedColour || ''
    },
    pages: loadPages(ss),
    competitions: competitions,
    events: loadEvents(ss, competitions),
    links: rows(ss, 'Links').map(r => ({ label: r.label, url: r.url, icon: r.icon })),
    messages: {
      login: settings.loginMessage || '',
      cmd_sotw: settings.sotwCommand || '',
      cmd_botw: settings.botwCommand || ''
    },
    bingo: loadBingo(ss)
  };
}

function loadPages(ss) {
  const blocks = rows(ss, 'Blocks');
  return rows(ss, 'Pages').map(p => ({
    id: String(p.id),
    title: p.title,
    show: p.show !== false && String(p.show).toLowerCase() !== 'false',
    rank: p.rank === '' ? null : String(p.rank),
    blocks: blocks.filter(b => String(b.page) === String(p.id)).map(b => toBlock(ss, b))
  }));
}

function toBlock(ss, b) {
  const settings = {};
  String(b.settings || '').split(';').forEach(pair => {
    const at = pair.indexOf('=');
    if (at > 0) {
      settings[pair.slice(0, at).trim()] = pair.slice(at + 1).trim();
    }
  });
  const block = { type: b.type, settings: settings };
  if (settings.range) {
    block.rows = ss.getRange(settings.range).getDisplayValues();
  }
  return block;
}

function loadEvents(ss, competitions) {
  const tz = ss.getSpreadsheetTimeZone();
  const events = rows(ss, 'Events').filter(e => e.name && e.start).map(e => {
    const timed = hasTime(e.start, tz) || hasTime(e.end, tz);
    return {
      name: e.name,
      kind: e.kind || 'event',
      metric: e.metric || metricFromTitle(e.name),
      colour: e.colour || '',
      startsAt: timed ? iso(e.start) : day(e.start, tz, 0),
      endsAt: e.end ? (timed ? iso(e.end) : day(e.end, tz, 1)) : null,
      hasTime: timed,
      description: e.description || '',
      host: e.host || ''
    };
  });

  competitions.current.concat(competitions.upcoming).forEach(c => {
    events.push({
      name: c.name,
      kind: c.type,
      metric: c.metric,
      colour: '',
      startsAt: c.startsAt,
      endsAt: c.endsAt,
      hasTime: true
    });
  });
  return events.concat(loadApiEvents());
}

const EVENT_METRICS = [
  [/\btoa\b|toat|tombs/i, 'tombs_of_amascut'],
  [/\bcox\b|chambers/i, 'chambers_of_xeric'],
  [/\btob\b|theatre/i, 'theatre_of_blood'],
  [/callisto|karhu/i, 'callisto'],
  [/vet'?ion/i, 'vetion'],
  [/venenatis|hämähäkki/i, 'venenatis'],
  [/\bcorp\b|corporeal/i, 'corporeal_beast'],
  [/\bnex\b/i, 'nex'],
  [/\bgwd\b|graardor/i, 'general_graardor'],
  [/wintertodt/i, 'wintertodt'],
  [/tempoross/i, 'tempoross'],
  [/zalcano/i, 'zalcano'],
  [/\bcg\b|corrupted gauntlet/i, 'the_corrupted_gauntlet'],
  [/inferno|\bzuk\b/i, 'tzkal_zuk'],
  [/fight caves|\bjad\b/i, 'tztok_jad'],
  [/phosani/i, 'phosanis_nightmare'],
  [/\bdks?\b|dagannoth kings/i, 'dagannoth_rex'],
  [/\bkq\b/i, 'kalphite_queen'],
  [/\bkbd\b/i, 'king_black_dragon'],
  [/\bsara\b|zilyana/i, 'commander_zilyana'],
  [/\barma\b|kree'?arra/i, 'kreearra'],
  [/\bzammy\b|k'?ril/i, 'kril_tsutsaroth'],
  [/\bhydra\b/i, 'alchemical_hydra'],
  [/muspah/i, 'phantom_muspah'],
  [/\bsire\b/i, 'abyssal_sire'],
  [/\bcerb/i, 'cerberus'],
  [/\bgotr\b|guardians of the rift/i, 'guardians_of_the_rift'],
  [/colosseum|\bcolo\b/i, 'sol_heredit'],
  [/barrows/i, 'barrows_chests'],
  [/\bdt2\b/i, 'vardorvis'],
  [/titans/i, 'the_royal_titans'],
  [/hueycoatl|\bhuey\b/i, 'the_hueycoatl'],
  [/\bthermy\b/i, 'thermonuclear_smoke_devil']
];

// Wise Old Man boss and minigame metrics that have an icon. Used when no
// nickname above matches: the event title is searched for the full name.
const TITLE_METRICS = [
  'abyssal_sire', 'alchemical_hydra', 'amoxliatl', 'araxxor', 'artio', 'barrows_chests',
  'brutus', 'bryophyta', 'callisto', 'calvarion', 'cerberus', 'chambers_of_xeric',
  'chambers_of_xeric_challenge_mode', 'chaos_elemental', 'chaos_fanatic', 'commander_zilyana',
  'corporeal_beast', 'crazy_archaeologist', 'dagannoth_prime', 'dagannoth_rex',
  'dagannoth_supreme', 'deranged_archaeologist', 'doom_of_mokhaiotl', 'duke_sucellus',
  'general_graardor', 'giant_mole', 'grotesque_guardians', 'guardians_of_the_rift', 'hespori',
  'kalphite_queen', 'king_black_dragon', 'kraken', 'kreearra', 'kril_tsutsaroth',
  'lunar_chests', 'mimic', 'nex', 'nightmare', 'obor', 'phantom_muspah',
  'phosanis_nightmare', 'sarachnis', 'scorpia', 'scurrius', 'shellbane_gryphon', 'skotizo',
  'sol_heredit', 'spindel', 'tempoross', 'the_corrupted_gauntlet', 'the_fractured_archive',
  'the_gauntlet', 'the_hueycoatl', 'the_leviathan', 'the_royal_titans', 'the_whisperer',
  'theatre_of_blood', 'theatre_of_blood_hard_mode', 'thermonuclear_smoke_devil',
  'tombs_of_amascut', 'tombs_of_amascut_expert', 'tzkal_zuk', 'tztok_jad', 'vardorvis',
  'venenatis', 'vetion', 'vorkath', 'wintertodt', 'yama', 'zalcano', 'zulrah'
].sort((a, b) => b.length - a.length);

function metricFromTitle(title) {
  const match = EVENT_METRICS.find(m => m[0].test(title));
  if (match) {
    return match[1];
  }
  const words = ' ' + String(title).toLowerCase().replace(/[^a-z0-9]+/g, ' ') + ' ';
  return TITLE_METRICS.find(metric =>
    words.indexOf(' ' + metric.replace(/^the_/, '').replace(/_/g, ' ') + ' ') >= 0) || '';
}

function loadApiEvents() {
  const props = PropertiesService.getScriptProperties();
  const url = props.getProperty('EVENTS_URL');
  if (!url) {
    return [];
  }

  const cache = CacheService.getScriptCache();
  let text = cache.get('apiEvents');
  if (!text) {
    const key = props.getProperty('EVENTS_API_KEY');
    const response = UrlFetchApp.fetch(url, {
      headers: key ? { Authorization: key } : {},
      muteHttpExceptions: true
    });
    if (response.getResponseCode() !== 200) {
      return [];
    }
    text = response.getContentText();
    if (text.length < 100000) {
      cache.put('apiEvents', text, EVENTS_CACHE_SECONDS);
    }
  }

  const body = JSON.parse(text);
  const list = Array.isArray(body) ? body : body.postedEvents || body.events || [];
  return list.filter(e => e.title && e.startTime).map(e => {
    const title = cleanTitle(e.title);
    return {
      name: title,
      kind: 'event',
      metric: metricFromTitle(title),
      colour: apiColour(e.color),
      startsAt: new Date(Number(e.startTime) * 1000).toISOString(),
      endsAt: e.endTime ? new Date(Number(e.endTime) * 1000).toISOString() : null,
      hasTime: true,
      description: e.description || '',
      host: e.leaderName || ''
    };
  });
}

function cleanTitle(title) {
  const text = String(title).replace(/<a?:\w+:\d+>|:\w+:/g, ' ').replace(/\s+/g, ' ').trim();
  return text || String(title);
}

function apiColour(color) {
  if (!color) {
    return '';
  }
  const text = String(color).trim();
  if (/^#?[0-9a-f]{6}$/i.test(text)) {
    return text.charAt(0) === '#' ? text : '#' + text;
  }
  const rgb = text.split(',').map(Number);
  if (rgb.length === 3 && rgb.every(n => n >= 0 && n <= 255)) {
    return '#' + rgb.map(n => ('0' + n.toString(16)).slice(-2)).join('');
  }
  return '';
}

// Ended competitions stay in the feed this long, for the week-end summary.
const ENDED_DAYS = 7;

function loadCompetitions(groupId) {
  const result = { current: [], upcoming: [], ended: [] };
  if (!groupId) {
    return result;
  }

  const now = Date.now();
  const list = womData('/groups/' + groupId + '/competitions', body => body.map(c => ({
    id: c.id, title: c.title, metric: c.metric, startsAt: c.startsAt, endsAt: c.endsAt
  })));
  (list || []).forEach(c => {
    const start = Date.parse(c.startsAt);
    const end = Date.parse(c.endsAt);
    const ended = end < now;
    if (ended && now - end > ENDED_DAYS * 86400000) {
      return;
    }

    const competition = {
      type: competitionType(c),
      name: prettyMetric(c.metric),
      metric: c.metric,
      womId: c.id,
      startsAt: c.startsAt,
      endsAt: c.endsAt,
      standings: [],
      standingsAt: null
    };

    if (start <= now) {
      competition.standings = womData('/competitions/' + c.id, body => (body.participations || [])
        .filter(p => p.progress.gained > 0)
        .map(p => ({ name: p.player.displayName, gained: p.progress.gained }))) || [];
      competition.standingsAt = new Date().toISOString();
      (ended ? result.ended : result.current).push(competition);
    } else {
      result.upcoming.push(competition);
    }
  });
  return result;
}

function loadWeekly(groupId) {
  if (!groupId) {
    return [];
  }
  const end = new Date();
  const start = new Date(end.getTime() - 7 * 86400000);
  return ['ehp', 'ehb'].map(metric => ({
    type: metric,
    name: metric.toUpperCase(),
    metric: metric,
    womId: 0,
    startsAt: start.toISOString(),
    endsAt: end.toISOString(),
    standings: weeklyGains(groupId, metric),
    standingsAt: end.toISOString()
  }));
}

function weeklyGains(groupId, metric) {
  return womData('/groups/' + groupId + '/gained?metric=' + metric + '&period=week&limit=50', body => body.map(g => ({
    name: g.player.displayName,
    gained: Math.round(g.data.gained * 100) / 100
  }))) || [];
}

function competitionType(c) {
  const title = String(c.title).toUpperCase();
  if (title.indexOf('SOTW') >= 0) {
    return 'skill';
  }
  if (title.indexOf('BOTW') >= 0) {
    return 'boss';
  }
  return SKILLS.indexOf(c.metric) >= 0 ? 'skill' : 'boss';
}

function womData(path, transform) {
  const cache = CacheService.getScriptCache();
  const key = 'wom' + path;
  const cached = cache.get(key);
  if (cached) {
    return JSON.parse(cached);
  }

  let text;
  try {
    const headers = { 'User-Agent': 'Kermaperseet-Clan-Sheet' };
    const apiKey = PropertiesService.getScriptProperties().getProperty('WOM_API_KEY');
    if (apiKey) {
      headers['x-api-key'] = apiKey;
    }
    const response = UrlFetchApp.fetch(WOM_API + path, { headers: headers, muteHttpExceptions: true });
    if (response.getResponseCode() !== 200) {
      throw new Error('Wise Old Man answered ' + response.getResponseCode());
    }
    text = JSON.stringify(transform(JSON.parse(response.getContentText())));
  } catch (e) {
    const saved = savedWom(key);
    if (saved) {
      cache.put(key, saved, 120);
    }
    return saved ? JSON.parse(saved) : null;
  }

  if (text.length < 100000) {
    cache.put(key, text, WOM_CACHE_SECONDS);
  }
  saveWom(key, text);
  return JSON.parse(text);
}

function womSheet() {
  const ss = SpreadsheetApp.getActive();
  let sheet = ss.getSheetByName('_wom');
  if (!sheet) {
    sheet = ss.insertSheet('_wom');
    sheet.hideSheet();
  }
  return sheet;
}

function savedWom(key) {
  const sheet = womSheet();
  if (sheet.getLastRow() < 1) {
    return null;
  }
  const row = sheet.getRange(1, 1, sheet.getLastRow(), 2).getValues().find(r => r[0] === key);
  return row ? String(row[1]) : null;
}

function saveWom(key, text) {
  if (text.length > 45000) {
    return;
  }
  const sheet = womSheet();
  const keys = sheet.getLastRow() < 1 ? [] : sheet.getRange(1, 1, sheet.getLastRow(), 1).getValues().map(r => r[0]);
  const at = keys.indexOf(key);
  const row = at >= 0 ? at + 1 : keys.length + 1;
  sheet.getRange(row, 1, 1, 2).setValues([[key, text]]);
}

function loadBingo(ss) {
  const info = keyValues(ss, 'Bingo');
  if (!info.name) {
    return null;
  }

  const tiles = rows(ss, 'BingoTiles').filter(t => t.num !== '').map(t => ({
    num: Number(t.num),
    name: t.name,
    description: t.description,
    itemId: Number(t.itemId) || 0,
    points: Number(t.points) || 0,
    needed: Number(t.needed) || 1,
    unit: t.unit || '',
    parts: []
  }));

  const members = rows(ss, 'BingoMembers');
  const log = rows(ss, 'BingoLog').sort((a, b) => (a.time ? toDate(a.time) : 0) - (b.time ? toDate(b.time) : 0));

  const teams = rows(ss, 'BingoTeams').filter(t => t.name).map(t => {
    const team = { name: t.name, colour: t.colour, rank: 0, points: 0, tilesDone: 0, members: [], progress: [] };
    const memberStats = {};
    members.filter(m => m.team === t.name).forEach(m => {
      memberStats[m.name] = { name: m.name, points: 0, tiles: 0 };
    });

    tiles.forEach(tile => {
      const entries = log.filter(l => l.team === t.name && Number(l.tile) === tile.num);
      if (entries.length === 0) {
        return;
      }

      const progress = { num: tile.num, status: 'progress', amount: 0, completedAt: null, completedBy: null, contributors: [], parts: [] };
      const byPlayer = {};
      entries.forEach(l => {
        const amount = Number(l.amount) || 1;
        progress.amount += amount;
        byPlayer[l.player] = byPlayer[l.player] || { name: l.player, amount: 0, note: '' };
        byPlayer[l.player].amount += amount;
        if (l.note) {
          byPlayer[l.player].note = l.note;
        }
        if (!progress.completedAt && progress.amount >= tile.needed) {
          progress.status = 'done';
          progress.completedAt = l.time ? iso(l.time) : null;
          progress.completedBy = l.player;
        }
      });
      progress.contributors = Object.keys(byPlayer).map(k => byPlayer[k]);

      if (progress.status === 'done') {
        team.points += tile.points;
        team.tilesDone++;
        const who = memberStats[progress.completedBy];
        if (who) {
          who.points += tile.points;
          who.tiles++;
        }
      }
      team.progress.push(progress);
    });

    team.members = Object.keys(memberStats).map(k => memberStats[k]);
    return team;
  });

  teams.slice().sort((a, b) => b.points - a.points).forEach((team, i, sorted) => {
    team.rank = i > 0 && team.points === sorted[i - 1].points ? sorted[i - 1].rank : i + 1;
  });

  return {
    name: info.name,
    startsAt: info.start ? iso(info.start) : null,
    endsAt: info.end ? iso(info.end) : null,
    state: info.state || bingoState(info),
    boardSize: Number(info.boardSize) || 5,
    submit: info.submit || '',
    tiles: tiles,
    teams: teams
  };
}

function bingoState(info) {
  const now = new Date();
  if (info.start && now < toDate(info.start)) {
    return 'upcoming';
  }
  if (info.end && now >= toDate(info.end)) {
    return 'tallying';
  }
  return 'running';
}

function rows(ss, name) {
  const sheet = ss.getSheetByName(name);
  if (!sheet || sheet.getLastRow() < 2) {
    return [];
  }
  const values = sheet.getDataRange().getValues();
  const header = values.shift().map(h => String(h).trim());
  return values
    .filter(r => r.some(cell => cell !== ''))
    .map(r => {
      const row = {};
      header.forEach((h, i) => row[h] = typeof r[i] === 'string' ? r[i].trim() : r[i]);
      return row;
    });
}

function keyValues(ss, name) {
  const result = {};
  rows(ss, name).forEach(r => {
    if (r.key) {
      result[r.key] = r.value;
    }
  });
  return result;
}

function toDate(value) {
  if (value instanceof Date) {
    return value;
  }
  const text = String(value).trim();
  const m = text.match(/^(\d{1,2})\.(\d{1,2})\.(\d{4})(?:\s+(\d{1,2})[:.](\d{2}))?$/);
  if (m) {
    const tz = SpreadsheetApp.getActive().getSpreadsheetTimeZone();
    return Utilities.parseDate(m[3] + '-' + m[2] + '-' + m[1] + ' ' + (m[4] || '0') + ':' + (m[5] || '00'), tz, 'yyyy-M-d H:mm');
  }
  return new Date(text);
}

function iso(value) {
  return toDate(value).toISOString();
}

function hasTime(value, tz) {
  return value !== '' && value != null && Utilities.formatDate(toDate(value), tz, 'HH:mm') !== '00:00';
}

function day(value, tz, addDays) {
  const d = toDate(value);
  const local = Utilities.formatDate(d, tz, 'yyyy-MM-dd');
  const utc = new Date(local + 'T00:00:00Z');
  utc.setUTCDate(utc.getUTCDate() + addDays);
  return utc.toISOString();
}

const METRIC_NAMES = {
  chambers_of_xeric: 'Chambers of Xeric',
  chambers_of_xeric_challenge_mode: 'CoX: Challenge Mode',
  theatre_of_blood: 'Theatre of Blood',
  theatre_of_blood_hard_mode: 'ToB: Hard Mode',
  tombs_of_amascut: 'Tombs of Amascut',
  tombs_of_amascut_expert: 'ToA: Expert Mode'
};

function prettyMetric(metric) {
  if (METRIC_NAMES[metric]) {
    return METRIC_NAMES[metric];
  }
  return String(metric).split('_')
    .map((w, i) => i > 0 && ['of', 'the'].indexOf(w) >= 0 ? w : w.charAt(0).toUpperCase() + w.slice(1))
    .join(' ');
}

function setup() {
  const ss = SpreadsheetApp.getActive();
  const tabs = {
    Settings: [
      ['key', 'value'],
      ['womGroupId', ''],
      ['headerColour', '#fb923c'],
      ['accentColour', '#a855f7'],
      ['valueColour', '#ffffff'],
      ['mutedColour', '#a1a1aa'],
      ['loginMessage', ''],
      ['sotwCommand', ''],
      ['botwCommand', '']
    ],
    Pages: [
      ['id', 'title', 'show', 'rank'],
      ['home', 'Home', true, ''],
      ['competitions', 'Competitions', true, ''],
      ['events', 'Events', true, ''],
      ['weekly', 'Weekly', true, ''],
      ['bingo', 'Bingo', true, '']
    ],
    Blocks: [
      ['page', 'type', 'settings'],
      ['home', 'header', 'title=Kermaperseet; subtitle=Welcome to the clan'],
      ['home', 'week', 'week=this; skill_page=competitions; boss_page=competitions; event_page=events; bingo_page=bingo'],
      ['home', 'my_ranks', 'competitions=weekly_ehp,weekly_ehb; title=Your week'],
      ['home', 'week', 'week=next; limit=5'],
      ['home', 'links', 'title=Links'],
      ['competitions', 'header', 'title=Competitions; subtitle=Skill and Boss of the Week'],
      ['competitions', 'competition', 'type=skill; layout=hero; title=Skill of the Week'],
      ['competitions', 'player', 'competition=current_skill'],
      ['competitions', 'leaderboard', 'competition=current_skill; rows=10; title=SOTW standings; button=View on Wise Old Man'],
      ['competitions', 'competition', 'type=boss; layout=hero; title=Boss of the Week'],
      ['competitions', 'player', 'competition=current_boss'],
      ['competitions', 'leaderboard', 'competition=current_boss; rows=10; title=BOTW standings; button=View on Wise Old Man'],
      ['events', 'header', 'title=Events; subtitle=Clan raids, masses and more'],
      ['events', 'next_event', 'kind=event,bingo; title=Next up'],
      ['events', 'events', 'when=both; kind=event,bingo; offset=1; limit=10; title=Coming up; bingo_page=bingo'],
      ['weekly', 'header', 'title=Weekly gains; subtitle=Last 7 days'],
      ['weekly', 'player', 'competition=weekly_ehp'],
      ['weekly', 'leaderboard', 'competition=weekly_ehp; rows=10; title=EHP leaders'],
      ['weekly', 'player', 'competition=weekly_ehb'],
      ['weekly', 'leaderboard', 'competition=weekly_ehb; rows=10; title=EHB leaders'],
      ['bingo', 'header', 'dates=bingo'],
      ['bingo', 'bingo_team', ''],
      ['bingo', 'bingo_board', ''],
      ['bingo', 'bingo_teams', 'title=Teams'],
      ['bingo', 'bingo_members', 'title=Members']
    ],
    Events: [
      ['name', 'kind', 'metric', 'colour', 'start', 'end', 'host', 'description']
    ],
    Links: [
      ['label', 'url', 'icon'],
      ['Discord', 'https://discord.gg/', 'chat'],
      ['Wise Old Man', 'https://wiseoldman.net/groups/', 'chart']
    ],
    Bingo: [
      ['key', 'value'],
      ['name', ''],
      ['start', ''],
      ['end', ''],
      ['state', ''],
      ['boardSize', 5],
      ['submit', '']
    ],
    BingoTiles: [
      ['num', 'name', 'description', 'itemId', 'points', 'needed', 'unit']
    ],
    BingoTeams: [
      ['name', 'colour']
    ],
    BingoMembers: [
      ['team', 'name']
    ],
    BingoLog: [
      ['time', 'team', 'tile', 'player', 'amount', 'note']
    ]
  };

  Object.keys(tabs).forEach(name => {
    if (ss.getSheetByName(name)) {
      return;
    }
    const data = tabs[name];
    const sheet = ss.insertSheet(name);
    sheet.getRange(1, 1, data.length, data[0].length).setValues(data);
    sheet.getRange(1, 1, 1, data[0].length).setFontWeight('bold');
    sheet.setFrozenRows(1);
  });
}
