package com.todolist.client;

import com.todolist.material.MaterialRecipeKind;
import com.todolist.task.TaskTrigger;
import com.todolist.task.TriggerTarget;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.Locale;

/**
 * 触发器目标解析支持类。
 * 为 HUD 进度图标、自动完成提示与触发器编辑器提供统一解析：
 * 把「触发类型 + 目标串」映射为可绘制的图标引用、本地化显示名、默认任务标题与目标说明，
 * 覆盖物品 / 方块 / 实体 / 进度四类目标；收集与合成类目标另支持 {@code #标签} 与带 NBT 的变体
 * （见 {@link TriggerTarget}）。
 */
public final class TriggerTargetSupport {
    /** 刷怪蛋物品命名后缀，用于实体目标的图标降级解析。 */
    private static final String SPAWN_EGG_SUFFIX = "_spawn_egg";

    private TriggerTargetSupport() {
    }

    /**
     * 解析触发器目标的图标物品 ID。
     *
     * @param trigger 触发器
     * @return 物品资源 ID；无法解析时返回 null
     */
    public static String resolveIconId(TaskTrigger trigger) {
        if (trigger == null) {
            return null;
        }
        return resolveIconId(trigger.getType(), trigger.getTarget());
    }

    /**
     * 解析指定类型与目标的图标引用。
     * 标签目标返回 {@code #标签}（图标在成员间轮换），带 NBT 的变体返回完整目标串（图标携带该 NBT），
     * 其余返回裸物品 ID；调用方统一交给 {@link ItemTitleRenderer#resolveItemStack} 绘制。
     *
     * @param type   触发类型
     * @param target 目标串
     * @return 图标引用；无法解析时返回 null
     */
    public static String resolveIconId(TaskTrigger.Type type, String target) {
        if (type == null || target == null || target.isEmpty()) {
            return null;
        }
        switch (type) {
            case ITEM_COLLECT:
            case CRAFT_ITEM:
                return resolveItemRef(target);
            case BREAK_BLOCK:
                return resolveBlockItemId(target);
            case KILL_ENTITY:
                return resolveSpawnEggId(target);
            default:
                return null;
        }
    }

    /**
     * 解析目标图标的物品堆，供列表与提示直接绘制。
     *
     * @param type   触发类型
     * @param target 目标串
     * @return 物品堆；无法解析时返回空堆
     */
    public static ItemStack resolveIconStack(TaskTrigger.Type type, String target) {
        String itemId = resolveIconId(type, target);
        if (itemId == null) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = ItemTitleRenderer.resolveItemStack(itemId);
        return stack == null ? ItemStack.EMPTY : stack.copy();
    }

    /**
     * 解析目标的本地化显示名；无法解析时回退为目标原文。
     * 标签返回友好名称（「任意木板」），带 NBT 的变体返回该物品堆自己的名称（「治疗药水 II」）。
     *
     * @param type   触发类型
     * @param target 目标串
     * @return 显示名
     */
    public static String resolveTargetDisplayName(TaskTrigger.Type type, String target) {
        if (type == null || target == null || target.isEmpty()) {
            return "";
        }
        switch (type) {
            case ITEM_COLLECT:
            case CRAFT_ITEM: {
                TriggerTarget parsed = TriggerTarget.parse(target);
                if (!parsed.isValid()) {
                    return target;
                }
                if (parsed.isTag()) {
                    return TagDisplay.friendlyName(parsed.id()).getString();
                }
                if (parsed.hasNbt()) {
                    ItemStack stack = ItemTitleRenderer.resolveItemStack(parsed.text());
                    return stack == null ? target : stack.getHoverName().getString();
                }
                Item item = resolveItem(target);
                return item == null ? target : item.getName(new ItemStack(item)).getString();
            }
            case BREAK_BLOCK: {
                Block block = resolveBlock(target);
                return block == null ? target : block.getName().getString();
            }
            case KILL_ENTITY: {
                EntityType<?> entityType = resolveEntityType(target);
                return entityType == null ? target : entityType.getDescription().getString();
            }
            case ADVANCEMENT: {
                String title = resolveAdvancementTitle(target);
                return title == null || title.isEmpty() ? target : title;
            }
            default:
                return target;
        }
    }

