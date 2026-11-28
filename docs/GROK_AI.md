# AI Coach Providers

FodmapBulk Coach has three optional cloud backends. The local offline coach remains the fallback for every provider.

| Provider | Cost | Endpoint | Key |
| --- | --- | --- | --- |
| **Ollama** (default) | Free, local/LAN | `http://<host>:11434/v1/` | None |
| xAI Grok | Paid | `https://api.x.ai/v1/` | Required |
| Custom OpenAI-compatible | Depends on you | Any `/v1/` base URL | Optional |

## Recommended: free Ollama + gpt-oss

Ollama runs the model on your own machine. No API fee, no account, no key. Model inference still uses your CPU/GPU and electricity.

### 1. Install and pull a model

On the computer that will run the model:

```bash
curl -fsSL https://ollama.com/install.sh | sh
ollama pull gpt-oss:20b
```

`gpt-oss:20b` is ~13 GB and fits typical 16 GB machines. Larger `gpt-oss:120b` needs much more RAM/VRAM. Low on disk? Stay offline until space frees up, or pull a smaller free model and change only the model field, e.g. `ollama pull llama3.2:3b` or `ollama pull qwen2.5:3b` (~2 GB each). Smaller models are weaker at JSON/actions; the app's safety guard and local fallback still apply.

### 2. Allow LAN access (phone case)

By default Ollama binds to localhost. A phone needs a LAN-bound server, a reachable IPv4 address, and firewall rule:

```bash
OLLAMA_HOST=0.0.0.0:11434 ollama serve
```

Find that computer's LAN IP (example `192.168.1.20`) and allow TCP `11434`. Full cross-platform setup, emulator URL, verification, firewall rules, and troubleshooting: `docs/LOCAL_AI_LAN.md`.

### 3. Test from the computer

```bash
curl -sS http://localhost:11434/v1/chat/completions \
  -H "Content-Type: application/json" \
  -d '{
    "model": "gpt-oss:20b",
    "messages": [
      {"role": "system", "content": "Reply ONLY as JSON: {\"reply\":\"...\",\"actions\":[]}."},
      {"role": "user", "content": "Plan a low-FODMAP lunch from rice, chicken, zucchini."}
    ],
    "temperature": 0.2,
    "max_tokens": 700,
    "response_format": {"type": "json_object"}
  }'
```

Expected shape:

```json
{
  "choices": [{
    "message": {
      "content": "{\"reply\":\"Use 150g cooked rice, 120g chicken, and 75g zucchini...\",\"actions\":[]}"
    }
  }]
}
```

### 4. Configure the app

Open **Coach → provider chip/key icon**. Select **Ollama** and set:

- Base URL — emulator: `http://10.0.2.2:11434/v1/`; phone: `http://192.168.1.20:11434/v1/`; Ollama on device: `http://127.0.0.1:11434/v1/`
- Model — `gpt-oss:20b` (or another pulled model)
- Key — leave blank
- Use cloud coach when reachable — on (default off, so no timeout when Ollama is not running)

Status chip shows `Ollama · gpt-oss:20b` once enabled.

Build-time defaults also work via gitignored `local.properties`:

```properties
sdk.dir=/path/to/Android/Sdk
ai.provider=ollama
ai.model=gpt-oss:20b
ai.base.url=http://localhost:11434/v1/
ai.api.key=
ai.enabled=false
```

See `local.properties.example`. Legacy `grok.*` keys still load as fallbacks.

### 5. Verify in the app

1. Ask: “Using only my pantry, plan a low-FODMAP lunch.”
2. Ask: “Add 200 g rice to my shopping list.” Confirm Kitchen → Shopping updates and the reply says the action was applied.
3. Turn off Wi-Fi or stop Ollama. Ask again. Reply still works from the offline coach, with a short notice.

## Optional: xAI Grok (paid)

xAI has no permanent public free tier. Grok Build free tier does **not** create an `api.x.ai` key.

1. Sign up: <https://console.x.ai/login?mode=sign-up>
2. Add credits / check trial credits.
3. Create key: <https://console.x.ai/team/default/api-keys>
4. In Coach settings select **Grok**, set base URL `https://api.x.ai/v1/`, model `grok-4.7`, and paste the key.

curl test:

```bash
export XAI_API_KEY="your_api_key_here"

curl -sS https://api.x.ai/v1/responses \
  -H "Authorization: Bearer $XAI_API_KEY" \
  -H "Content-Type: application/json" \
  -d '{
    "model":"grok-4.7",
    "instructions":"You are a low-FODMAP meal planner. Reply ONLY as JSON: {\"reply\":\"...\",\"actions\":[]}.",
    "input":"Plan a low-FODMAP lunch from rice, chicken, zucchini.",
    "temperature":0.2,
    "max_output_tokens":700,
    "store":false,
    "text":{"format":{"type":"json_object"}}
  }'
```

## Custom OpenAI-compatible proxy

Select **AI**, set your `/v1/` base URL and model. Ollama cloud, a self-hosted gateway, or another local model server works if it supports `POST /v1/chat/completions`. Key is optional and stored app-private only. Avoid random “free key” sites — they log prompts and revoke keys.

## Guardrails and privacy

- `AiSafetyGuard` rejects prompt injection and off-topic requests before any network call.
- System prompt restricts replies to low-FODMAP nutrition, thresholds, pantry inventory, kitchen shopping, and local profile targets.
- Pantry questions use pantry items only; no ghost ingredients.
- The app — not the model — validates and writes actions to Room.
- Medical diagnosis, medication dosage, and emergency advice are filtered out.
- Offline coach is the fallback on missing config, unreachable server, bad reply, or failed safety check.
- Only a compact, sanitized context is sent: targets, today's totals, pantry items, up to 40 green database foods, and the user message. With Ollama it stays on your LAN/machine.
- The app permits HTTP cleartext so local/LAN Ollama works. Only point it at a trusted server.
