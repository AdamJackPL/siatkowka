#!/bin/bash
# Spike Six – instalacja serwera gry na czystym VPS (Ubuntu 24.04 / Debian 12), uruchom jako root:
#   git clone https://github.com/AdamJackPL/siatkowka.git && cd siatkowka/serwer-gry && bash install.sh
# Opcjonalnie własna domena (rekord A wskazujący na serwer):  DOMAIN=gra.twojadomena.pl bash install.sh
set -e
cd "$(dirname "$0")"
if ! command -v docker >/dev/null || ! docker compose version >/dev/null 2>&1; then
  apt-get update -q && (apt-get install -y -q docker.io docker-compose-v2 || apt-get install -y -q docker.io docker-compose-plugin)
  systemctl enable --now docker
fi
if [ ! -f .env ]; then
  IP=$(curl -4 -fsS https://api.ipify.org || hostname -I | awk '{print $1}')
  D=${DOMAIN:-$(echo "$IP" | tr . -).sslip.io}
  printf 'DOMAIN=%s\nPUBLIC_IP=%s\nTURN_SECRET=%s\nPEER_KEY=spikesix\n' "$D" "$IP" "$(openssl rand -hex 24)" > .env
  chmod 600 .env
fi
set -a; . ./.env; set +a
sed -e "s|__TURN_SECRET__|$TURN_SECRET|" -e "s|__TURN_HOST__|$DOMAIN|" -e "s|__PUBLIC_IP__|$PUBLIC_IP|" turnserver.conf.tpl > turnserver.conf
chmod 644 turnserver.conf
if command -v ufw >/dev/null; then
  ufw allow 22/tcp; ufw allow 80/tcp; ufw allow 443/tcp; ufw allow 3478; ufw allow 49160:49400/udp; ufw --force enable
fi
docker compose up -d --build
echo
echo "Gotowe. Sprawdź za minutę: https://$DOMAIN/zdrowie  (powinno pokazać: ok)"
echo "Wklej do serwer/siec.json w repozytorium gry:"
echo "{\"posrednik\": {\"host\": \"$DOMAIN\", \"port\": 443, \"path\": \"/peer/s6\", \"secure\": true, \"key\": \"${PEER_KEY:-spikesix}\"}, \"ice\": \"https://$DOMAIN/ice\", \"api\": \"https://$DOMAIN/api\"}"
