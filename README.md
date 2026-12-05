<h1>
  <img src="preview.png" width="72" align="middle" alt="Trait Changer icon">
  Trait Changer
</h1>

A Necesse mod that adds a Trait Changer tab to the settlement menu, so you can swap, add or remove settler traits for coins.<br>
**[Steam Workshop](https://steamcommunity.com/sharedfiles/filedetails/?id=3779549597)** · Java · Gradle

## Overview

A settler's traits are rolled when they arrive, and you normally have to live with them. Trait Changer adds a tab next to the vanilla settlement tabs where you pick a settler, pick one of their traits and replace it with any other trait in the game, add a new one while there is a free slot, or remove one outright. Every change costs coins that grow with the number of traits the settler already has, and the coins are taken from your inventory and your coin pouches.

![The Trait Changer tab with the settler list, the Major and Minor slot counts and a settler's current traits](preview1.png)

*The main view: settlers on the left, and on the right the selected settler's traits with the "+ Add New Trait" button. Major traits are marked with (***).*

![The trait picker with a coin price on every row](preview2.png)

*The picker: every trait the settler can switch to, with its price. Rows you cannot afford are greyed out and priced in red.*

## Features

- **New settlement tab.** A "Trait Changer" tab in the settlement menu, with the settler list on the left and the trait list on the right
- **Swap, add or remove.** Replace any trait with another one, add a new trait, or remove a trait without a replacement
- **Mod Compatibility.** Trait options are retrieved from the game's trait registry rather than a hardcoded list, allowing the picker to include traits introduced by other mods.
- **Respects the trait limits.** Settlers keep the vanilla limit of 5 minor and 2 major traits, shown live as "Major (x/y) Minor (x/y)". Settlers who get an extra personality slot, from the incursion perk or from being recruited through a village quest, get one extra slot that can hold either type
- **Special traits stay locked.** The traits that define a special settler cannot be removed, replaced or picked
- **Prices shown up front.** Each row shows its price in gold, or in red when you cannot afford it
- **Coin pouches count.** Loose coins and coins inside coin pouches are both used
- **Configurable cost.** A single multiplier in `config.txt` scales all prices
- **Built for multiplayer.** Every change is a request that the server validates and charges for

## How it works

The mod is a thin client interface on top of a server that makes every decision. The tab never changes a settler itself: it sends a request, and the server checks it, charges the coins, applies the change and sends the result back.

### Hooking into the settlement menu

Necesse has no public API for adding a tab to the settlement menu, so the mod patches `SettlementContainerForm.init` with a ByteBuddy `@Advice.OnMethodExit`. The advice runs after the vanilla menu is built, creates the `TraitChangerForm`, and registers it with the form's private `menus` list and its `contentSwitcher` through reflection. It then calls the private `updateMenuBar` so the new button shows up in the tab row.

```java
@ModMethodPatch(target = SettlementContainerForm.class, name = "init", arguments = {})
public class AddTraitChangerTabPatch {

    @Advice.OnMethodExit
    public static void addTab(@Advice.This SettlementContainerForm form) {
        doAddTab(form);
    }
}
```

### Server-authoritative changes

Reassigning and removing a trait are each a small request packet, `PacketReassignTrait` and `PacketRemoveTrait`. The server runs the same checks for both before it touches anything:

1. The player has access to the settlement.
2. The settler exists and is a `HumanMob`.
3. The slot index is valid and the trait in that slot is not a restricted one.
4. The new trait exists, and the settler does not already have it.
5. The change does not push the settler over its trait limits.
6. The player carries enough coins.

Only then are the coins removed and the settler's personality list updated. The server pushes the new list to every client that has the settler loaded (`PacketHumanPersonalityUpdate`) and sends a fresh snapshot of the settlement's settlers back to the requesting player (`PacketTraitSyncUpdate`). The client's idea of what is affordable or allowed only decides which rows are enabled, never what actually happens.

```mermaid
sequenceDiagram
    participant Client
    participant Server
    participant Nearby as Clients with the settler loaded
    Client->>Server: Reassign request (settlement, settler, slot, new trait)
    Note right of Server: Check settlement access, trait limits and restricted traits
    Note right of Server: Check coins, take them, update the settler
    Server-->>Nearby: Updated trait list for the settler
    Server-->>Client: Fresh trait snapshot for the settlement
```

### Slot limits

`TraitCaps` holds the limit logic. The base is 5 minor and 2 major traits. A settler counts as boosted when one of two flags is set on its `HumanMob`: `morePersonalitiesFromIncursionPerk` or `recruitOnlyByVillageQuest`. These fields are private, so `BoostedSettler` reads them through reflection and treats a missing field as "not boosted". A boosted settler gets one extra slot that either type can use. A change is allowed when the result stays inside the limits, or when it does not make a settler who is already over the limits any worse. Swapping a trait for another of the same type never changes the counts, so it is always allowed.

### Pricing

The price depends on how many traits the settler currently has, not on which trait is replaced, so swapping and adding cost the same. A major trait costs double, and removing a trait costs half of what a minor trait would cost at that moment.

```
cost = 15625 * 2^(traits the settler has) * (2 for a major trait) * costMultiplier
removal = half of the minor trait cost
```

With the default multiplier of 0.5, a settler with 3 traits is charged 62,500 coins for a minor trait and 125,000 coins for a major one, as in the second screenshot. The price is always calculated on the server. The client calculates it too, but only to draw the price tags.

### Coins

`CoinSource` counts loose coins through the player inventory manager, then adds the coins stored in coin pouches (`CoinPouch.getCurrentCoins`). When paying, loose coins are taken first and the remainder comes out of the pouches.

### Settler list and trait list

The settler rows mirror the vanilla settler list, with portrait, name and profession. They use a custom click row (`SelectRow`) instead of the vanilla settler icon, because the vanilla icon toggles the vanilla settler selection and would close the tab. The trait list requests every trait in the registry from the server (`PacketRequestAllTraitOptions`), using each personality's own name resolution so traits that are built dynamically, such as furniture and wall set preferences, still get a proper display name.

## Installation

Subscribe on the [Steam Workshop page](https://steamcommunity.com/sharedfiles/filedetails/?id=3779549597) and Steam downloads the mod for you. Enable it in Necesse's mod list if it is not already enabled, then load your world. The tab appears in the settlement menu once you open a settlement you have access to.

**Multiplayer.** The mod has to be installed on the server as well as on the players' clients, because the server validates and charges for every change. Players who do not want to use it can simply leave it enabled without opening the tab.

**Configuration.** On first start the mod writes `config.txt` to the `mods/TraitChanger` folder inside the game's app data folder (on Windows, `C:\Users\<Username>\AppData\Roaming\Necesse\mods\TraitChanger`). It has one option:

| Option | Default | Description |
| --- | --- | --- |
| `costMultiplier` | `0.5` | Multiplies every price. Values are clamped to the range 0.0001 to 1000 |

On a dedicated server the server's own `config.txt` decides what is actually charged. A client's local value only changes the price tags drawn in its own menu, so keep the two files the same.

## Building from source

The build compiles against the game's own `Necesse.jar` and `lib` folder, so you need Necesse installed and a JDK. I build with JDK 12, while the code itself is compiled at Java 8 level. The Gradle wrapper is included, so no separate Gradle install is needed.

1. Set `gameDirectory` at the top of `build.gradle` to your Necesse install folder. The build stops with an error if it cannot find `Necesse.jar` there.
2. Point `JAVA_HOME` at your JDK and run the `buildModJar` task from the repository root. In PowerShell:

   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-12.0.2"
   .\gradlew.bat buildModJar
   ```

   The mod jar is written to `build/jar/Trait Changer.jar`.
3. To test the built mod without being subscribed to it on Steam, and to publish or update it, add a launch option to Necesse in Steam that points at the build output:

   ```
   -mod G:\path\to\TraitChanger\build\jar
   ```

   When the game is started with that option, the in-game mod browser lets you upload the mod as a new Workshop item or update the existing one.

## Tech stack

- Java, compiled at source and target level 1.8
- Gradle build (wrapper included) that generates the mod info file and packages the mod jar
- Necesse modding API: settlement container forms, custom form components, network packets, the settler personality registry and the player inventory API
- ByteBuddy method advice for the game hook
- Mod ID `thealmightylootius.traitchanger`