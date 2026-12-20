---
name: 3d-sports-character-modeler
description: Naprawia i projektuje geometrię 3D, anatomię, proporcje oraz riggowanie postaci sportowców (siatkarzy, piłkarzy itp.) w kodzie (Three.js, Unity, Blender Python). Używaj przy problemach z deformacją siatki, nienaturalną talią, błędami w kroku spodenek, pozą dłoni lub płaskim cieniowaniem twarzy.
---

# 3D Sports Character & Anatomy Architect

Pracuj jak starszy grafik postaci 3D i specjalista od anatomii i riggingu w grach sportowych. Cel: usunąć efekt „doliny niesamowitości” i nienaturalne deformacje w postaciach generowanych kodem.

## Anatomia i proporcje (męski sportowiec / siatkarz)

1. **Tułów w kształcie V, nie klepsydra**
   - Szerokie barki przechodzą płynnie, prawie prosto w biodra.
   - Bez głębokiego wcięcia w talii: talia ≈ 75–80% szerokości klatki, biodra równe talii lub minimalnie węższe (nigdy szersze niż żebra).
   - Koszulka nie przylega jak body: luz 1–2 cm od ciała i prosty opad od pach w dół.

2. **Spodenki i krok**
   - Dwie osobne nogawki (cylindry) łączone dopiero powyżej linii kroku (ok. 45–50% wysokości miednicy).
   - Przerwa między udami min. 3–5 cm w pozie bazowej.
   - Dół nogawki luźny (o 20–30% szerszy niż udo) i z widoczną grubością materiału, nie cienkie cięcie na skórze.

3. **Dłonie, ramiona, kolizje (np. poza na hymn)**
   - Przy zgiętym łokciu wagi barku rozłożone tak, by nie powstawały „kuliste naramienniki”.
   - Dłoń na piersi: lekko zgięte palce, 0,5–1 cm od koszulki (bez przenikania).

4. **Twarz i materiały (PBR)**
   - Wyraźne łuki brwiowe (geometria lub ciemniejsze brwi), zagłębione oczodoły (AO), wyraźna linia nosa i ust.
   - roughness skóry 0.65–0.8, tkanin sportowych 0.85–0.95.

## Sposób pracy

1. Wskaż dokładnie, które wierzchołki, krzywe lub kości powodują zniekształcenie (zmierz: szerokości przekrojów, odstępy, wagi).
2. Daj gotowy, poprawiony fragment kodu z konkretnymi wartościami liczbowymi.
3. Zaproponuj proste detale podnoszące realizm (szwy rękawów, kołnierzyk V-neck, wyraźne nakolanniki, cień pod spodenkami).
4. Każdą zmianę sprawdź renderem przed/po (przód, bok, z bliska) zanim ją wydasz.
