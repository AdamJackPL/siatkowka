# Spike Six – serwer gry online

Mały serwer, który robi trzy rzeczy:

1. **Pośrednik połączeń (PeerJS).** Pomaga dwóm telefonom znaleźć się po kodzie meczu. Sam mecz przez niego nie przechodzi.
2. **Przekaźnik TURN (coturn).** Gdy sieć nie pozwala telefonom połączyć się bezpośrednio, mecz idzie przez serwer. Dotyczy to części sieci komórkowych i firmowego Wi-Fi.

3. **Profile i znajomi.** Gracz może założyć profil bez maila i hasła: pseudonim, kraj i statystyki z gry. Na serwerze leży tylko skrót tajnego kodu konta. Znajomych dodaje się po kodzie `SPK-…`, a druga osoba musi zaprosiny przyjąć. Polecenia gry zaliczają się automatycznie. Profile nieużywane przez 2 lata serwer kasuje sam.

Gra bierze adresy z pliku `serwer/siec.json` na stronie gry. Serwer można więc zmienić bez aktualizacji aplikacji. Jeśli pliku nie ma albo serwer nie odpowiada, gra sama przechodzi na publiczny pośrednik PeerJS.

Mecze nie są nigdzie zapisywane. Jedyne dane o graczach to dobrowolne profile w bazie SQLite (wolumen `dane`). Hasła TURN są tymczasowe, ważne 6 godzin, i generowane matematycznie z sekretu.

## Czego potrzeba

- VPS z Ubuntu 24.04 albo Debianem 12. Najmniejszy wystarczy: 1–2 vCPU, 2 GB RAM, ok. 20–25 zł/mies., np. Hetzner, OVH, Contabo.
- **Publiczny adres IPv4** i otwarte porty UDP. Najtańsze „współdzielone” VPS-y z przekierowanymi portami się nie nadają.
- Domena nie jest konieczna. Bez niej skrypt użyje adresu `1-2-3-4.sslip.io` (IP z myślnikami) i sam zdobędzie certyfikat HTTPS.

## Instalacja (ok. 5 minut)

Zaloguj się na serwer jako root (`ssh root@ADRES_IP`) i wpisz:

```bash
git clone https://github.com/AdamJackPL/siatkowka.git
cd siatkowka/serwer-gry
bash install.sh
```

Z własną domeną (najpierw ustaw u rejestratora rekord A na IP serwera):

```bash
DOMAIN=gra.twojadomena.pl bash install.sh
```

Na końcu skrypt pokaże:

- adres do sprawdzenia, `https://…/zdrowie`, który powinien pokazać `ok`;
- gotową treść pliku `serwer/siec.json`. Wrzucasz go do repozytorium gry i od tej chwili gra używa Twojego serwera.

## Porty

| Port | Do czego |
|---|---|
| 80, 443 TCP | HTTPS: pośrednik i wydawanie haseł TURN |
| 3478 UDP i TCP | TURN/STUN |
| 49160–49400 UDP | ruch meczów przez przekaźnik |

## Bezpieczeństwo i koszty

- Sekret TURN leży tylko w pliku `.env` na serwerze. **Nigdy nie wrzucaj `.env` do repozytorium.**
- Przekaźnik ma limity, żeby nikt nie zjadł łącza:
  - 200 kb/s na sesję (mecz potrzebuje kilkanaście kb/s);
  - 300 sesji naraz;
  - zakaz przekazywania ruchu do sieci prywatnych.
- Godzina meczu przez przekaźnik to kilka MB. Zwykły VPS ma w cenie terabajty transferu, więc koszt to sama opłata za serwer.

## Obsługa

```bash
cd siatkowka/serwer-gry
docker compose ps                   # czy działa
docker compose logs -f --tail 50    # podgląd
git pull && docker compose up -d --build   # aktualizacja
# kopia zapasowa bazy profili (np. raz dziennie z crona):
docker compose exec -T peer node -e "require('node:sqlite');new (require('node:sqlite').DatabaseSync)('dane/spikesix.db').exec(\"VACUUM INTO 'dane/kopia.db'\")" && docker compose cp peer:/app/dane/kopia.db ./kopia-$(date +%F).db
```

Wybierz serwer w UE (np. Niemcy, Finlandia, Polska), bo tak opisuje to polityka prywatności gry.

Którędy szedł ostatni mecz, widać w grze w ukrytej diagnostyce: 5 stuknięć w tytuł „Ustawienia”, potem linia `online: TURN · własny` albo `P2P …`.