    /**
     * 构建触发器的目标说明行，供悬浮提示展示：
     * 标签目标为「名称（#标签 · 共 N 种）」，变体目标为「名称（目标串）」，
     * 写法非法的目标给出「目标无效」提示；普通目标无需说明，返回 null。
     *
     * @param trigger 触发器
     * @return 目标说明行；无需说明时返回 null
     */
    public static Component buildTargetDetail(TaskTrigger trigger) {
        if (trigger == null) {
            return null;
        }
        TriggerTarget parsed = trigger.getTargetSpec();
        if (!parsed.isValid() || !TriggerTarget.isSupported(trigger.getType(), parsed)) {
            return Component.translatable("gui.todolist.trigger.target_detail.invalid", trigger.getTarget())
                    .withStyle(ChatFormatting.RED);
        }
        if (parsed.isTag()) {
            return Component.translatable("gui.todolist.trigger.target_detail.tag",
                    TagDisplay.friendlyName(parsed.id()).getString(),
                    trigger.getTarget(),
                    TagDisplay.members(parsed.id()).size()).withStyle(ChatFormatting.GRAY);
        }
        if (parsed.hasNbt()) {
            return Component.translatable("gui.todolist.trigger.target_detail.variant",
                    resolveTargetDisplayName(trigger.getType(), trigger.getTarget()),
                    trigger.getTarget()).withStyle(ChatFormatting.GRAY);
        }
        return null;
    }

    /**
     * 依据触发器生成默认任务标题，如「收集 铁锭 ×32」。
     * 物品 / 合成 / 破坏方块类目标会内联为 `[item:...]` 标记，使标题渲染出物品图标；
     * 实体与进度类目标使用本地化名称（进度取客户端已加载的进度标题）。
     *
     * @param trigger 触发器
     * @return 默认标题文本
     */
    public static Component buildDefaultTaskTitle(TaskTrigger trigger) {
        if (trigger == null || trigger.getType() == null) {
            return Component.empty();
        }
        String nameToken = resolveTitleTargetToken(trigger.getType(), trigger.getTarget());
        return Component.translatable(
                "gui.todolist.trigger.default_title." + trigger.getType().name().toLowerCase(Locale.ROOT),
                nameToken,
                trigger.getTargetCount()
        );
    }

    /**
     * 生成材料反推任务标题：统一为「收集 [物品] ×数量」（持有量语义，拿到即达成）。
     *
     * <p>**2026-11-01 修订**：标题不再按配方类型渲染动作词（原「熔炼 / 切石 …」与
     * 收集语义矛盾——标题承诺的动作不是完成条件，配方只是推荐做法），统一回「收集」。
     * 功能方块的展示由材料配方预览的横向配方树承担，标题保持简短（HUD 行宽有限）。
     * 配方类型参数已从本方法移除；预览界面等其他需要配方信息的调用方自行保留。
     *
     * @param itemId 产物物品资源 ID
     * @param count  需求数量
     * @return 任务标题文本
     */
    public static Component buildMaterialTaskTitle(String itemId, int count) {
        if (itemId == null || itemId.isEmpty()) {
            return Component.empty();
        }
        String itemToken = "[item:" + itemId + "]";
        int safeCount = Math.max(1, count);
        return Component.translatable("gui.todolist.material.task_title.collect", itemToken, safeCount);
    }

    /**
     * 解析标题中的目标片段：物品类目标返回 `[item:...]` 标记（渲染为图标 + 名称，
     * 标记内可以是裸物品 ID、#标签 或带 NBT 的变体）。
     *
     * @param type   触发类型
     * @param target 目标串
     * @return 标题片段文本
     */
    private static String resolveTitleTargetToken(TaskTrigger.Type type, String target) {
        switch (type) {
            case ITEM_COLLECT:
            case CRAFT_ITEM:
            case BREAK_BLOCK: {
                String itemId = resolveIconId(type, target);
                return itemId == null ? resolveTargetDisplayName(type, target) : "[item:" + itemId + "]";
            }
            default:
                return resolveTargetDisplayName(type, target);
        }
    }

