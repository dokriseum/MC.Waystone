# MC.Waystone

Setze eine Redstone-Fackel auf einen Stein und häng ein Schild mit dem Namen daran, schon hast du einen Wegschrein. Ein Rechtsklick auf die Fackel öffnet ein Kistenmenü mit allen anderen Wegschreinen, nach Welten geordnet. Ein Klick auf ein Ziel bringt dich hin. Das Plugin braucht dafür weder Mods noch ein Resourcepack.

Es läuft auf Spigot und Paper ab Minecraft 26.3 und braucht Java 25 (wie der Server selbst).

## Installation

1. `Waystone-1.1.0.jar` in den Ordner `plugins` legen.
2. Server starten. Dabei entsteht `plugins/Waystone/config.yml` mit allen Einstellungen und Erklärungen.
3. Nach Änderungen `/waystone reload` eingeben, ein Neustart ist nicht nötig.

### Von Version 1.0 auf 1.1

- Wegschreine brauchen jetzt ein Schild. Vorhandene bleiben gespeichert, sind aber aus, bis eines daran hängt. Mit `sign.required: false` laufen sie ohne Schild weiter.
- Umbenennen per Namensschild oder Befehl braucht jetzt `waystone.rename`, das ohne Rechte-Plugin nur Operatoren haben.
- Deine `config.yml` bleibt unverändert. Die neuen Einträge stehen in `config-vorlage.yml` daneben.

Steht in `server.properties` bei `spawn-protection` ein Wert über 0 und gibt es Operatoren, blockiert Minecraft Klicks rund um den Welt-Startpunkt. Wegschreine funktionieren dort dann nur für Operatoren. Abhilfe: den Wert auf 0 setzen.

## Im Spiel

| Aktion | Ergebnis |
| --- | --- |
| Redstone-Fackel auf Stein setzen | Wegschrein ist gebaut, aber noch aus |
| Schild an den Stein hängen oder direkt daneben stellen und beschriften | Wegschrein ist aktiv |
| Rechtsklick auf Fackel oder Stein | Kistenmenü mit den Zielen |
| Rechtsklick auf das Schild | Einstellungen: Name, global oder lokal, öffentlich oder privat (Recht `waystone.sign.edit`) |
| Rechtsklick mit beschriftetem Namensschild | Wegschrein umbenennen (Recht `waystone.rename`) |
| Schleichen und Rechtsklick | normal bauen, das Menü bleibt zu |
| Schild abbauen | Wegschrein ist aus, bis ein neues Schild hängt |
| Fackel oder Stein abbauen | Wegschrein ist weg |

Auf dem Schild steht in Zeile 1 der Name und in Zeile 2 `global` oder `lokal`. Globale Wegschreine tauchen in allen Welten auf, lokale nur in ihrer eigenen. Das gilt auch für Operatoren. Das Schild darf schon hängen, bevor die Fackel kommt.

Auf Spigot öffnet sich beim Setzen des letzten Schildes aus einem Stapel kein Eingabefenster. Das liegt an Spigot und passiert auch ohne dieses Plugin. Ein Rechtsklick auf das leere Schild öffnet es.

Mit den Standardeinstellungen wird jede Redstone-Fackel auf Stein zum Wegschrein. Wer viel mit Redstone baut, stellt `creation.require-sneaking` auf `true` oder wählt unter `structures` andere Blöcke.

## Befehle

`/waystone` geht auch als `/ws` oder `/wegschrein`.

| Befehl | Wirkung | Recht |
| --- | --- | --- |
| `/waystone help` | zeigt die Hilfe | |
| `/waystone list [Seite]` | listet alle Ziele auf | `waystone.command.list` |
| `/waystone info` | zeigt, wem der angeschaute Wegschrein gehört | `waystone.command.info` |
| `/waystone rename <Name>` | benennt den angeschauten Wegschrein um | `waystone.rename` |
| `/waystone remove` | schaltet den angeschauten Wegschrein aus | `waystone.break` |
| `/waystone visibility` | wechselt zwischen öffentlich und privat | `waystone.visibility` |
| `/waystone tp <Name>` | reist ohne Startpunkt | `waystone.command.teleport` |
| `/waystone reload` | lädt die Einstellungen neu | `waystone.reload` |

