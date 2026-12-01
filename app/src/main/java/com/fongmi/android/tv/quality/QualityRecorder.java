package com.fongmi.android.tv.quality;

import com.fongmi.android.tv.bean.Flag;
import com.fongmi.android.tv.bean.Site;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 本项目新写的胶水层：把 FongMi 的播放/搜索流程接到移植自 Summer TV 的
 * {@link SiteQualityStore} 上。
 *
 * <p>记录：点播控制器每次发起播放时调 {@link #playStart} 登记本次尝试（站点+线路），
 * 播放器首次就绪（STATE_READY）记成功与起播耗时，致命错误记失败；直播不经过点播
 * 控制器，不会登记，也就不会被误记。
 *
 * <p>应用：详情页线路按线路分排序（稳定排序，未测线路保持原序），兜底搜索的站点
 * 按站点分排序并跳过冷却中的站点（全部冷却时退回全量排序，避免无源可搜）。
 */
public final class QualityRecorder {

    private static volatile String attemptSiteKey;
    private static volatile String attemptLineKey;
    private static volatile long attemptStartMs;
    private static volatile boolean attemptPending;

    private QualityRecorder() {
    }

    public static void playStart(String siteKey, String flag) {
        if (siteKey == null || siteKey.isEmpty()) {
            attemptPending = false;
            return;
        }
        attemptSiteKey = siteKey;
        attemptLineKey = flag == null || flag.isEmpty() ? null : SiteQualityStore.lineKey(siteKey, flag);
        attemptStartMs = System.currentTimeMillis();
        attemptPending = true;
    }

    public static void onReady() {
        if (!attemptPending) return;
        attemptPending = false;
        long latency = Math.max(0, System.currentTimeMillis() - attemptStartMs);
        SiteQualityStore.recordSuccess(attemptSiteKey, latency);
        if (attemptLineKey != null) SiteQualityStore.recordSuccess(attemptLineKey, latency);
    }

    public static void onError() {
        if (!attemptPending) return;
        attemptPending = false;
        SiteQualityStore.recordFailure(attemptSiteKey);
        if (attemptLineKey != null) SiteQualityStore.recordFailure(attemptLineKey);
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
