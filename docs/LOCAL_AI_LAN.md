# Local AI over LAN: laptop → phone

FodmapBulk does **not** run the AI model on the phone. Your laptop runs an Ollama server; the app is a client. This guide binds Ollama to the LAN so a real phone on the same Wi-Fi can reach it.

```text
Android phone ──HTTP /v1/chat/completions──▶ laptop:11434 ──▶ local model
```

The offline coach remains the fallback. If the server is asleep, unreachable, or the app toggle is off, answers are generated on-device with a short notice.

## 1. Pull a model

On the laptop:

```bash
ollama pull gpt-oss:20b
```

`gpt-oss:20b` is ~13 GB. Low on disk? Use a smaller free model instead; only the model field in the app changes:

```bash
ollama pull llama3.2:3b
# or
ollama pull qwen2.5:3b
```

Check installed tags:

```bash
ollama list
```

Use the exact tag in the app, e.g. `llama3.2:3b`, not a shortened name.

## 2. Bind Ollama to the LAN

Ollama defaults to `127.0.0.1:11434`. A phone cannot reach loopback. Bind to all interfaces:

```bash
OLLAMA_HOST=0.0.0.0:11434 ollama serve
```

Keep that terminal open. `Ctrl+C` stops the server.

### Linux/macOS with systemd

If Ollama runs as a service, quit any existing GUI instance first, then add an override:

```bash
sudo systemctl edit ollama
```

Add:

```ini
[Service]
Environment="OLLAMA_HOST=0.0.0.0:11434"
```

Then:

```bash
sudo systemctl daemon-reload
sudo systemctl restart ollama
systemctl status ollama
```

### Windows PowerShell

```powershell
$env:OLLAMA_HOST="0.0.0.0:11434"
ollama serve
```

For the Ollama desktop app, set `OLLAMA_HOST` as a user environment variable, then fully quit and reopen Ollama.

If port `11434` is already in use, another Ollama process is running. Stop it before starting the LAN-bound one.

## 3. Find the laptop LAN IP

Use the IPv4 address on your Wi-Fi network, not `127.0.0.1`, not a VPN address, not `169.254.*`.

```bash
# Linux
ip -4 addr | grep inet

# macOS
ifconfig | grep inet
```

```powershell
# Windows
ipconfig
```

Example: `192.168.1.20`. The app base URL becomes:

```text
http://192.168.1.20:11434/v1/
```

Trailing `/v1/` is required.

## 4. Allow the port through the firewall

Only allow your trusted LAN/phone.

```bash
# Linux + ufw, restrict to your subnet
sudo ufw allow from 192.168.1.0/24 to any port 11434 proto tcp
```

Windows: Windows Defender Firewall → Advanced settings → Inbound Rules → New Rule → Port → TCP `11434` → **Private** networks only.

macOS: System Settings → Network → Firewall → allow incoming connections for `ollama`, or open TCP `11434` only on trusted networks.

Do **not** port-forward `11434` on your router. Do not expose this server to the internet.

## 5. Verify from the phone

Open in the phone browser:

```text
http://192.168.1.20:11434/
```

Expected: `Ollama is running`.

From the laptop, confirm the API also answers:

```bash
curl -sS http://localhost:11434/api/tags
```

If the phone cannot load the root URL, fix network/firewall before configuring the app.

### Emulator instead of a phone

Use the emulator alias; no LAN IP needed:

```text
http://10.0.2.2:11434/v1/
```

`10.0.2.2` maps to the host machine. Still bind Ollama to `0.0.0.0` and allow the port locally.

## 6. Configure the app

**Coach → provider chip/key icon → Ollama**

| Field | Value |
| --- | --- |
| Base URL | `http://192.168.1.20:11434/v1/` (phone) or `http://10.0.2.2:11434/v1/` (emulator) |
| Model | exact pulled tag, e.g. `gpt-oss:20b` or `llama3.2:3b` |
| API key | blank |
| Use cloud coach when reachable | on |

