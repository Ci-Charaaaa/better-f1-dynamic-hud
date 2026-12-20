package com.chara.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * 三种 F1 模式的客户端状态与动画计算。
 *
 * <ul>
 *   <li>MODE_DEFAULT：原版默认，显示 HUD 和双手。</li>
 *   <li>MODE_HIDDEN：原版 F1，隐藏 HUD 和双手。</li>
 *   <li>MODE_SMART：保留双手，平时隐藏 HUD；切换快捷栏物品时 HUD 上浮显示，
 *       停留一段时间后下浮消失。</li>
 * </ul>
 */
public final class HudModeManager {
	/** 默认模式：HUD 与双手都显示。 */
	public static final int MODE_DEFAULT = 0;
	/** 全隐藏模式：HUD 与双手都隐藏（原版 F1）。 */
	public static final int MODE_HIDDEN = 1;
	/** 智能模式：保留双手，HUD 按需浮现。 */
	public static final int MODE_SMART = 2;
	private static final int MODE_COUNT = 3;

	/** 当前模式，初始为默认模式。 */
	private static int mode = MODE_DEFAULT;
	/** 智能模式 HUD 的显示进度：0 表示完全隐藏/沉在下方，1 表示完全显示在正常位置。 */
	private static float reveal = 0.0F;
	/** 是否处于“触发后保持显示”的阶段；false 时开始下浮消失。 */
	private static boolean holding = false;
	/** 保持显示阶段的结束时间（System.nanoTime()）。 */
	private static long hideAtNanos = 0L;
	/** 上一帧的时间戳，用于按真实帧间隔推进动画。 */
	private static long lastFrameNanos = 0L;
	/** 上一 tick 记录的快捷栏选中槽位，-1 表示尚未记录。 */
	private static int lastHotbarSlot = -1;

	private HudModeManager() {
	}

	/** 返回当前模式。 */
	public static int getMode() {
		return mode;
	}

	/** 切换到下一个模式，并重置动画与槽位记录。 */
	public static void cycle() {
		mode = (mode + 1) % MODE_COUNT;
		reveal = 0.0F;
		holding = false;
		hideAtNanos = 0L;
		lastFrameNanos = System.nanoTime();
		lastHotbarSlot = -1;
	}

	/**
	 * 每个客户端 tick 调用一次。
	 * 通过轮询快捷栏选中槽位，可以统一捕捉滚轮滚动、数字键 1-9 以及其他切换手持物品的方式。
	 */
	public static void onClientTick() {
		// 只有智能模式需要检测手持物品切换
		if (mode != MODE_SMART) {
			lastHotbarSlot = -1;
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (player == null) {
			lastHotbarSlot = -1;
			return;
		}
		int slot = player.getInventory().getSelectedSlot();
		// 槽位发生变化（且不是首次记录）时，重新触发浮现并刷新停留计时
		if (lastHotbarSlot != -1 && slot != lastHotbarSlot) {
			holding = true;
			hideAtNanos = System.nanoTime() + BetterF1DynamicHUDClient.config().stayTimeMs * 1_000_000L;
		}
		lastHotbarSlot = slot;
	}

	/**
	 * 推进 HUD 上浮/下浮动画。
	 * 使用真实帧间隔计算，因此配置的速度单位是像素/秒，不受帧率影响。
	 */
	public static void updateAnimation() {
		long now = System.nanoTime();
		if (mode != MODE_SMART) {
			reveal = 0.0F;
			holding = false;
			lastFrameNanos = now;
			return;
		}
		if (lastFrameNanos == 0L) {
			lastFrameNanos = now;
			return;
		}
		// 帧间隔限制在 0.1 秒以内，避免切屏或卡顿后 HUD 瞬间跳变
		float deltaSeconds = Math.min((now - lastFrameNanos) / 1_000_000_000.0F, 0.1F);
		lastFrameNanos = now;

		HudConfig config = BetterF1DynamicHUDClient.config();
		// 停留时间结束，进入下浮阶段
		if (holding && now >= hideAtNanos) {
			holding = false;
		}

		float distance = Math.max(1, config.slideDistance);
		if (holding) {
			// 按 showSpeed（像素/秒）上浮
			reveal = Math.min(1.0F, reveal + (config.showSpeed / distance) * deltaSeconds);
		} else {
			// 按 hideSpeed（像素/秒）下浮
			reveal = Math.max(0.0F, reveal - (config.hideSpeed / distance) * deltaSeconds);
		}
	}

	/** 智能模式下 HUD 是否处于可见状态（进度大于 0）。 */
	public static boolean isRevealed() {
		return mode == MODE_SMART && reveal > 0.0F;
	}

	/** 当前 HUD 的纵向偏移（GUI 单位）：正值表示位置偏下，即上浮的起点。 */
	public static float getSlideOffsetY() {
		return (1.0F - reveal) * BetterF1DynamicHUDClient.config().slideDistance;
	}
}
