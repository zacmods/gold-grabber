package com.zacmods.goldgrabber.fabric.game;

import com.google.gson.JsonParser;
import com.mojang.math.Transformation;
import com.mojang.serialization.JsonOps;
import com.zacmods.goldgrabber.core.Bomb;
import com.zacmods.goldgrabber.core.BoardEvent;
import com.zacmods.goldgrabber.core.BoardLook;
import com.zacmods.goldgrabber.core.BoardState;
import com.zacmods.goldgrabber.core.Guard;
import com.zacmods.goldgrabber.core.Hole;
import com.zacmods.goldgrabber.core.Item;
import com.zacmods.goldgrabber.core.Runner;
import com.zacmods.goldgrabber.core.Theme;
import com.zacmods.goldgrabber.core.Tile;
import com.zacmods.goldgrabber.fabric.mixin.BlockDisplayAccessor;
import com.zacmods.goldgrabber.fabric.mixin.DisplayAccessor;
import com.zacmods.goldgrabber.fabric.mixin.ItemDisplayAccessor;
import com.zacmods.goldgrabber.fabric.mixin.MannequinAccessor;
import com.zacmods.goldgrabber.fabric.net.Net;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import com.zacmods.goldgrabber.fabric.GoldGrabber;
import net.minecraft.util.Brightness;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Keeps the world in step with a {@link BoardState}: blocks for the terrain, cracks while digging,
 * a growing brick while a hole refills, little gold bars, and the characters. The board state is
 * always the truth; this only shows it.
 */
public final class BoardWorld {
	public static final String TAG = "goldgrabber";
	public static final String RUNNER_TAG = "goldgrabber_runner";
	public static final String GUARD_TAG = "goldgrabber_guard";
	/** The glow that marks the way out once the escape ladder is showing. */
	public static final String GLOW_TAG = "goldgrabber_exit_glow";
	/** The glow's size (it is taller than wide, like a doorway) and how long one breath takes. */
	private static final float GLOW_WIDTH = 1.3f, GLOW_HEIGHT = 1.7f;
	private static final int GLOW_BREATH = 30;
	/**
	 * Guards are mannequins (unlike real hostile mobs, Peaceful doesn't delete them) wearing the
	 * mod's own zombie-guard skin, assets/goldgrabber/textures/entity/guard.png: a full player-layout
	 * skin. (The vanilla zombie texture leaves the player model's left leg blank.)
	 */
	private static final String GUARD_SKIN = "{\"texture\":\"goldgrabber:entity/guard\"}";

	/** No neighbour or shape updates: ladders and chains float without anything behind them. */
	private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private static final float ACTOR_SCALE = 0.5f;
	/** How far above the middle of its cell a bar is drawn. */
	private static final float BAR_RAISE = 0.38f;
	private static final float YAW_RIGHT = -90f;
	private static final float YAW_LEFT = 90f;
	private static final float YAW_AWAY = 180f;

	private final ServerLevel level;
	private final BoardGeometry geo;
	private final String slotTag;
	private final int breakerBase;

	private Mannequin runner;
	private float runnerYaw;
	private final List<Mannequin> guards = new ArrayList<>();
	private final List<Float> guardYaw = new ArrayList<>();
	private final Map<BlockPos, Display.BlockDisplay> gold = new HashMap<>();
	private final Map<BlockPos, Display.BlockDisplay> fills = new HashMap<>();
	private final Map<BlockPos, Integer> fillAge = new HashMap<>();
	private final Map<BlockPos, Integer> cracks = new HashMap<>();
	private final List<Display.BlockDisplay> bars = new ArrayList<>();
	private final Map<BlockPos, Display> items = new HashMap<>();
	private final Map<BlockPos, Item> itemKinds = new HashMap<>();
	private final Map<BlockPos, Display.BlockDisplay> bombs = new HashMap<>();
	private final Map<BlockPos, Boolean> bombFlash = new HashMap<>();
	/** Portal pairs: a nether-portal sheet in each portal cell. */
	private final List<Display.BlockDisplay> portals = new ArrayList<>();
	/** Ice round every frozen guard. */
	private final Map<BlockPos, Display.BlockDisplay> ice = new HashMap<>();
	/** Cobwebs: waiting ones, and the ones holding a guard. */
	private final Map<BlockPos, Display.BlockDisplay> webs = new HashMap<>();
	/** Honey lying on the ground (a thin layer of honey block at the bottom of its cell). */
	private final Map<BlockPos, Display.BlockDisplay> honey = new HashMap<>();
	/** Server ticks left showing the pickaxe in the runner's hand, after a pickaxe dig. */
	private int pickaxeShown;
	private BoardState last;
	/** The world's blocks (see {@link Theme}). */
	private Theme theme = Theme.TOPSOIL;
	/**
	 * Stone deep inside stone, left out so the backdrop shows through ({@link BoardLook}). A cell comes
	 * back as soon as a neighbour is dug or blasted open.
	 */
	private boolean[][] hidden = new boolean[0][0];
	private final List<Display.ItemDisplay> glows = new ArrayList<>();
	private int glowTicks;
	/** The smoke test sets this to make the next build throw halfway, the way another mod's hook can. */
	public static volatile boolean failAfterRunnerForTest;

