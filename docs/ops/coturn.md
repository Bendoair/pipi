# coturn for pipi ICE

coturn runs **separately** from the Ktor discovery server. Discovery only mints short-lived TURN credentials and lists ICE URLs.

## Env on discovery

```text
export PIPI_TURN_SECRET='SECRET_TO_BE_CHANGED'
export PIPI_ICE_URLS='stun:HOST:3478,turn:HOST:3478?transport=udp'
./gradlew :server:run
```

Or use [direnv](https://direnv.net/): copy [`.envrc.example`](../../.envrc.example) to `.envrc`, set your LAN IP, then `direnv allow`. Entering the repo loads `PIPI_*` for `:server:run`.

Clients call `GET /presence/ice`. Username is `{expiryUnix}:pipi`; credential is Base64(HMAC-SHA1(secret, username)) — coturn `use-auth-secret` / TURN REST style.

## Minimal turnserver.conf

```text
listening-port=3478
fingerprint
lt-cred-mech
use-auth-secret
static-auth-secret=SECRET_TO_BE_CHANGED
realm=pipi
total-quota=100
stale-nonce=600
no-multicast-peers
```

Open UDP/TCP 3478 and the TURN relay port range (often 49152–65535/udp).

ICE prefers direct (host / STUN); TURN is used only when direct pairs fail.
