package com.chara.client.mixin;

import com.chara.client.HudModeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HUD 相关注入：接管 F1 切换，并在智能模式下控制 HUD 的隐藏与滑动。
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	/** 原版 HUD 是否隐藏；在第三模式下必须保持 false，否则第一人称双手也会被隐藏。 */
	@Shadow
	private boolean isHidden;

	/** 本帧是否已经压入过位姿矩阵，用于在方法返回时成对弹出。 */
	@Unique
	private boolean betterF1DynamicHud$posePushed;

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

	/**
	 * 在 HUD 开始渲染（提取渲染状态）前介入智能模式：
	 * 隐藏阶段直接取消整个 HUD 的渲染，但把 GuiRenderState.isHudHidden 保持为 false 以保留双手；
	 * 显示阶段的位移不在这里处理，而是放到全屏镜头特效之后（见 beginSlide）。
	 */
	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void betterF1DynamicHud$beforeExtract(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		this.betterF1DynamicHud$posePushed = false;
		// 非智能模式保持原版行为
		if (HudModeManager.getMode() != HudModeManager.MODE_SMART) {
			return;
		}

		HudModeManager.updateAnimation();
		if (!HudModeManager.isRevealed()) {
			// 取消 HUD 绘制，同时确保双手仍会渲染（双手的渲染依赖 isHudHidden == false）
			Minecraft minecraft = Minecraft.getInstance();
			minecraft.gameRenderer.gameRenderState().guiRenderState.isHudHidden = false;
			ci.cancel();
		}
	}

	/**
	 * 在准星开始绘制前压入位姿矩阵并加上纵向偏移。
	 * 原版 extractRenderState 会先调用 extractCameraOverlays() 绘制暗角、传送门、反胃、望远镜等
	 * 全屏镜头特效；这些全屏纹理不能跟着 HUD 平移，否则边缘会露出淡色弧线/色差，
	 * 所以从这里（镜头特效之后）才开始平移。
	 */
	@Inject(
			method = "extractRenderState",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/gui/Hud;extractCrosshair(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
					shift = At.Shift.BEFORE
			)
	)
	private void betterF1DynamicHud$beginSlide(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (HudModeManager.getMode() != HudModeManager.MODE_SMART || !HudModeManager.isRevealed()) {
			return;
		}
		graphics.pose().pushMatrix();
		graphics.pose().translate(0.0F, HudModeManager.getSlideOffsetY());
		this.betterF1DynamicHud$posePushed = true;
	}

	/** HUD 渲染结束（或提前返回）后恢复位姿矩阵，避免影响后续界面渲染。 */
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void betterF1DynamicHud$afterExtract(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (this.betterF1DynamicHud$posePushed) {
			graphics.pose().popMatrix();
			this.betterF1DynamicHud$posePushed = false;
		}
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
