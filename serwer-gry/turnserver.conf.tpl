# coturn – przekaźnik TURN dla Spike Six (szablon; install.sh wstawia dane z .env)
listening-port=3478
fingerprint
use-auth-secret
static-auth-secret=__TURN_SECRET__
realm=__TURN_HOST__
server-name=__TURN_HOST__
external-ip=__PUBLIC_IP__
min-port=49160
max-port=49400
# gra wysyła mało danych (~30 krótkich wiadomości na sekundę): limit chroni łącze przed nadużyciem
max-bps=200000
bps-capacity=20000000
total-quota=300
user-quota=4
stale-nonce=600
no-multicast-peers
no-cli
no-tlsv1
no-tlsv1_1
# nie przekazuj ruchu do sieci prywatnych (ochrona serwera i jego sieci)
denied-peer-ip=0.0.0.0-0.255.255.255
denied-peer-ip=10.0.0.0-10.255.255.255
denied-peer-ip=100.64.0.0-100.127.255.255
denied-peer-ip=127.0.0.0-127.255.255.255
denied-peer-ip=169.254.0.0-169.254.255.255
denied-peer-ip=172.16.0.0-172.31.255.255
denied-peer-ip=192.168.0.0-192.168.255.255
denied-peer-ip=::1
denied-peer-ip=fc00::-fdff:ffff:ffff:ffff:ffff:ffff:ffff:ffff
denied-peer-ip=fe80::-febf:ffff:ffff:ffff:ffff:ffff:ffff:ffff
log-file=stdout
simple-log
