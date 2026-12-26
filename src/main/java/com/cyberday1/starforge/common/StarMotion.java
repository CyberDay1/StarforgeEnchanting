package com.cyberday1.starforge.common;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Where the stars are, from the game time alone: every player sees the same, and nothing is sent or stored. */
public final class StarMotion {
    private StarMotion() {}

    /** Angles in radians: {@code orbit} around the table, {@code spin} in world space. {@code y} from the block's bottom. */
    public record Pose(float orbit, float y, float spin) {
        /** The renderer has already turned by the orbit angle to position the star. */
        public float localSpin() {
            return spin - orbit;
        }
    }

    public static Pose at(long time, float partial, int star) {
        double bob = Tuning.STAR_BOB * Math.sin(2 * Math.PI * turn(time, partial, Tuning.STAR_BOB_PERIOD, star));
        return new Pose(
            (float) (-2 * Math.PI * turn(time, partial, Tuning.STAR_ORBIT, star)),
            (float) (TableBlock.TOP / 16.0 + Tuning.STAR_HEIGHT + bob),
            (float) (2 * Math.PI * turn(time, partial, Tuning.STAR_SPIN, star)));
    }

    private static double turn(long time, float partial, int period, int star) {
        return (Math.floorMod(time, period) + (double) partial) / period + (double) star / Tuning.STARS;
    }

    /** False under any block the stars would poke into. */
    public static boolean hasRoom(BlockGetter level, BlockPos table) {
        BlockPos above = table.above();
        BlockState state = level.getBlockState(above);
        return !state.canOcclude() && state.getCollisionShape(level, above).isEmpty();
    }
}
