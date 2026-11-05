# LIFEQUEST

LIFEQUEST — single-page RPG for real life. Turn everyday actions into quests, experience, levels and skill progression.

## Run locally
No build step or dependencies required. Open `index.html` in a modern browser, or serve the repository root:

```bash
python -m http.server 8000
```

Then open http://localhost:8000.

## Features
- Responsive dark sci-fi interface for desktop and mobile
- XP, player levels and rank progression
- Create custom quests with category and difficulty
- Complete quests to earn XP and develop skills
- Daily rituals with progress tracking
- Achievement collection
- Personal journal
- Local browser save via localStorage
- JSON export and import for backups / moving data between browsers

## Data & privacy
This first version stores progress locally in the browser using localStorage. It has no account system, remote database, sync between devices, or server-side backup. Export your save regularly if the data matters to you.

## Project
- `index.html` — complete self-contained application
- Version: 1.0.0
