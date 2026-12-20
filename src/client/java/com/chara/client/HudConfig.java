package com.chara.client;

import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;

/**
 * 模组配置项，由 Cloth Config 保存为 config/better-f1-dynamic-hud.json。
 * 字段名即 JSON 键名；每个选项都会自动显示在配置界面中。
 */
@Config(name = BetterF1DynamicHUDClient.MOD_ID)
public class HudConfig implements ConfigData {
	/** 切换手持物品后，HUD 保持显示多久再消失（毫秒），范围 100-30000。 */
	@ConfigEntry.Gui.Tooltip
	public int stayTimeMs = 2000;

	/** 上浮/下浮的滑动距离（GUI 像素），范围 1-200。 */
	@ConfigEntry.Gui.Tooltip
	public int slideDistance = 20;

	/** HUD 上浮（出现）的速度（像素/秒），范围 20-2000。 */
	@ConfigEntry.Gui.Tooltip
	public int showSpeed = 160;

	/** HUD 下浮（消失）的速度（像素/秒），范围 20-2000。 */
	@ConfigEntry.Gui.Tooltip
	public int hideSpeed = 120;

	/**
	 * 读取或修改配置文件后，把数值限制到合法范围内，避免手动改 JSON 写错导致异常。
	 */
	@Override
	public void validatePostLoad() {
		stayTimeMs = clamp(stayTimeMs, 100, 30000);
		slideDistance = clamp(slideDistance, 1, 200);
		showSpeed = clamp(showSpeed, 20, 2000);
		hideSpeed = clamp(hideSpeed, 20, 2000);
	}

	/** 把 value 限制在 [min, max] 区间内。 */
	private static int clamp(int value, int min, int max) {
		return Math.max(min, Math.min(max, value));
	}
}
