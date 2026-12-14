package org.esradial.es.client.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.esradial.es.client.EsClientSessionRegistry;
import org.esradial.es.util.WeightedLruCache;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 带 GPU 显存预算与自动回收机制的统一动态纹理缓存。
 *
 * <p>统一取代 Espetro 中 8 套互不共享且永不调用 {@code TextureManager.release()} 的散装图片缓存；
 * 超出字节预算或客户端登出时自动在渲染线程释放底层 OpenGL 纹理句柄。</p>
 */
public final class EsTextureCache {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** 默认客户端动态图片显存预算：48 MiB。 */
    private static final long DEFAULT_MAX_BYTES = 48L * 1024L * 1024L;
    private static final AtomicInteger TEXTURE_SEQ = new AtomicInteger(1);

    private static final EsTextureCache INSTANCE = new EsTextureCache(DEFAULT_MAX_BYTES);

    private final WeightedLruCache<String, TextureHandle> cache;

    public record TextureHandle(ResourceLocation location, int width, int height, long estimatedBytes) { }

    public EsTextureCache(long maxBytes) {
        this.cache = new WeightedLruCache<>(maxBytes, (key, handle) -> releaseOnRenderThread(handle.location()));
    }

    public static EsTextureCache shared() {
        return INSTANCE;
    }

    public static void initializeSharedCleanup() {
        EsClientSessionRegistry.registerCleanup(INSTANCE::clearAll);
    }

    /** 按缓存键读取已上传的纹理句柄。 */
    @Nullable
    public TextureHandle get(String cacheKey) {
        return cacheKey == null ? null : cache.get(cacheKey);
    }

    /** 从本地文件读取并上传动态纹理（重复键直接命中缓存）。 */
    @Nullable
    public TextureHandle getOrLoadFile(String cacheKey, Path file) {
        TextureHandle existing = get(cacheKey);
        if (existing != null) {
            return existing;
        }
        if (file == null || !Files.isRegularFile(file)) {
            return null;
        }
        try (InputStream in = Files.newInputStream(file)) {
            return registerNativeImage(cacheKey, NativeImage.read(in));
        } catch (IOException error) {
            LOGGER.warn("[EsRadial] 加载动态纹理文件失败: {}", file, error);
            return null;
        }
    }

    /** 从 PNG/图像字节数组解码并上传动态纹理。 */
    @Nullable
    public TextureHandle getOrLoadBytes(String cacheKey, byte[] imageBytes) {
        TextureHandle existing = get(cacheKey);
        if (existing != null) {
            return existing;
        }
        if (imageBytes == null || imageBytes.length == 0) {
            return null;
        }
        try (InputStream in = new ByteArrayInputStream(imageBytes)) {
            return registerNativeImage(cacheKey, NativeImage.read(in));
        } catch (IOException error) {
            LOGGER.warn("[EsRadial] 解码动态纹理字节失败: {}", cacheKey, error);
            return null;
        }
    }

    /** 直接接管外部已解码的 {@link NativeImage} 并纳入 LRU 显存管理。 */
    public TextureHandle registerNativeImage(String cacheKey, NativeImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        long bytes = Math.max(4L, (long) w * (long) h * 4L);
        DynamicTexture dynamicTexture = new DynamicTexture(image);
        String prefix = "esradial_tex_" + TEXTURE_SEQ.getAndIncrement();
        ResourceLocation location = Minecraft.getInstance().getTextureManager().register(prefix, dynamicTexture);
        TextureHandle handle = new TextureHandle(location, w, h, bytes);
        cache.put(cacheKey, handle, bytes);
        return handle;
    }

    /** 清空全部缓存并释放全部 OpenGL 纹理对象。 */
    public void clearAll() {
        cache.clear();
    }

    public long usedBytes() {
        return cache.currentWeight();
    }

    public int count() {
        return cache.size();
    }

    private static void releaseOnRenderThread(ResourceLocation location) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getTextureManager() == null) {
            return;
        }
        if (mc.isSameThread()) {
            mc.getTextureManager().release(location);
        } else {
            mc.execute(() -> mc.getTextureManager().release(location));
        }
    }
}
