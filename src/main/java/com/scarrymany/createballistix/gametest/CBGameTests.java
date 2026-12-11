package com.scarrymany.createballistix.gametest;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.explosion.BallistixExplosion;
import com.scarrymany.createballistix.content.launch.LaunchPadBlock;
import com.scarrymany.createballistix.content.launch.LaunchSite;
import com.scarrymany.createballistix.content.launch.PadPart;
import com.scarrymany.createballistix.content.rocket.LiquidFuelTankBlockEntity;
import com.scarrymany.createballistix.content.rocket.RocketBlueprint;
import com.scarrymany.createballistix.content.rocket.RocketError;
import com.scarrymany.createballistix.content.rocket.RocketValidator;
import com.scarrymany.createballistix.content.rocket.SolidRocketMotorBlock;
import com.scarrymany.createballistix.content.rocket.SolidRocketMotorBlock.Fill;
import com.scarrymany.createballistix.content.rocket.WarheadType;
import com.scarrymany.createballistix.registry.CBBlocks;
import com.scarrymany.createballistix.registry.CBFluids;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * In-world tests, run with {@code ./gradlew runGameTestServer}. They use the 9x12x9 "platform" structure
 * (data/create_ballistix/structure/platform.nbt, written by tools/gen_ponder_schematics.py): a floor at y=0 and air
 * above. The flight model itself is covered by the plain JUnit tests under src/test.
 */
@GameTestHolder(CreateBallistix.MOD_ID)
@PrefixGameTestTemplate(false)
public class CBGameTests {
	private static final String PLATFORM = "platform";
	private static final BlockPos PAD = new BlockPos(4, 1, 4);

	private static void buildPad(GameTestHelper h) {
		for (PadPart part : PadPart.values()) {
			BlockPos offset = PAD.subtract(part.center(BlockPos.ZERO));
			h.setBlock(offset, CBBlocks.LAUNCH_PAD.getDefaultState().setValue(LaunchPadBlock.PART, part));
		}
	}

	private static BlockState motor(Fill fill) {
		return CBBlocks.SOLID_ROCKET_MOTOR.getDefaultState().setValue(SolidRocketMotorBlock.FILL, fill);
	}

	private static void stack(GameTestHelper h, BlockState... segments) {
		for (int i = 0; i < segments.length; i++)
			h.setBlock(PAD.above(1 + i), segments[i]);
	}

	private static RocketBlueprint scan(GameTestHelper h) {
		return RocketValidator.scan(h.getLevel(), h.absolutePos(PAD.above()), 24);
	}

	private static BlockState state(Block block) {
		return block.defaultBlockState();
	}

	@GameTest(template = PLATFORM)
	public static void solidRocketIsReady(GameTestHelper h) {
		buildPad(h);
		stack(h, motor(Fill.CURED), state(CBBlocks.FIN_SECTION.get()), state(CBBlocks.HE_WARHEAD.get()),
			state(CBBlocks.NOSE_CONE.get()));
		RocketBlueprint bp = scan(h);
		h.assertTrue(bp.valid(), "expected a valid rocket, got " + bp.errors);
		h.assertTrue(bp.height() == 4, "expected 4 segments, got " + bp.height());
		h.assertTrue(bp.warhead() == WarheadType.HIGH_EXPLOSIVE, "wrong warhead " + bp.warhead());
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void uncuredMotorBlocksLaunch(GameTestHelper h) {
		buildPad(h);
		stack(h, motor(Fill.UNCURED), state(CBBlocks.HE_WARHEAD.get()), state(CBBlocks.NOSE_CONE.get()));
		RocketBlueprint bp = scan(h);
		h.assertTrue(bp.errors.contains(RocketError.UNCURED_MOTOR), "expected UNCURED_MOTOR, got " + bp.errors);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void warheadBelowEngineIsRejected(GameTestHelper h) {
		buildPad(h);
		stack(h, state(CBBlocks.HE_WARHEAD.get()), motor(Fill.CURED), state(CBBlocks.NOSE_CONE.get()));
		RocketBlueprint bp = scan(h);
		h.assertFalse(bp.valid(), "a warhead at the bottom must not validate");
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void twoWarheadsAreRejected(GameTestHelper h) {
		buildPad(h);
		stack(h, motor(Fill.CURED), state(CBBlocks.HE_WARHEAD.get()), state(CBBlocks.CLUSTER_WARHEAD.get()));
		RocketBlueprint bp = scan(h);
		h.assertTrue(bp.errors.contains(RocketError.MULTIPLE_WARHEADS), "expected MULTIPLE_WARHEADS, got " + bp.errors);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void liquidRocketNeedsFuel(GameTestHelper h) {
		buildPad(h);
		stack(h, state(CBBlocks.LIQUID_ROCKET_ENGINE.get()), state(CBBlocks.LIQUID_FUEL_TANK.get()),
			state(CBBlocks.LIQUID_FUEL_TANK.get()), state(CBBlocks.FIN_SECTION.get()), state(CBBlocks.HE_WARHEAD.get()));
		RocketBlueprint empty = scan(h);
		h.assertTrue(empty.errors.contains(RocketError.NO_FUEL), "expected NO_FUEL, got " + empty.errors);

		for (int y = 2; y <= 3; y++)
			if (h.getBlockEntity(PAD.above(y)) instanceof LiquidFuelTankBlockEntity tank)
				tank.setFuel(new FluidStack((Fluid) CBFluids.ROCKET_FUEL.getSource(), 4000));
		RocketBlueprint fuelled = scan(h);
		h.assertTrue(fuelled.totalFuel() == 8000, "expected 8000 mB, got " + fuelled.totalFuel());
		h.assertFalse(fuelled.errors.contains(RocketError.NO_FUEL), "still NO_FUEL after fuelling");
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void controllerFindsTheNearestPad(GameTestHelper h) {
		buildPad(h);
		BlockPos controller = new BlockPos(8, 1, 8);
		h.setBlock(controller, CBBlocks.LAUNCH_CONTROLLER.getDefaultState());
		BlockPos found = LaunchSite.findPad(h.getLevel(), h.absolutePos(controller));
		h.assertTrue(h.absolutePos(PAD).equals(found), "expected pad at " + h.absolutePos(PAD) + ", found " + found);
		h.succeed();
	}

	@GameTest(template = PLATFORM, timeoutTicks = 200)
	public static void blastBreaksStoneButNotProtectedBlocks(GameTestHelper h) {
		BlockPos stone = new BlockPos(4, 1, 4);
		BlockPos bedrockLike = new BlockPos(4, 1, 6);
		h.setBlock(stone, Blocks.STONE);
		h.setBlock(bedrockLike, Blocks.REINFORCED_DEEPSLATE);
		Vec3 at = Vec3.atCenterOf(h.absolutePos(stone)).add(0, 1, 0);
		BallistixExplosion.explode(h.getLevel(), at, 3, BallistixExplosion.Mode.BLAST, null, WarheadType.HIGH_EXPLOSIVE);
		h.succeedWhen(() -> {
			h.assertBlockNotPresent(Blocks.STONE, stone);
			h.assertBlockPresent(Blocks.REINFORCED_DEEPSLATE, bedrockLike);
		});
	}
}
