package jp.main.taikun.insaneae.menu;

import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.upgrades.IUpgradeableObject;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.MenuOpener;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.implementations.PatternProviderMenu;
import appeng.menu.locator.MenuLocators;
import appeng.menu.slot.AppEngSlot;
import jp.main.taikun.insaneae.config.InsaneAEConfig;
import jp.main.taikun.insaneae.quantum.QuantumCpuBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Nameable;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;
//? if >=1.21 {
import appeng.menu.locator.MenuHostLocator;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
//?}
//? if <1.21 {
/*import appeng.menu.locator.MenuLocator;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.network.NetworkHooks;
*///?}

/**
 * Quantum CPUの画面。パターンプロバイダの画面に加速カードのスロットを足しただけ。
 *
 * <p>AE2の {@code MenuTypeBuilder} は {@code MenuType} を必ず {@code ae2} 名前空間で登録してしまうので、
 * ここでは同じ処理を自前で書いて {@code insaneae:quantum_cpu} として登録している。
 * 画面レイアウトのJSONは {@code StyleManager} が {@code ae2} 名前空間固定で読むため、
 * こちらの分も {@code assets/ae2/screens/insaneae/quantum_cpu.json} に置いてある。</p>
 *
 * <p>パターン枠は1620個あるが、メニューに並べるのは1ページぶんだけ。9x6、つまり54枠。
 * {@link PatternPagingHandshake} がコンストラクタの見るインベントリを
 * {@link PagedPatternInventory} にすり替え、ページ送りは窓をずらして中身を差し替える。
 * 全枠をスロットにするとバニラの毎tickの同期が1620枠ぶん走るため
 * {@link PagedPatternInventory}の説明を参照。</p>
 */
public class QuantumCpuMenu extends PatternProviderMenu {

    //? if >=1.21 {
    public static final MenuType<QuantumCpuMenu> TYPE = IMenuTypeExtension.create(QuantumCpuMenu::fromNetwork);
    //?} else {
    /*public static final MenuType<QuantumCpuMenu> TYPE = IForgeMenuType.create(QuantumCpuMenu::fromNetwork);
    *///?}

    /** 表示ページの変更をサーバに伝えるアクション。 */
    private static final String ACTION_SET_PAGE = "insaneaeSetPage";

    private static final String ACTION_COMPACT_PATTERNS = "insaneaeCompactPatterns";

    /**
     * 内蔵クラフトCPUのユニットスロットの区分。
     *
     * <p>AE2の {@code SlotSemantics} は決め打ちの一覧なので、自分のぶんは
     * {@code register} で足す。画面JSON側はこの名前で座標を引く
     * ({@code assets/ae2/screens/insaneae/quantum_cpu.json})。</p>
     */
    public static final SlotSemantic CRAFTING_UNIT =
            SlotSemantics.register("INSANEAE_CRAFTING_UNIT", false);

    /** 協調処理ユニットの枠。ストレージとは別のインベントリなので区分も分けている。 */
    public static final SlotSemantic ACCELERATOR_UNIT =
            SlotSemantics.register("INSANEAE_ACCELERATOR_UNIT", false);

    static {
        MenuOpener.addOpener(TYPE, QuantumCpuMenu::open);
    }

    /**
     * パターン枠の窓。superのコンストラクタの中で作られたものを
     * {@link PatternPagingHandshake#finish()} で受け取る。
     *
     * <p>ページングを切っている場合はここがnullのままで、パターン枠は全枠並ぶ。</p>
     */
    private PagedPatternInventory patternWindow;

    public QuantumCpuMenu(int id, Inventory playerInventory, PatternProviderLogicHost host) {
        this(TYPE, id, playerInventory, host);
    }

