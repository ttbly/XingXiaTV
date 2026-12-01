package com.fongmi.android.tv.quality;

import com.fongmi.android.tv.bean.Flag;
import com.fongmi.android.tv.bean.Site;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 本项目新写的胶水层：把底座的播放流程接到移植自 Summer TV 的
 * {@link SiteQualityStore} 上。
 *
 * <p>分工：站点级的搜索/详情/播放健康度与站点排序，底座已有 SiteHealthStore
 * 负责，本类不重复记录；本类只做底座缺的<b>线路级</b>质量——每次点播解析
 * （SiteApi.playerContent）登记本次尝试的线路，播放器首次就绪（STATE_READY）
 * 记成功与起播耗时，终局错误（PlayerManager 内部重试全部用尽后回调 onError 处）
 * 记失败。直播不经过点播解析，不会登记，也就不会被误记；登记超过
 * {@link #MAX_ATTEMPT_MS} 未见结果的尝试视为过期丢弃，避免误记到下一次播放上。
 *
 * <p>应用：详情页线路按线路分排序（稳定排序，未测线路保持原序）。
 * {@link #orderSites} 为二期探源预留，本期不接线（站点排序由底座负责）。
 */
public final class QualityRecorder {

    private static final long MAX_ATTEMPT_MS = 120_000;

    private static volatile String attemptLineKey;
    private static volatile long attemptStartMs;
    private static volatile boolean attemptPending;

    private QualityRecorder() {
    }

    public static void playStart(String siteKey, String flag) {
        if (siteKey == null || siteKey.isEmpty() || flag == null || flag.isEmpty()) {
            attemptPending = false;
            return;
        }
        attemptLineKey = SiteQualityStore.lineKey(siteKey, flag);
        attemptStartMs = System.currentTimeMillis();
        attemptPending = true;
    }

    public static void onReady() {
        if (!attemptPending) return;
        attemptPending = false;
        long latency = Math.max(0, System.currentTimeMillis() - attemptStartMs);
        if (latency > MAX_ATTEMPT_MS) return;
        SiteQualityStore.recordSuccess(attemptLineKey, latency);
    }

    public static void onError() {
        if (!attemptPending) return;
        attemptPending = false;
        if (System.currentTimeMillis() - attemptStartMs > MAX_ATTEMPT_MS) return;
        SiteQualityStore.recordFailure(attemptLineKey);
    }

    /** 详情页线路按质量分从高到低稳定排序：详情展示顺序与自动兜底的换线顺序都受益。 */
    public static void sortFlags(String siteKey, List<Flag> flags) {
        if (siteKey == null || siteKey.isEmpty() || flags == null || flags.size() < 2) return;
        flags.sort(Comparator.comparingDouble((Flag f) -> SiteQualityStore.score(SiteQualityStore.lineKey(siteKey, f.getFlag()))).reversed());
    }

    /** 兜底搜索站点按质量分排序，并跳过处于冷却期的站点；全部冷却时退回全量排序。 */
    public static List<Site> orderSites(List<Site> sites) {
        if (sites == null || sites.size() < 2) return sites;
        List<Site> open = new ArrayList<>();
        for (Site site : sites) if (!SiteQualityStore.isSearchCircuitOpen(site.getKey())) open.add(site);
        List<Site> base = open.isEmpty() ? new ArrayList<>(sites) : open;
        base.sort(Comparator.comparingDouble((Site s) -> SiteQualityStore.score(s.getKey())).reversed());
        return base;
    }
}
