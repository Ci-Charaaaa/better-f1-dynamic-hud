package com.chara.client.mixin;

import com.chara.client.HudModeManager;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 客户端 tick 注入：每个 tick 结束时检查快捷栏选中槽位是否变化。
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void betterF1DynamicHud$tick(CallbackInfo ci) {
		HudModeManager.onClientTick();
	}
}