Tap **Save**. Status chip becomes `Ollama · <model>`.

Cloud coach is **off by default** in v1.0. Enable only when the laptop server is ready; this avoids a connection timeout on every prompt when Ollama is absent.

## 7. Verify in the app

Try:

```text
Using only my pantry, plan a low-FODMAP lunch.
Add 200 g rice to my shopping list.
What are my macros today?
```

The reply should say `✓ AI coach reply`, and Kitchen → Shopping should update for the action prompt.

Then stop Ollama (`Ctrl+C`) or turn off Wi-Fi and ask again. The offline coach answers with a short notice. This proves fallback works.

## Troubleshooting

| Symptom | Cause | Fix |
| --- | --- | --- |
| `No connection to Ollama` | Server not running, wrong IP, firewall, different Wi-Fi, VPN, or AP isolation | Check `curl` on laptop, phone root URL, firewall rule, and LAN IP |
| `Ollama endpoint not found` | Base URL missing `/v1/`, or old Ollama build | Use `http://<ip>:11434/v1/`; update Ollama |
| `Ollama rejected the request. Check the model name` | Model not pulled or tag mismatch | `ollama list`; copy exact tag into app |
| First reply very slow | Model loading into RAM/VRAM | Warm it with the curl test before using the app |
| Repeated offline notice | Toggle off, laptop asleep, or Wi-Fi changed | Re-enable toggle; update base URL if IP changed |
| Phone browser works, app does not | Bad model field or `/v1/` omitted | Recheck fields; Save again |

## Privacy and safety

- Inference stays on your laptop/LAN. No account and no API key.
- The app permits HTTP cleartext so local/LAN Ollama works. Use a trusted Wi-Fi only.
- Payload is compact: sanitized message, last 8 turns, profile targets, today's totals, pantry items, and a limited set of green database foods. No full DB dump, weight history, or secrets.
- `AiSafetyGuard` filters prompts before the network call and replies after it. Only the app writes Room actions.
- Prefer firewall rules scoped to the phone IP/subnet over `0.0.0.0/0`.
- Turn the app toggle off when not testing. The offline coach needs no network at all.

## Vision fallback (label and ingredient photos)

The scanner's **AI Vision Fallback** card photographs a nutrition label or an ingredient list and asks a vision model to read it. Text prompts go to the same machine as the coach; only the photo (downscaled JPEG) is sent.

1. Pull a vision-capable model. `gpt-oss:20b` is text-only, so use a vision tag:

   ```bash
   ollama pull qwen2.5vl:7b
   # or
   ollama pull llava:7b
   ```

2. Point the app at it. Environment variables win over `local.properties`:

   ```bash
   export VISION_BASE_URL=http://192.168.1.20:11434/v1/
   export VISION_MODEL=qwen2.5vl:7b
   # export VISION_API_KEY=...   # only for cloud providers
   ```

   Or add to gitignored `local.properties` (see `local.properties.example`):

   ```properties
   vision.base.url=http://192.168.1.20:11434/v1/
   vision.model=qwen2.5vl:7b
   ```

   Rebuild after changing values (`BuildConfig` is generated at build time).

3. In the app: **Database → Smart Camera OCR → AI Vision Fallback**. Tap **Label Photo** or **Ingredients Photo**, pick a picture, confirm or correct the parsed values, then save.

Behaviour:

- Leaving `VISION_BASE_URL`/`VISION_MODEL` unset disables the card's buttons and keeps on-device OCR as the only path.
- AI results are always stored with `isEstimated = true` and source `AI_VISION_LABEL` / `AI_VISION_INGREDIENTS`; they never overwrite Open Food Facts data or a manually verified food.
- The confirmation dialog is mandatory. Nothing saves until you press **Save as Estimated**.
- Ingredient scans merge local FODMAP trigger detection with the model's suggestions, and you choose the final Green/Amber/Red verdict.
- If the request fails, the error is shown inline and the scanner still works offline via OCR.
