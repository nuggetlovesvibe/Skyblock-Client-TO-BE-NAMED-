// /approve-license in a ticket creates a key; only the approved member can open it with the button.
const GUILD_ID = "1580823208917999698";
const STAFF_ROLES = ["1581129544792932524", "1581129546705535006"]; // Moderator, Support
const ADMINISTRATOR = 8n;
const KINDS = {
  licenses: { label: "addon license", help: "In Minecraft, type `/vibe key <your key>` to unlock the mod." },
  namekeys: { label: "name key", help: "Use it at https://api.vibeaddons.workers.dev/ to style your name." },
};
const enc = new TextEncoder();

export default {
  async fetch(request, env, ctx) {
    if (request.method !== "POST") return new Response("Not found", { status: 404 });
    const raw = await request.text();
    if (!(await signedByDiscord(request, raw, env))) return new Response("Bad signature", { status: 401 });
    const i = JSON.parse(raw);
    if (i.type === 1) return Response.json({ type: 1 });
    // Without this, an admin of any other server the bot is added to could create keys.
    if (i.guild_id !== GUILD_ID) return privately("This only works in the Vibe Addons server.");
    try {
      if (i.type === 2 && i.data.name === "approve-license") return await approve(i, env, ctx);
      if (i.type === 3 && i.data.custom_id.startsWith("claim:")) return await claim(i, env, ctx);
    } catch (err) {
      console.error(err);
      return privately("Something went wrong. Please try again, or tell a moderator.");
    }
    return privately("Unknown command.");
  },
};

async function approve(i, env, ctx) {
  const staff = i.member;
  if (!staff.roles.some((r) => STAFF_ROLES.includes(r)) && !(BigInt(staff.permissions) & ADMINISTRATOR)) {
    return privately("Only staff can approve licenses.");
  }
  const option = (name) => i.data.options.find((o) => o.name === name).value;
  const userId = option("user");
  const kind = option("type");
  const target = i.data.resolved.users[userId];
  if (target.bot) return privately("Bots can't have a license.");

  const aes = await claimCipher(env); // before creating the key, so a missing secret can't orphan one
  const res = await env.DASHBOARD.fetch("https://dashboard.internal/api/" + kind, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ count: 1, note: `discord:${userId} (${target.username}) by ${staff.user.username}` }),
  });
  if (!res.ok) throw new Error("License API returned " + res.status);
  const key = (await res.json()).keys[0];

  log(env, ctx, `✅ <@${staff.user.id}> approved a ${KINDS[kind].label} for <@${userId}> in <#${i.channel_id}>`);
  return Response.json({
    type: 4,
    data: {
      content: `<@${userId}>, your ${KINDS[kind].label} is ready. Approved by <@${staff.user.id}>.`,
      allowed_mentions: { users: [userId] },
      components: [{ type: 1, components: [{ type: 2, style: 3, label: "Claim license", custom_id: `claim:${userId}:${await seal(aes, userId, key)}` }] }],
    },
  });
}

async function claim(i, env, ctx) {
  const [, userId, sealed] = i.data.custom_id.split(":");
  if (i.member.user.id !== userId) return privately("This license is for someone else.");
  const key = await open(await claimCipher(env), userId, sealed);
  const kind = KINDS[key.startsWith("NAME-") ? "namekeys" : "licenses"];
  log(env, ctx, `🔑 <@${userId}> opened their ${kind.label} in <#${i.channel_id}>`);
  return privately(`Your ${kind.label}: \`${key}\`\n${kind.help}\n**It locks to the first Minecraft account that uses it, so don't share it.**`);
}

// The key travels encrypted inside the button, so one approval is always exactly one key and nothing needs storing.
async function claimCipher(env) {
  if (!env.CLAIM_SECRET) throw new Error("CLAIM_SECRET is not set");
  const hash = await crypto.subtle.digest("SHA-256", enc.encode(env.CLAIM_SECRET));
  return crypto.subtle.importKey("raw", hash, "AES-GCM", false, ["encrypt", "decrypt"]);
}

async function seal(aes, userId, key) {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const box = await crypto.subtle.encrypt({ name: "AES-GCM", iv, additionalData: enc.encode(userId) }, aes, enc.encode(key));
  return btoa(String.fromCharCode(...iv, ...new Uint8Array(box)));
}

async function open(aes, userId, sealed) {
  const bytes = Uint8Array.from(atob(sealed), (c) => c.charCodeAt(0));
  const params = { name: "AES-GCM", iv: bytes.slice(0, 12), additionalData: enc.encode(userId) };
  return new TextDecoder().decode(await crypto.subtle.decrypt(params, aes, bytes.slice(12)));
}

async function signedByDiscord(request, raw, env) {
  const signature = request.headers.get("X-Signature-Ed25519") || "";
  const timestamp = request.headers.get("X-Signature-Timestamp") || "";
  if (!/^[0-9a-f]{128}$/i.test(signature) || !env.DISCORD_PUBLIC_KEY) return false;
  const publicKey = await crypto.subtle.importKey("raw", fromHex(env.DISCORD_PUBLIC_KEY), "Ed25519", false, ["verify"]);
  return crypto.subtle.verify("Ed25519", publicKey, fromHex(signature), enc.encode(timestamp + raw));
}

const fromHex = (hex) => Uint8Array.from(hex.match(/../g), (b) => parseInt(b, 16));

const privately = (content) => Response.json({ type: 4, data: { content, flags: 64 } });

function log(env, ctx, content) {
  if (!env.LOG_WEBHOOK) return;
  ctx.waitUntil(
    fetch(env.LOG_WEBHOOK, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ content, allowed_mentions: { parse: [] } }),
    }).then((r) => { if (!r.ok) console.error("bot-logs webhook returned", r.status); }, console.error),
  );
}
