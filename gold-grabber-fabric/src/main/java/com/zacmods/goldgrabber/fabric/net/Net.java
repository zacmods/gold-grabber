package com.zacmods.goldgrabber.fabric.net;

import com.zacmods.goldgrabber.fabric.GoldGrabber;
import com.zacmods.goldgrabber.fabric.game.Sessions;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The three messages between client and server. */
public final class Net {
	private Net() {
	}

	/**
	 * Server to client: the player has entered a board (active) or left it. The center is the middle of
	 * the board in world coordinates, so the camera can orbit it.
	 */
	public record ViewPayload(boolean active, double cx, double cy, double cz, int width, int height)
			implements CustomPacketPayload {
		public static final Type<ViewPayload> TYPE = new Type<>(GoldGrabber.id("view"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ViewPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.BOOL, ViewPayload::active,
				ByteBufCodecs.DOUBLE, ViewPayload::cx,
				ByteBufCodecs.DOUBLE, ViewPayload::cy,
				ByteBufCodecs.DOUBLE, ViewPayload::cz,
				ByteBufCodecs.VAR_INT, ViewPayload::width,
				ByteBufCodecs.VAR_INT, ViewPayload::height,
				ViewPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Server to client: what the on-screen bar shows. */
	public record HudPayload(String levelName, int levelNumber, int levelCount, int goldLeft, int speed, String status,
			String held) implements CustomPacketPayload {
		public static final Type<HudPayload> TYPE = new Type<>(GoldGrabber.id("hud"));
		public static final StreamCodec<RegistryFriendlyByteBuf, HudPayload> CODEC = StreamCodec.of(
				(buf, p) -> {
					buf.writeUtf(p.levelName());
					buf.writeVarInt(p.levelNumber());
					buf.writeVarInt(p.levelCount());
					buf.writeVarInt(p.goldLeft());
					buf.writeVarInt(p.speed());
					buf.writeUtf(p.status());
					buf.writeUtf(p.held());
				},
				buf -> new HudPayload(buf.readUtf(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
						buf.readVarInt(), buf.readUtf(), buf.readUtf()));

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/**
	 * Client to server: a key went down or up. For {@link #MOVE}, value is a
	 * {@link com.zacmods.goldgrabber.core.Move} ordinal; for {@link #ACTION}, one of the action codes.
	 * The server checks everything itself.
	 */
	public record ControlPayload(int kind, int value, boolean pressed) implements CustomPacketPayload {
		public static final int MOVE = 0;
		public static final int ACTION = 1;

		public static final int LEAVE = 0;
		public static final int RESTART = 1;
		public static final int NEXT = 2;
		public static final int PREVIOUS = 3;
		public static final int FASTER = 4;
		public static final int SLOWER = 5;
		/** The screen lost focus: let go of every held key. */
		public static final int RELEASE_ALL = 6;

		public static final Type<ControlPayload> TYPE = new Type<>(GoldGrabber.id("control"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ControlPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, ControlPayload::kind,
				ByteBufCodecs.VAR_INT, ControlPayload::value,
				ByteBufCodecs.BOOL, ControlPayload::pressed,
				ControlPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/**
	 * One board character's exact position this tick (entity id, world position, facing) and what
	 * it's doing ({@link #POSE_STAND}, {@link #POSE_HANG}, {@link #POSE_CLIMB}).
	 */
	public record ActorPos(int id, double x, double y, double z, float yaw, int pose) {
		public static final int POSE_STAND = 0;
		public static final int POSE_HANG = 1;
		public static final int POSE_CLIMB = 2;

		public static final StreamCodec<RegistryFriendlyByteBuf, ActorPos> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, ActorPos::id,
				ByteBufCodecs.DOUBLE, ActorPos::x,
				ByteBufCodecs.DOUBLE, ActorPos::y,
				ByteBufCodecs.DOUBLE, ActorPos::z,
				ByteBufCodecs.FLOAT, ActorPos::yaw,
				ByteBufCodecs.VAR_INT, ActorPos::pose,
				ActorPos::new);
	}

	/**
	 * Server to client, every tick while playing: where the runner and guards are. The client moves
	 * them itself (see BoardInterpolation), in whatever motion style the player picked.
	 */
	public record ActorsPayload(List<ActorPos> actors) implements CustomPacketPayload {
		public static final Type<ActorsPayload> TYPE = new Type<>(GoldGrabber.id("actors"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ActorsPayload> CODEC =
				ActorPos.CODEC.apply(ByteBufCodecs.list()).map(ActorsPayload::new, ActorsPayload::actors);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Server to client: open the level select. Carries the names of the levels already cleared. */
	public record ArcadePayload(List<String> cleared) implements CustomPacketPayload {
		public static final Type<ArcadePayload> TYPE = new Type<>(GoldGrabber.id("arcade"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ArcadePayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), ArcadePayload::cleared,
				ArcadePayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Client to server: the player picked a level on the level select. */
	public record PlayPayload(int level) implements CustomPacketPayload {
		public static final Type<PlayPayload> TYPE = new Type<>(GoldGrabber.id("play"));
		public static final StreamCodec<RegistryFriendlyByteBuf, PlayPayload> CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, PlayPayload::level,
				PlayPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(ViewPayload.TYPE, ViewPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(HudPayload.TYPE, HudPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ActorsPayload.TYPE, ActorsPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ArcadePayload.TYPE, ArcadePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ControlPayload.TYPE, ControlPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PlayPayload.TYPE, PlayPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PlayPayload.TYPE,
				(payload, context) -> com.zacmods.goldgrabber.fabric.game.Progress.play(context.player(), payload.level()));
		ServerPlayNetworking.registerGlobalReceiver(ControlPayload.TYPE,
				(payload, context) -> Sessions.control(context.player(), payload));
	}
}
