package com.braunacademy.painmod.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Assigns every item a different item to look like and another one to act like. The items are put in a random circle:
 * each looks like the next one and acts like the one after that, so with three or more items all three differ.
 */
public record SwapPlan<T>(Map<T, T> looksLike, Map<T, T> actsLike) {
	public static <T> SwapPlan<T> create(List<T> distinctItems, Random random) {
		List<T> circle = new ArrayList<>(distinctItems);
		Collections.shuffle(circle, random);
		int size = circle.size();
		Map<T, T> looks = new HashMap<>();
		Map<T, T> acts = new HashMap<>();
		for (int i = 0; i < size; i++) {
			looks.put(circle.get(i), circle.get((i + 1) % size));
			acts.put(circle.get(i), circle.get((i + (size == 2 ? 1 : 2)) % size));
		}
		return new SwapPlan<>(looks, acts);
	}
}
