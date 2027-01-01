package com.braunacademy.painmod.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class CoreTest {
	@Test
	void everyLevelWarnsForThreeSecondsThenFires() {
		for (PainLevel level : PainLevel.presets()) {
			PainClock clock = new PainClock();
			for (int round = 0; round < 2; round++) {
				long time = 0;
				long firstWarning = -1;
				int warnings = 0;
				PainClock.Signal signal;
				do {
					signal = clock.advance(50, level.seconds(0) * 1000L);
					time += 50;
					if (signal == PainClock.Signal.COUNTDOWN) {
						if (firstWarning < 0) firstWarning = time;
						assertEquals(3 - warnings++, clock.secondsLeft());
					}
				} while (signal != PainClock.Signal.FIRE);
				assertEquals(level.seconds(0) * 1000L, time);
				assertEquals(3000, time - firstWarning);
				assertEquals(3, warnings);
			}
		}
	}

	@Test
	void slowTicksKeepRealTime() {
		PainClock clock = new PainClock();
		long time = 0;
		PainClock.Signal signal;
		do {
			signal = clock.advance(250, 30_000);
			time += 250;
		} while (signal != PainClock.Signal.FIRE);
		assertEquals(30_000, time);
	}

	@Test
	void shorteningTheIntervalStillWarns() {
		PainClock clock = new PainClock();
		for (int i = 0; i < 2000; i++) clock.advance(50, 300_000);
		assertEquals(PainClock.Signal.COUNTDOWN, clock.advance(50, 30_000));
		assertEquals(3, clock.secondsLeft());
	}

	@Test
	void pauseDoesNotCount() {
		PainClock clock = new PainClock();
		assertEquals(PainClock.Signal.NONE, clock.advance(3_600_000, 30_000));
	}

	@Test
	void swappedItemsLookAndActDifferently() {
		for (int size = 3; size < 36; size++) {
			List<Integer> items = java.util.stream.IntStream.range(0, size).boxed().toList();
			SwapPlan<Integer> plan = SwapPlan.create(items, new Random(size));
			for (int item : items) {
				assertNotEquals(item, plan.looksLike().get(item));
				assertNotEquals(item, plan.actsLike().get(item));
				assertNotEquals(plan.looksLike().get(item), plan.actsLike().get(item));
			}
			assertEquals(size, new HashSet<>(plan.actsLike().values()).size());
		}
	}

	@Test
	void choresAreSolvable() {
		for (int seed = 0; seed < 200; seed++) {
			for (Chore chore : Chore.batch(4, new Random(seed))) {
				if (chore.kind() == Chore.Kind.TYPE) {
					assertTrue(chore.accepts(" " + chore.answer().toLowerCase()));
				} else {
					assertEquals(9, chore.buttons().size());
					assertTrue(!chore.clickOrder().isEmpty());
				}
			}
		}
	}
}
