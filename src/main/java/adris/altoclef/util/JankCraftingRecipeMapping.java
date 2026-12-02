package adris.altoclef.util;

import java.util.*;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.core.Holder;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

/**
 * For crafting table/inventory recipe book crafting, we need to figure out identifiers given a recipe.
 * <p>
 * 26.2: the client no longer receives a RecipeManager. It only knows the recipes in the player's recipe book,
 * as {@link RecipeDisplayEntry}s, and the place-recipe packet takes a {@link RecipeDisplayId}. Placing a recipe the
 * player has not unlocked was already rejected by the server in 1.18.2, so looking recipes up in the recipe book
 * covers the same cases. The book changes as recipes unlock, so the mapping is rebuilt on every lookup.
 */
public class JankCraftingRecipeMapping {

    private static HashMap<Item, List<RecipeDisplayEntry>> getRecipeMapping() {
        HashMap<Item, List<RecipeDisplayEntry>> recipeMapping = new HashMap<>();
        Minecraft client = Minecraft.getInstance();
        if (client.player != null && client.level != null) {
            ContextMap context = SlotDisplayContext.fromLevel(client.level);
            for (RecipeCollection collection : client.player.getRecipeBook().getCollections()) {
                for (RecipeDisplayEntry recipe : collection.getRecipes()) {
                    for (ItemStack result : recipe.resultItems(context)) {
                        recipeMapping.computeIfAbsent(result.getItem(), k -> new ArrayList<>()).add(recipe);
                    }
                }
            }
        }
        return recipeMapping;
    }

    public static Optional<RecipeDisplayId> getMinecraftMappedRecipe(CraftingRecipe recipe, Item output) {
        HashMap<Item, List<RecipeDisplayEntry>> recipeMapping = getRecipeMapping();
        if (recipeMapping.containsKey(output)) {
            for (RecipeDisplayEntry checkRecipe : recipeMapping.get(output)) {
                // Check for item count/satisfiability and not shape satisfiability (that would be annoying)
                // Assumes there are no 2 recipes with the same output and same inputs in a different order.
                List<ItemTarget> toSatisfy = Arrays.stream(recipe.getSlots()).filter(itemTarget -> itemTarget != null && !itemTarget.isEmpty()).collect(Collectors.toList());
                for (Ingredient checkIngredient : checkRecipe.craftingRequirements().orElse(List.of())) {
                    if (checkIngredient.isEmpty())
                        continue;
                    // Remove from "toSatisfy" if we find something that fits
                    outer:
                    for (int i = 0; i < toSatisfy.size(); ++i) {
                        ItemTarget check = toSatisfy.get(i);
                        for (Holder<Item> match : checkIngredient.items().toList()) {
                            if (check.matches(match.value())) {
                                toSatisfy.remove(i);
                                break outer;
                            }
                        }
                    }
                }
                /*int i = -1; // ++i first
                boolean found = true;
                for (Object ingredientObj : checkRecipe.getIngredients()) {
                    ++i;
                    // Out of range
                    if (i >= recipe.getSlotCount()) {
                        found = false;
                        break;
                    }
                    ItemTarget ourIngredient = recipe.getSlot(i);
                    Ingredient checkIngredient = (Ingredient) ingredientObj;
                    // If our ingredient is null, our check ingredient MUST be empty (Empty = null)
                    if (ourIngredient == null || ourIngredient.isEmpty()) {
                        if (checkIngredient.isEmpty())
                            continue;
                        found = false;
                        break;
                    }
                    // At least one item must satisfy to move on.
                    if (Arrays.stream(checkIngredient.getMatchingStacks()).noneMatch(itemStack -> ourIngredient.matches(itemStack.getItem()))) {
                        found = false;
                        break;
                    }
                }
                if (found)
                    return Optional.of(checkRecipe);
                 */
                // We satisfied every material, so assume it's the right recipe.
                if (toSatisfy.isEmpty()) {
                    return Optional.of(checkRecipe.id());
                }
            }
        }
        return Optional.empty();
    }
}
