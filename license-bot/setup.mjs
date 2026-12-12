// Deploys the Worker and connects the Discord bot to it. Run `npx wrangler login` first. Safe to run again.
import { execSync } from "node:child_process";
import { randomBytes } from "node:crypto";
import { readFileSync } from "node:fs";
import { homedir } from "node:os";
import { join } from "node:path";

const GUILD_ID = "1580823208917999698";
const LOG_CHANNEL = "1581129654759071794"; // bot-logs
const token = process.env.DISCORD_BOT_TOKEN || JSON.parse(readFileSync(join(homedir(), ".discord-mcp", "config.json"), "utf8")).discordToken;

async function discord(method, path, body) {
  const res = await fetch("https://discord.com/api/v10" + path, {
    method,
    headers: { Authorization: "Bot " + token, "Content-Type": "application/json" },
    body: body && JSON.stringify(body),
  });
  if (!res.ok) throw new Error(`Discord ${method} ${path.split("?")[0]}: ${res.status} ${await res.text()}`);
  return res.json();
}
const wrangler = (args, input) =>
  execSync("npx --yes wrangler " + args, { cwd: import.meta.dirname, encoding: "utf8", input, stdio: ["pipe", "pipe", "inherit"] });

const app = await discord("GET", "/applications/@me");
console.log(`Discord bot: ${app.name}`);

const deployed = wrangler("deploy");
const url = deployed.match(/https:\/\/license-bot\.[\w-]+\.workers\.dev/)?.[0];
if (!url) throw new Error("Couldn't find the Worker's address in:\n" + deployed);
console.log(`Worker: ${url}`);
if (app.interactions_endpoint_url && new URL(app.interactions_endpoint_url).origin !== url) {
  throw new Error(`This bot already sends its commands to ${app.interactions_endpoint_url}. Stopped so that doesn't break.`);
}

// Keep existing secrets: a new CLAIM_SECRET would break every unopened Claim button.
const existing = JSON.parse(wrangler("secret list --format json")).map((s) => s.name);
const secrets = { DISCORD_PUBLIC_KEY: app.verify_key };
if (!existing.includes("CLAIM_SECRET")) secrets.CLAIM_SECRET = randomBytes(32).toString("hex");
if (!existing.includes("LOG_WEBHOOK")) {
  const hook = await discord("POST", `/channels/${LOG_CHANNEL}/webhooks`, { name: "License log" });
  secrets.LOG_WEBHOOK = `https://discord.com/api/webhooks/${hook.id}/${hook.token}`;
}
wrangler("secret bulk", JSON.stringify(secrets));
console.log("Secrets saved");

await discord("POST", `/applications/${app.id}/guilds/${GUILD_ID}/commands`, {
  name: "approve-license",
  description: "Staff: give someone in this ticket a license",
  options: [
    { type: 6, name: "user", description: "Who gets the license", required: true },
    { type: 3, name: "type", description: "What they get", required: true, choices: [
      { name: "Addon license (VIBE key)", value: "licenses" },
      { name: "Name key (NAME key)", value: "namekeys" },
    ] },
  ],
});
console.log("Command /approve-license added");

// Discord checks the address right away, and a new Worker can take a moment to go live.
for (let attempt = 1; ; attempt++) {
  try {
    await discord("PATCH", "/applications/@me", { interactions_endpoint_url: url });
    break;
  } catch (err) {
    if (attempt === 6) throw err;
    console.log("Waiting for the Worker to go live...");
    await new Promise((r) => setTimeout(r, 10_000));
  }
}
console.log("Done. Try /approve-license in a test ticket.");
