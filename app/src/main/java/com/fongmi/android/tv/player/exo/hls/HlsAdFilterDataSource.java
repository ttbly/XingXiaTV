package com.fongmi.android.tv.player.exo.hls;

import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.media3.common.C;
import androidx.media3.datasource.BaseDataSource;
import androidx.media3.datasource.DataSource;
import androidx.media3.datasource.DataSpec;

import com.fongmi.android.tv.App;
import com.fongmi.android.tv.setting.Setting;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 在播放器数据层接入 Summer TV 的 HLS 强证据去广告过滤（{@link PlaylistFilter}）。
 *
 * <p>本类是本项目新写的胶水代码：包装上游 {@link DataSource}，仅当 URL 形如播放列表
 * （路径含 .m3u8 / .m3u）、且设置中的「智能去广」开启时，才把清单整体读入内存、
 * 过滤后回放给播放器；其余流量（分片、密钥、字幕等）原样透传，零改动。
 * 相对地址不做绝对化处理——Media3 会按清单自身 URL 解析，与上游行为一致。
 *
 * <p>已知取舍：缓冲模式下清单字节会被传输监听计两次（上游下载一次、本类回放一次），
 * 清单体积很小，对测速显示的影响可忽略。
 */
public final class HlsAdFilterDataSource extends BaseDataSource {

    private static final long MAX_PLAYLIST_BYTES = 8L * 1024 * 1024;

    private final DataSource upstream;

    private DataSpec dataSpec;
    private Uri uri;
    private Map<String, List<String>> responseHeaders = Collections.emptyMap();

    private boolean passthrough;
    private boolean upstreamOpen;
    private byte[] head;
    private int headPos;

    private HlsAdFilterDataSource(DataSource upstream) {
        super(true);
        this.upstream = upstream;
    }

    public static final class Factory implements DataSource.Factory {

        private static final AtomicBoolean RULES_INIT = new AtomicBoolean();

        private final DataSource.Factory upstreamFactory;

        public Factory(DataSource.Factory upstreamFactory) {
            this.upstreamFactory = upstreamFactory;
            if (RULES_INIT.compareAndSet(false, true)) {
                try {
                    HlsAdRules.init(App.get());
                } catch (Throwable ignored) {
                }
            }
        }

        @Override
        public DataSource createDataSource() {
            return new HlsAdFilterDataSource(upstreamFactory.createDataSource());
        }
    }

    @Override
    public long open(DataSpec spec) throws IOException {
        dataSpec = spec;
        uri = spec.uri;
        transferInitializing(spec);
        long upstreamLength = upstream.open(spec);
        upstreamOpen = true;
        try {
            responseHeaders = upstream.getResponseHeaders();
        } catch (Throwable ignored) {
            responseHeaders = Collections.emptyMap();
        }
        boolean partial = spec.position != 0 || (spec.length != C.LENGTH_UNSET && spec.length < 4096);
        if (partial || !Setting.isAdblock() || !isPlaylistUri(spec.uri)
                || (upstreamLength != C.LENGTH_UNSET && upstreamLength > MAX_PLAYLIST_BYTES)) {
            passthrough = true;
            transferStarted(spec);
            return upstreamLength;
        }
        // 缓冲模式：读完整个清单再过滤
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long total = 0;
        boolean overflow = false;
        int read;
        while ((read = upstream.read(buffer, 0, buffer.length)) != C.RESULT_END_OF_INPUT) {
            if (read > 0) {
                out.write(buffer, 0, read);
                total += read;
                if (total > MAX_PLAYLIST_BYTES) {
                    overflow = true;
                    break;
                }
            }
        }
        if (overflow) {
            // 清单异常大：不截断、不丢数据——已读部分作前缀，后续继续透传上游
            head = out.toByteArray();
            headPos = 0;
            transferStarted(spec);
            return upstreamLength;
        }
        upstream.close();
        upstreamOpen = false;
        byte[] raw = out.toByteArray();
        byte[] filtered = filter(raw, spec.uri.toString());
        head = filtered != null ? filtered : raw;
        headPos = 0;
        transferStarted(spec);
        return head.length;
    }

    @Nullable
    private byte[] filter(byte[] raw, String baseUrl) {
        try {
            String text = new String(raw, StandardCharsets.UTF_8);
            HlsAdRules.SiteRule rule = HlsAdRules.matchRule(null, baseUrl);
            List<String> hostRegex = HlsAdRules.getHostRegexRules(baseUrl);
            PlaylistFilter.FilterResult result = PlaylistFilter.filterPlaylist(text, baseUrl, rule, hostRegex, false);
            if (!result.modified) return null;
            return result.text.getBytes(StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isPlaylistUri(Uri uri) {
        if (uri == null) return false;
        String s = uri.toString().toLowerCase(java.util.Locale.ROOT);
        return s.contains(".m3u8") || s.contains(".m3u");
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        if (passthrough) return upstream.read(buffer, offset, length);
        if (head != null && headPos < head.length) {
            int toRead = Math.min(length, head.length - headPos);
            System.arraycopy(head, headPos, buffer, offset, toRead);
            headPos += toRead;
            bytesTransferred(toRead);
            return toRead;
        }
        if (upstreamOpen) return upstream.read(buffer, offset, length);
        return C.RESULT_END_OF_INPUT;
    }

    @Nullable
    @Override
    public Uri getUri() {
        Uri upstreamUri = upstreamOpen || passthrough ? upstream.getUri() : null;
        return upstreamUri != null ? upstreamUri : uri;
    }

    @Override
    public Map<String, List<String>> getResponseHeaders() {
        return responseHeaders;
    }

    @Override
    public void close() throws IOException {
        try {
            if (upstreamOpen) upstream.close();
        } finally {
            upstreamOpen = false;
            head = null;
            if (dataSpec != null) transferEnded();
            dataSpec = null;
        }
    }
}