	public BoardWorld(ServerLevel level, BoardGeometry geo, int slot) {
		this.level = level;
		this.geo = geo;
		this.slotTag = TAG + "_" + slot;
		this.breakerBase = 0x60000000 + slot * 4096;
	}

	public BoardGeometry geometry() {
		return geo;
	}

	/** How many exit glows are up (for the smoke test). */
	public int glowCount() {
		return glows.size();
	}

	public Theme theme() {
		return theme;
	}

	/** Is this cell stone left out of the world so the backdrop shows? */
	public boolean hidden(int x, int y) {
		return y >= 0 && y < hidden.length && x >= 0 && x < hidden[y].length && hidden[y][x];
	}

	// ------------------------------------------------------------------ build and tear down

	/** Puts the whole board into the world. {@code owner} gives the runner its skin (null: default). */
	public void build(BoardState s, ServerPlayer owner) {
		theme = Theme.forLevel(s.level().name());
		hidden = BoardLook.hollow(s);
		glowTicks = 0;
		for (int y = 0; y < s.height(); y++) {
			for (int x = 0; x < s.width(); x++) {
				level.setBlock(geo.cell(x, y), terrainLook(s, x, y), FLAGS);
				if (s.tileAt(x, y) == Tile.BAR) bars.add(spawnBar(geo.cell(x, y)));
			}
		}
		last = s;

		runner = new Mannequin(EntityTypes.MANNEQUIN, level);
		if (owner != null) {
			((MannequinAccessor) runner).goldgrabber$setProfile(ResolvableProfile.createResolved(owner.getGameProfile()));
		}
		((MannequinAccessor) runner).goldgrabber$setHideDescription(true);
		runner.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SHOVEL));
		setUpActor(runner);
		runner.addTag(RUNNER_TAG);
		runnerYaw = 0f;
		place(runner, geo.worldX(s.runner().x(1)), geo.worldY(s.runner().y(1)), runnerYaw);
		level.addFreshEntity(runner);
		if (failAfterRunnerForTest) throw new IllegalStateException("smoke test: the board's build broke");

		for (Guard g : s.guards()) {
			Mannequin z = new Mannequin(EntityTypes.MANNEQUIN, level);
			((MannequinAccessor) z).goldgrabber$setProfile(guardSkin());
			((MannequinAccessor) z).goldgrabber$setHideDescription(true);
			z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			setUpActor(z);
			z.addTag(GUARD_TAG);
			place(z, geo.worldX(g.x(1)), geo.worldY(g.y(1)), 0f);
			level.addFreshEntity(z);
			guards.add(z);
			guardYaw.add(0f);
		}
		syncGold(s);
		syncItems(s);
		for (int y = 0; y < s.height(); y++) {
			for (int x = 0; x < s.width(); x++) {
				if (s.portalAt(x, y) != 0) portals.add(spawnSheet(geo.cell(x, y), Blocks.NETHER_PORTAL.defaultBlockState(), 1.0f));
			}
		}
		syncWebs(s);
	}

	/** Removes everything this board put into the world. */
	public void remove() {
		for (int y = 0; y < geo.height(); y++) {
			for (int x = 0; x < geo.width(); x++) {
				BlockPos p = geo.cell(x, y);
				level.destroyBlockProgress(breakerId(p), p, -1);
				level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
			}
		}
		if (runner != null) runner.discard();
		runner = null;
		for (Mannequin z : guards) z.discard();
		guards.clear();
		guardYaw.clear();
		gold.values().forEach(Entity::discard);
		gold.clear();
		bars.forEach(Entity::discard);
		bars.clear();
		items.values().forEach(Entity::discard);
		items.clear();
		itemKinds.clear();
		bombs.values().forEach(Entity::discard);
		bombs.clear();
		portals.forEach(Entity::discard);
		portals.clear();
		webs.values().forEach(Entity::discard);
		webs.clear();
		honey.values().forEach(Entity::discard);
		honey.clear();
		ice.values().forEach(Entity::discard);
		ice.clear();
		glows.forEach(Entity::discard);
		glows.clear();
		bombFlash.clear();
		fills.values().forEach(Entity::discard);
		fills.clear();
		fillAge.clear();
		cracks.clear();
		// Anything left over from a crash or an older board in this slot.
		List<Entity> strays = new ArrayList<>();
		for (Entity e : level.getAllEntities()) {
			if (e.entityTags().contains(slotTag)) strays.add(e);
		}
		strays.forEach(Entity::discard);
	}

	private static ResolvableProfile guardSkin() {
		return ResolvableProfile.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(GUARD_SKIN)).getOrThrow();
	}

	private void setUpActor(LivingEntity e) {
		e.setNoGravity(true);
		e.setSilent(true);
		AttributeInstance scale = e.getAttribute(Attributes.SCALE);
		if (scale != null) scale.setBaseValue(ACTOR_SCALE);
		e.addTag(TAG);
		e.addTag(slotTag);
	}

	private void place(LivingEntity e, double x, double y, float yaw) {
		e.setPos(x, y, geo.worldZ());
		e.setYRot(yaw);
		e.setYHeadRot(yaw);
		e.setYBodyRot(yaw);
	}

	// ------------------------------------------------------------------ every tick

	/** React to what happened during the board ticks just run. */
	public void apply(BoardState s, List<BoardEvent> events, int fillTicks) {
		for (BoardEvent ev : events) {
			BlockPos p = geo.cell(ev.x(), ev.y());
			switch (ev.type()) {
				case DIG_STARTED -> {
					if (runner != null) runner.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);   // swing the shovel
					sound(p, SoundEvents.NOTE_BLOCK_HAT.value(), 0.6f, 0.7f);
				}
				case DIG_ABORTED -> clearCrack(p);
				case HOLE_OPENED -> {
					clearCrack(p);
					// The vanilla block-break effect: the block's own particles and break sound.
					level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, p, Block.getId(level.getBlockState(p)));
					level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
					reveal(s, ev.x(), ev.y());
				}
				case HOLE_FILLING -> startFill(p, refillLook(s, ev.x(), ev.y()), fillTicks);
				case HOLE_CLOSED -> {
					Display.BlockDisplay d = fills.remove(p);
					fillAge.remove(p);
					if (d != null) d.discard();
					BlockState look = refillLook(s, ev.x(), ev.y());
					level.setBlock(p, look, FLAGS);
					sound(p, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.9f, 0.8f);
					burst(p, look, 6);
					rehide(s, ev.x(), ev.y());
				}
				case GOLD_COLLECTED -> sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f, 1.1f);
				case LADDERS_REVEALED -> revealLadders(s);
				case GUARD_TRAPPED -> sound(p, SoundEvents.ZOMBIE_HURT, 0.7f, 1.6f);
				case GUARD_KILLED -> {
					puff(p, 12);
					sound(p, SoundEvents.ZOMBIE_DEATH, 0.8f, 1.5f);
				}
				case GUARD_RESPAWNED -> puff(p, 8);
				case RUNNER_DIED -> {
					puff(p, 20);
					sound(p, SoundEvents.PLAYER_HURT, 1.0f, 1.0f);
				}
				case LEVEL_COMPLETE -> sound(p, SoundEvents.PLAYER_LEVELUP, 1.0f, 1.0f);
				case ITEM_PICKED_UP -> sound(p, soundOf(SoundEvents.ITEM_PICKUP), 0.8f, 1.0f);
				case PICKAXE_USED -> pickaxeShown = 12;
				case BIG_TNT_LIT -> {
					spawnBomb(p, true);
					sound(p, soundOf(SoundEvents.TNT_PRIMED), 1.0f, 0.7f);
				}
				case BIG_TNT_EXPLODED -> {
					Display.BlockDisplay d = bombs.remove(p);
					bombFlash.remove(p);
					if (d != null) d.discard();
					level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.6,
							1, 0.0, 0.0, 0.0, 0.0);
					sound(p, soundOf(SoundEvents.GENERIC_EXPLODE), 1.6f, 0.7f);
				}
				case TERRAIN_DESTROYED -> {
					BlockState was = level.getBlockState(p);
					if (!was.isAir()) level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, p, Block.getId(was));
					level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
					Display.BlockDisplay f = fills.remove(p);
					fillAge.remove(p);
					if (f != null) f.discard();
					reveal(s, ev.x(), ev.y());
				}
				case POTION_THROWN -> {
					sound(p, soundOf(SoundEvents.SPLASH_POTION_BREAK), 1.0f, 1.0f);
					level.sendParticles(ParticleTypes.SPLASH, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.6,
							20, 0.3, 0.3, 0.2, 0.1);
				}
				case GUARD_FROZEN -> sound(p, SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0f, 1.6f);
				case GUARD_THAWED -> sound(p, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.8f, 0.8f);
				case TNT_LIT -> {
					spawnBomb(p, false);
					sound(p, soundOf(SoundEvents.TNT_PRIMED), 1.0f, 1.0f);
				}
				case TNT_EXPLODED -> {
					Display.BlockDisplay d = bombs.remove(p);
					bombFlash.remove(p);
					if (d != null) d.discard();
					level.sendParticles(ParticleTypes.EXPLOSION, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.6,
							4, 0.6, 0.6, 0.2, 0.0);
					sound(p, soundOf(SoundEvents.GENERIC_EXPLODE), 1.0f, 1.1f);
				}
				case ROCK_PLACED -> {
					BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
					level.setBlock(p, cobble, FLAGS);
					sound(p, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.0f, 0.6f);
					burst(p, cobble, 8);
				}
				case ROCK_PLUGGED_HOLE -> burst(p, Blocks.COBBLESTONE.defaultBlockState(), 8);
				case WEB_LAID -> sound(p, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8f, 1.4f);
				case HONEY_LAID -> {
					sound(p, soundOf(SoundEvents.ITEM_PICKUP), 1.0f, 0.5f);      // a low squelch
					level.sendParticles(ParticleTypes.DRIPPING_HONEY, p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.6,
							6, 0.3, 0.1, 0.2, 0.0);
				}
				case GUARD_SNARED -> {
					sound(p, soundOf(SoundEvents.SPIDER_AMBIENT), 1.0f, 1.2f);
					burst(p, Blocks.COBWEB.defaultBlockState(), 6);
				}
				case GUARD_FREED -> burst(p, Blocks.COBWEB.defaultBlockState(), 10);
				case RUNNER_TELEPORTED, GUARD_TELEPORTED -> {
					sound(p, soundOf(SoundEvents.ENDERMAN_TELEPORT), 0.8f, 1.0f);
					level.sendParticles(ParticleTypes.PORTAL, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.6,
							30, 0.3, 0.5, 0.2, 0.4);
				}
				case ROCK_DESTROYED -> {
					level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, p, Block.getId(Blocks.COBBLESTONE.defaultBlockState()));
					level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
					reveal(s, ev.x(), ev.y());
				}
				default -> { }
			}
		}
	}

	/**
	 * Once per server tick: dig cracks, refill animation, gold, characters. The player's client is
	 * also sent the characters' exact positions every tick (see {@link #actorPositions()}), and moves
	 * them on screen in the motion style the player chose.
	 */
	public void tick(BoardState s) {
		last = s;
		for (Hole h : s.holes()) {
			if (h.phase() == Hole.Phase.DIGGING) {
				BlockPos p = geo.cell(h.x(), h.y());
				int stage = Math.min(9, (int) (h.progress() * 10));
				Integer old = cracks.put(p, stage);
				if (old == null || old != stage) level.destroyBlockProgress(breakerId(p), p, stage);
			}
		}
		for (Map.Entry<BlockPos, Display.BlockDisplay> e : fills.entrySet()) {
			int age = fillAge.merge(e.getKey(), 1, Integer::sum);
			if (age == 2) {
				// The client has the flat brick by now; grow it to full height over the refill time.
				DisplayAccessor d = (DisplayAccessor) e.getValue();
				d.goldgrabber$setTransformationInterpolationDelay(0);
				d.goldgrabber$setTransformation(new Transformation(
						new Vector3f(), new Quaternionf(), new Vector3f(1f, 1f, 1f), new Quaternionf()));
			}
		}
		syncGold(s);
		syncItems(s);
		syncBombs(s);
		syncWebs(s);
		syncHoney(s);
		syncIce(s);
		syncActors(s);
		if (s.laddersRevealed()) showExits(s, false);
		breatheGlows();
	}

	/** Where every visible character is right now, for the player's client. */
	public List<Net.ActorPos> actorPositions() {
		List<Net.ActorPos> out = new ArrayList<>();
		if (runner != null && !runner.isInvisible()) out.add(pos(runner, runnerYaw, pose(last.runner())));
		for (int i = 0; i < guards.size() && i < last.guards().size(); i++) {
			Mannequin g = guards.get(i);
			if (!g.isInvisible()) out.add(pos(g, guardYaw.get(i), pose(last.guards().get(i))));
		}
		return out;
	}

	/** Hanging from a bar, on a ladder, or anything else. */
	private int pose(com.zacmods.goldgrabber.core.Actor a) {
		int tx = a.tileX(), ty = a.tileY();
		if (a instanceof Guard g && g.state() == Guard.State.SNARED) return Net.ActorPos.POSE_HANG;   // dangling in the web
		if (last.isBar(tx, ty) && a.offY() == 0) return Net.ActorPos.POSE_HANG;
		if (last.isLadder(tx, ty)) return Net.ActorPos.POSE_CLIMB;
		return Net.ActorPos.POSE_STAND;
	}

	private static Net.ActorPos pos(Entity e, float yaw, int pose) {
		return new Net.ActorPos(e.getId(), e.getX(), e.getY(), e.getZ(), yaw, pose);
	}

	private void syncActors(BoardState s) {
		Runner r = s.runner();
		if (runner != null) {
			runner.setInvisible(!r.isAlive());
			// The tool in hand: the shovel, or the pickaxe for a moment after a pickaxe dig.
			if (pickaxeShown > 0) pickaxeShown--;
			setIfChanged(runner, EquipmentSlot.MAINHAND, pickaxeShown > 0 ? Items.IRON_PICKAXE : Items.IRON_SHOVEL);
			// What the runner carries shows in the other hand.
			setIfChanged(runner, EquipmentSlot.OFFHAND, r.item() == null ? null : itemFor(r.item()));
			runnerYaw = facing(s, r.x(1), r.y(1), r.x(0), r.y(0), r.tileX(), r.tileY(), r.facing(), runnerYaw);
			place(runner, geo.worldX(r.x(1)), geo.worldY(r.y(1)), runnerYaw);
		}
		List<Guard> gs = s.guards();
		for (int i = 0; i < gs.size() && i < guards.size(); i++) {
			Guard g = gs.get(i);
			Mannequin z = guards.get(i);
			z.setInvisible(g.state() == Guard.State.DEAD);
			float yaw = facing(s, g.x(1), g.y(1), g.x(0), g.y(0), g.tileX(), g.tileY(), g.facing(), guardYaw.get(i));
			guardYaw.set(i, yaw);
			place(z, geo.worldX(g.x(1)), geo.worldY(g.y(1)), yaw);
			boolean holding = !z.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty();
			if (g.isCarryingGold() != holding) {
				z.setItemSlot(EquipmentSlot.MAINHAND, g.isCarryingGold() ? new ItemStack(Items.GOLD_INGOT) : ItemStack.EMPTY);
			}
		}
	}

	private static void setIfChanged(LivingEntity e, EquipmentSlot slot, net.minecraft.world.item.Item want) {
		ItemStack now = e.getItemBySlot(slot);
		boolean same = want == null ? now.isEmpty() : now.is(want);
		if (!same) e.setItemSlot(slot, want == null ? ItemStack.EMPTY : new ItemStack(want));
	}

	private static net.minecraft.world.item.Item itemFor(Item item) {
		return switch (item) {
			case PICKAXE -> Items.IRON_PICKAXE;
			case TNT -> Items.TNT;
			case COBBLESTONE -> Items.COBBLESTONE;
			case COBWEB -> Items.COBWEB;
			case HONEY -> Items.HONEY_BLOCK;
			case BIG_TNT -> Items.TNT;
			case SLOWNESS -> Items.SPLASH_POTION;
		};
	}

	/** Some sounds are plain SoundEvents, others registry holders; take either. */
	private static SoundEvent soundOf(Object sound) {
		return sound instanceof Holder<?> h ? (SoundEvent) h.value() : (SoundEvent) sound;
	}

	/** Items lying on the board: kept in step with the game every tick. */
	private void syncItems(BoardState s) {
		for (int y = 0; y < s.height(); y++) {
			for (int x = 0; x < s.width(); x++) {
				BlockPos p = geo.cell(x, y);
				Item want = s.itemAt(x, y);
				Item have = itemKinds.get(p);
				if (want == have) continue;
				Display old = items.remove(p);
				itemKinds.remove(p);
				if (old != null) old.discard();
				if (want != null) {
					items.put(p, spawnItem(p, want));
					itemKinds.put(p, want);
				}
			}
		}
	}

	/** Lit TNT flashes white, faster as the fuse runs down, like the real thing. */
	private void syncBombs(BoardState s) {
		java.util.Set<BlockPos> live = new java.util.HashSet<>();
		for (Bomb b : s.bombs()) live.add(geo.cell(b.x(), b.y()));
		bombs.entrySet().removeIf(e -> {
			if (live.contains(e.getKey())) return false;
			e.getValue().discard();          // a dud: buried by a hole filling in
			bombFlash.remove(e.getKey());
			return true;
		});
		for (Bomb b : s.bombs()) {
			BlockPos p = geo.cell(b.x(), b.y());
			Display.BlockDisplay d = bombs.get(p);
			if (d == null) continue;
			int period = b.fuse() < 12 ? 2 : 4;
			boolean flash = (b.fuse() / period) % 2 == 0;
			if (!Boolean.valueOf(flash).equals(bombFlash.get(p))) {
				bombFlash.put(p, flash);
				// Big TNT flashes redstone-red, the small kind white.
				((BlockDisplayAccessor) d).goldgrabber$setBlockState(!flash ? Blocks.TNT.defaultBlockState()
						: b.big() ? Blocks.REDSTONE_BLOCK.defaultBlockState() : Blocks.SNOW_BLOCK.defaultBlockState());
			}
		}
	}

	/** Which way a character looks: along its run, at the ladder while climbing, else as before. */
	private static float facing(BoardState s, double x, double y, double oldX, double oldY,
			int tx, int ty, int dir, float previous) {
		if (x != oldX) return dir < 0 ? YAW_LEFT : YAW_RIGHT;
		if (y != oldY && s.isLadder(tx, ty)) return YAW_AWAY;
		return previous;
	}

	private void syncGold(BoardState s) {
		for (int y = 0; y < s.height(); y++) {
			for (int x = 0; x < s.width(); x++) {
				BlockPos p = geo.cell(x, y);
				boolean want = s.hasGold(x, y);
				Display.BlockDisplay d = gold.get(p);
				if (want && d == null) {
					gold.put(p, spawnGold(p));
				} else if (!want && d != null) {
					d.discard();
					gold.remove(p);
				}
			}
		}
	}

	// ------------------------------------------------------------------ pieces

	private BlockState terrainLook(BoardState s, int x, int y) {
		if (s.isRock(x, y)) return Blocks.COBBLESTONE.defaultBlockState();
		if (hidden(x, y)) return Blocks.AIR.defaultBlockState();
		Tile t = s.tileAt(x, y);
		return switch (t) {
			case BRICK, TRAP -> diggableLook(s, x, y);   // a trap looks exactly like dirt
			case SOLID -> Looks.of(theme.solid);
			case LADDER -> ladder();
			case BAR -> Blocks.AIR.defaultBlockState();   // drawn by a display near the top of the cell
			case HIDDEN_LADDER -> s.laddersRevealed() ? ladder() : Blocks.AIR.defaultBlockState();
			case EMPTY -> Blocks.AIR.defaultBlockState();
		};
	}

	/**
	 * Diggable ground (dirt in the first world, with grass on top where it's open to the sky): the
	 * runner digs it with a shovel. The world's solid block is what the shovel can't touch; only a
	 * pickaxe breaks it.
	 */
	private BlockState diggableLook(BoardState s, int x, int y) {
		Tile above = y == 0 ? Tile.EMPTY : s.tileAt(x, y - 1);
		boolean covered = above == Tile.BRICK || above == Tile.TRAP || above == Tile.SOLID;
		return Looks.of(covered ? theme.dig : theme.digTop);
	}

	/** What a hole turns back into: diggable ground, the solid block (after a pickaxe), or a cobblestone pile. */
	private BlockState refillLook(BoardState s, int x, int y) {
		if (s.isRock(x, y)) return Blocks.COBBLESTONE.defaultBlockState();
		if (s.tileAt(x, y) == Tile.SOLID) return Looks.of(theme.solid);
		return diggableLook(s, x, y);
	}

	/**
	 * A hole has filled back in: stone around it that is buried on all sides again (and the refilled
	 * cell itself) goes back out of view, as it was before the hole was dug.
	 */
	private void rehide(BoardState s, int cx, int cy) {
		for (int y = cy - 1; y <= cy + 1; y++) {
			for (int x = cx - 1; x <= cx + 1; x++) {
				if (y < 0 || y >= hidden.length || x < 0 || x >= hidden[y].length || hidden[y][x]) continue;
				if (!BoardLook.hollow(s, x, y)) continue;
				hidden[y][x] = true;
				level.setBlock(geo.cell(x, y), Blocks.AIR.defaultBlockState(), FLAGS);
			}
		}
	}

	/** A cell next to this one was opened up: any hidden stone around it comes back into view. */
	private void reveal(BoardState s, int cx, int cy) {
		for (int y = cy - 1; y <= cy + 1; y++) {
			for (int x = cx - 1; x <= cx + 1; x++) {
				if (!hidden(x, y)) continue;
				hidden[y][x] = false;
				level.setBlock(geo.cell(x, y), terrainLook(s, x, y), FLAGS);
			}
		}
	}

	private static BlockState ladder() {
		return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
	}

	private void revealLadders(BoardState s) {
		for (int y = 0; y < s.height(); y++) {
			for (int x = 0; x < s.width(); x++) {
				if (s.tileAt(x, y) == Tile.HIDDEN_LADDER) {
					BlockPos p = geo.cell(x, y);
					level.setBlock(p, ladder(), FLAGS);
					level.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.6,
							3, 0.2, 0.3, 0.1, 0.01);
				}
			}
		}
		sound(geo.cell(s.width() / 2, 0), SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5f, 1.2f);
		showExits(s, true);
	}

	/** A soft golden glow at the top of each escape ladder, growing in when {@code grow}. */
	private void showExits(BoardState s, boolean grow) {
		if (!glows.isEmpty()) return;
		for (int[] c : BoardLook.exits(s)) {
			BlockPos p = geo.cell(c[0], c[1]);
			Display.ItemDisplay d = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
			ItemStack look = new ItemStack(Items.PAPER);
			look.set(DataComponents.ITEM_MODEL, GoldGrabber.id("exit_glow"));
			((ItemDisplayAccessor) d).goldgrabber$setItemStack(look);
			DisplayAccessor a = (DisplayAccessor) d;
			a.goldgrabber$setBillboardConstraints(Display.BillboardConstraints.CENTER);
			a.goldgrabber$setBrightnessOverride(Brightness.FULL_BRIGHT);
			a.goldgrabber$setTransformation(glowShape(grow ? 0.05f : 1f));
			// Centred on the top edge of the exit cell, just behind the runner.
			d.setPos(p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.35);
			d.addTag(TAG);
			d.addTag(slotTag);
			d.addTag(GLOW_TAG);
			if (!level.addFreshEntity(d)) GoldGrabber.LOGGER.warn("Gold Grabber: the exit glow at {} wasn't added", p);
			glows.add(d);
			level.sendParticles(ParticleTypes.END_ROD, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.6, 8, 0.3, 0.4, 0.1, 0.02);
		}
		glowTicks = 0;
	}

	private static Transformation glowShape(float size) {
		return new Transformation(new Vector3f(), new Quaternionf(),
				new Vector3f(GLOW_WIDTH * size, GLOW_HEIGHT * size, GLOW_WIDTH * size), new Quaternionf());
	}

	/** The glow breathes slowly in and out, and now and then a spark drifts up from it. */
	private void breatheGlows() {
		if (glows.isEmpty()) return;
		glowTicks++;
		if (glowTicks == 1 || glowTicks % GLOW_BREATH == 0) {
			boolean big = (glowTicks / GLOW_BREATH) % 2 == 0;
			for (Display.ItemDisplay d : glows) {
				DisplayAccessor a = (DisplayAccessor) d;
				a.goldgrabber$setTransformationInterpolationDelay(0);
				a.goldgrabber$setTransformationInterpolationDuration(glowTicks == 1 ? 12 : GLOW_BREATH);
				a.goldgrabber$setTransformation(glowShape(big ? 1.12f : 0.92f));
			}
		}
		if (glowTicks % 12 == 0) {
			for (Display.ItemDisplay d : glows) {
				level.sendParticles(ParticleTypes.END_ROD, d.getX(), d.getY() - 0.2, d.getZ() + 0.2, 1, 0.25, 0.3, 0.05, 0.01);
			}
		}
	}

	/**
	 * A bar is a sideways chain drawn near the top of its cell (a chain block would sit in the
	 * middle), so a hanging character's raised hands meet it.
	 */
	private Display.BlockDisplay spawnBar(BlockPos p) {
		Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
		((BlockDisplayAccessor) d).goldgrabber$setBlockState(
				Blocks.IRON_CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		((DisplayAccessor) d).goldgrabber$setTransformation(new Transformation(
				new Vector3f(0f, BAR_RAISE, 0f), new Quaternionf(), new Vector3f(1f, 1f, 1f), new Quaternionf()));
		d.setPos(p.getX(), p.getY(), p.getZ());
		d.addTag(TAG);
		d.addTag(slotTag);
		level.addFreshEntity(d);
		return d;
	}

	private Display.BlockDisplay spawnGold(BlockPos p) {
		Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
		((BlockDisplayAccessor) d).goldgrabber$setBlockState(Blocks.GOLD_BLOCK.defaultBlockState());
		((DisplayAccessor) d).goldgrabber$setTransformation(new Transformation(
				new Vector3f(0.28f, 0.02f, 0.3f), new Quaternionf(), new Vector3f(0.44f, 0.2f, 0.4f), new Quaternionf()));
		d.setPos(p.getX(), p.getY(), p.getZ());
		d.addTag(TAG);
		d.addTag(slotTag);
		level.addFreshEntity(d);
		return d;
	}

	/** An item on the ground: TNT and cobblestone as little blocks, the pickaxe as itself. */
	private Display spawnItem(BlockPos p, Item item) {
		Display d;
		if (item == Item.PICKAXE || item == Item.SLOWNESS) {
			Display.ItemDisplay id = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, level);
			((ItemDisplayAccessor) id).goldgrabber$setItemStack(new ItemStack(
					item == Item.PICKAXE ? Items.IRON_PICKAXE : Items.SPLASH_POTION));
			// Item displays are centered on their position.
			((DisplayAccessor) id).goldgrabber$setTransformation(new Transformation(
					new Vector3f(0f, 0f, 0f), new Quaternionf(), new Vector3f(0.6f, 0.6f, 0.6f), new Quaternionf()));
			id.setPos(p.getX() + 0.5, p.getY() + 0.32, p.getZ() + 0.5);
			d = id;
		} else {
			Display.BlockDisplay bd = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
			((BlockDisplayAccessor) bd).goldgrabber$setBlockState(switch (item) {
				case TNT, BIG_TNT -> Blocks.TNT.defaultBlockState();
				case COBWEB -> Blocks.COBWEB.defaultBlockState();
				case HONEY -> Blocks.HONEY_BLOCK.defaultBlockState();
				default -> Blocks.COBBLESTONE.defaultBlockState();
			});
			float size = item == Item.BIG_TNT ? 0.6f : 0.4f;      // big TNT: a bigger block
			((DisplayAccessor) bd).goldgrabber$setTransformation(new Transformation(
					new Vector3f((1 - size) / 2, 0.0f, (1 - size) / 2), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf()));
			bd.setPos(p.getX(), p.getY(), p.getZ());
			d = bd;
		}
		d.addTag(TAG);
		d.addTag(slotTag);
		level.addFreshEntity(d);
		return d;
	}

	/** A full-cell block display (portal sheets and cobwebs), shrunk a little toward its center by {@code scale}. */
	private Display.BlockDisplay spawnSheet(BlockPos p, BlockState look, float scale) {
		Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
		((BlockDisplayAccessor) d).goldgrabber$setBlockState(look);
		float off = (1 - scale) / 2;
		((DisplayAccessor) d).goldgrabber$setTransformation(new Transformation(
				new Vector3f(off, off, off), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
		d.setPos(p.getX(), p.getY(), p.getZ());
		d.addTag(TAG);
		d.addTag(slotTag);
		level.addFreshEntity(d);
		return d;
	}

	/** A block of ice round every frozen guard. */
	private void syncIce(BoardState s) {
		java.util.Set<BlockPos> want = new java.util.HashSet<>();
		for (Guard g : s.guards()) {
			if (g.state() == Guard.State.FROZEN) want.add(geo.cell(g.tileX(), g.tileY()));
		}
		ice.entrySet().removeIf(e -> {
			if (want.contains(e.getKey())) return false;
			e.getValue().discard();
			return true;
		});
		for (BlockPos p : want) {
			if (!ice.containsKey(p)) ice.put(p, spawnSheet(p, Blocks.ICE.defaultBlockState(), 0.98f));
		}
	}

	/** Honey: a thin layer of honey block on the floor of every honeyed cell. */
	private void syncHoney(BoardState s) {
		java.util.Set<BlockPos> want = new java.util.HashSet<>();
		for (int y = 0; y < s.height(); y++) {
			for (int x = 0; x < s.width(); x++) {
				if (s.honeyAt(x, y)) want.add(geo.cell(x, y));
			}
		}
		honey.entrySet().removeIf(e -> {
			if (want.contains(e.getKey())) return false;
			e.getValue().discard();
			return true;
		});
		for (BlockPos p : want) {
			if (honey.containsKey(p)) continue;
			Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
			((BlockDisplayAccessor) d).goldgrabber$setBlockState(Blocks.HONEY_BLOCK.defaultBlockState());
			((DisplayAccessor) d).goldgrabber$setTransformation(new Transformation(
					new Vector3f(0.0f, 0.0f, 0.0f), new Quaternionf(), new Vector3f(1.0f, 0.3f, 1.0f), new Quaternionf()));
			d.setPos(p.getX(), p.getY(), p.getZ());
			d.addTag(TAG);
			d.addTag(slotTag);
			level.addFreshEntity(d);
			honey.put(p, d);
		}
	}

	/** Cobwebs: one in every cell with a waiting web or a guard hanging in one. */
	private void syncWebs(BoardState s) {
		java.util.Set<BlockPos> want = new java.util.HashSet<>();
		for (int y = 0; y < s.height(); y++) {
			for (int x = 0; x < s.width(); x++) {
				if (s.webAt(x, y)) want.add(geo.cell(x, y));
			}
		}
		for (Guard g : s.guards()) {
			if (g.state() == Guard.State.SNARED) want.add(geo.cell(g.tileX(), g.tileY()));
		}
		webs.entrySet().removeIf(e -> {
			if (want.contains(e.getKey())) return false;
			e.getValue().discard();
			return true;
		});
		for (BlockPos p : want) {
			if (!webs.containsKey(p)) webs.put(p, spawnSheet(p, Blocks.COBWEB.defaultBlockState(), 0.95f));
		}
	}

	/** Lit TNT: a nearly full-size block, flashing (see {@link #syncBombs}). */
	private void spawnBomb(BlockPos p, boolean big) {
		Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
		((BlockDisplayAccessor) d).goldgrabber$setBlockState(Blocks.TNT.defaultBlockState());
		float size = big ? 1.0f : 0.8f;
		((DisplayAccessor) d).goldgrabber$setTransformation(new Transformation(
				new Vector3f((1 - size) / 2, 0.0f, (1 - size) / 2), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf()));
		d.setPos(p.getX(), p.getY(), p.getZ());
		d.addTag(TAG);
		d.addTag(slotTag);
		level.addFreshEntity(d);
		Display.BlockDisplay old = bombs.put(p, d);
		if (old != null) old.discard();
	}

	private void startFill(BlockPos p, BlockState look, int fillTicks) {
		Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, level);
		((BlockDisplayAccessor) d).goldgrabber$setBlockState(look);
		DisplayAccessor a = (DisplayAccessor) d;
		a.goldgrabber$setTransformation(new Transformation(
				new Vector3f(), new Quaternionf(), new Vector3f(1f, 0.02f, 1f), new Quaternionf()));
		a.goldgrabber$setTransformationInterpolationDuration(Math.max(1, fillTicks - 2));
		d.setPos(p.getX(), p.getY(), p.getZ());
		d.addTag(TAG);
		d.addTag(slotTag);
		level.addFreshEntity(d);
		Display.BlockDisplay old = fills.put(p, d);
		if (old != null) old.discard();
		fillAge.put(p, 0);
	}

	private void clearCrack(BlockPos p) {
		if (cracks.remove(p) != null) level.destroyBlockProgress(breakerId(p), p, -1);
	}

	private int breakerId(BlockPos p) {
		return breakerBase + (p.getY() - geo.bottom()) * 64 + (p.getX() - geo.left());
	}

	private void burst(BlockPos p, BlockState look, int count) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, look),
				p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.6, count, 0.3, 0.3, 0.2, 0.05);
	}

	private void puff(BlockPos p, int count) {
		level.sendParticles(ParticleTypes.POOF, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.6,
				count, 0.25, 0.3, 0.15, 0.02);
	}

	private void sound(BlockPos p, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, p, sound, SoundSource.BLOCKS, volume, pitch);
	}
}
