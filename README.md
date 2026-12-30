# MC.Waystone

Setze eine Redstone-Fackel auf einen Stein, und er wird zum Wegschrein. Ein Rechtsklick darauf öffnet ein Menü mit allen anderen Wegschreinen, ein Klick auf ein Ziel bringt dich hin. Das Plugin braucht dafür weder Mods noch ein Resourcepack.

Es läuft auf Spigot und Paper ab Minecraft 26.3 und braucht Java 25 (wie der Server selbst).

## Installation

1. `Waystone-1.0.0.jar` in den Ordner `plugins` legen.
2. Server starten. Dabei entsteht `plugins/Waystone/config.yml` mit allen Einstellungen und Erklärungen.
3. Nach Änderungen `/waystone reload` eingeben, ein Neustart ist nicht nötig.

Steht in `server.properties` bei `spawn-protection` ein Wert über 0 und gibt es Operatoren, blockiert Minecraft Klicks rund um den Welt-Startpunkt. Wegschreine funktionieren dort dann nur für Operatoren. Abhilfe: den Wert auf 0 setzen.

## Im Spiel

| Aktion | Ergebnis |
| --- | --- |
| Redstone-Fackel auf Stein setzen | Wegschrein ist aktiv |
| Fackel vorher im Amboss benennen | Wegschrein bekommt diesen Namen |
| Rechtsklick auf Fackel oder Stein | Menü mit den Zielen |
| Rechtsklick mit beschriftetem Namensschild | Wegschrein umbenennen |
| Schleichen und Rechtsklick | normal bauen, das Menü bleibt zu |
| Fackel oder Stein abbauen | Wegschrein ist wieder aus |

Mit den Standardeinstellungen wird jede Redstone-Fackel auf Stein zum Wegschrein. Wer viel mit Redstone baut, stellt `creation.require-sneaking` auf `true` oder wählt unter `structures` andere Blöcke.

## Befehle

`/waystone` geht auch als `/ws` oder `/wegschrein`.

| Befehl | Wirkung | Recht |
| --- | --- | --- |
| `/waystone help` | zeigt die Hilfe | |
| `/waystone list [Seite]` | listet alle Ziele auf | |
| `/waystone info` | zeigt, wem der angeschaute Wegschrein gehört | |
| `/waystone rename <Name>` | benennt den angeschauten Wegschrein um | eigener Wegschrein |
| `/waystone remove` | schaltet den angeschauten Wegschrein aus | eigener Wegschrein |
| `/waystone visibility` | wechselt zwischen öffentlich und privat | eigener Wegschrein |
| `/waystone tp <Name>` | reist ohne Startpunkt | `waystone.command.teleport` |
| `/waystone reload` | lädt die Einstellungen neu | `waystone.reload` |

## Rechte

| Recht | Standard | Bedeutung |
| --- | --- | --- |
| `waystone.use` | alle | Wegschreine benutzen |
| `waystone.create` | alle | Wegschreine bauen |
| `waystone.command.teleport` | OP | `/waystone tp` |
| `waystone.name.colors` | OP | Farbcodes in Namen |
| `waystone.admin` | OP | alle Wegschreine sehen und verwalten |
| `waystone.reload` | OP | Einstellungen neu laden |
| `waystone.bypass.limit` | OP | keine Obergrenze beim Bauen |
| `waystone.bypass.cost` | niemand | zahlt nichts |
| `waystone.bypass.cooldown` | niemand | keine Pause zwischen Reisen |
| `waystone.bypass.warmup` | niemand | kein Countdown |
| `waystone.bypass.combat` | niemand | reist auch kurz nach einem Kampf |
| `waystone.limit.NAME` | niemand | Obergrenze aus `creation.limits.groups` |

## Selbst bauen

```
mvn package
```

Die fertige Datei liegt danach unter `target/Waystone-1.0.0.jar`. Kompiliert wird gegen die Spigot-API, damit keine Funktion hineinrutscht, die es nur auf Paper gibt.

## Aufbau

Der Kern kennt Wegschreine, speichert sie und führt Reisen durch. Alles andere ist ein Modul mit eigenem Abschnitt in der `config.yml`.

| Paket | Inhalt |
| --- | --- |
| `api` | Schnittstellen für Module und fremde Plugins, dazu die Ereignisse in `api.event` |
| `core` | Verzeichnis aller Wegschreine, Anlegen, Ändern, Entfernen, Modulverwaltung |
| `module` | die mitgelieferten Module |
| `teleport` | Ablauf einer Reise, in `teleport.rule` je eine Klasse pro Regel |
| `cost` | Preise in Erfahrungsstufen und Gegenständen |
| `structure` | Baupläne und Blocklisten |
| `menu`, `command` | Oberfläche und Befehle |
| `config`, `storage` | Einstellungen lesen, Daten speichern |

### Ein Modul ergänzen

Ein Modul ist eine Klasse mit zwei Methoden. Was es über den `ModuleContext` anmeldet, räumt das Plugin beim Abschalten und bei `/waystone reload` selbst auf. Dieses Beispiel erlaubt Reisen nur bei Tag:

```java
public final class DaylightModule implements WaystoneModule {

    @Override
    public String id() {
        return "daylight";
    }

    @Override
    public void enable(ModuleContext context) {
        if (!context.config().bool("enabled")) {
            return;
        }
        TeleportRule onlyByDay = trip -> trip.player().getWorld().getTime() < 13000
                ? Optional.empty()
                : Optional.of(context.api().messages().text("daylight-only"));
        context.extend(context.api().teleportRules(), 150, onlyByDay);
    }
}
```

Dazu kommen drei Schritte:

1. `new DaylightModule()` in `WaystonePlugin.builtInModules()` eintragen.
2. In der `config.yml` einen Abschnitt `daylight` mit `enabled: true` anlegen.
3. Den Text `daylight-only` unter `messages` ergänzen.

An diesen Stellen kann sich ein Modul einhängen:

| Methode in `WaystoneApi` | Zweck |
| --- | --- |
| `teleportRules()` | Bedingungen für Reisen |
| `accessFilters()` | wer welche Ziele sieht |
| `interactionHandlers()` | Reaktion auf den Rechtsklick |
| `menuButtons()` | Knöpfe in der unteren Menüreihe |
| `subCommands()` | Unterbefehle von `/waystone` |
| `costTypes()` | weitere Zahlungsmittel, zum Beispiel Geld aus einem Wirtschafts-Plugin |

### Aus einem anderen Plugin

`Waystone` in der eigenen `plugin.yml` unter `depend` eintragen, dann:

```java
WaystoneApi api = Bukkit.getServicesManager().load(WaystoneApi.class);
api.registerModule(this, new DaylightModule());
```

Die Einstellungen eines solchen Moduls stehen ebenfalls in der `config.yml` von Waystone. Schaltet der Server das fremde Plugin ab, verschwindet auch das Modul.

Die Ereignisse `WaystoneCreateEvent` und `WaystoneTeleportEvent` lassen sich abbrechen. `WaystoneCreatedEvent`, `WaystoneChangedEvent`, `WaystoneRemovedEvent` und `WaystoneTeleportedEvent` melden, was passiert ist.
