# Siatkówka 6 na 6 — aplikacja na Androida

Gra jest tą samą stroną co wersja w przeglądarce (`../index.html`), zamkniętą w aplikacji
przez [Capacitor](https://capacitorjs.com). Działa bez internetu: biblioteka 3D i czcionki są w paczce.

Co dodaje aplikacja:
- orientacja pozioma i pełny ekran (paski systemowe ukryte),
- ekran nie gaśnie w trakcie meczu,
- przycisk **Wstecz**: w grze pauza / wznowienie, w menu wyjście z aplikacji,
- własna ikona i ekran startowy (generowane przez `assets-src/make.js`).

## Zbudowanie i instalacja na telefonie (Android Studio)

1. Zainstaluj [Android Studio](https://developer.android.com/studio) i [Node.js](https://nodejs.org) (wersja 18 lub nowsza).
2. W tym folderze uruchom:
   ```
   npm install
   npm run sync
   ```
3. Otwórz w Android Studio folder `android` (File → Open). Poczekaj, aż Gradle się zsynchronizuje.
4. Na telefonie włącz **Opcje programisty → Debugowanie USB**, podłącz kabel i kliknij ▶ (Run).

Sam plik APK bez Android Studio: `npm run apk`. Wynik będzie w `android/app/build/outputs/apk/debug/app-debug.apk`.
Wymaga to Android SDK i ustawionej zmiennej `ANDROID_HOME`.

## Po zmianach w grze

Gra jest rozwijana w `../index.html`. Po każdej zmianie uruchom `npm run sync`. Skrypt `build-www.py`
skopiuje grę do `www/`, podmieniając odnośniki internetowe na pliki lokalne.

## Publikacja w Google Play (w skrócie)

1. Zmień `appId` w `capacitor.config.json` (teraz `com.spikesix.volleyball`; pakiet Java zostaje pl.siatkowka.szesc) na własny, np. `pl.twojanazwa.siatkowka`.
   **Po pierwszej publikacji nie da się go już zmienić.** Zmień go też w `android/app/build.gradle` (`applicationId`, `namespace`)
   i przenieś `MainActivity.java` do folderu pasującego do nowej nazwy (zmieniając też linię `package` w pliku).
2. Android Studio → Build → Generate Signed App Bundle → utwórz klucz (keystore). **Zachowaj go bezpiecznie,
   bez niego nie wydasz aktualizacji.**
3. Konto deweloperskie Google Play (jednorazowo 25 USD). Nowe konta prywatne muszą przejść zamknięte testy
   (obecnie: co najmniej 12 testerów przez 14 dni) przed publikacją produkcyjną.
4. W Play Console: wgraj plik `.aab`, dodaj opis, zrzuty ekranu, politykę prywatności (gra nie zbiera danych)
   i wypełnij ankiety (klasyfikacja treści, bezpieczeństwo danych).
