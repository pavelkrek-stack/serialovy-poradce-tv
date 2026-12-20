# Seriálový poradce pro Android TV

Malá aplikace pro Android TV, která otevře Seriálového poradce (artifact v claude.ai)
přímo v sobě – vlastní dlaždice na ploše, celá obrazovka, ovládání ovladačem.

- **Šipky / OK** – pohyb a výběr (stránka běží v TV režimu)
- **Zpět** – zavře detail seriálu; **2× Zpět rychle** – návrat / odchod z aplikace
- Přihlášení do claude.ai se provede jednou v aplikaci a zůstane uložené.

## Sestavení
GitHub Actions při každém pushi do `main` sestaví podepsané APK a dá ho do vydání `latest`:
`https://github.com/<uživatel>/<repo>/releases/latest/download/serialovy-poradce.apk`

Adresa stránky je v `MainActivity.START_URL`.

## Trailery
Odkazy na YouTube (i zabalené v přesměrování) aplikace otevírá v aplikaci YouTube pro TV
(`com.google.android.youtube.tv`) – vyhledávání traileru přes ACTION_SEARCH, ostatní přes ACTION_VIEW.
Když YouTube aplikace chybí, otevře se odkaz uvnitř aplikace.
