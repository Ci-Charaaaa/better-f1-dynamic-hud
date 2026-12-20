package com.chara.client;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigHolder;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.api.ClientModInitializer;

/**
 * 客户端入口：负责注册并加载模组配置。
 */
public final class BetterF1DynamicHUDClient implements ClientModInitializer {
	/** 模组 ID，同时用于配置文件名和翻译键前缀。 */
	public static final String MOD_ID = "better-f1-dynamic-hud";

	/** Cloth Config 提供的配置持有者。 */
	private static ConfigHolder<HudConfig> configHolder;

	@Override
	public void onInitializeClient() {
		// 注册配置：AutoConfig 会自动读写 config/better-f1-dynamic-hud.json，并生成 Cloth Config 配置界面。
		configHolder = AutoConfig.register(HudConfig.class, GsonConfigSerializer::new);
		// 立即调用一次，确保启动时就把配置文件读入内存。
		configHolder.getConfig();
	}

	/** 获取当前配置；配置尚未初始化时返回一份默认配置。 */
	public static HudConfig config() {
		if (configHolder == null) {
			return new HudConfig();
		}
		return configHolder.getConfig();
	}

	/** 获取配置持有者，便于外部触发保存或重新加载。 */
	public static ConfigHolder<HudConfig> configHolder() {
		return configHolder;
	}
}
