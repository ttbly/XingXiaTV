package com.fongmi.android.tv.api.config;

import com.fongmi.android.tv.bean.Config;

/**
 * 本项目预置的默认配置。
 *
 * <p>底座（FongMi/TV）本身不带任何配置，首次启动是空壳。本项目在
 * {@link VodConfig#init()} 时检查：本地若没有任何点播配置，就写入这一条
 * 默认配置，指向托管在本项目仓库内的 {@code config/default.json}，做到开箱即用。
 * 用户在设置里添加、切换或删除配置后，本方法不再干预（列表非空即跳过），
 * 设置入口与上游行为保持一致。
 *
 * <p>仓库地址中的 {@code REPO_PLACEHOLDER} 在项目正式发布时替换为真实仓库名。
 */
public class DefaultConfig {

    public static final String NAME = "默认配置";
    public static final String URL = "https://raw.githubusercontent.com/ttbly/REPO_PLACEHOLDER/main/config/default.json";

    public static void ensure() {
        if (Config.getAll(BaseConfig.VOD).isEmpty()) Config.create(BaseConfig.VOD, URL, NAME);
    }
}
