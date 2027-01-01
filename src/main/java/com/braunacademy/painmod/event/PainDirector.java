package com.braunacademy.painmod.event;

import com.braunacademy.painmod.PainMod;
import com.braunacademy.painmod.core.PainClock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.core.Holder;

/** Runs the countdown for one world, picks the events and keeps track of the ones that last a while. */
public final class PainDirector {
	private final MinecraftServer server;
	private final Random random = new Random();
	private final PainClock clock = new PainClock();
	private final List<LastingEffect> lasting = new ArrayList<>();
	/** When each group of events is over and can be picked again. */
	private final Map<String, Long> busyUntil = new HashMap<>();
	private long lastTickNanos = System.nanoTime();
	private PainEvent next;
	private PainEvent previous;

	/** An event that is still going. Its tick method returns false once it is over. */
	public interface LastingEffect {
		boolean tick(long now);

		void end();
	}

	public PainDirector(MinecraftServer server) {
		this.server = server;
	}

	public MinecraftServer server() {
		return server;
	}

	public void tick() {
		long nanos = System.nanoTime();
		long delta = (nanos - lastTickNanos) / 1_000_000;
		lastTickNanos += delta * 1_000_000;

		long now = System.currentTimeMillis();
		lasting.removeIf(effect -> {
			if (effect.tick(now)) {
				return false;
			}
			effect.end();
			return true;
		});

		List<ServerPlayer> players = players();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ItemSwap.restoreExpired(player, now);
		}
		if (players.isEmpty()) {
			return;
		}

		switch (clock.advance(delta, PainMod.seconds(server) * 1000L)) {
			case COUNTDOWN -> {
				if (next == null) {
					next = pick(players);
				}
				announce(players, next, clock.secondsLeft());
			}
			case FIRE -> {
				PainEvent event = next == null ? pick(players) : next;
				next = null;
				fire(event);
			}
			case NONE -> { }
		}
	}

	private void fire(PainEvent event) {
		previous = event;
		for (ServerPlayer player : players()) {
			hit(event, player);
		}
	}

	/** Runs an event on one player right away. Returns false when it wouldn't do anything to them. */
	public boolean hit(PainEvent event, ServerPlayer player) {
		if (!event.affects(player)) {
			return false;
		}
		busyUntil.put(event.group(), System.currentTimeMillis() + event.durationMillis());
		event.hit(player, this, random);
		return true;
	}

	/** The last event that happened, or null if there hasn't been one yet. */
	public PainEvent lastEvent() {
		return previous;
	}

	public void addLasting(LastingEffect effect) {
		lasting.add(effect);
	}

	/** Ends the matching effects early, so a new one can take over. */
	public void endLasting(Predicate<LastingEffect> which) {
		List<LastingEffect> ending = lasting.stream().filter(which).toList();
		lasting.removeAll(ending);
		ending.forEach(LastingEffect::end);
	}

	public void stop() {
		lasting.forEach(LastingEffect::end);
		lasting.clear();
	}

	private List<ServerPlayer> players() {
		return server.getPlayerList().getPlayers().stream()
			.filter(player -> player.isAlive() && !player.isSpectator())
			.toList();
	}

	private PainEvent pick(List<ServerPlayer> players) {
		List<PainEvent> choices = new ArrayList<>(PainEvents.ALL);
		long now = System.currentTimeMillis();
		choices.removeIf(event -> event == previous || busyUntil.getOrDefault(event.group(), 0L) > now
			|| players.stream().noneMatch(event::affects));
		return choices.get(random.nextInt(choices.size()));
	}

	private void announce(List<ServerPlayer> players, PainEvent event, int seconds) {
		Component message = Component.translatable(
			seconds == 1 ? "pain-mod.countdown.one" : "pain-mod.countdown", event.displayName(), seconds);
		Holder<SoundEvent> sound = SoundEvents.NOTE_BLOCK_PLING;
		for (ServerPlayer player : players) {
			player.sendOverlayMessage(message);
			player.connection.send(new ClientboundSoundPacket(sound, SoundSource.MASTER, player.getX(), player.getEyeY(),
				player.getZ(), 1.0F, seconds == 1 ? 2.0F : 1.0F, random.nextLong()));
		}
	}
}