## Rechte

Die Spalte „Standard“ gilt, solange kein Rechte-Plugin wie LuckPerms etwas anderes sagt.

| Recht | Standard | Bedeutung |
| --- | --- | --- |
| `waystone.use` | alle | Menü öffnen und reisen |
| `waystone.use.crossworld` | alle | in andere Welten reisen |
| `waystone.create` | alle | Wegschreine bauen und zum ersten Mal beschriften |
| `waystone.break` | alle | eigene Wegschreine abbauen |
| `waystone.visibility` | alle | eigene auf öffentlich oder privat stellen |
| `waystone.scope.global`, `waystone.scope.local` | alle | die jeweilige Reichweite wählen |
| `waystone.sign.edit` | OP | das eigene Schild anklicken und Name und Reichweite ändern |
| `waystone.rename` | OP | eigene mit Namensschild oder Befehl umbenennen |
| `waystone.name.colors` | OP | Farbcodes in Namen |
| `waystone.command.list`, `waystone.command.info` | alle | der jeweilige Befehl |
| `waystone.command.teleport` | OP | `/waystone tp` |
| `waystone.reload` | OP | Einstellungen neu laden |
| `waystone.bypass.limit` | OP | keine Obergrenze beim Bauen |
| `waystone.bypass.cost` | niemand | zahlt nichts |
| `waystone.bypass.cooldown` | niemand | keine Pause zwischen Reisen |
| `waystone.bypass.warmup` | niemand | kein Countdown |
| `waystone.bypass.combat` | niemand | reist auch kurz nach einem Kampf |
| `waystone.bypass.scope` | niemand | sieht lokale Wegschreine auch aus anderen Welten |
| `waystone.limit.NAME` | niemand | Obergrenze aus `creation.limits.groups` |

`waystone.break`, `waystone.visibility`, `waystone.sign.edit` und `waystone.rename` gelten für eigene Wegschreine. Für fremde braucht man zusätzlich dasselbe Recht mit der Endung `.others`, zum Beispiel `waystone.sign.edit.others`. Diese vier haben nur Operatoren.

Zwei Sammelrechte sparen Tipparbeit: `waystone.player` enthält alles, was in der Tabelle bei „alle“ steht, `waystone.admin` (Standard OP) alles außer den `bypass`-Rechten.

## Fertige JAR von GitHub

GitHub Actions testet und baut das Plugin bei jedem Pull Request und jeder Änderung auf `main`. Die JAR liegt im Reiter „Actions“: den neuesten Durchlauf von „JAR bauen“ öffnen und unten bei „Artifacts“ herunterladen. Dafür muss man bei GitHub angemeldet sein. Schlägt ein Test fehl, gibt es keine JAR.

## Selbst bauen

```
mvn package
```

Die fertige Datei liegt danach unter `target/Waystone-1.1.0.jar`. Kompiliert wird gegen die Spigot-API, damit keine Funktion hineinrutscht, die es nur auf Paper gibt.

## Aufbau

Der Kern kennt Wegschreine, speichert sie und führt Reisen durch. Alles andere ist ein Modul mit eigenem Abschnitt in der `config.yml`.

| Paket | Inhalt |
| --- | --- |
| `api` | Schnittstellen für Module und fremde Plugins, dazu die Ereignisse in `api.event` |
| `core` | Verzeichnis aller Wegschreine, Anlegen, Ändern, Entfernen, Modulverwaltung |
| `module` | die mitgelieferten Module |
| `teleport` | Ablauf einer Reise, in `teleport.rule` je eine Klasse pro Regel |
| `sign` | Schild lesen, beschriften und dem richtigen Stein zuordnen |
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
| `readiness()` | ab wann ein Wegschrein fertig ist |
| `interactionHandlers()` | Reaktion auf den Rechtsklick |
| `menuButtons()` | Knöpfe in der unteren Menüreihe |
| `settingButtons()` | Knöpfe in den Einstellungen am Schild |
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
