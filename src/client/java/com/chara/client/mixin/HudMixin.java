package com.chara.client.mixin;

import com.chara.client.HudModeManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HUD 相关注入：接管 F1 切换，并在智能模式下控制 HUD 的隐藏与滑动。
 *
 * <p>智能模式不会取消整个 Hud.extractRenderState，而是只拦各个 HUD 元素的绘制调用。
 * 这样暗角、细雪冰霜、传送门、反胃、望远镜等镜头特效（extractCameraOverlays）
 * 以及睡觉淡入淡出（extractSleepOverlay）始终按原版绘制，既不会消失，也不会跟着 HUD 平移。</p>
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	/** 原版 HUD 是否隐藏；在第三模式下必须保持 false，否则第一人称双手和镜头特效也会被隐藏。 */
	@Shadow
	private boolean isHidden;

	/** 延迟执行的音频字幕绘制任务，隐藏阶段需要清空，避免上一帧残留的任务继续绘制。 */
	@Shadow
	private Runnable deferredSubtitles;

	/**
	 * 原版 F1 会在 Gui.handleKeybinds() 中调用 Hud.toggle()。
	 * 这里拦截该调用，把“显示/隐藏”两态切换改成三态循环：
	 * 只有全隐藏模式才把 isHidden 置为 true；默认和智能模式都保持双手可见。
	 */
	@Inject(method = "toggle", at = @At("HEAD"), cancellable = true)
	private void betterF1DynamicHud$cycleMode(CallbackInfo ci) {
		HudModeManager.cycle();
		this.isHidden = HudModeManager.getMode() == HudModeManager.MODE_HIDDEN;
		ci.cancel();
	}

	/** 每次提取 HUD 渲染状态前，先推进智能模式的动画进度。 */
	@Inject(method = "extractRenderState", at = @At("HEAD"))
	private void betterF1DynamicHud$beforeExtract(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (HudModeManager.getMode() == HudModeManager.MODE_SMART) {
			HudModeManager.updateAnimation();
		}
	}

	/**
	 * 统一包装单个 HUD 元素的绘制：
	 * 普通模式下原样调用；智能模式下隐藏阶段直接跳过，显示阶段先在平移后的位姿中绘制再恢复矩阵。
	 * 镜头特效和睡觉遮罩不经过这里，因此始终固定在原位并正常显示。
	 */
	@Unique
	private void betterF1DynamicHud$renderHudPart(Object target, GuiGraphicsExtractor graphics, Operation<Void> original) {
		if (HudModeManager.getMode() == HudModeManager.MODE_SMART) {
			if (!HudModeManager.isRevealed()) {
				return;
			}
			graphics.pose().pushMatrix();
			graphics.pose().translate(0.0F, HudModeManager.getSlideOffsetY());
			try {
				original.call(target, graphics);
			} finally {
				graphics.pose().popMatrix();
			}
			return;
		}
		original.call(target, graphics);
	}

	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractCrosshair(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void betterF1DynamicHud$wrapCrosshair(Hud hud, GuiGraphicsExtractor graphics, Operation<Void> original) {
		betterF1DynamicHud$renderHudPart(hud, graphics, original);
	}

	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractHotbarAndDecorations(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void betterF1DynamicHud$wrapHotbar(Hud hud, GuiGraphicsExtractor graphics, Operation<Void> original) {
		betterF1DynamicHud$renderHudPart(hud, graphics, original);
	}

	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractEffects(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void betterF1DynamicHud$wrapEffects(Hud hud, GuiGraphicsExtractor graphics, Operation<Void> original) {
		betterF1DynamicHud$renderHudPart(hud, graphics, original);
	}

	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractBossOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void betterF1DynamicHud$wrapBossOverlay(Hud hud, GuiGraphicsExtractor graphics, Operation<Void> original) {
		betterF1DynamicHud$renderHudPart(hud, graphics, original);
	}

	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractDemoOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void betterF1DynamicHud$wrapDemoOverlay(Hud hud, GuiGraphicsExtractor graphics, Operation<Void> original) {
		betterF1DynamicHud$renderHudPart(hud, graphics, original);
	}

	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void betterF1DynamicHud$wrapScoreboard(Hud hud, GuiGraphicsExtractor graphics, Operation<Void> original) {
		betterF1DynamicHud$renderHudPart(hud, graphics, original);
	}

	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractOverlayMessage(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void betterF1DynamicHud$wrapOverlayMessage(Hud hud, GuiGraphicsExtractor graphics, Operation<Void> original) {
		betterF1DynamicHud$renderHudPart(hud, graphics, original);
	}

	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractTitle(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void betterF1DynamicHud$wrapTitle(Hud hud, GuiGraphicsExtractor graphics, Operation<Void> original) {
		betterF1DynamicHud$renderHudPart(hud, graphics, original);
	}

	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractChat(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void betterF1DynamicHud$wrapChat(Hud hud, GuiGraphicsExtractor graphics, Operation<Void> original) {
		betterF1DynamicHud$renderHudPart(hud, graphics, original);
	}

	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V")
	)
	private void betterF1DynamicHud$wrapTabList(PlayerTabOverlay tabList, GuiGraphicsExtractor graphics, Operation<Void> original) {
		betterF1DynamicHud$renderHudPart(tabList, graphics, original);
	}

	/**
	 * 字幕使用延迟绘制（extractDeferredSubtitles），无法在调用处直接套位姿矩阵；
	 * 这里只在智能模式隐藏阶段跳过绘制并清空待执行任务，显示阶段保持原样。
	 */
	@WrapOperation(
			method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractSubtitleOverlay(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Z)V")
	)
	private void betterF1DynamicHud$wrapSubtitles(Hud hud, GuiGraphicsExtractor graphics, boolean defer, Operation<Void> original) {
		if (HudModeManager.getMode() == HudModeManager.MODE_SMART && !HudModeManager.isRevealed()) {
			this.deferredSubtitles = null;
			return;
		}
		original.call(hud, graphics, defer);
	}

	/**
	 * F3 调试信息不在 extractRenderState 中绘制，单独在这里拦截：
	 * 智能模式处于隐藏阶段时一并隐藏调试覆盖层。
	 */
	@Inject(method = "extractDebugOverlay", at = @At("HEAD"), cancellable = true)
	private void betterF1DynamicHud$hideDebugOverlay(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (HudModeManager.getMode() == HudModeManager.MODE_SMART && !HudModeManager.isRevealed()) {
			ci.cancel();
		}
	}
}
