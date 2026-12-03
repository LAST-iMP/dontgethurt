package com.lastimp.dgh.common.menu;

import com.lastimp.dgh.common.PlatformService;
import com.lastimp.dgh.common.capability.bodyPart.base.AbstractVisibleBody;
import com.lastimp.dgh.common.capability.bodyPart.base.BodyCondition;
import com.lastimp.dgh.common.enums.BodyComponents;
import com.lastimp.dgh.common.network.message.OrganPageData;
import com.lastimp.dgh.common.utils.Utils;
import com.lastimp.dgh.common.container.IBackpackInventory;
import com.lastimp.dgh.common.container.IItemHandler;
import com.lastimp.dgh.common.capability.HealthCapability;
import com.lastimp.dgh.common.container.DynamicItemHandler;
import com.lastimp.dgh.common.container.DynamicSlot;
import com.lastimp.dgh.common.entry.register.ModMenus;
import com.lastimp.dgh.compact.organBridge.CompatMirrorSlot;
import com.lastimp.dgh.compact.organBridge.ManagedOrgans;
import com.lastimp.dgh.compact.organBridge.OrganBridge;
import com.lastimp.dgh.compact.organBridge.OrganSurgeryPlan;
import lombok.Getter;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class HealthMenu extends AbstractContainerMenu {
    protected DynamicItemHandler organHandler;
    protected IBackpackInventory bagHandler;
    private ItemStack bagStack;
    private final List<DynamicSlot> bagSlots = new ArrayList<>();
    private final List<DynamicSlot> equipments = new ArrayList<>();
    private final List<DynamicSlot> organs = new ArrayList<>(36);
    public final UUID targetEntity;
    public final boolean isDevice;
    // 原有 36 个 DGH 器官槽保持位置不变；兼容页使用独立的只读镜像槽。
    public static final int BUTTON_SWITCH_ORGANS = 0;
    private static final int ORGAN_START = 47;
    private static final int COMPAT_START = 83;
    private static final int ORGAN_PAGE_SIZE = 36;
    private Player compatViewer;
    @Getter
    private OrganSurgeryPlan surgeryPlan;
    private AbstractVisibleBody nativeOrganBody;
    private BodyComponents organComponent;
    private boolean organViewActive;
    @Getter
    private int compatPage;
    private int compatPageCount;
    private int compatRefreshTicks;
    private int compatRevision = -1;
    private String compatReadFailure;
    private final List<DynamicSlot> compatSlots = new ArrayList<>();
    private final DynamicItemHandler compatMirror = new DynamicItemHandler(ORGAN_PAGE_SIZE, 1);
    private List<List<OrganBridge.Entry>> compatPages = List.of();
    private List<OrganPageData.SlotView> compatViews = List.of();
    private OrganPageData lastSentCompatPage;

    public HealthMenu(int pContainerId, Inventory inv, FriendlyByteBuf buf) {
        this(pContainerId, inv, buf.readUUID(), buf.readBoolean());
    }

    public HealthMenu(int pContainerId, Inventory inv, UUID targetEntity, boolean isDevice) {
        this(ModMenus.HEALTH_MENU.get(), pContainerId, inv, targetEntity, isDevice);
    }

    protected HealthMenu(MenuType<?> type, int pContainerId, Inventory inv, UUID targetEntity, boolean isDevice) {
        super(type, pContainerId);
        this.targetEntity = targetEntity;
        this.isDevice = isDevice;
        this.compatViewer = inv.player;
        this.surgeryPlan = new OrganSurgeryPlan(inv.player);
        layoutPlayerInventorySlots(inv);
        if (inv.player.level() instanceof ServerLevel serverLevel) {
            var entity = Utils.getLivingWithHealth(serverLevel, targetEntity);
            if (entity != null) {
                HealthCapability.getAndApply(entity, this::setEquipments);
            }
        }
    }

    /** 生命周期事件在原死亡处理、退出保存等逻辑之前调用。 */
    public void abortOrganSurgery(ServerPlayer player) {
        this.surgeryPlan.abort(player);
        setOrganView(false, null, null);
    }

    public boolean canSwitchOrgans() {
        return this.organViewActive && this.compatPageCount > 0;
    }

    public Component organViewHint() {
        if (this.compatPage == 0)
            return Component.literal("DGH 器官；点击切换视图");

        String modName = "兼容器官";
        if (!this.compatViews.isEmpty()) {
            var adapter = OrganBridge.adapter(this.compatViews.get(0).address().source());
            modName = adapter.name();
        }
        return Component.literal(modName + " " + this.compatPage + "/" + this.compatPageCount + "；点击切换视图");
    }

    public List<Component> compatSlotHint(int slotId) {
        int local = slotId - COMPAT_START;
        if (this.compatPage == 0 || local < 0 || local >= this.compatViews.size()) return List.of();
        var view = this.compatViews.get(local);
        return List.of(view.positionName().copy(),
                Component.literal(view.pending() ? "待缝合" : view.working() ? "可工作" : "未工作"),
                Component.literal("左键：安排安装/拆除；右键：取消该位置计划"),
                Component.literal("使用缝合线时应用"));
    }

    /** 客户端只更新可见性；物品由 vanilla slot 同步，不能因元数据稍晚到达而清空镜像。 */
    public boolean applyCompatPage(OrganPageData data) {
        if (this.compatViewer == null || !this.compatViewer.level().isClientSide
                || data.containerId() != this.containerId || !data.target().equals(this.targetEntity)
                || data.revision() <= this.compatRevision) return false;
        this.compatRevision = data.revision();
        this.compatPage = data.page();
        this.compatPageCount = data.pageCount();
        this.compatViews = data.entries();
        // 部位交互先在客户端确定；过时部位的应答不能把新部位的镜像显示出来。
        if (this.organComponent == null || data.component() != this.organComponent.ordinal()) {
            this.compatPage = 0;
            this.compatViews = List.of();
        }
        syncCompatVisibility();
        return true;
    }

    private void sendCompatPage(ServerPlayer player) {
        int component = this.organViewActive && this.organComponent != null ? this.organComponent.ordinal() : -1;
        if (this.lastSentCompatPage != null && this.lastSentCompatPage.page() == this.compatPage
                && this.lastSentCompatPage.pageCount() == this.compatPageCount
                && this.lastSentCompatPage.component() == component
                && this.lastSentCompatPage.entries().equals(this.compatViews)) return;
        var data = new OrganPageData(this.containerId, this.targetEntity, component, this.compatPage,
                this.compatPageCount, ++this.compatRevision, this.compatViews);
        PlatformService.NETWORK.sendToPlayer(player, data);
        this.lastSentCompatPage = data;
    }

    /** 部位按钮只提交选择意图，是否有切口及能否操作均由服务端验证。 */
    public void selectOrganComponent(Player player, int selection) {
        if (!(player instanceof ServerPlayer server) || player.containerMenu != this
                || !this.targetEntity.equals(player.getUUID()) || !stillValid(player)) return;
        if (selection <= 0 || selection > BodyComponents.values().length) {
            setOrganView(false, null, null);
        } else {
            var component = BodyComponents.values()[selection - 1];
            boolean opened = BodyComponents.VISIBLE_BODIES.contains(component)
                    && HealthCapability.getAndApply(server, health -> health.getComponent(component)
                    .abnormal(BodyCondition.RETRACTED_SKIN), false);
            if (opened) {
                HealthCapability.getAndApply(server, health -> setOrganView(true, component,
                        (AbstractVisibleBody) health.getComponent(component)));
            } else setOrganView(false, null, null);
        }
        broadcastChanges();
    }

    public void setOrganView(boolean active, BodyComponents component, AbstractVisibleBody body) {
        this.nativeOrganBody = body;
        this.organComponent = component;
        this.organViewActive = active && component != null && body != null;
        this.compatPage = 0;
        this.compatPages = List.of();
        this.compatViews = List.of();
        this.compatPageCount = 0;
        if (this.organViewActive && this.compatViewer instanceof ServerPlayer server) {
            try {
                refreshCompatPages(server);
            } catch (RuntimeException failure) {
                server.sendSystemMessage(Component.literal("读取兼容器官失败：" + failure.getMessage()));
            }
        }
        syncCompatVisibility();
    }

    private boolean incisionOpen(ServerPlayer player) {
        return this.organViewActive && this.organComponent != null && this.targetEntity.equals(player.getUUID())
                && HealthCapability.getAndApply(player, health -> health.getComponent(this.organComponent)
                .abnormal(BodyCondition.RETRACTED_SKIN), false);
    }

    private void refreshCompatPages(ServerPlayer player) {
        List<List<OrganBridge.Entry>> pages = new ArrayList<>();
        for (var source : OrganBridge.read(player)) {
            var entries = source.entries().stream().filter(entry -> ManagedOrgans.belongsTo(player, entry, this.organComponent)).toList();
            // 每个来源单独分页，避免一个页面混入两个来源的不同安装布局。
            for (int start = 0; start < entries.size(); start += ORGAN_PAGE_SIZE) {
                pages.add(List.copyOf(entries.subList(start, Math.min(start + ORGAN_PAGE_SIZE, entries.size()))));
            }
        }
        this.compatPages = List.copyOf(pages);
        this.compatPageCount = pages.size();
        this.compatPage = Math.min(this.compatPage, this.compatPageCount);
        bindCompatMirror(player);
    }

    private void bindCompatMirror(ServerPlayer player) {
        var entries = this.compatPage == 0 ? List.<OrganBridge.Entry>of() : this.compatPages.get(this.compatPage - 1);
        List<OrganPageData.SlotView> views = new ArrayList<>();
        for (int i = 0; i < ORGAN_PAGE_SIZE; i++) {
            if (i < entries.size()) {
                var entry = entries.get(i);
                this.compatMirror.setStackInSlot(i, OrganSurgeryPlan.preview(player, entry));
                views.add(new OrganPageData.SlotView(entry.address(), entry.positionName(), entry.working(),
                        OrganSurgeryPlan.pending(player, entry.address())));
            } else this.compatMirror.setStackInSlot(i, ItemStack.EMPTY);
        }
        this.compatViews = List.copyOf(views);
        syncCompatVisibility();
    }

    private void syncCompatVisibility() {
        boolean showingExternal = this.organViewActive && this.compatPage > 0;
        boolean showingNative = this.organViewActive && !showingExternal && this.nativeOrganBody != null;
        var handler = showingNative ? this.nativeOrganBody.organ() : null;
        boolean changed = this.organHandler != handler;
        this.organHandler = handler;
        for (var slot : this.organs) {
            if (changed) slot.setHandler(handler);
            slot.setActive(showingNative);
        }
        for (int i = 0; i < this.compatSlots.size(); i++) {
            this.compatSlots.get(i).setActive(showingExternal && i < this.compatViews.size());
        }
    }

    @Override
    public void broadcastChanges() {
        if (this.compatViewer instanceof ServerPlayer player) {
            if (!this.surgeryPlan.canContinue(player)) abortOrganSurgery(player);
            if (this.organViewActive && !incisionOpen(player)) setOrganView(false, null, null);
            if (this.organViewActive && ++this.compatRefreshTicks % 20 == 0) {
                try {
                    refreshCompatPages(player);
                    this.compatReadFailure = null;
                } catch (RuntimeException failure) {
                    String message = "器官刷新失败：" + failure.getMessage();
                    if (!message.equals(this.compatReadFailure)) player.sendSystemMessage(Component.literal(message));
                    this.compatReadFailure = message;
                }
            }
        }
        super.broadcastChanges();
        if (this.compatViewer instanceof ServerPlayer player && player.containerMenu == this) sendCompatPage(player);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != BUTTON_SWITCH_ORGANS) return super.clickMenuButton(player, button);
        if (!(player instanceof ServerPlayer server) || player.containerMenu != this
                || !stillValid(player) || !incisionOpen(server)) return false;
        try {
            refreshCompatPages(server);
            this.compatPage = this.compatPage >= this.compatPageCount ? 0 : this.compatPage + 1;
            bindCompatMirror(server);
            broadcastChanges();
            return true;
        } catch (RuntimeException failure) {
            server.sendSystemMessage(Component.literal("无法切换器官视图：" + failure.getMessage()));
            return false;
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (slotId >= ORGAN_START && player instanceof ServerPlayer server && !incisionOpen(server)) return;
        boolean mirror = slotId >= COMPAT_START && slotId < COMPAT_START + ORGAN_PAGE_SIZE;
        if (mirror) {
            if (!(player instanceof ServerPlayer server) || this.compatPage == 0 || type != ClickType.PICKUP
                    || (button != 0 && button != 1) || player.containerMenu != this
                    || !stillValid(player) || !incisionOpen(server)) return;
            int local = slotId - COMPAT_START;
            if (local >= this.compatViews.size()) return;
            try {
                var shown = this.compatPages.get(this.compatPage - 1).get(local);
                if (button == 1) OrganSurgeryPlan.cancel(server, this.organComponent, shown.address());
                else OrganSurgeryPlan.stage(server, this.organComponent, shown.address(), shown.stack(), getCarried());
                refreshCompatPages(server);
                broadcastChanges();
            } catch (RuntimeException failure) {
                server.sendSystemMessage(Component.literal("器官计划未更改：" + failure.getMessage()));
                broadcastChanges();
            }
            return;
        }
        if (slotId >= ORGAN_START && slotId < COMPAT_START && (!this.organViewActive || this.compatPage > 0)) return;
        if (this.compatPage > 0 && type == ClickType.QUICK_MOVE) return;
        super.clicked(slotId, button, type, player);
    }

    public int getPageActiveSlots() {
        return this.compatPage > 0 ? this.compatViews.size() : 0;
    }

    public void saveBag() {
        if (this.bagHandler != null) {
            var bagTag = this.bagStack.getOrCreateTag();
            bagTag.put("inv", this.bagHandler.serialize());
        }
    }

    public void openBag(ItemStack stack) {
        this.saveBag();
        this.bagStack = stack;
        this.bagHandler = PlatformService.BACKPACK_FACTORY.get(stack);
        this.setBagHandler(this.bagHandler);
    }

    public void closeBag() {
        if (this.bagHandler != null) {
            this.saveBag();
            this.bagHandler = null;
            this.bagStack = null;
            this.setBagHandler(null);
        }
    }

    public ItemStack getBag() {
        saveBag();
        return this.bagStack;
    }

    private void setBagHandler(IItemHandler handler) {
        for (var slot : bagSlots) {
            slot.setHandler(handler);
        }
    }

    public void setEquipments(HealthCapability health) {
        equipments.get(0).setHandler(health.getOxygenMask());
        equipments.get(1).setHandler(health.getAutoPulse());
    }

    public ItemStack getStackBySlotNum(int slotNum) {
        if (slotNum < 0 || slotNum >= COMPAT_START) return ItemStack.EMPTY;
        if (slotNum >= ORGAN_START && this.organHandler == null) return ItemStack.EMPTY;
        if (slotNum >= 36 && slotNum < 45 && this.bagHandler == null) return ItemStack.EMPTY;
        return this.getSlot(slotNum).getItem();
    }

    @Override
    public void removed(Player player) {
        if (player instanceof ServerPlayer server && this.targetEntity.equals(player.getUUID()))
            abortOrganSurgery(server);
        setOrganView(false, null, null);
        this.closeBag();
        super.removed(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= COMPAT_START || this.compatPage > 0) return ItemStack.EMPTY;
        if (index >= ORGAN_START && player instanceof ServerPlayer server && !incisionOpen(server)) return ItemStack.EMPTY;
        ItemStack newStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot.hasItem()) {
            ItemStack stackInSlot = slot.getItem();
            newStack = stackInSlot.copy();

            if (index < 9) {
                if (!this.moveItemStackTo(stackInSlot, 9, 35, false))
                    return ItemStack.EMPTY;
            } else if (index < 36) {
                if (!this.moveItemStackTo(stackInSlot, 0, 8, false))
                    return ItemStack.EMPTY;
            } else {
                if (!this.moveItemStackTo(stackInSlot, 0, 35, false))
                    return ItemStack.EMPTY;
            }

            if (stackInSlot.getCount() == 0) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return newStack;
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.bagStack != null && !player.getInventory().contains(this.bagStack)) {
            this.closeBag();
        }
        boolean valid = player.isAlive() && !player.isRemoved() && HealthCapability.canApplyHealing(player);
        if (player instanceof ServerPlayer server) {
            valid &= player.containerMenu == this;
            if (!valid || !this.surgeryPlan.canContinue(server)) abortOrganSurgery(server);
        }
        return valid;
    }

    // 添加玩家背包的slot和热键的栏的slot
    protected void layoutPlayerInventorySlots(Inventory playerInventory) {
        // Hotbar
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 41 + i * 18, 188));
        }
        // Player inventory
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 41 + col * 18, 130 + row * 18));
            }
        }
        // 动态背包内部
        for (int row = 0; row < 9; row++) {
            int index = row;
            var newSlot = new DynamicSlot(null, index, 234, 22 + row * 18);
            this.addSlot(newSlot);
            this.bagSlots.add(newSlot);
        }
        //装备槽位
        var oxygenMask = new DynamicSlot(null, 0, 210, 130);
        this.addSlot(oxygenMask);
        this.equipments.add(oxygenMask);

        var autoPulse = new DynamicSlot(null, 0, 210, 130 + 18);
        this.addSlot(autoPulse);
        this.equipments.add(autoPulse);
        //器官槽位
        int organIndex = 0;
        for (int row = 0; row < 2; ++row) {
            for (int col = 0; col < 6; ++col) {
                var newSlot = new DynamicSlot(null, organIndex++, 104 + col * 18, 12 + row * 18);
                newSlot.setActive(false);
                this.addSlot(newSlot);
                this.organs.add(newSlot);
            }
        }
        for (int row = 0; row < 2; ++row) {
            for (int col = 0; col < 6; ++col) {
                var newSlot = new DynamicSlot(null, organIndex++, 104 + col * 18, 49 + row * 18);
                newSlot.setActive(false);
                this.addSlot(newSlot);
                this.organs.add(newSlot);
            }
        }
        for (int row = 0; row < 2; ++row) {
            for (int col = 0; col < 6; ++col) {
                var newSlot = new DynamicSlot(null, organIndex++, 104 + col * 18, 86 + row * 18);
                newSlot.setActive(false);
                this.addSlot(newSlot);
                this.organs.add(newSlot);
            }
        }
        // 36 个独立镜像槽复用器官区域坐标，不与 DGH 器官槽共享 handler。
        for (int i = 0; i < ORGAN_PAGE_SIZE; i++) {
            var nativeSlot = this.organs.get(i);
            var slot = new CompatMirrorSlot(this.compatMirror, i, nativeSlot.x, nativeSlot.y);
            slot.setActive(false);
            this.addSlot(slot);
            this.compatSlots.add(slot);
        }
    }
}