    /**
     * 解析进度标题：优先用客户端已加载的进度（客户端语言），
     * 客户端只持有「已解锁 / 可见」进度，未覆盖时回退到服务端权威目录（见 {@link AdvancementCatalog}）。
     *
     * @param advancementId 进度资源 ID
     * @return 进度标题；无法解析时返回 null
     */
    private static String resolveAdvancementTitle(String advancementId) {
        ResourceLocation location = ResourceLocation.tryParse(advancementId);
        if (location != null) {
            Minecraft client = Minecraft.getInstance();
            if (client != null && client.getConnection() != null) {
                ClientAdvancements advancements = client.getConnection().getAdvancements();
                if (advancements != null && advancements.get(location) != null) {
                    net.minecraft.advancements.AdvancementHolder holder = advancements.get(location);
                    if (holder != null && holder.value() != null && holder.value().display().isPresent()) {
                        return holder.value().display().get().getTitle().getString();
                    }
                }
            }
        }
        for (AdvancementCatalog.Entry entry : AdvancementCatalog.getEntries()) {
            if (entry != null && advancementId.equals(entry.id())) {
                return entry.title();
            }
        }
        return null;
    }

    /**
     * 解析物品类目标的图标引用：标签须有成员，物品须已注册。
     *
     * @param target 目标串（裸物品 ID、#标签 或带 NBT 的变体）
     * @return 图标引用；无法解析时返回 null
     */
    private static String resolveItemRef(String target) {
        TriggerTarget parsed = TriggerTarget.parse(target);
        if (!parsed.isValid()) {
            return null;
        }
        if (parsed.isTag()) {
            return TagDisplay.members(parsed.id()).isEmpty() ? null : parsed.text();
        }
        return resolveItem(parsed.id()) == null ? null : parsed.text();
    }

    /**
     * 解析方块对应的物品形态 ID。
     *
     * @param blockId 方块资源 ID
     * @return 物品资源 ID；方块无对应物品时返回 null
     */
    private static String resolveBlockItemId(String blockId) {
        Block block = resolveBlock(blockId);
        if (block == null) {
            return null;
        }
        Item item = block.asItem();
        if (item == null || item == Items.AIR) {
            return null;
        }
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    /**
     * 按「实体 ID + _spawn_egg」约定解析刷怪蛋物品 ID。
     *
     * @param entityId 实体资源 ID
     * @return 刷怪蛋物品 ID；不存在时返回 null
     */
    private static String resolveSpawnEggId(String entityId) {
        ResourceLocation location = ResourceLocation.tryParse(entityId);
        if (location == null) {
            return null;
        }
        ResourceLocation eggId = ResourceLocation.fromNamespaceAndPath(location.getNamespace(), location.getPath() + SPAWN_EGG_SUFFIX);
        return BuiltInRegistries.ITEM.containsKey(eggId) ? eggId.toString() : null;
    }

    /**
     * 按资源 ID 解析物品。
     *
     * @param itemId 物品资源 ID
     * @return 物品实例；无法解析时返回 null
     */
    private static Item resolveItem(String itemId) {
        ResourceLocation location = ResourceLocation.tryParse(itemId);
        if (location == null) {
            return null;
        }
        Item item = BuiltInRegistries.ITEM.getOptional(location).orElse(null);
        return item == null || item == Items.AIR ? null : item;
    }

    /**
     * 按资源 ID 解析方块。
     *
     * @param blockId 方块资源 ID
     * @return 方块实例；无法解析时返回 null
     */
    private static Block resolveBlock(String blockId) {
        ResourceLocation location = ResourceLocation.tryParse(blockId);
        if (location == null) {
            return null;
        }
        return BuiltInRegistries.BLOCK.getOptional(location).orElse(null);
    }

    /**
     * 按资源 ID 解析实体类型。
     *
     * @param entityId 实体资源 ID
     * @return 实体类型；无法解析时返回 null
     */
    private static EntityType<?> resolveEntityType(String entityId) {
        ResourceLocation location = ResourceLocation.tryParse(entityId);
        if (location == null) {
            return null;
        }
        return BuiltInRegistries.ENTITY_TYPE.getOptional(location).orElse(null);
    }
}
