package com.fongmi.android.tv.api.config;

import com.fongmi.android.tv.bean.Config;

/**
 * 本项目预置的默认配置。
 *
 * <p>底座（webhtv）本身不带任何配置，首次启动是空壳。本项目在
 * {@link VodConfig#init()} 时检查：本地若没有任何点播配置，就写入这一条
 * 默认配置，指向用户自己的配置仓库 tbapi1 中的 FTY（饭太硬）配置，做到开箱即用。
 * FTY 的 spider.jar 与 api.json 同目录，相对路径可直接解析；其配置内自带
 * lives 列表，底座会在解析点播配置时按标准流程同步为直播配置。
 * 用户在设置里添加、切换或删除配置后，本方法不再干预（列表非空即跳过），
 * 设置入口与上游行为保持一致。
 */
public class DefaultConfig {

    public static final String NAME = "默认配置";
    public static final String URL = "https://raw.githubusercontent.com/ttbly/tbapi1/refs/heads/main/FTY/api.json";

    public static void ensure() {
        if (Config.getAll(BaseConfig.VOD).isEmpty()) Config.create(BaseConfig.VOD, URL, NAME);
    }
}
