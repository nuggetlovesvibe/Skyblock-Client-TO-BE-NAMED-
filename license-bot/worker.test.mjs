import test from "node:test";
import assert from "node:assert/strict";
import worker from "./worker.js";

const enc = new TextEncoder();
const hex = (b) => Buffer.from(b).toString("hex");
const pair = await crypto.subtle.generateKey("Ed25519", true, ["sign", "verify"]);
const GUILD = "1580823208917999698", SUPPORT = "1581129546705535006", BUYER = "1000000000000000001";

let created, logs;
const env = {
  DISCORD_PUBLIC_KEY: hex(await crypto.subtle.exportKey("raw", pair.publicKey)),
  CLAIM_SECRET: "test-secret",
  LOG_WEBHOOK: "https://hook.test/",
  DASHBOARD: { fetch: async (url, init) => {
    created.push({ url, body: JSON.parse(init.body) });
    return Response.json({ ok: true, keys: [(url.endsWith("namekeys") ? "NAME" : "VIBE") + "-ABCD-EFGH-JKLM"] });
  } },
};
globalThis.fetch = async (url, init) => { logs.push(JSON.parse(init.body).content); return new Response(null, { status: 204 }); };
test.beforeEach(() => { created = []; logs = []; });

async function send(body, { environment = env, tamper = "" } = {}) {
  const raw = JSON.stringify(body), timestamp = "1700000000";
  const signature = hex(await crypto.subtle.sign("Ed25519", pair.privateKey, enc.encode(timestamp + raw)));
  const request = new Request("https://bot.test/", { method: "POST", body: raw + tamper, headers: { "X-Signature-Ed25519": signature, "X-Signature-Timestamp": timestamp } });
  const res = await worker.fetch(request, environment, { waitUntil() {} });
  return { status: res.status, data: res.ok ? await res.json() : null };
}
const command = ({ roles = [SUPPORT], permissions = "0", guild = GUILD, type = "licenses", bot = false } = {}) => ({
  type: 2, guild_id: guild, channel_id: "55", member: { roles, permissions, user: { id: "999", username: "staffer" } },
  data: { name: "approve-license", options: [{ name: "user", value: BUYER }, { name: "type", value: type }], resolved: { users: { [BUYER]: { username: "buyer", bot } } } },
});
const click = (custom_id, id = BUYER) => ({ type: 3, guild_id: GUILD, channel_id: "55", member: { roles: [], permissions: "0", user: { id } }, data: { custom_id } });
const button = (r) => r.data.data.components[0].components[0].custom_id;

test("answers Discord's ping and rejects anything not signed by Discord", async () => {
  assert.deepEqual((await send({ type: 1 })).data, { type: 1 });
  assert.equal((await send(command(), { tamper: " " })).status, 401);
  const unsigned = await worker.fetch(new Request("https://bot.test/", { method: "POST", body: "{}" }), env, {});
  assert.equal(unsigned.status, 401);
  assert.equal(created.length, 0);
});

test("staff approve, then only that member can open the key, as often as they like", async () => {
  const approved = await send(command());
  assert.equal(created[0].url, "https://dashboard.internal/api/licenses");
  assert.match(created[0].body.note, /buyer.*by staffer/);
  assert.ok(button(approved).length <= 100, "Discord's custom_id limit");
  assert.ok(!JSON.stringify(approved.data).includes("ABCD"), "key must not be visible in the ticket");
  const other = await send(click(button(approved), "777"));
  assert.match(other.data.data.content, /someone else/);
  for (let n = 0; n < 2; n++) {
    const mine = await send(click(button(approved)));
    assert.equal(mine.data.data.flags, 64);
    assert.match(mine.data.data.content, /VIBE-ABCD-EFGH-JKLM/);
  }
  assert.equal(created.length, 1);
  assert.ok(logs.length === 3 && !logs.join().includes("ABCD"), "logs never contain the key");
});

test("a button rewritten for another member does not open", async () => {
  const id = button(await send(command())).replace(BUYER, "777");
  assert.match((await send(click(id, "777"))).data.data.content, /went wrong/);
});

test("name keys come from the name key list", async () => {
  const approved = await send(command({ type: "namekeys" }));
  assert.equal(created[0].url, "https://dashboard.internal/api/namekeys");
  assert.match((await send(click(button(approved)))).data.data.content, /name key: `NAME-/);
});

test("who can approve", async () => {
  await send(command({ roles: [] }));                                      // member
  await send(command({ roles: [], permissions: "8", guild: "1" }));        // admin of another server
  await send(command({ bot: true }));                                      // license for a bot
  assert.equal(created.length, 0);
  await send(command({ roles: [], permissions: "8864258447638527" }));     // chuds (Administrator)
  assert.equal(created.length, 1);
});

test("no key is created without CLAIM_SECRET, and API failures are reported privately", async () => {
  await send(command(), { environment: { ...env, CLAIM_SECRET: undefined } });
  assert.equal(created.length, 0);
  const failed = await send(command(), { environment: { ...env, DASHBOARD: { fetch: async () => new Response("no", { status: 500 }) } } });
  assert.equal(failed.data.data.flags, 64);
});
