package com.todolist.material;

import java.util.List;

/**
 * 材料反推的展开树节点。
 *
 * <p>已展开的节点 {@link #stopReason()} 为 null 且 {@link #children()} 非空；
 * 叶子材料节点 {@link #stopReason()} 非空且无子节点。
 *
 * <p>节点来自物品标签时 {@link #tagId()} 记录标签 ID：生成任务按标签记账（任意成员均计入进度），
 * {@link #itemId()} 只是用于展示与展开的代表物品；玩家在预览中显式选定替代材料后标签身份被清除，
 * 目标固定为所选物品。
 *
 * @param itemId        该节点对应的物品资源 ID（多候选取代表）
 * @param requiredCount 该节点需要的数量（已完成向上取整的数量传播）
 * @param candidates    输入多候选（物品标签/多选输入）的全部物品 ID；单候选时只有一个元素
 * @param recipe        该物品的推荐配方；无配方时为 null。因默认展开层级被折叠（{@link MaterialStopReason#FOLDED}）
 *                      的节点也会带上配方，供任务标题提示「用哪个功能方块做」
 * @param stopReason    不再展开的原因；已展开节点为 null
 * @param children      子节点列表；叶子节点为空列表
 * @param tagId         节点来自物品标签时的标签资源 ID（不带 # 前缀）；否则为 null
 */
public record MaterialNode(String itemId,
                           int requiredCount,
                           List<String> candidates,
                           MaterialRecipe recipe,
                           MaterialStopReason stopReason,
                           List<MaterialNode> children,
                           String tagId) {

    /**
     * 兼容旧调用形式的构造器：不带标签身份的节点。
     *
     * @param itemId        物品资源 ID
     * @param requiredCount 需求数量
     * @param candidates    候选物品 ID 列表
     * @param recipe        推荐配方
     * @param stopReason    停止展开的原因
     * @param children      子节点列表
     */
    public MaterialNode(String itemId,
                        int requiredCount,
                        List<String> candidates,
                        MaterialRecipe recipe,
                        MaterialStopReason stopReason,
                        List<MaterialNode> children) {
        this(itemId, requiredCount, candidates, recipe, stopReason, children, null);
    }

    /**
     * 规范化集合字段与标签 ID，避免 null 扩散到界面渲染与任务生成。
     */
    public MaterialNode {
        candidates = candidates == null ? List.of() : List.copyOf(candidates);
        children = children == null ? List.of() : List.copyOf(children);
        tagId = tagId == null || tagId.isEmpty() ? null : tagId;
    }

    /**
     * 判断该节点是否为最终材料（不再继续展开）。
     *
     * @return 叶子节点返回 true
     */
    public boolean isLeaf() {
        return stopReason != null;
    }

    /**
     * 判断该节点是否按物品标签记账（任意成员物品均计入进度）。
     *
     * @return 带标签身份时返回 true
     */
    public boolean isTagged() {
        return tagId != null;
    }

    /**
     * 返回该节点生成收集任务时使用的触发目标：标签节点为 {@code #标签ID}，其余为代表物品 ID。
     *
     * @return 触发目标串
     */
    public String triggerTarget() {
        return tagId != null ? "#" + tagId : itemId;
    }
}
