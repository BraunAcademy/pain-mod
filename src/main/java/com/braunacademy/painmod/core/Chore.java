package com.braunacademy.painmod.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** One piece of busywork: either something to type, or buttons to click in the right order. */
public record Chore(Kind kind, String prompt, String answer, List<String> buttons, List<Integer> clickOrder) {
	public enum Kind { TYPE, CLICK }

	private static final String[] WORDS = {
		"creeper", "redstone", "bedrock", "enderman", "obsidian", "cobblestone", "villager", "pickaxe"
	};
	private static final String CODE_LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

	/** Returns the given number of chores, not repeating a type until every type has been used. */
	public static List<Chore> batch(int count, Random random) {
		List<Chore> chores = new ArrayList<>();
		while (chores.size() < count) {
			List<Chore> round = new ArrayList<>(List.of(
				math(random), code(random), backwards(random), inOrder(random), oddOneOut(random)));
			Collections.shuffle(round, random);
			chores.addAll(round.subList(0, Math.min(round.size(), count - chores.size())));
		}
		return chores;
	}

	public boolean accepts(String typed) {
		return kind == Kind.TYPE && answer.equalsIgnoreCase(typed.strip());
	}

	static Chore math(Random random) {
		int a = 11 + random.nextInt(39);
		int b = 11 + random.nextInt(39);
		int c = 2 + random.nextInt(8);
		return type("Solve: " + a + " + " + b + " - " + c, Integer.toString(a + b - c));
	}

	static Chore code(Random random) {
		StringBuilder code = new StringBuilder();
		for (int i = 0; i < 8; i++) {
			code.append(CODE_LETTERS.charAt(random.nextInt(CODE_LETTERS.length())));
		}
		return type("Enter the security code: " + code, code.toString());
	}

	static Chore backwards(Random random) {
		String word = WORDS[random.nextInt(WORDS.length)];
		return type("Type this backwards: " + word, new StringBuilder(word).reverse().toString());
	}

	static Chore inOrder(Random random) {
		List<Integer> numbers = new ArrayList<>();
		for (int i = 1; i <= 9; i++) {
			numbers.add(i);
		}
		Collections.shuffle(numbers, random);
		List<Integer> order = new ArrayList<>();
		for (int i = 1; i <= 9; i++) {
			order.add(numbers.indexOf(i));
		}
		return new Chore(Kind.CLICK, "Click 1 to 9 in order", "", numbers.stream().map(String::valueOf).toList(),
			List.copyOf(order));
	}

	static Chore oddOneOut(Random random) {
		int odd = random.nextInt(9);
		List<String> labels = new ArrayList<>(Collections.nCopies(9, "bdbdb"));
		labels.set(odd, "bdbbd");
		return new Chore(Kind.CLICK, "Click the one that is different", "", List.copyOf(labels), List.of(odd));
	}

	private static Chore type(String prompt, String answer) {
		return new Chore(Kind.TYPE, prompt, answer, List.of(), List.of());
	}
}
