# Watch party relay for Cloudflare

Joins the devices of an Animetail watch party when they can't reach each other directly. It runs on the free plan of
Cloudflare Workers, and passes on bytes that are encrypted between the devices: it can't read names, titles or messages,
and it keeps nothing about who connects. It doesn't carry videos.

The exception is a room that its host makes visible to everybody: its name, the name of the host, what it watches and how
many people are in it can be read by anyone at `/v1/rooms`, until the host hides or closes it.

## Set it up

You need a free [Cloudflare account](https://dash.cloudflare.com/sign-up) and Node 22.19 or newer. Stay on the
**Workers Free** plan: past its daily limit it stops until 00:00 UTC instead of charging.

    npm install
    npx wrangler login      # opens the browser
    npx wrangler deploy     # prints https://watch-party.<your-name>.workers.dev

Open that address followed by `/health`: it has to say `ok`. Then add the address, without `/health`, in Animetail under
More > Watch party > Settings > Watch party servers > Add your own server.

To update it, run `npx wrangler deploy` again. To remove it, `npx wrangler delete`.

## What it spends

The free plan counts connections and received messages (20 count as one request), up to 100,000 a day. Sent messages
and WebSocket pings are free, and a room sleeps between messages. The usage is in the dashboard, under Workers & Pages.

## Only for your app

Anyone who knows the address can use the server. To limit it to builds of the app that carry a key:

    npx wrangler secret put APP_KEYS      # one or more, separated by commas

From then on `/health` answers 401 in a browser, which doesn't have the key. Without `APP_KEYS` it's open to everybody. A key can be taken out of the app by whoever knows how, so when one leaks, add a
new one, release the app with it, and remove the old one once people have updated.

## Development

    npm test                # against a local copy, about a minute
