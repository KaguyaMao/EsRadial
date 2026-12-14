package org.esradial.es.client.radial;

import org.esradial.client.RadialMenuClientApi;
import org.esradial.client.RadialMenuData;

import javax.annotation.Nullable;

/**
 * 通用“短按触发普通操作 / 长按达到阈值呼出 EsRadial 轮盘”客户端按键状态机基类。
 *
 * <p>抽取 Espetro 5 套轮盘控制器与 EsPoints 标点轮盘重复实现的长按状态机
 * （{@code keyWasDown / heldTicks / ownsOverlay / consumedUntilRelease}），消除数百行样板代码。</p>
 */
public abstract class BaseHoldRadialController {
    private final String ownerId;
    private final int openDelayTicks;
    private final boolean confirmOnRelease;

    private boolean keyWasDown;
    private boolean ownsOverlay;
    private boolean consumedUntilRelease;
    private int heldTicks;

    protected BaseHoldRadialController(String ownerId, int openDelayTicks, boolean confirmOnRelease) {
        this.ownerId = ownerId;
        this.openDelayTicks = Math.max(0, openDelayTicks);
        this.confirmOnRelease = confirmOnRelease;
    }

    /** 返回热键当前是否处于按下态。 */
    protected abstract boolean isTriggerKeyDown();

    /** 返回当前场景是否允许开启本轮盘。 */
    protected abstract boolean canActivate();

    /** 构建要打开的轮盘菜单数据；返回 {@code null} 时取消打开。 */
    @Nullable
    protected abstract RadialMenuData buildRootMenu();

    /** 短按（按住时间不足阈值松开）时触发的可选回调。 */
    protected void onShortTap() { }

    /** 轮盘打开成功时回调。 */
    protected void onOpened() { }

    /** 轮盘关闭时回调。 */
    protected void onClosed() { }

    /** 每客户端 tick 结束阶段调用一次驱动状态机。 */
    public final void tick() {
        boolean keyDown = isTriggerKeyDown();
        if (!keyDown) {
            if (keyWasDown && !ownsOverlay && !consumedUntilRelease && heldTicks > 0 && heldTicks < openDelayTicks) {
                onShortTap();
            }
            if (ownsOverlay) {
                RadialMenuClientApi.close(ownerId);
                ownsOverlay = false;
            }
            keyWasDown = false;
            consumedUntilRelease = false;
            heldTicks = 0;
            return;
        }

        if (!canActivate()) {
            if (ownsOverlay) {
                RadialMenuClientApi.close(ownerId);
                ownsOverlay = false;
            }
            keyWasDown = true;
            consumedUntilRelease = true;
            return;
        }

        if (!keyWasDown) {
            keyWasDown = true;
            heldTicks = 0;
            consumedUntilRelease = false;
        }

        if (ownsOverlay) {
            if (!RadialMenuClientApi.isOwnedBy(ownerId)) {
                ownsOverlay = false;
                consumedUntilRelease = true;
            }
            return;
        }

        if (consumedUntilRelease) {
            return;
        }

        heldTicks++;
        if (heldTicks >= openDelayTicks) {
            RadialMenuData menu = buildRootMenu();
            if (menu == null) {
                consumedUntilRelease = true;
                return;
            }
            var options = new RadialMenuClientApi.OpenOptions(
                    ownerId,
                    this::isTriggerKeyDown,
                    confirmOnRelease,
                    reason -> {
                        ownsOverlay = false;
                        onClosed();
                    }
            );
            if (RadialMenuClientApi.open(menu, options)) {
                ownsOverlay = true;
                onOpened();
            } else {
                consumedUntilRelease = true;
            }
        }
    }

    /** 强制复位状态（客户端登出或死亡时调用）。 */
    public final void reset() {
        if (ownsOverlay) {
            RadialMenuClientApi.close(ownerId);
        }
        keyWasDown = false;
        ownsOverlay = false;
        consumedUntilRelease = false;
        heldTicks = 0;
    }

    public final boolean isOwningOverlay() {
        return ownsOverlay && RadialMenuClientApi.isOwnedBy(ownerId);
    }
}
