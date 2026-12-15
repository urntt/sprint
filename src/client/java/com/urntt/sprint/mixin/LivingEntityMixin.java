package com.urntt.sprint.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.sprint.SprintRules;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Changes the local player's sprinting movement: its speed and the direction of the sprint-jump boost. Vanilla
 * sprinting multiplies the acceleration on the ground and in the air by 1.3 and adds a forward boost to a jump.
 * Multiplying both the acceleration and the boost by the sprint speed's factor multiplies the horizontal movement of
 * sprinting and sprint jumping by exactly that factor, and leaves the vertical movement alone. Swimming, gliding,
 * creative flight, riding, and every other entity stay vanilla.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	/**
	 * Sprint speed: scales the acceleration of walking on the ground and of moving in the air. Vanilla reads it only
	 * here, from {@code travelInAir}; swimming and gliding have their own movement methods.
	 */
	@ModifyExpressionValue(method = "handleRelativeFrictionAndCalculateMovement",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/entity/LivingEntity;getFrictionInfluencedSpeed(F)F"))
	private float sprint$scaleSprintSpeed(final float speed) {
		if ((Object) this instanceof LocalPlayer player) {
			return (float) (speed * SprintRules.sprintSpeedFactor(player));
		}
		return speed;
	}

	/**
	 * Points the sprint-jump boost along the movement input and scales it with the sprint speed. Vanilla always pushes
	 * a sprinting entity forward when it jumps, which is right as long as only forward sprinting exists. When
	 * omnidirectional sprint or sprint in place keeps the local player sprinting without forward input, the boost
	 * follows the input direction instead, and jumping without any input gets no boost, so jumping in place does not
	 * drift forward. Forward sprint jumps at vanilla's speed and every other entity stay vanilla.
	 */
	@WrapOperation(method = "jumpFromGround",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/entity/LivingEntity;addDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
	private void sprint$alignSprintJumpBoost(final LivingEntity entity, final Vec3 boost, final Operation<Void> original) {
		if (!(entity instanceof LocalPlayer player)) {
			original.call(entity, boost);
			return;
		}
		double factor = SprintRules.sprintSpeedFactor(player);
		ClientInput input = player.input;
		if (input.hasForwardImpulse() || !SprintRules.allowsNonForwardSprint(input)) {
			original.call(entity, boost.scale(factor));
			return;
		}
		if (!SprintRules.isMoving(input)) {
			return;
		}

		// The vanilla boost points forward. Combining it with the same boost turned to the player's left (the input's
		// positive x, as in Entity.getInputVector) points it along the input while keeping its length.
		Vec2 direction = input.getMoveVector().normalized();
		Vec3 left = new Vec3(boost.z, 0.0, -boost.x);
		original.call(entity, boost.scale(direction.y).add(left.scale(direction.x)).scale(factor));
	}
}
