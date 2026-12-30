# Intave Access

Intave's Java API for events, player data, checks and cloud history. It runs on Java 8 or later and has no runtime dependencies.

## Add the API

Use `compileOnly` in Gradle or `provided` in Maven so your application shares the host's copy of the API.

### Gradle

```groovy
repositories {
    mavenCentral()
}

dependencies {
    compileOnly 'ac.intave:access:15.2.0'
}
```

### Maven

```xml
<dependency>
    <groupId>ac.intave</groupId>
    <artifactId>access</artifactId>
    <version>15.2.0</version>
    <scope>provided</scope>
</dependency>
```

## Listen to events

Access discovers `@EventHandler` methods when you register a listener. Each handler must be a non-static `void` method with one event parameter. All event types and annotations live in `ac.intave.access.event` and work without Bukkit.

### Log violations

Call `start()` once Intave is available and `stop()` on the same instance when your integration shuts down. If Intave is offline, `IntaveAccessor.access()` returns an empty `Optional` and skips registration.

```java
import ac.intave.access.IntaveAccessor;
import ac.intave.access.event.EventHandler;
import ac.intave.access.event.EventPriority;
import ac.intave.access.event.IntaveViolationEvent;

class ViolationLog {
    void start() {
        IntaveAccessor.access().ifPresent(access -> access.events().register(this));
    }

    void stop() {
        IntaveAccessor.access().ifPresent(access -> access.events().unregister(this));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onViolation(IntaveViolationEvent event) {
        System.out.printf("%s %s +%.3f VL %s%n", event.playerId(), event.checkName(),
            event.addedViolationPoints(), event.message());
    }
}
```

Access handlers run from `LOWEST` to `MONITOR`. Use `MONITOR` to observe the outcome. For violations, `ignoreCancelled = true` skips both `IGNORE` and `INTERRUPT` reactions.

### Cancel actions for a test player

Register a `TestPlayerRules` instance with the test player's UUID. This listener cancels movement setbacks and violation commands for that player. The violation itself still counts.

```java
import ac.intave.access.event.CorrectionType;
import ac.intave.access.event.EventHandler;
import ac.intave.access.event.IntaveCommandExecutionEvent;
import ac.intave.access.event.IntaveCorrectionEvent;
import java.util.UUID;

class TestPlayerRules {
    private final UUID testPlayer;

    TestPlayerRules(UUID testPlayer) {
        this.testPlayer = testPlayer;
    }

    @EventHandler(ignoreCancelled = true)
    public void onCorrection(IntaveCorrectionEvent event) {
        if (testPlayer.equals(event.playerId()) && event.type() == CorrectionType.MOVEMENT_SETBACK) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCommand(IntaveCommandExecutionEvent event) {
        if (testPlayer.equals(event.playerId())) {
            event.setCancelled(true);
        }
    }
}
```

Handlers run on the thread that raised the event, and different players' events can run concurrently. Make changes such as `setCancelled(true)`, `setCommand(...)` or `suggestReaction(...)` before the handler returns.

## Inspect a player

The host registers its implementation with `IntaveAccessor.register(access)` and calls `IntaveAccessor.unregister(access)` on shutdown. If Intave is offline or the player has left, this lookup returns an empty `Optional`.

```java
import ac.intave.access.IntaveAccessor;
import ac.intave.access.player.PlayerAccess;
import ac.intave.access.player.PlayerSnapshot;
import java.util.Optional;
import java.util.UUID;

class Example {
    Optional<PlayerSnapshot> inspect(UUID playerId) {
        return IntaveAccessor.access()
            .flatMap(access -> access.findPlayer(playerId))
            .map(PlayerAccess::snapshot);
    }
}
```

Capture snapshots on the thread the host uses for player access. A snapshot holds immutable values and can be passed to another thread. Take two samples from the same session to measure changes over time.

| Question | API call |
| --- | --- |
| What is the player's trust factor? | `player.trustFactor()` |
| How did violation levels change? | `later.activitySince(earlier).violationChanges()` |
| How many packets per second did the client send? | `later.activitySince(earlier).packetsFromClientPerSecond()` |
| Who has the highest reach levels? | `access.topViolations(ViolationKey.HITBOX_REACH, 5)` |
| How many points until the next configured action? | `access.thresholds(key).pointsUntilNext(level)` |
| Which commands would a level increase cross? | `access.thresholds(key).commandsBetween(before, after)` |

Each `ViolationKey` pairs a check with a threshold path. Use `ViolationKey.of(Check.MOVEMENT)` for the default path or `ViolationKey.of(Check.MOVEMENT, "custom.thresholds")` for a custom path. Command previews leave placeholders intact and never execute commands.

## Inspect a check

Use `access.check(Check.AUTOCLICKER).snapshot()` to capture a check's current state. Use `access.snapshot().checks()` to capture all available checks at once.

`Check.MACRO` tracks spear swaps and velocity macros separately. Use `ViolationKey.MACRO_SPEAR_SWAP` for spear swaps and `ViolationKey.MACRO_STATISTICS` for velocity jumps and delays. The deprecated `AUTOCLICKER_SPEAR_SWAP` and `TIMER_STATISTICS` constants still resolve to their respective keys.

| Question | API call |
| --- | --- |
| Which public settings are in effect? | `check.settings().values()` |
| What is the effective click limit? | `check.settings().get("speed-limit.max-cps", Number.class)` |
| How often did the check run? | `check.performance().map(CheckPerformance::executionsPerSecond)` |
| How long did an execution take on average? | `check.performance().flatMap(CheckPerformance::averageProcessingTime)` |
| What was the 99th percentile? | `check.performance().flatMap(CheckPerformance::p99ProcessingTime)` |

The host selects public settings after applying defaults and limits. Timings cover one measurement interval. A missing timing sample means the host supplied no measurements. An idle interval reports zero executions and no average.

## Cloud history

Use `access.isCloudActive()` to check the connection and `access.cloud().capabilities()` to see which requests the current connection supports. For example, check `access.cloud().supports(CloudCapability.PLAYTIME_HISTORY)` before offering a playtime view.

```java
import ac.intave.access.IntaveAccess;
import ac.intave.access.check.Check;
import ac.intave.access.cloud.ViolationTrend;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

class CloudExample {
    CompletableFuture<Long> movementViolations(IntaveAccess access, UUID playerId) {
        return access.cloud().violationHistory(playerId)
            .thenApply(history -> history.totalViolations(Check.MOVEMENT));
    }

    CompletableFuture<Optional<ViolationTrend>> movementTrend(IntaveAccess access, UUID playerId) {
        return access.cloud().violationHistory(playerId)
            .thenApply(history -> history.trend(Check.MOVEMENT, 3));
    }

    CompletableFuture<Duration> activePlaytime(IntaveAccess access, UUID playerId) {
        return access.cloud().playtimeHistory(playerId)
            .thenApply(history -> history.totals().active());
    }
}
```

`violationHistory` groups occurrences by session, check and message. The example compares the latest three completed sessions with the preceding three by violations per active hour. Use `history.trend(3)` to count all checks. Only returned sessions with positive active playtime qualify. If either group is incomplete, the trend is empty. A zero previous rate leaves `percentageChange()` empty.

`playtimeHistory` returns active and passive durations by `LocalDate` in `history.days()`. Totals cover only the dates returned by the cloud.

Both requests are asynchronous and require a tracked player. An empty history means the cloud returned no data. Offline requests fail with `CloudUnavailableException` and unsupported requests fail with `UnsupportedOperationException`. The player or cloud can disconnect while a request is pending.
