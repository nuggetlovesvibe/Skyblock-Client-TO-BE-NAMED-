# Vibe Addons handoff: Discord server and license bot

Written December 11, 2026.

## Where things stand

| Piece | State |
|---|---|
| Discord roles, channels and rules | Live |
| `license-bot` (this folder) | **Deployed** Dec 12, 2026 at https://license-bot.vibeaddons.workers.dev (Discord bot "assistant") |
| Existing `api` and `dashboard` Workers, and the mod | Not changed |

**Next step:** work through the [To do](#to-do) list.

## License bot

Lets staff give out a license inside a ticket. Tickets are still opened with Tickets v2.

1. Support, Moderator or anyone with Administrator runs `/approve-license`, picking a person and a type.
2. The bot creates one key through the existing license system and posts a **Claim license** button.
3. Only the approved person can open it, and only they see the key. They can click again if they lose it.
4. `#bot-logs` records who approved and who claimed, never the key. The key's note on the dashboard names both people.

| Type | Key | How it's used |
|---|---|---|
| Addon license | `VIBE-…` | In game: `/vibe key <key>` |
| Name key | `NAME-…` | On https://api.vibeaddons.workers.dev/ |

Both lock to the first Minecraft account that uses them.

### Files

- `worker.js`: the bot. A Cloudflare Worker that Discord calls directly, so no PC has to stay on.
- `setup.mjs`: deploys it and connects Discord. Safe to run again.
- `worker.test.mjs`: tests. Run with `node --test`.
- `wrangler.jsonc`: Cloudflare config.

### How it fits together

`Discord -> license-bot -> dashboard Worker -> api Worker -> database`

- It reaches the dashboard through a private service binding, so it never holds the admin token. Renaming the `dashboard` Worker or changing its `/api/licenses` or `/api/namekeys` routes breaks the bot.
- The key is stored encrypted inside the button, so the bot needs no database and one approval is always one key.
- The server ID and staff role IDs are constants at the top of `worker.js`. Update them if those roles are recreated.
- Keep Cloudflare Access turned on for the dashboard.

### Secrets

Stored in Cloudflare and set by `setup.mjs`. Never commit them.

| Name | Purpose |
|---|---|
| `DISCORD_PUBLIC_KEY` | Checks that requests really come from Discord |
| `CLAIM_SECRET` | Encrypts keys inside buttons. Changing it breaks every button already posted |
| `LOG_WEBHOOK` | Posts to `#bot-logs` |

### Deploy

Needs Node 20.11 or newer, access to the Cloudflare account, and the Discord bot's token in `DISCORD_BOT_TOKEN` or `~/.discord-mcp/config.json`.

```
npx wrangler login
node setup.mjs
```

This deploys the Worker, saves the secrets, creates the `#bot-logs` webhook, adds `/approve-license`, and points the Discord bot's commands at the Worker. Don't use a Discord bot whose slash commands already run somewhere else, because they would stop working.

### Tested and not tested

- **Tested:** the tests pass. They cover forged requests, non-staff, other servers, someone else's button, and license system failures. The Worker also ran in Cloudflare's local runtime with a stand-in dashboard.
- **`setup.mjs`:** ran cleanly on Dec 12, 2026. The live Worker rejects unsigned requests with 401.
- **Live test:** `/approve-license` worked in Discord on Dec 12, 2026.

### Limits

- A key exists as soon as staff approve, even if it's never claimed. Revoke mistakes on the dashboard.
- Keys made by the bot don't expire, and aren't tied to a single addon because the license system has no such field.

## Discord server

**Roles added:** Moderator (delete messages, manage threads, time out, kick, view audit log), Support, Addon Dev, Addon Updates. Nobody had been given them when this was written.

**Channels** (new ones in bold)

| Category | Channels |
|---|---|
| Important | **rules**, **announcements**, how-to-claim, claim-key |
| Community (was Text Channels) | general, catpics🐱, **bot-commands** |
| Addons (was news) | addons, **changelog**, suggestions, **bug-reports** |
| Voice (was Voice Channels) | General |
| **Staff** (private) | **staff-chat**, **bot-logs** |

- Only staff can post in rules, announcements and changelog.
- The 10 rules are in the `rules` channel topic.
- Regular members can no longer ping `@everyone`. "Set Voice Channel Status" was switched off for them at the same time, because the tool used couldn't keep it.
- Nothing was deleted.

## To do

- [x] Deploy the license bot (done Dec 12, 2026 from the Wtfud PC; secrets set, `#bot-logs` webhook created, interactions endpoint set).
- [x] Try `/approve-license` in a test ticket (worked Dec 12, 2026).
- [ ] Revoke the test key (note `discord:<Six's id>`) on the dashboard if it was only a test.
- [ ] Give staff the Moderator or Support role.
- [ ] Drag Moderator above `testers` in Server Settings > Roles. Until then, moderators can't time out or kick testers.
- [x] Post the rules as a message in `#rules` (embed from Vibe Addons Bot; old plain-text copy still there).
- [x] Update `#how-to-claim` with the ticket steps and `/vibe key <key>` (old note by f1zz3y_ still there).
- [ ] Edit the Tickets v2 panel in `#claim-key`: still the default "Order Support"/"Contact Sales" template with no proof-of-purchase step. Also add Support/Moderator to its Support Team and set a transcript channel. Needs the tickets.bot dashboard login.
- [ ] Optional: turn "Set Voice Channel Status" back on for @everyone.