    /** 特大パターンプロバイダー ({@code InsanePatternProviderMenu}) がMenuTypeを差し替えて使う。 */
    protected QuantumCpuMenu(MenuType<? extends QuantumCpuMenu> type, int id, Inventory playerInventory,
            PatternProviderLogicHost host) {
        super(type, id, playerInventory,
                PatternPagingHandshake.begin(host, InsaneAEConfig.serverSidePatternPaging()));

        // superがパターン枠のスロットを並べ終えた直後に窓を受け取る
        // ここより後でgetPatternInv()を呼ぶ処理は、全枠を見る
        patternWindow = PatternPagingHandshake.finish();

        registerClientAction(ACTION_SET_PAGE, Integer.class, this::applyPage);
        registerClientAction(ACTION_COMPACT_PATTERNS, this::compactPatterns);
        // アップグレードスロット
        // 他ModがPatternProviderMenuのコンストラクタにMixinで
        // setupUpgrades(host.getUpgrades()) を注入していることがある
        // AppliedFluxのMixinPatternProviderMenuが実際にやっている
        // 相手が使うのはこちらと同じインベントリなので、素直に足すと
        // 同じ中身のスロットが2セット並び、上下が連動する見た目になる
        // 既にUPGRADEスロットがあるならそちらに任せる
        // 別のインベントリのスロットを足してくるModもあるが、それはaddSlotで除いてある
        if (host instanceof IUpgradeableObject upgradeable
                && getSlots(SlotSemantics.UPGRADE).isEmpty()) {
            setupUpgrades(upgradeable.getUpgrades());
        }

        // 内蔵クラフトCPUのユニットスロット
        // 特大パターンプロバイダーはこのクラスを継承しているが、CPUを持たないので、
        // Quantum CPUのときだけ並べる
        if (host instanceof QuantumCpuBlockEntity quantumCpu) {
            //? if >=1.21 {
            List<Component> storageTooltip =
            //?} else {
            /*List<Component> unitTooltip =
            *///?}
                    List.of(Component.translatable("gui.insaneae.quantum_cpu.crafting_units"));
            for (int i = 0; i < QuantumCpuBlockEntity.CRAFTING_UNIT_SLOTS; i++) {
                AppEngSlot slot = new AppEngSlot(quantumCpu.getCraftingUnits(), i);
                //? if >=1.21 {
                slot.setEmptyTooltip(() -> storageTooltip);
                //?} else {
                /*slot.setEmptyTooltip(() -> unitTooltip);
                *///?}
                addSlot(slot, CRAFTING_UNIT);
            }
            List<Component> acceleratorTooltip =
                    List.of(Component.translatable("gui.insaneae.quantum_cpu.accelerator_units"));
            for (int i = 0; i < QuantumCpuBlockEntity.ACCELERATOR_UNIT_SLOTS; i++) {
                AppEngSlot slot = new AppEngSlot(quantumCpu.getAcceleratorUnits(), i);
                slot.setEmptyTooltip(() -> acceleratorTooltip);
                addSlot(slot, ACCELERATOR_UNIT);
            }
        }

        // 返却インベントリには見出しを出していないので、
        // 空スロットのツールチップで何の枠か分かるようにする
        List<Component> returnInvTooltip =
                List.of(Component.translatable("gui.insaneae.quantum_cpu.return_inventory"));
        for (Slot slot : getSlots(SlotSemantics.STORAGE)) {
            if (slot instanceof AppEngSlot appEngSlot) {
                appEngSlot.setEmptyTooltip(() -> returnInvTooltip);
            }
        }
    }

    /**
     * Quantum CPUのUPGRADEスロットは、本体のカード枠だけにする。
     *
     * <p>ExtendedAE PlusはAppliedFluxが無いとき、{@code PatternProviderMenu} のコンストラクタの末尾で
     * 自分専用の2枠のインベントリをUPGRADEスロットとして足し、以降の {@code setupUpgrades} を取り消す。
     * そのままだとカード枠が8から2に減るうえ、その2枠に挿したカードは本体が読まないので動かない。
     * 特大パターンプロバイダーは本体のカード枠を持たず、相手の枠がそのまま使えるので対象にしない。</p>
     *
     * <p>superのコンストラクタの中からも呼ばれるので、このクラスのフィールドは使えない。</p>
     */
    @Override
    protected Slot addSlot(Slot slot, SlotSemantic semantic) {
        if (semantic == SlotSemantics.UPGRADE
                && getTarget() instanceof QuantumCpuBlockEntity quantumCpu
                && slot instanceof AppEngSlot upgradeSlot
                && upgradeSlot.getInventory() != quantumCpu.getUpgrades()) {
            if (isServerSide()) {
                reclaimCard(upgradeSlot, quantumCpu);
            }
            return slot;
        }
        return super.addSlot(slot, semantic);
    }

    /** 並べない枠にカードが残っていると画面から取り出せないので、本体へ移す。余りはプレイヤーに返す。 */
    private void reclaimCard(AppEngSlot foreignSlot, QuantumCpuBlockEntity quantumCpu) {
        ItemStack card = foreignSlot.getItem().copy();
        if (card.isEmpty()) {
            return;
        }
        foreignSlot.set(ItemStack.EMPTY);
        ItemStack rest = quantumCpu.getUpgrades().addItems(card);
        if (!rest.isEmpty()) {
            getPlayerInventory().placeItemBackInInventory(rest);
        }
    }

    // ------------------------------------------------------------ ページ送り

    /** パターン枠がサーバ側でページ分割されているか。 */
    public boolean isServerPaged() {
        return patternWindow != null;
    }

