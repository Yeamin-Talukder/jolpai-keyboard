# Live visitor count

A small Cloudflare Worker behind the "people on the site now" pill in the website's header.
It keeps one WebSocket open for each visiting browser and replies with the number. It stores
nothing, sets no cookie and gives no ids. The page's side is
[`website/presence.js`](../website/presence.js).

## Turn it on

The pill stays hidden, and the site contacts nothing, until the Worker's address is filled in.

1. Create a free [Cloudflare account](https://dash.cloudflare.com/sign-up).
2. Install [Node.js](https://nodejs.org), then in this folder:

   ```bash
   npx wrangler login
   ```

   ```bash
   npx wrangler deploy
   ```

3. Put the address it prints into `SERVER` at the top of `website/presence.js`, with `wss://`
   in place of `https://`:

   ```js
   const SERVER = 'wss://jolpai-presence.<your-subdomain>.workers.dev';
   ```

4. Publish the website (push to `main`).

If the site moves to another domain, add it to `SITES` in `worker.js` and deploy again.

## What the number means

- Browsers with a Jolpai page in view, including yours. Several tabs count once. A tab left
  in the background stops counting after about a minute.
- If the Worker cannot be reached, the pill is hidden. No number is ever made up.
- The Worker only answers pages from this site, but that is a check on the browser's word. A
  program written to pretend could open extra connections and raise the number.

## Limits (Cloudflare free plan)

100,000 requests a day, resetting at 00:00 UTC. A new connection is about one request and 20
pings are one, so one visitor staying an hour costs about 7. Past the limit the Worker stops
answering and the pill hides until the next day.
