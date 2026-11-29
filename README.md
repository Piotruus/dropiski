# DropPlugin

Konfigurowalny plugin na drop z GUI dla **Paper 1.21.x** (Java 21).

## Komendy
| Komenda | Opis | Uprawnienie |
|---|---|---|
| `/drop [kategoria]` | Otwiera GUI z dropami | `drop.use` |
| `/dropadmin` | Panel admina (GUI edycji) | `drop.admin` |
| `/dropadmin help` | Lista wszystkich komend admina | `drop.admin` |

## Typy kategorii
- `BLOCK` – drop przy kopaniu bloków (triggery = materiały)
- `MOB` – drop przy zabiciu moba (triggery = typy mobów)
- `BOSS` – TOP 1 w obrażeniach dostaje 1 losową nagrodę (szansa = waga)
- `PLAYER` – drop przy zabiciu gracza
- `DISPLAY` – tylko wyświetlanie w GUI

## Edycja w GUI
`/dropadmin` → kliknij kategorię → kliknij przedmiot w swoim ekwipunku, aby go dodać.
LPM/PPM ±1, Shift+LPM/PPM ±10, Q usuwa.

## Budowanie
```
mvn package
```
Plik: `target/DropPlugin.jar`. Przy pushu na GitHub buduje go też GitHub Actions (zakładka Actions → Artifacts).

## Konfiguracja
- `plugins/DropPlugin/config.yml` – wiadomości, domyślna szansa
- `plugins/DropPlugin/categories.yml` – kategorie i przedmioty (zarządzane przez `/dropadmin`)