    public int getPageCount() {
        return patternWindow != null ?
                patternWindow.getPageCount()
                : QuantumCpuBlockEntity.PATTERN_PAGES;
    }

    public int getPage() {
        return patternWindow != null ? patternWindow.getPage() : 0;
    }

    /**
     * 表示ページを変える。クライアントから呼ぶとサーバにも伝わり、
     * サーバは次の {@code broadcastChanges} で新しいページの中身を送ってくる
     * ページ送りの直後だけ、1往復ぶん古い中身が見えることがある。
     */
    public void setPage(int page) {
        if (patternWindow == null) {
            return;
        }
        applyPage(page);
        if (isClientSide()) {
            sendClientAction(ACTION_SET_PAGE, page);
        }
    }

    private void applyPage(int page) {
        if (patternWindow != null) {
            patternWindow.setPage(page);
        }
    }

    /** 全ページのパターンを前に詰める。クライアントから呼ぶとサーバで実行される。 */
    public void compactPatterns() {
        if (isClientSide()) {
            sendClientAction(ACTION_COMPACT_PATTERNS);
            return;
        }
        // メニューを組み立て終えた後の getPatternInv() は、ページ分割の有無によらず全枠を返す
        PatternCompaction.compact(logic.getPatternInv());
    }

    /**
     * シフトクリックでパターンを入れるときは表示中のページに限らず全枠を使う。
     *
     * <p>メニューには1ページぶんのスロットしか無いので、
     * バニラ／AE2の処理に任せると表示中のページが埋まった時点で止まってしまう。
     * パターン以外・パターン枠から取り出す側はAE2の処理のまま。</p>
     */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        if (patternWindow == null || isClientSide()) {
            return super.quickMoveStack(player, slotIndex);
        }

        Slot clicked = slots.get(slotIndex);
        if (!isPlayerInventorySlot(clicked) || !PatternDetailsHelper.isEncodedPattern(clicked.getItem())) {
            return super.quickMoveStack(player, slotIndex);
        }

        ItemStack moving = clicked.getItem();
        ItemStack remainder = patternWindow.getBacking().addItems(moving.copy());
        if (remainder.getCount() != moving.getCount()) {
            clicked.set(remainder);
            clicked.setChanged();
            broadcastChanges();
        }
        // 何枚入ったかに関わらず、ここで打ち止めにする。空を返すとバニラのループが終わるため
        return ItemStack.EMPTY;
    }

    private boolean isPlayerInventorySlot(Slot slot) {
        SlotSemantic semantic = getSlotSemantic(slot);
        return semantic == SlotSemantics.PLAYER_INVENTORY || semantic == SlotSemantics.PLAYER_HOTBAR;
    }

    //? if >=1.21 {
    private static QuantumCpuMenu fromNetwork(int containerId, Inventory playerInventory,
            RegistryFriendlyByteBuf buf) {
        MenuHostLocator locator = MenuLocators.readFromPacket(buf);
    //?} else {
    /*private static QuantumCpuMenu fromNetwork(int containerId, Inventory playerInventory, FriendlyByteBuf buf) {
        MenuLocator locator = MenuLocators.readFromPacket(buf);
    *///?}
        PatternProviderLogicHost host = locator.locate(playerInventory.player, PatternProviderLogicHost.class);
        if (host == null) {
            throw new IllegalStateException("Couldn't find a Quantum CPU at " + locator + " on the client.");
        }
        QuantumCpuMenu menu = new QuantumCpuMenu(containerId, playerInventory, host);
        menu.setReturnedFromSubScreen(buf.readBoolean());
        return menu;
    }

    //? if >=1.21 {
    private static boolean open(Player player, MenuHostLocator locator, boolean fromSubMenu) {
    //?} else {
    /*private static boolean open(Player player, MenuLocator locator, boolean fromSubMenu) {
    *///?}
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        PatternProviderLogicHost host = locator.locate(player, PatternProviderLogicHost.class);
        if (host == null) {
            return false;
        }
        Component title = host instanceof Nameable nameable && nameable.hasCustomName() ?
                nameable.getCustomName()
                : Component.empty();
        MenuProvider provider = new SimpleMenuProvider((containerId, inv, p) -> {
            QuantumCpuMenu menu = new QuantumCpuMenu(containerId, inv, host);
            menu.setLocator(locator);
            return menu;
        }, title);
        //? if >=1.21 {
        serverPlayer.openMenu(provider, buf -> {
        //?} else {
        /*NetworkHooks.openScreen(serverPlayer, provider, buf -> {
        *///?}
            MenuLocators.writeToPacket(buf, locator);
            buf.writeBoolean(fromSubMenu);
        });
        return true;
    }
}
