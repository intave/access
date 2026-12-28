package de.jpx3.intave.access.player.trust;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

import static de.jpx3.intave.access.player.trust.TrustFactor.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TrustFactorTest {
  @Test
  void trustChangesStayWithinTheNormalRangeAndPreserveBypass() {
    assertSame(BYPASS, BYPASS.safer());
    assertSame(BYPASS, BYPASS.unsafer());
    assertSame(GREEN, GREEN.safer());
    assertSame(DARK_RED, DARK_RED.unsafer());
    assertSame(YELLOW, ORANGE.safer());
    assertSame(RED, ORANGE.unsafer());
  }

  @Test
  void coloredNamesKeepTheMinecraftFormatting() {
    assertEquals("\u00a76orange", ORANGE.coloredBaseName());
    assertEquals("\u00a74darkred", DARK_RED.coloredBaseName());
  }

  @Test
  void selectiveResolverReportsTheHighestResultOncePerRequest() {
    UUID playerId = UUID.randomUUID();
    TrustFactorResolver resolver = new SelectiveTrustfactorResolver(
      (ignored, callback) -> callback.accept(YELLOW),
      (ignored, callback) -> callback.accept(RED)
    );
    List<TrustFactor> results = new ArrayList<>();
    resolver.resolve(playerId, results::add);
    resolver.resolve(playerId, results::add);
    assertEquals(Arrays.asList(YELLOW, YELLOW), results);
  }

  @Test
  void overlappingLookupsForTheSamePlayerKeepTheirOwnResults() {
    UUID id = UUID.randomUUID();
    List<Consumer<TrustFactor>> replies = new ArrayList<>();
    TrustFactorResolver resolver = new SelectiveTrustfactorResolver(
      TrustFactorResolver.fixed(ORANGE),
      (ignored, callback) -> replies.add(callback)
    );
    CompletableFuture<TrustFactor> first = resolver.resolve(id);
    CompletableFuture<TrustFactor> second = resolver.resolve(id);
    replies.get(1).accept(RED);
    replies.get(1).accept(GREEN);
    replies.get(0).accept(YELLOW);
    assertSame(YELLOW, first.getNow(null));
    assertSame(ORANGE, second.getNow(null));
  }

  @Test
  void aRepeatedReplyCannotTakeThePlaceOfAnotherResolver() {
    TrustFactorResolver resolver = new SelectiveTrustfactorResolver(
      (id, reply) -> {
        reply.accept(RED);
        reply.accept(GREEN);
      },
      TrustFactorResolver.fixed(YELLOW)
    );
    assertSame(YELLOW, resolver.resolve(UUID.randomUUID()).getNow(null));
  }

  @Test
  void asynchronousLookupPreservesResolverFailures() {
    IllegalStateException failure = new IllegalStateException("Host offline");
    TrustFactorResolver resolver = (id, callback) -> {
      throw failure;
    };
    CompletableFuture<TrustFactor> result = resolver.resolve(UUID.randomUUID());
    assertSame(failure, assertThrows(CompletionException.class, result::join).getCause());
  }
}
