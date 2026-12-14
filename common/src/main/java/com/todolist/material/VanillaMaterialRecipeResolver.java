package com.todolist.material;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 原版配方解析器（对应设计文档 L1）。
 *
 * <p>覆盖 7 种原版配方类型：crafting / smelting / blasting / smoking / campfire /
 * stonecutting / smithing。输入统一从 {@link Recipe#getIngredients()} 读取，
 * 产物统一从 {@link Recipe#getResultItem(RegistryAccess)} 读取，
 * 因此物品标签也会被原版 {@link Ingredient} 展开为候选物品列表；
 * 标签输入另外保留标签身份，使生成的收集任务按标签记账（任意成员物品均计入进度）。
 */
public final class VanillaMaterialRecipeResolver implements MaterialRecipeResolver {

    /** 配方类型 → 材料反推分类。 */
    private static final Map<RecipeType<?>, MaterialRecipeKind> KIND_BY_TYPE = buildKindByType();

    /**
     * 构造配方类型到分类的映射。
     *
     * @return 不可变映射
     */
    private static Map<RecipeType<?>, MaterialRecipeKind> buildKindByType() {
        Map<RecipeType<?>, MaterialRecipeKind> kinds = new LinkedHashMap<>();
        kinds.put(RecipeType.CRAFTING, MaterialRecipeKind.CRAFTING);
        kinds.put(RecipeType.STONECUTTING, MaterialRecipeKind.STONECUTTING);
        kinds.put(RecipeType.SMITHING, MaterialRecipeKind.SMITHING);
        kinds.put(RecipeType.SMELTING, MaterialRecipeKind.SMELTING);
        kinds.put(RecipeType.BLASTING, MaterialRecipeKind.BLASTING);
        kinds.put(RecipeType.SMOKING, MaterialRecipeKind.SMOKING);
        kinds.put(RecipeType.CAMPFIRE_COOKING, MaterialRecipeKind.CAMPFIRE);
        return Map.copyOf(kinds);
    }

    /**
     * 返回本解析器负责的全部原版配方类型。
     *
     * @return 配方类型集合
     */
    @Override
    public Set<RecipeType<?>> supportedTypes() {
        return new LinkedHashSet<>(KIND_BY_TYPE.keySet());
    }

    /**
     * 把一条原版配方转换为中立模型。
     * 产物为空、配方类型未识别、或无有效输入时返回 null（不参与反推）。
     *
     * @param recipe         MC 配方
     * @param registryAccess 注册表访问
     * @return 中立配方；无法解析时返回 null
     */
    @Override
    public MaterialRecipe resolve(net.minecraft.world.item.crafting.RecipeHolder<?> holder, RegistryAccess registryAccess) {
        if (holder == null) {
            return null;
        }
        Recipe<?> recipe = holder.value();
        MaterialRecipeKind kind = KIND_BY_TYPE.get(recipe.getType());
        if (kind == null) {
            return null;
        }
        ItemStack output = safeResult(recipe, registryAccess);
        if (output.isEmpty()) {
            return null;
        }
        String outputItemId = itemId(output);
        if (outputItemId.isEmpty()) {
            return null;
        }
        List<MaterialIngredient> inputs = collectInputs(recipe);
        if (inputs.isEmpty()) {
            return null;
        }
        ResourceLocation recipeId = holder.id();
        return new MaterialRecipe(
                recipeId == null ? "" : recipeId.toString(),
                outputItemId,
                output.getCount(),
                inputs,
                kind
        );
    }

    /**
     * 安全读取配方产物，避免个别配方实现抛异常或返回 null。
     *
     * @param recipe         配方
     * @param registryAccess 注册表访问
     * @return 产物物品堆；不可用时返回空堆
     */
    private static ItemStack safeResult(Recipe<?> recipe, RegistryAccess registryAccess) {
        try {
            ItemStack result = recipe.getResultItem(registryAccess);
            return result == null ? ItemStack.EMPTY : result;
        } catch (RuntimeException exception) {
            return ItemStack.EMPTY;
        }
    }

    /**
     * 读取配方的输入项。
     * 每个 {@link Ingredient} 作为一个输入项（原版合成配方按格子给出，重复材料会出现多次），
     * 其候选物品由 {@link Ingredient#getItems()} 展开（物品标签会展开成全部候选），
     * 输入来自物品标签时另外记下标签身份（见 {@link #resolveIngredientTag}），供生成任务时按标签记账。
     *
     * @param recipe 配方
     * @return 输入项列表
     */
    private static List<MaterialIngredient> collectInputs(Recipe<?> recipe) {
        List<MaterialIngredient> inputs = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient == null) {
                continue;
            }
            List<String> candidates = new ArrayList<>();
            ItemStack[] items;
            try {
                items = ingredient.getItems();
            } catch (RuntimeException exception) {
                continue;
            }
            if (items == null) {
                continue;
            }
            for (ItemStack item : items) {
                if (item == null || item.isEmpty()) {
                    continue;
                }
                String candidateId = itemId(item);
                if (!candidateId.isEmpty() && !candidates.contains(candidateId)) {
                    candidates.add(candidateId);
                }
            }
            if (candidates.isEmpty()) {
                continue;
            }
            inputs.add(new MaterialIngredient(candidates, 1, resolveIngredientTag(ingredient)));
        }
        return inputs;
    }

    /**
     * 取回配方输入的标签身份。
     *
     * <p>1.21 起 {@link Ingredient} 不再保留 {@code toJson()}，这里统一走公开的
     * {@link Ingredient#CODEC} 编码，再从编码结果中读取标签形式（单个标签对象、单元素数组，
     * 或新版 HolderSet 直接编码为标签字符串）。只有「单个值且恰为标签」的输入才算标签输入。
     *
     * @param ingredient 配方输入
     * @return 标签资源 ID；不是标签输入或无法判定时返回 null
     */
    private static String resolveIngredientTag(Ingredient ingredient) {
        JsonElement json;
        try {
            json = Ingredient.CODEC.encodeStart(JsonOps.INSTANCE, ingredient).result().orElse(null);
        } catch (RuntimeException exception) {
            return null;
        }
        if (json == null || json.isJsonNull()) {
            return null;
        }
        String tag = null;
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            tag = json.getAsString();
        } else {
            JsonObject object = null;
            if (json instanceof JsonObject jsonObject) {
                object = jsonObject;
            } else if (json instanceof JsonArray array
                    && array.size() == 1
                    && array.get(0) instanceof JsonObject only) {
                object = only;
            }
            if (object != null && object.has("tag") && object.get("tag").isJsonPrimitive()) {
                tag = object.get("tag").getAsString();
            }
        }
        return tag == null || tag.isEmpty() ? null : tag;
    }

    /**
     * 读取物品堆的物品资源 ID。
     *
     * @param stack 物品堆
     * @return 资源 ID；无法解析时返回空串
     */
    private static String itemId(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key == null ? "" : key.toString();
    }
}
