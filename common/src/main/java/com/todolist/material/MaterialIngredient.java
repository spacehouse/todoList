package com.todolist.material;

import java.util.List;

/**
 * 材料反推的配方输入项（与 MC 运行时无关的中立表示）。
 *
 * <p>一条输入可能对应多个候选物品（配方使用物品标签，或原版 {@code Ingredient} 存在多个可选物品），
 * 此时 {@link #isAlternative()} 为 true，{@link #representative()} 给出用于展示的代表物品。
 *
 * <p>输入来自物品标签时 {@link #tagId()} 记录标签资源 ID：生成任务按**标签**记账
 * （任意成员物品均计入进度），而不是锁定为代表物品；原版多选输入没有标签身份，仍按代表物品记账。
 *
 * @param candidates 候选物品资源 ID 列表，至少应有一个；空列表表示无法解析该输入
 * @param count      该输入需要的数量，最小为 1
 * @param tagId      输入来自物品标签时的标签资源 ID（不带 # 前缀）；非标签输入为 null
 */
public record MaterialIngredient(List<String> candidates, int count, String tagId) {

    /**
     * 规范化候选列表、数量与标签 ID，避免 null 与非法值扩散到反推逻辑。
     */
    public MaterialIngredient {
        candidates = candidates == null ? List.of() : List.copyOf(candidates);
        count = Math.max(1, count);
        tagId = tagId == null || tagId.isEmpty() ? null : tagId;
    }

    /**
     * 兼容旧调用形式的构造器：不带标签身份的多候选输入。
     *
     * @param candidates 候选物品资源 ID 列表
     * @param count      该输入需要的数量
     */
    public MaterialIngredient(List<String> candidates, int count) {
        this(candidates, count, null);
    }

    /**
     * 判断该输入是否存在多个可选物品（物品标签或原版 Ingredient 的多候选）。
     *
     * @return 候选数大于 1 时返回 true
     */
    public boolean isAlternative() {
        return candidates.size() > 1;
    }

    /**
     * 判断该输入是否来自物品标签（可按标签记账）。
     *
     * @return 带标签身份时返回 true
     */
    public boolean isTagged() {
        return tagId != null;
    }

    /**
     * 返回用于展示/默认展开的代表物品。
     *
     * @return 首个候选资源 ID；无候选时返回空串
     */
    public String representative() {
        return candidates.isEmpty() ? "" : candidates.get(0);
    }
}
