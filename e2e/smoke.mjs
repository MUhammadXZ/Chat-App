import { chromium } from 'playwright';

const base = 'http://localhost:8080';
const text = 'hello from alice';
const sleep = ms => new Promise(r => setTimeout(r, ms));

const browser = await chromium.launch();
const alice = await browser.newPage();
const bob = await browser.newPage();

for (const page of [alice, bob]) {
  await page.goto(base);
  await page.waitForSelector('#status:has-text("Connected")', { timeout: 20000 });
}

await alice.fill('#name', 'alice');
await alice.fill('#text', text);
await alice.click('#send');

await alice.waitForSelector(`.msg:has-text("${text}")`, { timeout: 10000 });
await bob.waitForSelector(`.msg:has-text("${text}")`, { timeout: 10000 });
console.log('OK: message delivered live to both tabs');

let saved = false;
for (let i = 0; i < 30 && !saved; i++) {
  const list = await (await fetch(`${base}/api/messages?limit=10`)).json();
  saved = list.some(m => m.sender === 'alice' && m.content === text && m.timestamp);
  if (!saved) await sleep(500);
}
if (!saved) throw new Error('message was not persisted to MongoDB via Kafka');
console.log('OK: message persisted (Kafka -> MongoDB) and served by /api/messages');

const late = await browser.newPage();
await late.goto(base);
await late.waitForSelector(`.msg:has-text("${text}")`, { timeout: 10000 });
console.log('OK: history shown to a client that joined later');

await bob.screenshot({ path: 'chat.png' });
await browser.close();
