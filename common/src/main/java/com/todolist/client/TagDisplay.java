package com.todolist.client;

import com.todolist.task.TriggerTarget;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 物品标签的客户端展示支持：成员枚举、图标轮换与「任意xxx」友好名称。
 *
 * <p>原版没有标签的本地化名，友好名称按以下顺序得到：
 * <ol>
 *     <li>翻译键约定 {@code tag.item.<命名空间>.<路径>}（部分模组或资源包会提供）；</li>
 *     <li>成员物品名的**公共后缀**推断（橡木木板 / 云杉木板 → 木板；Oak Planks → Planks），见 {@link #inferBaseName}；</li>
 *     <li>回退为 {@code #命名空间:路径}。</li>
 * </ol>
 * 推断在渲染时进行而不写进任务标题：标题里持久化的是稳定的标签引用，切换语言或标签成员变化后名称自动跟随。
 *
 * <p>成员与名称缓存以注册表中的标签集对象为身份凭据，数据包重载产生新的标签集对象后缓存自然失效。
 */
public final class TagDisplay {
    /** 图标轮换周期（毫秒）：每个成员图标停留的时长，节奏与 JEI 的标签轮换相近。 */
    private static final long CYCLE_MS = 1000L;
    /** 参与名称推断的成员上限：成员很多的标签取前若干个即可得到稳定的公共后缀。 */
    static final int INFERENCE_SAMPLE_LIMIT = 64;
    /**
     * 候选后缀的代表性比例：覆盖数低于「最多覆盖数 × 该比例」的候选不参与比较。
     * 0.75 让「木板」（10/11）胜过全覆盖的「板」，同时保住多数派的「原木」（8/10）。
     */
    static final double REPRESENTATIVE_RATIO = 0.75d;
    /**
     * 判定「后缀吞了修饰语尾字」的阈值：以该后缀结尾的成员中，去掉后缀只剩单个字的比例达到该值即视为修饰语尾字。
     * 0.5 能覆盖 16 色（白色 / 橙色 / 品红色…羊毛，其中 10 个是单字前缀），而「木板」的前缀（橡木 / 金合欢…）没有单字。
     */
    static final double SINGLE_CHAR_PREFIX_RATIO = 0.5d;
    /** 翻译键前缀约定（EMI 等模组沿用）。 */
    private static final String TRANSLATION_KEY_PREFIX = "tag.item.";

    /** 标签成员快照：连同标签集对象一起缓存，标签集被替换即视为过期。 */
    private record MemberSnapshot(HolderSet.Named<Item> holderSet, List<String> itemIds, List<String> displayNames) {
    }

    /** 标签 → 成员快照。 */
    private static final Map<String, MemberSnapshot> MEMBERS = new ConcurrentHashMap<>();
    /** 标签 + 语言 → 推断出的基础名称（不含「任意」前缀）。 */
    private static final Map<String, BaseName> BASE_NAMES = new ConcurrentHashMap<>();

    /** 基础名称及其推导时依赖的标签集与语言实例。 */
    private record BaseName(String name, HolderSet.Named<Item> holderSet, Language language) {
    }

    private TagDisplay() {
    }

    /**
     * 返回标签的成员物品 ID（按标签内顺序）。标签不存在或尚未绑定时返回空列表。
     *
     * @param tagId 标签资源 ID（不带 # 前缀）
     * @return 成员物品 ID 列表
     */
    public static List<String> members(String tagId) {
        return snapshot(tagId).itemIds();
    }

    /**
     * 返回标签当前应显示的轮换图标。不同标签的切换相位错开，避免所有标签同时跳变；
     * 图标尺寸与名称固定，行宽不随轮换抖动。
     *
     * @param tagId 标签资源 ID（不带 # 前缀）
     * @return 当前成员的物品堆；标签没有成员时返回 null
     */
    public static ItemStack rotatingIcon(String tagId) {
        List<String> members = members(tagId);
        if (members.isEmpty()) {
            return null;
        }
        long tick = System.currentTimeMillis() / CYCLE_MS;
        int phase = Math.floorMod(tagId.hashCode(), members.size());
        int index = (int) Math.floorMod(tick + phase, members.size());
        return ItemTitleRenderer.plainStack(members.get(index));
    }

    /**
     * 返回标签的友好名称（「任意xxx」）。只有一个成员的标签直接使用该成员的名称；
     * 既没有翻译也没有推断出名称时直接显示 {@code #标签ID}，不再套「任意」前缀（否则会得到「任意#c:bows」这样的怪名称）。
     *
     * @param tagId 标签资源 ID（不带 # 前缀）
     * @return 友好名称
     */
    public static Component friendlyName(String tagId) {
        MemberSnapshot snapshot = snapshot(tagId);
        if (snapshot.itemIds().size() == 1) {
            return ItemTitleRenderer.resolveItemName(snapshot.itemIds().get(0), false, false);
        }
        String base = baseName(tagId, snapshot);
        if (base.startsWith("#")) {
            return Component.literal(base);
        }
        return Component.translatable("gui.todolist.tag_name.any", base);
    }

    /**
     * 解析标签的基础名称（不含「任意」前缀）：翻译键 → 成员名推断 → 回退标签 ID。
     *
     * @param tagId 标签资源 ID（不带 # 前缀）
     * @return 基础名称
     */
    public static String baseName(String tagId) {
        return baseName(tagId, snapshot(tagId));
    }

    /**
     * 列出全部已绑定的物品标签 ID（按字典序）。
     *
     * @return 标签 ID 列表
     */
    public static List<String> allTagIds() {
        List<String> ids = new ArrayList<>();
        BuiltInRegistries.ITEM.asLookup().listTags().forEach(named -> ids.add(named.key().location().toString()));
        ids.sort(String::compareTo);
        return ids;
    }

    /**
     * 从成员物品名推断标签的基础名称（纯字符串算法，不依赖游戏运行时）。
     *
     * <p>把每个名称的所有后缀作为候选，统计各候选覆盖了多少个名称，然后：
     * <ol>
     *     <li>只保留「足够有代表性」的候选——覆盖数不低于最大覆盖数的 {@link #REPRESENTATIVE_RATIO}，且本身过半；</li>
     *     <li>留下的候选里优先不切在单词中间的（{@code Planks} 优于 {@code anks}），再取更长的。</li>
     * </ol>
     * 不能直接取「覆盖数最大」：木板标签 11 个成员里有 10 个叫「XX木板」、「竹板」不带「木」字，
     * 全覆盖的「板」会压过更自然的「木板」；先筛掉代表性不足的候选，再在相近的候选里取更长者即可得到「木板」。
     * 中文没有空格分词，单词边界判断整体不成立时不参与比较，因此「木板」「剑」这类后缀也能得到保留；
     * 但同样的原因，最长公共后缀可能把修饰语的尾字一起吞进去（黑色 / 红色染料 → 「色染料」），
     * 选出后缀后再按 {@link #dropModifierTail} 去掉这类尾字。
     * 没有足够代表性的候选时返回 null。
     *
     * @param names 成员物品的本地化名称
     * @return 推断出的基础名称；无法推断时返回 null
     */
    static String inferBaseName(List<String> names) {
        if (names == null) {
            return null;
        }
        Set<String> distinct = new LinkedHashSet<>();
        for (String name : names) {
            if (name != null && !name.isBlank()) {
                distinct.add(name.trim());
            }
        }
        if (distinct.isEmpty()) {
            return null;
        }
        if (distinct.size() == 1) {
            return distinct.iterator().next();
        }
        Map<String, Integer> coverage = new HashMap<>();
        Map<String, Boolean> wordBoundary = new HashMap<>();
        for (String name : distinct) {
            for (int i = 0; i < name.length(); i++) {
                String suffix = name.substring(i);
                if (!isMeaningful(suffix)) {
                    continue;
                }
                coverage.merge(suffix, 1, Integer::sum);
                boolean boundary = i == 0 || name.charAt(i - 1) == ' ';
                wordBoundary.merge(suffix, boundary, (left, right) -> left && right);
            }
        }
        int maxCoverage = 0;
        for (int count : coverage.values()) {
            maxCoverage = Math.max(maxCoverage, count);
        }
        // 代表性下限：既要过半，也不能明显低于覆盖最多的候选
        int floor = Math.max(distinct.size() / 2 + 1, (int) Math.ceil(maxCoverage * REPRESENTATIVE_RATIO));
        String best = null;
        for (Map.Entry<String, Integer> entry : coverage.entrySet()) {
            String suffix = entry.getKey();
            if (entry.getValue() < floor) {
                continue;
            }
            if (best == null || better(suffix, best, wordBoundary)) {
                best = suffix;
            }
        }
        if (best == null) {
            return null;
        }
        best = dropModifierTail(best, distinct, coverage, wordBoundary, floor);
        return best.trim();
    }

    /**
     * 去掉后缀开头的修饰语尾字（中文专用启发式）。
     *
     * <p>中文没有分词，最长公共后缀常把修饰语的最后一个字一起吞进去：
     * 「黑色 / 红色 / 蓝色染料」→「色染料」，「小型 / 中型 / 大型紫晶芽」→「型紫晶芽」。
     * 这类后缀的共同特征是：成员名去掉它之后剩下的前缀退化成了单个字（黑 / 红 / 蓝、小 / 中 / 大），
     * 而正常的中心词（「木板」）剩下的前缀是完整的词（橡木 / 云杉 / 金合欢）。
     *
     * <p>因此反复检查：若去掉首字后的后缀仍然足够有代表性、不破坏单词边界，
     * 且当前以单字为前缀的成员占多数，就去掉这个首字；直到前缀不再是单字为主为止。
     *
     * @param best         初选后缀
     * @param distinct     去重后的成员名称
     * @param coverage     各候选后缀的覆盖数
     * @param wordBoundary 各候选是否在全部覆盖名称中都落在单词边界
     * @param floor        代表性下限
     * @return 裁剪后的后缀
     */
    private static String dropModifierTail(String best, Set<String> distinct, Map<String, Integer> coverage,
                                           Map<String, Boolean> wordBoundary, int floor) {
        String current = best;
        while (current.length() > 1) {
            String shorter = current.substring(1);
            if (coverage.getOrDefault(shorter, 0) < floor) {
                break;
            }
            if (wordBoundary.get(current) && !wordBoundary.getOrDefault(shorter, false)) {
                // 去掉首字会切进单词内部（英文场景），停
                break;
            }
            int matched = 0;
            int singleCharPrefix = 0;
            for (String name : distinct) {
                if (name.endsWith(current)) {
                    matched++;
                    if (name.length() - current.length() == 1) {
                        singleCharPrefix++;
                    }
                }
            }
            if (matched == 0 || singleCharPrefix < matched * SINGLE_CHAR_PREFIX_RATIO) {
                break;
            }
            current = shorter;
        }
        return current;
    }

    /**
     * 判断候选后缀是否优于当前最优（两者都已通过代表性筛选）：
     * 优先不切在单词中间的，其次取更长的。
     *
     * @param candidate    候选后缀
     * @param best         当前最优后缀
     * @param wordBoundary 各候选是否在全部覆盖名称中都落在单词边界
     * @return 候选更优时返回 true
     */
    private static boolean better(String candidate, String best, Map<String, Boolean> wordBoundary) {
        boolean candidateBoundary = wordBoundary.get(candidate);
        boolean bestBoundary = wordBoundary.get(best);
        if (candidateBoundary != bestBoundary) {
            return candidateBoundary;
        }
        return candidate.length() > best.length();
    }

    /**
     * 判断后缀是否有意义：非空，且不是单个 ASCII 字母 / 数字（如 {@code s}、{@code e}）。
     *
     * @param suffix 候选后缀
     * @return 有意义时返回 true
     */
    private static boolean isMeaningful(String suffix) {
        if (suffix.isBlank()) {
            return false;
        }
        return suffix.trim().length() > 1 || suffix.charAt(0) > 127;
    }

    /**
     * 读取标签的成员快照，标签集对象变化时重建。
     *
     * @param tagId 标签资源 ID（不带 # 前缀）
     * @return 成员快照；标签不存在时为空快照
     */
    private static MemberSnapshot snapshot(String tagId) {
        if (!TriggerTarget.isValidResourceId(tagId)) {
            return new MemberSnapshot(null, List.of(), List.of());
        }
        ResourceLocation tagLocation = ResourceLocation.tryParse(tagId);
        if (tagLocation == null) {
            return new MemberSnapshot(null, List.of(), List.of());
        }
        return BuiltInRegistries.ITEM.asLookup().get(TagKey.create(Registries.ITEM, tagLocation))
                .map(holderSet -> {
                    MemberSnapshot cached = MEMBERS.get(tagId);
                    if (cached != null && cached.holderSet() == holderSet) {
                        return cached;
                    }
                    List<String> ids = new ArrayList<>();
                    holderSet.forEach(holder -> {
                        ResourceLocation key = BuiltInRegistries.ITEM.getKey(holder.value());
                        if (key != null) {
                            ids.add(key.toString());
                        }
                    });
                    List<String> displayNames = new ArrayList<>();
                    for (String itemId : ids) {
                        ItemStack stack = ItemTitleRenderer.plainStack(itemId);
                        displayNames.add(stack == null ? itemId : stack.getHoverName().getString());
                    }
                    MemberSnapshot fresh = new MemberSnapshot(holderSet, List.copyOf(ids), List.copyOf(displayNames));
                    MEMBERS.put(tagId, fresh);
                    return fresh;
                })
                .orElse(new MemberSnapshot(null, List.of(), List.of()));
    }

    /**
     * 解析标签的基础名称，按「标签 + 当前语言」缓存；标签集或语言实例变化后重新推导。
     *
     * @param tagId    标签资源 ID（不带 # 前缀）
     * @param snapshot 成员快照
     * @return 基础名称
     */
    private static String baseName(String tagId, MemberSnapshot snapshot) {
        Language language = Language.getInstance();
        String cacheKey = tagId;
        BaseName cached = BASE_NAMES.get(cacheKey);
        if (cached != null && cached.holderSet() == snapshot.holderSet() && cached.language() == language) {
            return cached.name();
        }
        String name = resolveBaseName(tagId, snapshot);
        BASE_NAMES.put(cacheKey, new BaseName(name, snapshot.holderSet(), language));
        return name;
    }

    /**
     * 实际推导基础名称：翻译键 → 成员名推断 → 回退标签 ID。
     *
     * @param tagId    标签资源 ID（不带 # 前缀）
     * @param snapshot 成员快照
     * @return 基础名称
     */
    private static String resolveBaseName(String tagId, MemberSnapshot snapshot) {
        if (TriggerTarget.isValidResourceId(tagId)) {
            ResourceLocation tagLocation = ResourceLocation.parse(tagId);
            String translationKey = TRANSLATION_KEY_PREFIX + tagLocation.getNamespace() + '.'
                    + tagLocation.getPath().replace('/', '.');
            if (I18n.exists(translationKey)) {
                return I18n.get(translationKey);
            }
        }
        List<String> sample = snapshot.displayNames().subList(0, Math.min(snapshot.displayNames().size(), INFERENCE_SAMPLE_LIMIT));
        String inferred = inferBaseName(sample);
        return inferred != null ? inferred : "#" + tagId;
    }
}
