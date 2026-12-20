package com.chara.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import me.shedaniel.autoconfig.AutoConfigClient;

/**
 * Mod Menu 可选联动：装有 Mod Menu 时，在模组列表中提供“配置”按钮。
 * 没有安装 Mod Menu 时，此类不会被加载。
 */
public final class ModMenuIntegration implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		// 返回 Cloth Config / AutoConfig 自动生成的配置界面
		return parentScreen -> AutoConfigClient
				.getConfigScreen(HudConfig.class, parentScreen)
				.get();
	}
}
