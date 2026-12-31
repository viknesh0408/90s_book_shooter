# Book Shooter '90s — Online Multiplayer Relay Server

Zero-dependency Node.js server that powers live 2-player online rooms with 6-character room codes.

## Quick Start (Same Wi-Fi / Hotspot)

1. Run on your PC:
   ```bash
   node server/server.js
   ```
2. Find your PC's local IP address (`ipconfig` on Windows), e.g. `192.168.1.10`.
3. In the Android app, tap **Online**, enter server URL `http://192.168.1.10:3000`.
4. Player 1 taps **Create Room** → shares the 6-letter code.
5. Player 2 taps **Join Room** → enters the code and plays live!

## Free Internet Hosting (Play From Anywhere)

Deploy the `server/` folder to Render, Railway, or Fly.io:
- **Start Command**: `node server.js`
- **Health Check Path**: `/health`
- Paste the generated `https://...` URL into the app's **Server URL** field once (it is saved automatically).
